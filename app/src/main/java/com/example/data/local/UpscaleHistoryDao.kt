package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UpscaleHistoryDao {
    @Query("SELECT * FROM upscale_history ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<UpscaleHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: UpscaleHistoryEntity): Long

    @Query("SELECT * FROM upscale_history WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): UpscaleHistoryEntity?

    @Query("DELETE FROM upscale_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM upscale_history")
    suspend fun deleteAll()
}
