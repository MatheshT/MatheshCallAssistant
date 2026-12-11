package com.mathesh.callassistant.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sound_schedules")
data class SoundScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val label: String,
    val targetMode: String, // NORMAL, VIBRATE, SILENT
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysMask: Int = ALL_DAYS_MASK, // Bit 0 = Sunday .. Bit 6 = Saturday (matches Calendar.DAY_OF_WEEK - 1)
    val enabled: Boolean = true,
    val revertToNormalOnEnd: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val MODE_NORMAL = "NORMAL"
        const val MODE_VIBRATE = "VIBRATE"
        const val MODE_SILENT = "SILENT"

        const val ALL_DAYS_MASK = 0b1111111 // 127 (Sun..Sat)
        const val WEEKDAYS_MASK = 0b0111110 // 62 (Mon..Fri)
        const val WEEKENDS_MASK = 0b1000001 // 65 (Sun & Sat)
    }
}
