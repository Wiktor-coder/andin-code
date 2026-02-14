package ru.netology.nmedia.repository

import ru.netology.nmedia.dto.Post

interface PostRepository {
    fun getAll(): List<Post>
    fun likeById(id: Long, callback: LikeCallback)
    fun save(post: Post, callback: SaveCallback)
    fun removeById(id: Long, callback: RemoveCallback)

    fun getAllAsync(callback: GetAllCallback)


    interface GetAllCallback {
        fun onSuccess(posts: List<Post>) {}
        fun onError(e: Exception) {}
    }
    interface LikeCallback {
        fun onSuccess()
        fun onError(e: Exception)
    }

    interface SaveCallback {
        fun onSuccess()
        fun onError(e: Exception)
    }

    interface RemoveCallback {
        fun onSuccess()
        fun onError(e: Exception)
    }
}
