package com.mathesh.callassistant.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TopPriorityDao {

    @Query("SELECT * FROM top_priorities ORDER BY createdAt DESC")
    fun getAllPriorities(): Flow<List<TopPriorityEntity>>

    @Query("SELECT * FROM top_priorities ORDER BY createdAt DESC")
    suspend fun getAllPrioritiesSync(): List<TopPriorityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TopPriorityEntity): Long

    @Update
    suspend fun update(entry: TopPriorityEntity)

    @Delete
    suspend fun delete(entry: TopPriorityEntity)

    @Query("DELETE FROM top_priorities")
    suspend fun clearAll()
}
