package com.turkcell.waterreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class WaterTrackerTest {

    /** Testlerde zamanı ileri/geri almak için elle ayarlanabilen saat. */
    private class MutableClock(var current: LocalDateTime) : Clock() {
        private val zone: ZoneId = ZoneOffset.UTC
        override fun getZone(): ZoneId = zone
        override fun withZone(zone: ZoneId?): Clock = this
        override fun instant(): Instant = current.toInstant(ZoneOffset.UTC)
    }

    private val start = LocalDateTime.of(2026, 12, 22, 8, 0)
    private lateinit var clock: MutableClock
    private lateinit var tracker: WaterTracker

    @Before
    fun setUp() {
        clock = MutableClock(start)
        tracker = WaterTracker(clock)
    }

    private fun failureOf(result: Result<*>): ValidationError =
        (result.exceptionOrNull() as ValidationException).error

    // --- Varsayılan ayarlar ---

    @Test
    fun `default settings are 2500 ml and 120 minutes starting now`() {
        assertEquals(2500, tracker.settings.dailyGoalMl)
        assertEquals(120, tracker.settings.intervalMinutes)
        assertEquals(start, tracker.settings.reminderStart)
    }

    // --- Ekleme ve doğrulama ---

    @Test
    fun `addWater stores entry with current time and incrementing id`() {
        val first = tracker.addWater(250).getOrThrow()
        val second = tracker.addWater(500).getOrThrow()

        assertEquals(1, first.id)
        assertEquals(2, second.id)
        assertEquals(start, first.loggedAt)
    }

    @Test
    fun `addWater rejects zero and negative amounts`() {
        assertEquals(ValidationError.NON_POSITIVE_AMOUNT, failureOf(tracker.addWater(0)))
        assertEquals(ValidationError.NON_POSITIVE_AMOUNT, failureOf(tracker.addWater(-100)))
        assertTrue(tracker.getDailyEntries().isEmpty())
    }

    @Test
    fun `ids are not reused after removal`() {
        tracker.addWater(250)
        val second = tracker.addWater(250).getOrThrow()
        tracker.removeWater(second.id)

        val third = tracker.addWater(250).getOrThrow()

        assertEquals(3, third.id)
    }

    // --- Silme ---

    @Test
    fun `removeWater returns true and removes existing entry`() {
        val entry = tracker.addWater(250).getOrThrow()

        assertTrue(tracker.removeWater(entry.id))
        assertTrue(tracker.getDailyEntries().isEmpty())
    }

    @Test
    fun `removeWater with unknown id returns false without crashing`() {
        tracker.addWater(250)

        assertFalse(tracker.removeWater(999))
        assertEquals(1, tracker.getDailyEntries().size)
    }

    // --- Günlük hesaplamalar ---

    @Test
    fun `total remaining and progress are calculated for today`() {
        tracker.addWater(250)
        tracker.addWater(500)

        assertEquals(750, tracker.getDailyTotal())
        assertEquals(1750, tracker.getRemainingWater())
        assertEquals(30.0, tracker.getProgress(), 0.001)
        assertFalse(tracker.isGoalReached())
    }

    @Test
    fun `remaining is zero and progress exceeds 100 when goal is passed`() {
        tracker.addWater(2000)
        tracker.addWater(1000)

        assertEquals(0, tracker.getRemainingWater())
        assertEquals(120.0, tracker.getProgress(), 0.001)
        assertTrue(tracker.isGoalReached())
    }

    @Test
    fun `previous day entries do not affect today's total`() {
        tracker.addWater(1000)
        clock.current = start.plusDays(1)
        tracker.addWater(250)

        assertEquals(250, tracker.getDailyTotal())
        assertEquals(1, tracker.getDailyEntries().size)
        assertEquals(1000, tracker.getDailyTotal(start.toLocalDate()))
    }

    @Test
    fun `daily entries are sorted by time`() {
        clock.current = start.withHour(12)
        tracker.addWater(500)
        clock.current = start.withHour(9)
        tracker.addWater(250)

        val times = tracker.getDailyEntries().map { it.loggedAt.hour }

        assertEquals(listOf(9, 12), times)
    }

    // --- Ayarlar ---

    @Test
    fun `updateSettings stores values and moves reminderStart to now`() {
        clock.current = start.withHour(9)

        val updated = tracker.updateSettings(3000, 60).getOrThrow()

        assertEquals(3000, updated.dailyGoalMl)
        assertEquals(60, updated.intervalMinutes)
        assertEquals(start.withHour(9), updated.reminderStart)
        assertEquals(updated, tracker.settings)
    }

    @Test
    fun `updateSettings rejects non positive values and keeps old settings`() {
        val before = tracker.settings

        assertEquals(ValidationError.NON_POSITIVE_GOAL, failureOf(tracker.updateSettings(0, 60)))
        assertEquals(ValidationError.NON_POSITIVE_INTERVAL, failureOf(tracker.updateSettings(2000, -5)))
        assertEquals(before, tracker.settings)
    }

    // --- Hatırlatma entegrasyonu ---

    @Test
    fun `next reminder uses reminderStart when there are no entries`() {
        assertNull(tracker.getLastEntry())
        assertEquals(start.plusMinutes(120), tracker.getNextReminder())
    }

    @Test
    fun `next reminder is recalculated after last entry is removed`() {
        clock.current = start.withHour(9)
        tracker.addWater(250)
        clock.current = start.withHour(10)
        val last = tracker.addWater(250).getOrThrow()
        assertEquals(start.withHour(12), tracker.getNextReminder())

        tracker.removeWater(last.id)

        assertEquals(start.withHour(11), tracker.getNextReminder())
    }

    @Test
    fun `isReminderDue respects the boundary`() {
        clock.current = start.withHour(10)
        tracker.addWater(250)

        assertFalse(tracker.isReminderDue(start.withHour(11).withMinute(59)))
        assertTrue(tracker.isReminderDue(start.withHour(12)))
    }
}
