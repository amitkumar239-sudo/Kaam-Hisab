package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.repository.WorkLedgerRepository
import com.example.ui.MainUiState
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun SettingsScreen(
    state: MainUiState,
    repository: WorkLedgerRepository,
    onToggleLanguage: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSaveDefaultRates: (daily: Double, ot: Double, quota: Int) -> Unit,
    onSaveReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit,
    onSavePin: (enabled: Boolean, pinCode: String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = state.settings.language
    val s = AppStrings.of(lang)

    var dailyRateText by remember(state.settings.defaultDailyRate) {
        mutableStateOf(
            if (state.settings.defaultDailyRate > 0) formatNumberClean(state.settings.defaultDailyRate) else ""
        )
    }
    var otRateText by remember(state.settings.defaultOtRate) {
        mutableStateOf(formatNumberClean(state.settings.defaultOtRate))
    }
    var quotaText by remember(state.settings.yearlyPaidLeaveQuota) {
        mutableStateOf(state.settings.yearlyPaidLeaveQuota.toString())
    }

    var showPinSetupDialog by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    var showTimeDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSaveReminder(true, state.settings.reminderHour, state.settings.reminderMinute)
        }
    }

    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = repository.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                onShowMessage(s.backupSuccessMsg)
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                val ok = repository.restoreBackupJson(text)
                onShowMessage(if (ok) s.restoreSuccessMsg else s.restoreErrorMsg)
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = repository.exportCsv()
                context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
                onShowMessage(s.csvSuccessMsg)
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Language & Theme
            item {
                SettingsSectionCard(title = s.languageSetting) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = lang == AppLanguage.EN,
                            onClick = { if (lang != AppLanguage.EN) onToggleLanguage() },
                            label = { Text("English") },
                            modifier = Modifier.testTag("lang_en_chip"),
                        )
                        FilterChip(
                            selected = lang == AppLanguage.HI,
                            onClick = { if (lang != AppLanguage.HI) onToggleLanguage() },
                            label = { Text("हिन्दी (Hindi)") },
                            modifier = Modifier.testTag("lang_hi_chip"),
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(s.themeSetting, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.SYSTEM to s.themeSystem,
                            ThemeMode.LIGHT to s.themeLight,
                            ThemeMode.DARK to s.themeDark,
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = state.settings.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            // Optional Suggested Default Rates
            item {
                SettingsSectionCard(title = s.defaultRatesHeader) {
                    Text(
                        text = s.defaultRatesSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = dailyRateText,
                        onValueChange = { dailyRateText = it },
                        label = { Text(s.defaultDailyRateLabel) },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = otRateText,
                            onValueChange = { otRateText = it },
                            label = { Text(s.defaultOtRateLabel) },
                            prefix = { Text("₹ ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = quotaText,
                            onValueChange = { quotaText = it },
                            label = { Text(s.yearlyPaidLeaveQuotaLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            onSaveDefaultRates(
                                dailyRateText.toDoubleOrNull() ?: 0.0,
                                otRateText.toDoubleOrNull() ?: 100.0,
                                quotaText.toIntOrNull() ?: 12,
                            )
                            onShowMessage(s.saveBtn)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_rates_btn"),
                    ) {
                        Text(s.saveBtn)
                    }
                }
            }

            // Daily Attendance Reminder
            item {
                SettingsSectionCard(title = s.reminderHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.dailyReminderToggle, modifier = Modifier.weight(1f))
                        Switch(
                            checked = state.settings.reminderEnabled,
                            onCheckedChange = { wantOn ->
                                if (wantOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        onSaveReminder(true, state.settings.reminderHour, state.settings.reminderMinute)
                                    } else {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    onSaveReminder(wantOn, state.settings.reminderHour, state.settings.reminderMinute)
                                }
                            },
                        )
                    }
                    val formattedTime = String.format(
                        Locale.US,
                        "%02d:%02d",
                        state.settings.reminderHour,
                        state.settings.reminderMinute,
                    )
                    OutlinedButton(
                        onClick = { showTimeDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("${s.reminderTimeLabel}: $formattedTime")
                    }
                }
            }

            // Optional 4-Digit PIN Lock
            item {
                SettingsSectionCard(title = s.pinLockHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(s.enablePinToggle, modifier = Modifier.weight(1f))
                        Switch(
                            checked = state.settings.pinEnabled,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    newPinInput = ""
                                    showPinSetupDialog = true
                                } else {
                                    onSavePin(false, "")
                                }
                            },
                        )
                    }
                    if (state.settings.pinEnabled) {
                        OutlinedButton(
                            onClick = {
                                newPinInput = ""
                                showPinSetupDialog = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(s.changePinBtn)
                        }
                    }
                }
            }

            // Backup, Restore & CSV Export
            item {
                SettingsSectionCard(title = s.dataSafetyHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                backupJsonLauncher.launch("KaamHisab_Backup_${WorkDate.today().toIso()}.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("backup_json_btn"),
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.backupJsonBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                restoreJsonLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("restore_json_btn"),
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.restoreJsonBtn)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            exportCsvLauncher.launch("KaamHisab_Export_${WorkDate.today().toIso()}.csv")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("export_csv_btn"),
                    ) {
                        Icon(Icons.Default.TableView, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(s.exportCsvBtn)
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showPinSetupDialog) {
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text(s.setNewPinPrompt, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newPinInput,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPinInput = it },
                    label = { Text("4-digit PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPinInput.length == 4) {
                            onSavePin(true, newPinInput)
                            showPinSetupDialog = false
                        }
                    },
                    enabled = newPinInput.length == 4,
                ) {
                    Text(s.saveBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text(s.cancelBtn) }
            },
        )
    }

    if (showTimeDialog) {
        var hour by remember { mutableIntStateOf(state.settings.reminderHour) }
        var minute by remember { mutableIntStateOf(state.settings.reminderMinute) }
        AlertDialog(
            onDismissRequest = { showTimeDialog = false },
            title = { Text(s.reminderTimeLabel, fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = hour.toString(),
                        onValueChange = { hour = (it.toIntOrNull() ?: 0).coerceIn(0, 23) },
                        label = { Text("HH (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = minute.toString(),
                        onValueChange = { minute = (it.toIntOrNull() ?: 0).coerceIn(0, 59) },
                        label = { Text("MM (0-59)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveReminder(state.settings.reminderEnabled, hour, minute)
                    showTimeDialog = false
                }) { Text(s.saveBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showTimeDialog = false }) { Text(s.cancelBtn) }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            content()
        }
    }
}
