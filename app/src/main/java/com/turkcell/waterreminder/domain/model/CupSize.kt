package com.turkcell.waterreminder.domain.model

/**
 * Kayıt eklerken hızlı seçim için sunulan hazır bardak boyutları.
 */
enum class CupSize(val amountMl: Int) {
    SMALL(250),
    LARGE(500)
}
