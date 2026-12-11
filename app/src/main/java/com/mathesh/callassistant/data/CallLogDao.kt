package com.mathesh.callassistant.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CallLogDao {

    @Query("SELECT * FROM call_logs WHERE isSpam = 0 ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<CallLogEntity>>

    @Query("SELECT * FROM call_logs WHERE isSpam = 1 ORDER BY timestamp DESC")
    fun getSpamLogs(): Flow<List<CallLogEntity>>

    @Query("SELECT * FROM call_logs WHERE phoneNumber = :phone AND isSpam = 0 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestLogForNumber(phone: String): CallLogEntity?

    @Query("SELECT COUNT(*) FROM call_logs WHERE phoneNumber = :phone AND isSpam = 0 AND timestamp >= :sinceMillis")
    suspend fun countRecentCallsFromNumber(phone: String, sinceMillis: Long): Int

    @Query("SELECT COUNT(*) FROM call_logs WHERE isSpam = 0 AND callType != 'SMS'")
    fun getTotalCallsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_logs WHERE autoReplySent = 1 AND isSpam = 0")
    fun getSmsSentCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_logs WHERE callerReplyMessage IS NOT NULL AND isSpam = 0")
    fun getRepliesCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_logs WHERE isSpam = 1")
    fun getSpamCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_logs WHERE isUrgent = 1 AND isSpam = 0")
    fun getUrgentCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(callLog: CallLogEntity): Long

    @Update
    suspend fun update(callLog: CallLogEntity)

    @Delete
    suspend fun delete(callLog: CallLogEntity)

    @Query("DELETE FROM call_logs WHERE isSpam = 0")
    suspend fun clearNormalLogs()

    @Query("DELETE FROM call_logs WHERE isSpam = 1")
    suspend fun clearSpamLogs()

    @Query("DELETE FROM call_logs")
    suspend fun clearAll()
}
