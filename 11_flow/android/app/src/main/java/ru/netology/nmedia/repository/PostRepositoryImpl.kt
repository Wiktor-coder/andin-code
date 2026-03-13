package ru.netology.nmedia.repository

import androidx.lifecycle.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import ru.netology.nmedia.api.*
import ru.netology.nmedia.dao.PostDao
import ru.netology.nmedia.dto.Post
import ru.netology.nmedia.entity.PostEntity
import ru.netology.nmedia.entity.toDto
import ru.netology.nmedia.entity.toEntity
import ru.netology.nmedia.error.ApiError
import ru.netology.nmedia.error.AppError
import ru.netology.nmedia.error.NetworkError
import ru.netology.nmedia.error.UnknownError
import java.io.IOException

class PostRepositoryImpl(private val dao: PostDao) : PostRepository {
    override val data = dao.getAll()
        .map(List<PostEntity>::toDto)
        .flowOn(Dispatchers.Default)

    override suspend fun getAll() {
        try {
            val response = PostsApi.service.getAll()
            if (!response.isSuccessful) {
                throw ApiError(response.code(), response.message())
            }

            val body = response.body() ?: throw ApiError(response.code(), response.message())
            dao.insert(body.toEntity())
        } catch (e: IOException) {
            throw NetworkError
        } catch (e: Exception) {
            throw UnknownError
        }
    }

    override suspend fun getNewerPosts() {
        try {
            val maxVisibleId = dao.getMaxVisibleId()

            // запрашиваем только новые посты
            val response = PostsApi.service.getNewer(maxVisibleId)
            if (!response.isSuccessful) {
                throw ApiError(response.code(), response.message())
            }
            val body = response.body() ?: throw ApiError(response.code(), response.message())
            // фильтруем посты
            val newPosts = body.filter { post ->
                dao.exists(post.id) == 0
            }

            if (newPosts.isNotEmpty()) {
                // Вставляем новые посты
                dao.insert(newPosts.map { post ->
                    PostEntity(
                        id = post.id,
                        author = post.author,
                        authorAvatar = post.authorAvatar,
                        content = post.content,
                        published = post.published,
                        likedByMe = post.likedByMe,
                        likes = post.likes,
                        isVisible = false
                    )
                })
            }
        } catch (e: IOException) {
            throw NetworkError
        } catch (e: Exception) {
            throw UnknownError
        }
    }

    override fun getNewPostsCount(): Flow<Int> = flow {
        while (true) {
            delay(10_000L)

            // Сначала запрашиваем новые посты с сервера
            try {
                getNewerPosts()
            } catch (e: Exception) {
                // Логируем ошибку, но не прерываем flow
                e.printStackTrace()
            }

            // Затем получаем количество невидимых постов из БД
            val count = dao.getNewPostsCount()
            emit(count)
        }
    }
        .catch { e -> throw AppError.from(e) }
        .flowOn(Dispatchers.Default)

    override suspend fun showAllNewPosts() {
        dao.showAllNewPosts()
    }

    override suspend fun save(post: Post) {
        try {
            val response = PostsApi.service.save(post)
            if (!response.isSuccessful) {
                throw ApiError(response.code(), response.message())
            }

            val body = response.body() ?: throw ApiError(response.code(), response.message())
            dao.insert(PostEntity.fromDto(body))
        } catch (e: IOException) {
            throw NetworkError
        } catch (e: Exception) {
            throw UnknownError
        }
    }

    override suspend fun removeById(id: Long) {
        TODO("Not yet implemented")
    }

    override suspend fun likeById(id: Long) {
        TODO("Not yet implemented")
    }
}
