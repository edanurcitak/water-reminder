package com.turkcell.waterreminder.domain.model

import java.time.LocalDateTime

/**
 * Tek bir su içme kaydı.
 *
 * @property id Benzersiz kayıt kimliği. Silinen bir kaydın kimliği tekrar kullanılmaz.
 * @property amountMl İçilen su miktarı (ml). Her zaman pozitiftir.
 * @property loggedAt Kaydın oluşturulduğu tarih ve saat.
 */
data class WaterEntry(
    val id: Int,
    val amountMl: Int,
    val loggedAt: LocalDateTime
)
