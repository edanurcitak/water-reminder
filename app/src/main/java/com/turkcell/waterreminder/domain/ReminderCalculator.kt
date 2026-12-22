package com.turkcell.waterreminder.domain

import com.turkcell.waterreminder.domain.model.WaterEntry
import com.turkcell.waterreminder.domain.model.WaterSettings
import java.time.LocalDateTime

/**
 * Hatırlatma zamanı hesaplamaları. Durum tutmaz; yalnızca saf fonksiyonlar içerir.
 */
object ReminderCalculator {

    /**
     * Sonraki hatırlatma zamanını hesaplar.
     *
     * Esas alınan zaman son kayıttır; hiç kayıt yoksa [WaterSettings.reminderStart] kullanılır.
     */
    fun next(lastEntry: WaterEntry?, settings: WaterSettings): LocalDateTime {
        val base = lastEntry?.loggedAt ?: settings.reminderStart
        return base.plusMinutes(settings.intervalMinutes.toLong())
    }

    /**
     * Hatırlatmanın zamanı geldiyse true döner.
     *
     * Sınır dahildir: [now] tam olarak [next] anına eşitse hatırlatmanın zamanı gelmiş sayılır.
     */
    fun isDue(next: LocalDateTime, now: LocalDateTime): Boolean = !now.isBefore(next)
}
