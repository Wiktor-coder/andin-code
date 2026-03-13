package ru.netology.nmedia.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.netology.nmedia.entity.PostEntity

@Dao
interface PostDao {
    @Query("SELECT * FROM PostEntity WHERE isVisible = 1 ORDER BY id DESC")
    fun getAll(): Flow<List<PostEntity>>

    // Запрос для получения количества новых (невидимых) постов
    @Query("SELECT COUNT(*) FROM PostEntity WHERE isVisible = 0")
    suspend fun getNewPostsCount(): Int

    // Запрос для получения самого нового id среди видимых постов
    @Query("SELECT MAX(id) FROM PostEntity WHERE isVisible = 1")
    suspend fun getMaxVisibleId(): Long

    // Делаем все новые посты видимыми
    @Query("UPDATE PostEntity SET isVisible = 1 WHERE isVisible = 0")
    suspend fun showAllNewPosts()

    // Вспомогательный запрос для проверки существования поста
    @Query("SELECT COUNT(*) FROM PostEntity WHERE id = :id")
    suspend fun exists(id: Long): Int

    @Query("SELECT COUNT(*) == 0 FROM PostEntity")
    suspend fun isEmpty(): Boolean

    @Query("SELECT COUNT(*) FROM PostEntity")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(post: PostEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(posts: List<PostEntity>)

    @Query("DELETE FROM PostEntity WHERE id = :id")
    suspend fun removeById(id: Long)
}
