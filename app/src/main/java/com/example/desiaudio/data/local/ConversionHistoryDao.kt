package com.example.desiaudio.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversionHistoryDao {
    
    @Query("SELECT * FROM conversion_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<ConversionHistoryEntity>>
    
    @Insert
    suspend fun insert(history: ConversionHistoryEntity): Long
    
    @Update
    suspend fun update(history: ConversionHistoryEntity)
    
    @Delete
    suspend fun delete(history: ConversionHistoryEntity)
    
    @Query("DELETE FROM conversion_history")
    suspend fun clearHistory()
    
    @Query("SELECT * FROM conversion_history WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ConversionHistoryEntity?
}