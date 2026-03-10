package ru.netology.nmedia.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import ru.netology.nmedia.dto.Post

@Entity
data class PostEntity(
    @PrimaryKey//(autoGenerate = true)
    val id: Long,
    val author: String,
    val authorAvatar: String,
    val content: String,
    val published: String,
    val likedByMe: Boolean,
    val likes: Int = 0,
    val isPending: Boolean = false,
    val serverId: Long? = null,
    val syncStatus: SyncStatus = SyncStatus.SYNCED
) {
    fun toDto() = Post(
        id = id,
        content = content,
        author = author,
        authorAvatar = authorAvatar,
        published = published,
        likedByMe = likedByMe,
        likes = likes,
        syncStatus = syncStatus
    )

    companion object {
        fun fromDto(dto: Post) = PostEntity(
            id = dto.id,
            author = dto.author,
            authorAvatar = dto.authorAvatar,
            content = dto.content,
            published = dto.published,
            likedByMe = dto.likedByMe,
            likes = dto.likes,
            isPending = false,
            serverId = dto.id,
            syncStatus = SyncStatus.SYNCED
        )
    }
}
enum class SyncStatus {
    SYNCED,
    PENDING,
    ERROR,
}

fun List<PostEntity>.toDto(): List<Post> = map(PostEntity::toDto)
fun List<Post>.toEntity(): List<PostEntity> = map(PostEntity::fromDto)
