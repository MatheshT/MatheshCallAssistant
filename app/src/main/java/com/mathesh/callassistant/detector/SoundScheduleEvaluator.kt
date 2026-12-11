package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.SoundScheduleEntity
import java.util.Calendar
import java.util.Locale

data class SoundScheduleEvaluation(
    val activeSchedule: SoundScheduleEntity?,
    val targetMode: String?
)

object SoundScheduleEvaluator {

    private val DAY_LABELS = listOf(
        Calendar.SUNDAY to "Sun",
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat"
    )

    fun isDayEnabled(daysMask: Int, dayOfWeek: Int): Boolean {
        val bit = (dayOfWeek - 1).coerceIn(0, 6)
        return (daysMask and (1 shl bit)) != 0
    }

    fun toggleDay(daysMask: Int, dayOfWeek: Int): Int {
        val bit = (dayOfWeek - 1).coerceIn(0, 6)
        return daysMask xor (1 shl bit)
    }

    fun previousDayOfWeek(dayOfWeek: Int): Int {
        return if (dayOfWeek <= Calendar.SUNDAY) Calendar.SATURDAY else dayOfWeek - 1
    }

    fun isScheduleActiveAt(
        schedule: SoundScheduleEntity,
        dayOfWeek: Int,
        minuteOfDay: Int
    ): Boolean {
        if (!schedule.enabled || schedule.daysMask == 0) return false
        val start = schedule.startHour * 60 + schedule.startMinute
        val end = schedule.endHour * 60 + schedule.endMinute

        return when {
            start == end -> isDayEnabled(schedule.daysMask, dayOfWeek)
            start < end -> isDayEnabled(schedule.daysMask, dayOfWeek) && minuteOfDay in start until end
            else -> {
                // Overnight window (e.g. 6:00 PM -> 7:00 AM)
                (minuteOfDay >= start && isDayEnabled(schedule.daysMask, dayOfWeek)) ||
                    (minuteOfDay < end && isDayEnabled(schedule.daysMask, previousDayOfWeek(dayOfWeek)))
            }
        }
    }

    fun evaluate(
        schedules: List<SoundScheduleEntity>,
        calendar: Calendar = Calendar.getInstance()
    ): SoundScheduleEvaluation {
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val minuteOfDay = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val active = schedules.firstOrNull { isScheduleActiveAt(it, dayOfWeek, minuteOfDay) }
        return SoundScheduleEvaluation(
            activeSchedule = active,
            targetMode = active?.targetMode
        )
    }

    fun computeNextBoundaryMillis(
        schedules: List<SoundScheduleEntity>,
        now: Calendar = Calendar.getInstance()
    ): Long? {
        val enabled = schedules.filter { it.enabled && it.daysMask != 0 }
        if (enabled.isEmpty()) return null

        val nowMillis = now.timeInMillis
        var earliest: Long? = null

        for (dayOffset in 0..7) {
            val baseDay = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dow = baseDay.get(Calendar.DAY_OF_WEEK)
            val prevDow = previousDayOfWeek(dow)

            for (sched in enabled) {
                val start = sched.startHour * 60 + sched.startMinute
                val end = sched.endHour * 60 + sched.endMinute
                val isOvernight = start > end

                // Start boundary occurs on days enabled in daysMask
                if (isDayEnabled(sched.daysMask, dow)) {
                    val startCal = (baseDay.clone() as Calendar).apply {
                        set(Calendar.HOUR_OF_DAY, sched.startHour)
                        set(Calendar.MINUTE, sched.startMinute)
                    }
                    val t = startCal.timeInMillis
                    if (t > nowMillis && (earliest == null || t < earliest)) {
                        earliest = t
                    }
                }

                // End boundary occurs today if same-day on today, or if overnight from yesterday
                val endAppliesToday = if (isOvernight) isDayEnabled(sched.daysMask, prevDow) else isDayEnabled(sched.daysMask, dow)
                if (endAppliesToday && start != end) {
                    val endCal = (baseDay.clone() as Calendar).apply {
                        set(Calendar.HOUR_OF_DAY, sched.endHour)
                        set(Calendar.MINUTE, sched.endMinute)
                    }
                    val t = endCal.timeInMillis
                    if (t > nowMillis && (earliest == null || t < earliest)) {
                        earliest = t
                    }
                }
            }
            if (earliest != null) break
        }
        return earliest
    }

    fun formatTime(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val amPm = if (h < 12) "AM" else "PM"
        val displayHour = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%02d:%02d %s", displayHour, m, amPm)
    }

    fun formatDays(daysMask: Int): String {
        return when (daysMask) {
            SoundScheduleEntity.ALL_DAYS_MASK -> "Everyday"
            SoundScheduleEntity.WEEKDAYS_MASK -> "Mon – Fri"
            SoundScheduleEntity.WEEKENDS_MASK -> "Sat, Sun"
            0 -> "No days"
            else -> DAY_LABELS
                .filter { (dow, _) -> isDayEnabled(daysMask, dow) }
                .joinToString(", ") { it.second }
        }
    }
}
