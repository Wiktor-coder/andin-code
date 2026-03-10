package ru.netology.nmedia.dto

import ru.netology.nmedia.entity.SyncStatus

data class Post(
    val id: Long,
    val author: String,
    val authorAvatar: String,
    val content: String,
    val published: String,
    val likedByMe: Boolean,
    val likes: Int = 0,
    val syncStatus: SyncStatus = SyncStatus.SYNCED
)

