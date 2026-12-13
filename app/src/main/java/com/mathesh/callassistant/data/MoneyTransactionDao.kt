package com.mathesh.callassistant.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MoneyTransactionDao {

    @Query("SELECT * FROM money_transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<MoneyTransactionEntity>>

    @Query("SELECT * FROM money_transactions")
    suspend fun getAllTransactionsSync(): List<MoneyTransactionEntity>

    @Update
    suspend fun update(transaction: MoneyTransactionEntity)

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM money_transactions WHERE currency = 'INR'")
    fun getTotalInrReceived(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM money_transactions WHERE currency = 'INR' AND timestamp >= :startOfDayMillis")
    fun getTodayInrReceived(startOfDayMillis: Long): Flow<Double>

    @Query("SELECT COUNT(*) FROM money_transactions")
    fun getTransactionsCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: MoneyTransactionEntity): Long

    @Query("UPDATE money_transactions SET isRead = 1")
    suspend fun markAllRead()

    @Delete
    suspend fun delete(transaction: MoneyTransactionEntity)

    @Query("DELETE FROM money_transactions")
    suspend fun clearAll()
}
