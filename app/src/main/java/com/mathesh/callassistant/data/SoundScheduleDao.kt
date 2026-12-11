package com.mathesh.callassistant.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundScheduleDao {

    @Query("SELECT * FROM sound_schedules ORDER BY startHour ASC, startMinute ASC")
    fun getAllSchedules(): Flow<List<SoundScheduleEntity>>

    @Query("SELECT * FROM sound_schedules WHERE enabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabledSchedulesSync(): List<SoundScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: SoundScheduleEntity): Long

    @Update
    suspend fun update(schedule: SoundScheduleEntity)

    @Delete
    suspend fun delete(schedule: SoundScheduleEntity)

    @Query("DELETE FROM sound_schedules")
    suspend fun clearAll()
}
