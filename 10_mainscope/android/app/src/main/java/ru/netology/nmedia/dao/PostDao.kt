package ru.netology.nmedia.dao

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import ru.netology.nmedia.entity.PostEntity
import ru.netology.nmedia.entity.SyncStatus

@Dao
interface PostDao {
    @Query("SELECT * FROM PostEntity ORDER BY published DESC")
    fun getAll(): LiveData<List<PostEntity>>

    @Query("SELECT * FROM PostEntity WHERE id = :id")
    suspend fun getById(id: Long): PostEntity?

    @Query("SELECT COUNT(*) == 0 FROM PostEntity")
    suspend fun isEmpty(): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(post: PostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(posts: List<PostEntity>)

    @Query("DELETE FROM PostEntity WHERE id = :id")
    suspend fun removeById(id: Long)

    // Обновить статус синхронизации
    @Query("UPDATE PostEntity SET syncStatus = :status, isPending = :isPending WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, status: SyncStatus, isPending: Boolean = status == SyncStatus.PENDING)

    // Опционально: получить все посты, ожидающие синхронизации
    @Query("SELECT * FROM PostEntity WHERE syncStatus = :status")
    suspend fun getPendingPosts(status: SyncStatus = SyncStatus.PENDING): List<PostEntity>
}
