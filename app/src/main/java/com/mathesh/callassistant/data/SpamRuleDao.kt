package com.mathesh.callassistant.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SpamRuleDao {

    @Query("SELECT * FROM spam_rules ORDER BY createdAt DESC")
    fun getAllRules(): Flow<List<SpamRuleEntity>>

    @Query("SELECT * FROM spam_rules WHERE ruleType = :type ORDER BY createdAt DESC")
    fun getRulesByType(type: String): Flow<List<SpamRuleEntity>>

    @Query("SELECT value FROM spam_rules WHERE ruleType = :type")
    suspend fun getValuesByType(type: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: SpamRuleEntity): Long

    @Delete
    suspend fun delete(rule: SpamRuleEntity)

    @Query("DELETE FROM spam_rules WHERE value = :value AND ruleType = :type")
    suspend fun deleteByValueAndType(value: String, type: String)

    @Query("DELETE FROM spam_rules")
    suspend fun clearAll()
}
