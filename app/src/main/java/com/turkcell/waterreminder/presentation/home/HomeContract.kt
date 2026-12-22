package com.turkcell.waterreminder.presentation.home

import com.turkcell.waterreminder.domain.model.CupSize
import com.turkcell.waterreminder.domain.model.WaterEntry
import java.time.LocalDateTime

/** Metin girişlerinde oluşabilecek hata türleri. Metne çevirme işi arayüz katmanındadır. */
enum class InputError {
    /** Boş ya da sayıya çevrilemeyen giriş. */
    NOT_A_NUMBER,

    /** Sıfır veya negatif değer. */
    NON_POSITIVE
}

/**
 * Ana ekranın tek ve değişmez durumu.
 *
 * Özet, hatırlatma ve liste alanları her Intent sonrasında WaterTracker'dan yeniden hesaplanır.
 */
data class HomeState(
    // Bölüm 7 / 1 - Günlük özet
    val dailyGoalMl: Int = 0,
    val totalMl: Int = 0,
    val remainingMl: Int = 0,
    val progressPercent: Double = 0.0,
    val isGoalReached: Boolean = false,

    // Bölüm 7 / 3 - Bugünkü kayıtlar
    val todayEntries: List<WaterEntry> = emptyList(),

    // Bölüm 7 / 6 - Hatırlatma durumu
    val intervalMinutes: Int = 0,
    val nextReminder: LocalDateTime? = null,
    val isReminderDue: Boolean = false,

    // Bölüm 7 / 2 - Kayıt ekleme diyaloğu
    val isAddDialogVisible: Boolean = false,
    val amountInput: String = "",
    val amountError: InputError? = null,

    // Bölüm 7 / 5 - Ayarlar diyaloğu
    val isSettingsDialogVisible: Boolean = false,
    val goalInput: String = "",
    val goalError: InputError? = null,
    val intervalInput: String = "",
    val intervalError: InputError? = null
)

/** Kullanıcının veya ekranın ViewModel'e ilettiği niyetler. */
sealed interface HomeIntent {
    // Kayıt ekleme
    data object OpenAddDialog : HomeIntent
    data object DismissAddDialog : HomeIntent
    data class AmountChanged(val text: String) : HomeIntent
    data class SelectCup(val cup: CupSize) : HomeIntent
    data object ConfirmAddWater : HomeIntent

    // Kayıt silme
    data class RemoveWater(val id: Int) : HomeIntent

    // Ayarlar
    data object OpenSettings : HomeIntent
    data object DismissSettings : HomeIntent
    data class GoalChanged(val text: String) : HomeIntent
    data class IntervalChanged(val text: String) : HomeIntent
    data object ConfirmSettings : HomeIntent

    // Hatırlatma
    /** Kullanıcının "Kontrol et" butonuna basması. Sonuç mesaj olarak da bildirilir. */
    data object CheckReminder : HomeIntent

    /** Ekran açıkken periyodik sessiz yenileme. Gün değişimini de yakalar. */
    data object Tick : HomeIntent
}

/** Durumda saklanmayan, tek seferlik olaylar (Snackbar mesajları). */
sealed interface HomeEffect {
    data class WaterAdded(val amountMl: Int) : HomeEffect
    data object GoalReached : HomeEffect
    data object EntryRemoved : HomeEffect
    data object EntryNotFound : HomeEffect
    data object SettingsUpdated : HomeEffect
    data class ReminderStatus(val isDue: Boolean) : HomeEffect
}
