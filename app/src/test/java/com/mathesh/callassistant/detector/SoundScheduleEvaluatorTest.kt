package com.mathesh.callassistant.detector

import com.mathesh.callassistant.data.SoundScheduleEntity
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class SoundScheduleEvaluatorTest {

    private val officeVibrate = SoundScheduleEntity(
        id = 1L,
        label = "Office Vibrate",
        targetMode = SoundScheduleEntity.MODE_VIBRATE,
        startHour = 8,
        startMinute = 0,
        endHour = 17,
        endMinute = 30,
        daysMask = SoundScheduleEntity.WEEKDAYS_MASK,
        enabled = true
    )

    private val nightNormal = SoundScheduleEntity(
        id = 2L,
        label = "Night Normal",
        targetMode = SoundScheduleEntity.MODE_NORMAL,
        startHour = 18,
        startMinute = 0,
        endHour = 7,
        endMinute = 0,
        daysMask = SoundScheduleEntity.ALL_DAYS_MASK,
        enabled = true
    )

    @Test
    fun `matches daytime 8am to 5_30pm vibrate only on selected weekdays`() {
        // Monday 10:15 AM -> active
        assertTrue(SoundScheduleEvaluator.isScheduleActiveAt(officeVibrate, Calendar.MONDAY, 10 * 60 + 15))
        // Monday 5:29 PM -> active
        assertTrue(SoundScheduleEvaluator.isScheduleActiveAt(officeVibrate, Calendar.MONDAY, 17 * 60 + 29))
        // Monday 5:30 PM (end boundary) -> inactive
        assertFalse(SoundScheduleEvaluator.isScheduleActiveAt(officeVibrate, Calendar.MONDAY, 17 * 60 + 30))
        // Sunday 10:15 AM -> inactive because weekdays only
        assertFalse(SoundScheduleEvaluator.isScheduleActiveAt(officeVibrate, Calendar.SUNDAY, 10 * 60 + 15))
    }

    @Test
    fun `matches overnight 6pm to 7am normal mode across midnight`() {
        // Friday 9:00 PM -> active
        assertTrue(SoundScheduleEvaluator.isScheduleActiveAt(nightNormal, Calendar.FRIDAY, 21 * 60))
        // Saturday 6:45 AM -> active (from Friday evening overnight)
        assertTrue(SoundScheduleEvaluator.isScheduleActiveAt(nightNormal, Calendar.SATURDAY, 6 * 60 + 45))
        // Saturday 7:00 AM -> inactive
        assertFalse(SoundScheduleEvaluator.isScheduleActiveAt(nightNormal, Calendar.SATURDAY, 7 * 60))
    }

    @Test
    fun `overnight schedule on weekdays only respects yesterday day mask`() {
        val weekdayNightOnly = nightNormal.copy(daysMask = SoundScheduleEntity.WEEKDAYS_MASK)
        // Saturday 2:00 AM continues Friday night's weekday schedule -> active
        assertTrue(SoundScheduleEvaluator.isScheduleActiveAt(weekdayNightOnly, Calendar.SATURDAY, 2 * 60))
        // Sunday 2:00 AM follows Saturday (not in weekday mask) -> inactive
        assertFalse(SoundScheduleEvaluator.isScheduleActiveAt(weekdayNightOnly, Calendar.SUNDAY, 2 * 60))
    }

    @Test
    fun `evaluates combined schedules and computes next boundary`() {
        val list = listOf(officeVibrate, nightNormal)

        val calDay = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 11, 13, 10, 0) // Friday 1:10 PM
        }
        val evalDay = SoundScheduleEvaluator.evaluate(list, calDay)
        assertEquals(SoundScheduleEntity.MODE_VIBRATE, evalDay.targetMode)

        val next = SoundScheduleEvaluator.computeNextBoundaryMillis(list, calDay)
        assertNotNull(next)
        val nextCal = Calendar.getInstance().apply { timeInMillis = next!! }
        assertEquals(17, nextCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, nextCal.get(Calendar.MINUTE))
    }

    @Test
    fun `formats time and days cleanly`() {
        assertEquals("05:30 PM", SoundScheduleEvaluator.formatTime(17, 30))
        assertEquals("06:00 PM", SoundScheduleEvaluator.formatTime(18, 0))
        assertEquals("07:00 AM", SoundScheduleEvaluator.formatTime(7, 0))
        assertEquals("Mon – Fri", SoundScheduleEvaluator.formatDays(SoundScheduleEntity.WEEKDAYS_MASK))
        assertEquals("Everyday", SoundScheduleEvaluator.formatDays(SoundScheduleEntity.ALL_DAYS_MASK))
    }
}
