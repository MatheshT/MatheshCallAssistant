package com.mathesh.callassistant.detector

import org.junit.Assert.*
import org.junit.Test

class ScheduleHelperTest {

    @Test
    fun `disabled schedule is always active`() {
        assertTrue(ScheduleHelper.isWithinSchedule(enabled = false, startHour = 22, endHour = 7, currentHour = 14))
    }

    @Test
    fun `overnight schedule works across midnight`() {
        assertTrue(ScheduleHelper.isWithinSchedule(enabled = true, startHour = 22, endHour = 7, currentHour = 23))
        assertTrue(ScheduleHelper.isWithinSchedule(enabled = true, startHour = 22, endHour = 7, currentHour = 3))
        assertFalse(ScheduleHelper.isWithinSchedule(enabled = true, startHour = 22, endHour = 7, currentHour = 12))
    }

    @Test
    fun `daytime schedule works`() {
        assertTrue(ScheduleHelper.isWithinSchedule(enabled = true, startHour = 9, endHour = 18, currentHour = 10))
        assertFalse(ScheduleHelper.isWithinSchedule(enabled = true, startHour = 9, endHour = 18, currentHour = 20))
    }
}
