package ru.netology.nmedia.model

import ru.netology.nmedia.dto.Post

data class FeedModel(
    val posts: List<Post> = emptyList(),
    val newPostsCount: Int = 0,
) {
    val empty: Boolean
        get() = posts.isEmpty()
}
