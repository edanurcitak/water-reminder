package com.turkcell.waterreminder.domain.model

import java.time.LocalDateTime

/**
 * Günlük hedef ve hatırlatma ayarları.
 *
 * @property dailyGoalMl Günlük su hedefi (ml). Her zaman pozitiftir.
 * @property intervalMinutes Hatırlatma aralığı (dakika). Her zaman pozitiftir.
 * @property reminderStart Hiç kayıt yokken ilk hatırlatmanın hesaplanacağı başlangıç anı.
 * Ayarların yapıldığı (güncellendiği) zamandır.
 */
data class WaterSettings(
    val dailyGoalMl: Int,
    val intervalMinutes: Int,
    val reminderStart: LocalDateTime
) {
    companion object {
        const val DEFAULT_DAILY_GOAL_ML = 2500
        const val DEFAULT_INTERVAL_MINUTES = 120

        /** Uygulama ilk açıldığında kullanılan varsayılan ayarlar. */
        fun default(now: LocalDateTime): WaterSettings = WaterSettings(
            dailyGoalMl = DEFAULT_DAILY_GOAL_ML,
            intervalMinutes = DEFAULT_INTERVAL_MINUTES,
            reminderStart = now
        )
    }
}
