package com.turkcell.waterreminder.domain

import com.turkcell.waterreminder.domain.model.WaterEntry
import com.turkcell.waterreminder.domain.model.WaterSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class ReminderCalculatorTest {

    private val day = LocalDateTime.of(2026, 12, 22, 0, 0)
    private val settings = WaterSettings(
        dailyGoalMl = 2500,
        intervalMinutes = 120,
        reminderStart = day.withHour(8)
    )

    @Test
    fun `next is last entry plus interval`() {
        val last = WaterEntry(id = 1, amountMl = 250, loggedAt = day.withHour(10))

        assertEquals(day.withHour(12), ReminderCalculator.next(last, settings))
    }

    @Test
    fun `next uses reminderStart when there is no entry`() {
        assertEquals(day.withHour(10), ReminderCalculator.next(null, settings))
    }

    @Test
    fun `one minute before next is not due`() {
        val next = day.withHour(12)

        assertFalse(ReminderCalculator.isDue(next, day.withHour(11).withMinute(59)))
    }

    @Test
    fun `exactly at next is due`() {
        val next = day.withHour(12)

        assertTrue(ReminderCalculator.isDue(next, day.withHour(12)))
    }

    @Test
    fun `after next is due`() {
        val next = day.withHour(12)

        assertTrue(ReminderCalculator.isDue(next, day.withHour(12).withMinute(1)))
    }
}
