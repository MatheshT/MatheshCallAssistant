package com.mathesh.callassistant.detector

import java.util.Calendar

object ScheduleHelper {

    /**
     * Checks whether the current time (hourOfDay 0..23) falls within [startHour, endHour).
     * Handles overnight ranges like 22 -> 7 as well as daytime ranges like 9 -> 18.
     */
    fun isWithinSchedule(
        enabled: Boolean,
        startHour: Int,
        endHour: Int,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Boolean {
        if (!enabled) return true
        val start = startHour.coerceIn(0, 23)
        val end = endHour.coerceIn(0, 23)
        if (start == end) return true

        return if (start < end) {
            currentHour in start until end
        } else {
            currentHour >= start || currentHour < end
        }
    }

    fun formatHourRange(startHour: Int, endHour: Int): String {
        return "${formatHour(startHour)} – ${formatHour(endHour)}"
    }

    fun formatHour(hour: Int): String {
        val h = hour.coerceIn(0, 23)
        return when {
            h == 0 -> "12 AM"
            h < 12 -> "$h AM"
            h == 12 -> "12 PM"
            else -> "${h - 12} PM"
        }
    }
}
