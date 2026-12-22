package com.turkcell.waterreminder.presentation.home

import androidx.lifecycle.ViewModel
import com.turkcell.waterreminder.domain.ValidationException
import com.turkcell.waterreminder.domain.WaterTracker
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/**
 * Ana ekranın MVI ViewModel'i.
 *
 * Akış: Ekran -> [onIntent] -> durum güncellenir ([state]) ve/veya tek seferlik olay gönderilir ([effects]).
 */
class HomeViewModel(
    private val tracker: WaterTracker = WaterTracker()
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState().withTrackerData())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private val _effects = Channel<HomeEffect>(Channel.BUFFERED)
    val effects: Flow<HomeEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: HomeIntent) {
        when (intent) {
            HomeIntent.OpenAddDialog -> _state.update {
                it.copy(isAddDialogVisible = true, amountInput = "", amountError = null)
            }

            HomeIntent.DismissAddDialog -> _state.update {
                it.copy(isAddDialogVisible = false, amountInput = "", amountError = null)
            }

            is HomeIntent.AmountChanged -> _state.update {
                it.copy(amountInput = intent.text, amountError = null)
            }

            is HomeIntent.SelectCup -> _state.update {
                it.copy(amountInput = intent.cup.amountMl.toString(), amountError = null)
            }

            HomeIntent.ConfirmAddWater -> confirmAddWater()

            is HomeIntent.RemoveWater -> removeWater(intent.id)

            HomeIntent.OpenSettings -> _state.update {
                it.copy(
                    isSettingsDialogVisible = true,
                    goalInput = tracker.settings.dailyGoalMl.toString(),
                    intervalInput = tracker.settings.intervalMinutes.toString(),
                    goalError = null,
                    intervalError = null
                )
            }

            HomeIntent.DismissSettings -> _state.update {
                it.copy(isSettingsDialogVisible = false, goalError = null, intervalError = null)
            }

            is HomeIntent.GoalChanged -> _state.update {
                it.copy(goalInput = intent.text, goalError = null)
            }

            is HomeIntent.IntervalChanged -> _state.update {
                it.copy(intervalInput = intent.text, intervalError = null)
            }

            HomeIntent.ConfirmSettings -> confirmSettings()

            HomeIntent.CheckReminder -> {
                refresh()
                sendEffect(HomeEffect.ReminderStatus(isDue = _state.value.isReminderDue))
            }

            HomeIntent.Tick -> refresh()
        }
    }

    private fun confirmAddWater() {
        val amount = _state.value.amountInput.trim().toIntOrNull()
        if (amount == null) {
            _state.update { it.copy(amountError = InputError.NOT_A_NUMBER) }
            return
        }

        val wasGoalReached = tracker.isGoalReached()
        tracker.addWater(amount)
            .onSuccess { entry ->
                _state.update {
                    it.copy(isAddDialogVisible = false, amountInput = "", amountError = null)
                        .withTrackerData()
                }
                val justReachedGoal = !wasGoalReached && tracker.isGoalReached()
                sendEffect(
                    if (justReachedGoal) HomeEffect.GoalReached
                    else HomeEffect.WaterAdded(entry.amountMl)
                )
            }
            .onFailure { error ->
                _state.update { it.copy(amountError = error.toInputError()) }
            }
    }

    private fun removeWater(id: Int) {
        val removed = tracker.removeWater(id)
        refresh()
        sendEffect(if (removed) HomeEffect.EntryRemoved else HomeEffect.EntryNotFound)
    }

    private fun confirmSettings() {
        val current = _state.value
        val goal = current.goalInput.trim().toIntOrNull()
        val interval = current.intervalInput.trim().toIntOrNull()

        // İki alan da kontrol edilir; kullanıcı tüm hataları tek seferde görür.
        val goalError = when {
            goal == null -> InputError.NOT_A_NUMBER
            goal <= 0 -> InputError.NON_POSITIVE
            else -> null
        }
        val intervalError = when {
            interval == null -> InputError.NOT_A_NUMBER
            interval <= 0 -> InputError.NON_POSITIVE
            else -> null
        }
        if (goal == null || interval == null || goalError != null || intervalError != null) {
            _state.update { it.copy(goalError = goalError, intervalError = intervalError) }
            return
        }

        tracker.updateSettings(goal, interval)
            .onSuccess {
                _state.update {
                    it.copy(isSettingsDialogVisible = false, goalError = null, intervalError = null)
                        .withTrackerData()
                }
                sendEffect(HomeEffect.SettingsUpdated)
            }
            .onFailure {
                // Ön doğrulama domain kurallarıyla aynı; buraya normalde düşülmez.
                _state.update { it.copy(goalError = goalError, intervalError = intervalError) }
            }
    }

    /** Diyalog alanlarına dokunmadan özet, liste ve hatırlatma alanlarını yeniler. */
    private fun refresh() {
        _state.update { it.withTrackerData() }
    }

    /** Domain'den türetilen tüm alanları "şimdi" ve "bugün" bilgisine göre yeniden hesaplar. */
    private fun HomeState.withTrackerData(): HomeState {
        val today = tracker.today()
        val settings = tracker.settings
        return copy(
            dailyGoalMl = settings.dailyGoalMl,
            totalMl = tracker.getDailyTotal(today),
            remainingMl = tracker.getRemainingWater(today),
            progressPercent = tracker.getProgress(today),
            isGoalReached = tracker.isGoalReached(today),
            todayEntries = tracker.getDailyEntries(today),
            intervalMinutes = settings.intervalMinutes,
            nextReminder = tracker.getNextReminder(),
            isReminderDue = tracker.isReminderDue()
        )
    }

    private fun Throwable.toInputError(): InputError =
        if (this is ValidationException) InputError.NON_POSITIVE else InputError.NOT_A_NUMBER

    private fun sendEffect(effect: HomeEffect) {
        _effects.trySend(effect)
    }
}
