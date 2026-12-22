package com.turkcell.waterreminder.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.turkcell.waterreminder.R
import com.turkcell.waterreminder.ui.theme.WaterReminderTheme

/** Bölüm 7 / 5 - Günlük hedef ve hatırlatma aralığı. Durumsuzdur. */
@Composable
fun SettingsDialog(
    goalInput: String,
    goalError: InputError?,
    intervalInput: String,
    intervalError: InputError?,
    onIntent: (HomeIntent) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onIntent(HomeIntent.DismissSettings) },
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { onIntent(HomeIntent.GoalChanged(it)) },
                    label = { Text(stringResource(R.string.settings_goal_label)) },
                    isError = goalError != null,
                    supportingText = goalError?.let { error -> { Text(error.toMessage()) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = intervalInput,
                    onValueChange = { onIntent(HomeIntent.IntervalChanged(it)) },
                    label = { Text(stringResource(R.string.settings_interval_label)) },
                    isError = intervalError != null,
                    supportingText = intervalError?.let { error -> { Text(error.toMessage()) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onIntent(HomeIntent.ConfirmSettings) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(HomeIntent.DismissSettings) }) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Preview
@Composable
private fun SettingsDialogPreview() {
    WaterReminderTheme {
        SettingsDialog(
            goalInput = "2500",
            goalError = null,
            intervalInput = "0",
            intervalError = InputError.NON_POSITIVE,
            onIntent = {}
        )
    }
}
