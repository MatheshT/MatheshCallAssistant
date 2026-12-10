package com.mathesh.callassistant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "top_priorities")
data class TopPriorityEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val displayName: String,
    val phoneNumber: String? = null,
    val relationTag: String = "VIP",
    val loudAlertEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
