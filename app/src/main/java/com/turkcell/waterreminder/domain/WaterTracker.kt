package com.turkcell.waterreminder.domain

import com.turkcell.waterreminder.domain.model.WaterEntry
import com.turkcell.waterreminder.domain.model.WaterSettings
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

/** Domain katmanındaki doğrulama hatalarının türleri. */
enum class ValidationError {
    NON_POSITIVE_AMOUNT,
    NON_POSITIVE_GOAL,
    NON_POSITIVE_INTERVAL
}

/** Doğrulama hatasını [Result] içinde taşımak için kullanılan istisna. */
class ValidationException(val error: ValidationError) : IllegalArgumentException(error.name)

/**
 * Su kayıtlarını bellekte yönetir ve günlük hesaplamaları yapar.
 *
 * Tüm "şimdi" ve "bugün" bilgisi [clock] üzerinden okunur; böylece testlerde zaman sabitlenebilir.
 */
class WaterTracker(private val clock: Clock = Clock.systemDefaultZone()) {

    private val entries = mutableListOf<WaterEntry>()
    private var nextId = 1

    var settings: WaterSettings = WaterSettings.default(now())
        private set

    fun now(): LocalDateTime = LocalDateTime.now(clock)

    fun today(): LocalDate = LocalDate.now(clock)

    /** Pozitif miktarı şu anki zamanla kaydeder. Kimlik hiçbir zaman tekrar kullanılmaz. */
    fun addWater(amountMl: Int): Result<WaterEntry> {
        if (amountMl <= 0) {
            return Result.failure(ValidationException(ValidationError.NON_POSITIVE_AMOUNT))
        }
        val entry = WaterEntry(id = nextId++, amountMl = amountMl, loggedAt = now())
        entries.add(entry)
        return Result.success(entry)
    }

    /** Kaydı siler. Kimlik bulunamazsa false döner. */
    fun removeWater(id: Int): Boolean = entries.removeIf { it.id == id }

    /** Verilen güne ait kayıtları saate göre sıralı döner. */
    fun getDailyEntries(date: LocalDate = today()): List<WaterEntry> =
        entries.filter { it.loggedAt.toLocalDate() == date }
            .sortedBy { it.loggedAt }

    fun getDailyTotal(date: LocalDate = today()): Int =
        getDailyEntries(date).sumOf { it.amountMl }

    /** Kalan miktar hiçbir zaman negatif olmaz. */
    fun getRemainingWater(date: LocalDate = today()): Int =
        (settings.dailyGoalMl - getDailyTotal(date)).coerceAtLeast(0)

    /** İlerleme yüzdesi. Hedef aşılırsa 100'ü geçebilir. */
    fun getProgress(date: LocalDate = today()): Double =
        getDailyTotal(date).toDouble() * 100.0 / settings.dailyGoalMl

    fun isGoalReached(date: LocalDate = today()): Boolean =
        getDailyTotal(date) >= settings.dailyGoalMl

    /** Tüm kayıtlar içinde en son oluşturulanı döner; kayıt yoksa null. */
    fun getLastEntry(): WaterEntry? = entries.maxByOrNull { it.loggedAt }

    /**
     * Hedefi ve aralığı doğrulayıp günceller. Başarılı olursa [WaterSettings.reminderStart]
     * güncelleme anına çekilir.
     */
    fun updateSettings(dailyGoalMl: Int, intervalMinutes: Int): Result<WaterSettings> {
        if (dailyGoalMl <= 0) {
            return Result.failure(ValidationException(ValidationError.NON_POSITIVE_GOAL))
        }
        if (intervalMinutes <= 0) {
            return Result.failure(ValidationException(ValidationError.NON_POSITIVE_INTERVAL))
        }
        val updated = WaterSettings(
            dailyGoalMl = dailyGoalMl,
            intervalMinutes = intervalMinutes,
            reminderStart = now()
        )
        settings = updated
        return Result.success(updated)
    }

    fun getNextReminder(): LocalDateTime = ReminderCalculator.next(getLastEntry(), settings)

    fun isReminderDue(now: LocalDateTime = now()): Boolean =
        ReminderCalculator.isDue(getNextReminder(), now)
}
