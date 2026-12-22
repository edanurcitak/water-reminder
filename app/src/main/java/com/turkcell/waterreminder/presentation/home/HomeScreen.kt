package com.turkcell.waterreminder.presentation.home

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.turkcell.waterreminder.R
import com.turkcell.waterreminder.domain.model.WaterEntry
import com.turkcell.waterreminder.ui.theme.WaterReminderTheme
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private const val TICK_INTERVAL_MS = 60_000L
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

/**
 * Durumlu giriş noktası: ViewModel'i bağlar, Effect'leri toplar ve dakikalık yenilemeyi yönetir.
 */
@Composable
fun HomeRoute(viewModel: HomeViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalContext.current.resources

    // Tek seferlik olaylar: yalnızca ekran görünürken toplanır.
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                snackbarHostState.showSnackbar(effect.toMessage(resources))
            }
        }
    }

    // Bölüm 7 / 6 - Ekran görünürken sessiz kontrol. Ekrana dönüldüğünde hemen çalışır.
    // Sonraki kontrol, hatırlatma anına (en geç 60 sn sonraya) zamanlanır. Hatırlatma anı
    // değiştiğinde (kayıt ekleme/silme, ayar güncelleme) anahtar değişir ve zamanlayıcı yeniden kurulur.
    LaunchedEffect(viewModel, lifecycleOwner, state.nextReminder) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.onIntent(HomeIntent.Tick)
                delay(nextTickDelayMs(viewModel.state.value.nextReminder, LocalDateTime.now()))
            }
        }
    }

    HomeScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent
    )
}

/** Durumsuz ana ekran. Yalnızca [state] gösterir ve kullanıcı etkileşimlerini [onIntent] ile iletir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeState,
    snackbarHostState: SnackbarHostState,
    onIntent: (HomeIntent) -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    TextButton(onClick = { onIntent(HomeIntent.OpenSettings) }) {
                        Text(stringResource(R.string.action_settings))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { onIntent(HomeIntent.OpenAddDialog) }) {
                Text(stringResource(R.string.add_water_fab))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SummaryCard(state) }
            item { ReminderCard(state, onCheck = { onIntent(HomeIntent.CheckReminder) }) }
            item {
                Text(
                    text = stringResource(R.string.entries_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            if (state.todayEntries.isEmpty()) {
                item { Text(stringResource(R.string.entries_empty)) }
            } else {
                items(items = state.todayEntries, key = { it.id }) { entry ->
                    EntryRow(entry, onDelete = { onIntent(HomeIntent.RemoveWater(entry.id)) })
                }
            }
        }
    }

    if (state.isAddDialogVisible) {
        AddWaterDialog(
            amountInput = state.amountInput,
            amountError = state.amountError,
            onIntent = onIntent
        )
    }
    if (state.isSettingsDialogVisible) {
        SettingsDialog(
            goalInput = state.goalInput,
            goalError = state.goalError,
            intervalInput = state.intervalInput,
            intervalError = state.intervalError,
            onIntent = onIntent
        )
    }
}

/** Bölüm 7 / 1 - Günlük özet. */
@Composable
private fun SummaryCard(state: HomeState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.summary_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.summary_total, state.totalMl, state.dailyGoalMl))
            Text(stringResource(R.string.summary_remaining, state.remainingMl))
            Text(stringResource(R.string.summary_progress, state.progressPercent.roundToInt()))
            LinearProgressIndicator(
                // Yüzde 100'ü aşabilir; çubuk yalnızca 0..1 aralığında gösterilir.
                progress = { (state.progressPercent / 100.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            if (state.isGoalReached) {
                Text(
                    text = stringResource(R.string.summary_goal_reached),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Bölüm 7 / 6 - Hatırlatma durumu. */
@Composable
private fun ReminderCard(state: HomeState, onCheck: () -> Unit) {
    val colors = if (state.isReminderDue) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = colors) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(stringResource(R.string.reminder_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.reminder_interval, state.intervalMinutes))
            state.nextReminder?.let { next ->
                Text(stringResource(R.string.reminder_next, next.formatForDisplay()))
            }
            Text(
                text = stringResource(
                    if (state.isReminderDue) R.string.reminder_due else R.string.reminder_not_due
                ),
                fontWeight = if (state.isReminderDue) FontWeight.Bold else FontWeight.Normal
            )
            OutlinedButton(onClick = onCheck) {
                Text(stringResource(R.string.reminder_check))
            }
        }
    }
}

/** Bölüm 7 / 3 ve 4 - Kayıt satırı ve silme. */
@Composable
private fun EntryRow(entry: WaterEntry, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = entry.loggedAt.format(timeFormatter),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = stringResource(R.string.amount_ml, entry.amountMl),
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onDelete) {
            Text(stringResource(R.string.action_delete))
        }
    }
}

/**
 * Bir sonraki sessiz kontrole kadar beklenecek süre.
 *
 * Hatırlatma anı gelecekte ve 60 sn'den yakınsa tam o ana kadar beklenir; aksi halde
 * (uzak gelecek veya zamanı zaten gelmiş) 60 sn beklenir. `delay` erken uyanmadığı için
 * uyanıldığında `isDue` kontrolü kesin olarak true döner.
 */
private fun nextTickDelayMs(nextReminder: LocalDateTime?, now: LocalDateTime): Long {
    val untilReminderMs = nextReminder?.let { Duration.between(now, it).toMillis() }
        ?: return TICK_INTERVAL_MS
    return if (untilReminderMs in 1 until TICK_INTERVAL_MS) untilReminderMs else TICK_INTERVAL_MS
}

/** Bugünse yalnızca saat, farklı bir günse tarih ve saat gösterilir. */
private fun LocalDateTime.formatForDisplay(): String =
    if (toLocalDate() == LocalDate.now()) format(timeFormatter) else format(dateTimeFormatter)

@Composable
internal fun InputError.toMessage(): String = stringResource(
    when (this) {
        InputError.NOT_A_NUMBER -> R.string.error_not_a_number
        InputError.NON_POSITIVE -> R.string.error_non_positive
    }
)

private fun HomeEffect.toMessage(resources: Resources): String = when (this) {
    is HomeEffect.WaterAdded -> resources.getString(R.string.message_water_added, amountMl)
    HomeEffect.GoalReached -> resources.getString(R.string.message_goal_reached)
    HomeEffect.EntryRemoved -> resources.getString(R.string.message_entry_removed)
    HomeEffect.EntryNotFound -> resources.getString(R.string.message_entry_not_found)
    HomeEffect.SettingsUpdated -> resources.getString(R.string.message_settings_updated)
    is HomeEffect.ReminderStatus -> resources.getString(
        if (isDue) R.string.reminder_due else R.string.reminder_not_due
    )
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val now = LocalDateTime.now()
    WaterReminderTheme {
        HomeScreen(
            state = HomeState(
                dailyGoalMl = 2500,
                totalMl = 750,
                remainingMl = 1750,
                progressPercent = 30.0,
                todayEntries = listOf(
                    WaterEntry(id = 1, amountMl = 250, loggedAt = now.minusHours(2)),
                    WaterEntry(id = 2, amountMl = 500, loggedAt = now.minusMinutes(30))
                ),
                intervalMinutes = 120,
                nextReminder = now.plusMinutes(90)
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onIntent = {}
        )
    }
}
