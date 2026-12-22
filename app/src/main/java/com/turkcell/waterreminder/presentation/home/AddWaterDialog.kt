package com.turkcell.waterreminder.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.turkcell.waterreminder.R
import com.turkcell.waterreminder.domain.model.CupSize
import com.turkcell.waterreminder.ui.theme.WaterReminderTheme

/** Bölüm 7 / 2 - Su kaydı ekleme. Durumsuzdur; tüm veri ve olaylar dışarıdan gelir. */
@Composable
fun AddWaterDialog(
    amountInput: String,
    amountError: InputError?,
    onIntent: (HomeIntent) -> Unit
) {
    AlertDialog(
        onDismissRequest = { onIntent(HomeIntent.DismissAddDialog) },
        title = { Text(stringResource(R.string.add_water_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CupSize.entries.forEach { cup ->
                        OutlinedButton(onClick = { onIntent(HomeIntent.SelectCup(cup)) }) {
                            Text(stringResource(R.string.amount_ml, cup.amountMl))
                        }
                    }
                }
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { onIntent(HomeIntent.AmountChanged(it)) },
                    label = { Text(stringResource(R.string.add_water_amount_label)) },
                    isError = amountError != null,
                    supportingText = amountError?.let { error -> { Text(error.toMessage()) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onIntent(HomeIntent.ConfirmAddWater) }) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(HomeIntent.DismissAddDialog) }) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Preview
@Composable
private fun AddWaterDialogPreview() {
    WaterReminderTheme {
        AddWaterDialog(amountInput = "abc", amountError = InputError.NOT_A_NUMBER, onIntent = {})
    }
}
