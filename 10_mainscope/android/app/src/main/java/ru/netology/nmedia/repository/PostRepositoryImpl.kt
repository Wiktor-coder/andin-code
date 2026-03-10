package ru.netology.nmedia.repository

import androidx.lifecycle.*
import okio.IOException
import ru.netology.nmedia.api.*
import ru.netology.nmedia.dao.PostDao
import ru.netology.nmedia.dto.Post
import ru.netology.nmedia.entity.PostEntity
import ru.netology.nmedia.entity.SyncStatus
import ru.netology.nmedia.entity.toDto
import ru.netology.nmedia.entity.toEntity
import ru.netology.nmedia.error.ApiError
import ru.netology.nmedia.error.NetworkError
import ru.netology.nmedia.error.UnknownError

class PostRepositoryImpl(private val dao: PostDao) : PostRepository {
    override val data = dao.getAll().map(List<PostEntity>::toDto)

    private var nextLocalId = -1L
    private fun generateLocalId(): Long {
        val id = nextLocalId
        nextLocalId--
        return id
    }

    override suspend fun getAll() {
        try {
            val response = PostsApi.service.getAll()
            if (!response.isSuccessful) {
                throw ApiError(response.code(), response.message())
            }

            val body = response.body() ?: throw ApiError(
                response.code(),
                response.message()
            )

            // Сохраняем серверные посты
            dao.insert(body.toEntity())

            // Получаем все несинхронизированные посты (PENDING и ERROR)
            val unsyncedPosts = dao.getPendingPosts(SyncStatus.PENDING) +
                    dao.getPendingPosts(SyncStatus.ERROR)

            // Возвращаем их в базу (они не должны перезаписываться серверными)
            unsyncedPosts.forEach { post ->
                dao.insert(post)
            }

        } catch (e: IOException) {
            throw NetworkError
        } catch (e: Exception) {
            throw UnknownError
        }
    }

    override suspend fun save(post: Post) {
        // 1. Генерируем локальный ID, если пост новый
        val localId = if (post.id <= 0) generateLocalId() else post.id
        val serverId = if (post.id <= 0) 0L else post.id

        // 2. Создаём entity с статусом PENDING
        val pendingEntity = PostEntity(
            id = localId,
            content = post.content,
            author = post.author,
            authorAvatar = post.authorAvatar,
            likedByMe = false,
            likes = 0,
            published = System.currentTimeMillis().toString(),
            isPending = true,
            serverId = null,
            syncStatus = SyncStatus.PENDING
        )

        // 3. Сначала сохраняем локально — пост сразу появится в UI
        dao.insert(pendingEntity)

        // 4. Пробуем отправить на сервер
        try {
            val response = PostsApi.service.save(post.copy(id = serverId))
            if (!response.isSuccessful) {
                dao.updateSyncStatus(
                    localId,
                    SyncStatus.ERROR,
                    isPending = true
                )
                throw ApiError(response.code(), response.message())
            }

            val serverPost = response.body()
                ?: throw ApiError(response.code(), "Empty body")

            // Удаляем старую запись с локальным ID
            dao.removeById(localId)

            // 5. Обновляем локальную запись: проставляем реальный ID и статус
            val syncedEntity = PostEntity(
                id = serverPost.id,
                content = serverPost.content,
                author = serverPost.author,
                authorAvatar = serverPost.authorAvatar,
                published = serverPost.published,
                likedByMe = serverPost.likedByMe,
                likes = serverPost.likes,
                isPending = false,
                serverId = serverPost.id,
                syncStatus = SyncStatus.SYNCED
            )
            dao.insert(syncedEntity)

        } catch (e: IOException) {
            // Сетевая ошибка: оставляем пост как PENDING для повторной отправки
            dao.updateSyncStatus(localId, SyncStatus.ERROR, isPending = true)
            throw NetworkError
        } catch (e: Exception) {
            dao.updateSyncStatus(localId, SyncStatus.ERROR, isPending = true)
            throw UnknownError
        }
    }

    override suspend fun getPostById(id: Long): PostEntity? = dao.getById(id)

    override suspend fun removeById(id: Long) {
        // для возможного отката
        val postToDelete = dao.getById(id)
        // удаляем локально
        dao.removeById(id)

        try {
            val response = PostsApi.service.removeById(id)
            if (!response.isSuccessful) {
                throw ApiError(response.code(), response.message())
            }
        } catch (e: IOException) {
            postToDelete?.let { dao.insert(it) }
            throw NetworkError
        } catch (e: Exception) {
            postToDelete?.let { dao.insert(it) }
            throw UnknownError
        }
    }

    override suspend fun likeById(id: Long) {
        // Проверяем, что пост синхронизирован
        val post = dao.getById(id) ?: return
        if (post.syncStatus != SyncStatus.SYNCED) {
            throw IllegalStateException("Cannot like unsynced post")
        }

        // Получаем текущее состояние до любых изменений
        val originalPost = post
        if (originalPost.likedByMe) return

        // Оптимистичное обновление
        val updatedPost = originalPost.copy(
            likedByMe = true,
            likes = originalPost.likes + 1
        )
        dao.insert(updatedPost)

        try {
            val response = PostsApi.service.likeById(id)

            if (!response.isSuccessful) {
                // Откатываем изменение при ошибке
                dao.insert(originalPost)
                throw ApiError(response.code(), response.message())
            }

            response.body()?.let { serverPost ->
                val finalPost = updatedPost.copy(
                    likedByMe = serverPost.likedByMe,
                    likes = serverPost.likes
                )
                dao.insert(finalPost)
            }
        } catch (e: IOException) {
            dao.insert(originalPost)
            throw NetworkError
        } catch (e: Exception) {
            dao.insert(originalPost)
            throw UnknownError
        }
    }

    override suspend fun dislikeById(id: Long) {
        // Проверяем, что пост синхронизирован
        val post = dao.getById(id) ?: return
        if (post.syncStatus != SyncStatus.SYNCED) {
            throw IllegalStateException("Cannot dislike unsynced post")
        }

        val originalPost = post
        // Если уже дизлайкнуто - ничего не делаем
        if (!originalPost.likedByMe) return

        // Оптимистичное обновление
        val updatedPost = originalPost.copy(
            likedByMe = false,
            likes = maxOf(0, originalPost.likes - 1)
        )
        dao.insert(updatedPost)

        try {
            val response = PostsApi.service.dislikeById(id)

            if (!response.isSuccessful) {
                dao.insert(originalPost)
                throw ApiError(response.code(), response.message())
            }

            response.body()?.let { serverPost ->
                val finalPost = updatedPost.copy(
                    likedByMe = serverPost.likedByMe,
                    likes = serverPost.likes
                )
                dao.insert(finalPost)
            }

        } catch (e: IOException) {
            // Откатываем при сетевой ошибке
            dao.insert(originalPost)
            throw NetworkError
        } catch (e: Exception) {
            // Откатываем при любой другой ошибке
            dao.insert(originalPost)
            throw UnknownError
        }
    }
}
