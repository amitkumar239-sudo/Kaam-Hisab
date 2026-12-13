package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MoneyEntryEntity
import com.example.data.model.MoneyEntryType
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MoneyEntrySheet(
    initialType: MoneyEntryType,
    allowTypeSwitch: Boolean,
    existing: MoneyEntryEntity?,
    suggestedAmount: Double?,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (id: Long, dateIso: String, type: MoneyEntryType, amount: Double, reason: String) -> Unit,
) {
    val s = AppStrings.of(lang)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember {
        mutableStateOf(existing?.let { MoneyEntryType.fromString(it.type) } ?: initialType)
    }
    var selectedDate by remember {
        mutableStateOf(existing?.let { WorkDate.parse(it.dateIso) } ?: WorkDate.today())
    }
    var amountText by remember {
        val init = existing?.amount ?: suggestedAmount?.takeIf { it > 0.0 }
        mutableStateOf(init?.let { formatNumberClean(it) } ?: "")
    }
    var reasonText by remember { mutableStateOf(existing?.reason ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    val title = when (selectedType) {
        MoneyEntryType.PAYMENT -> s.addPaymentTitle
        MoneyEntryType.ADVANCE -> s.addAdvanceTitle
        MoneyEntryType.BONUS -> s.addBonusTitle
        MoneyEntryType.DEDUCTION -> s.addDeductionTitle
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            if (allowTypeSwitch) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        MoneyEntryType.ADVANCE to s.advanceLabel,
                        MoneyEntryType.BONUS to s.bonusLabel,
                        MoneyEntryType.DEDUCTION to s.deductionLabel,
                        MoneyEntryType.PAYMENT to s.paymentReceivedBtn,
                    ).forEach { (t, label) ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (selectedType == MoneyEntryType.PAYMENT) {
                Text(
                    text = s.partialPaymentHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("${s.dateLabel}: ${selectedDate.formatMedium(lang)}")
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text(s.amountLabel) },
                prefix = { Text("₹ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("money_amount_input"),
            )

            OutlinedTextField(
                value = reasonText,
                onValueChange = { reasonText = it },
                label = { Text(s.reasonOptional) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                ) {
                    Text(s.cancelBtn)
                }
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        if (amt > 0.0) {
                            onSave(existing?.id ?: 0L, selectedDate.toIso(), selectedType, amt, reasonText)
                            onDismiss()
                        }
                    },
                    enabled = (amountText.toDoubleOrNull() ?: 0.0) > 0.0,
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 52.dp)
                        .testTag("save_money_entry_btn"),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(s.saveBtn)
                }
            }
        }
    }

    if (showDatePicker) {
        WorkDatePickerDialog(
            initialDate = selectedDate,
            confirmText = s.saveBtn,
            cancelText = s.cancelBtn,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                selectedDate = it
                showDatePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDatePickerDialog(
    initialDate: WorkDate,
    confirmText: String,
    cancelText: String,
    onDismiss: () -> Unit,
    onConfirm: (WorkDate) -> Unit,
) {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(initialDate.year, initialDate.month - 1, initialDate.day)
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = utcCal.timeInMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = state.selectedDateMillis
                if (millis != null) {
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = millis
                    }
                    onConfirm(
                        WorkDate(
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH) + 1,
                            cal.get(Calendar.DAY_OF_MONTH),
                        )
                    )
                } else {
                    onDismiss()
                }
            }) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
            }
        },
    ) {
        DatePicker(state = state)
    }
}
