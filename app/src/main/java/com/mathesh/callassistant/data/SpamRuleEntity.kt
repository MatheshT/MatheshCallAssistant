package com.mathesh.callassistant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "spam_rules")
data class SpamRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val value: String,
    val ruleType: String, // BLOCK_NUMBER, ALLOW_NUMBER, BLOCK_KEYWORD
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_BLOCK_NUMBER = "BLOCK_NUMBER"
        const val TYPE_ALLOW_NUMBER = "ALLOW_NUMBER"
        const val TYPE_BLOCK_KEYWORD = "BLOCK_KEYWORD"
    }
}
