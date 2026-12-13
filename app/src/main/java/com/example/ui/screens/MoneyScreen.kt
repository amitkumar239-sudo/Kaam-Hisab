package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MoneyEntryEntity
import com.example.data.model.MoneyEntryType
import com.example.domain.ClosedPayPeriod
import com.example.ui.MainUiState
import com.example.ui.components.MoneyEntrySheet
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.CoinGold
import com.example.ui.theme.HalfDayAmber
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.PresentGreen
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import com.example.util.formatRupees

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneyScreen(
    state: MainUiState,
    onSaveMoneyEntry: (id: Long, dateIso: String, type: MoneyEntryType, amount: Double, reason: String) -> Unit,
    onDeleteMoneyEntry: (Long) -> Unit,
) {
    val lang = state.settings.language
    val s = AppStrings.of(lang)
    var selectedTab by remember { mutableIntStateOf(0) }
    var sheetState by remember { mutableStateOf<Triple<MoneyEntryType, Boolean, MoneyEntryEntity?>?>(null) }
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    val advances = remember(state.moneyEntries) {
        state.moneyEntries.filter { MoneyEntryType.fromString(it.type) == MoneyEntryType.ADVANCE }
    }
    val bonusAndCuts = remember(state.moneyEntries) {
        state.moneyEntries.filter {
            val t = MoneyEntryType.fromString(it.type)
            t == MoneyEntryType.BONUS || t == MoneyEntryType.DEDUCTION
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(s.tabPayments, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(s.tabAdvances, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(s.tabBonusCut, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            // Quick Action Row for the current tab
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        Button(
                            onClick = { sheetState = Triple(MoneyEntryType.PAYMENT, false, null) },
                            colors = ButtonDefaults.buttonColors(containerColor = MarigoldGold, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("money_add_payment_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.addPaymentTitle, fontWeight = FontWeight.Bold)
                        }
                    }
                    1 -> {
                        Button(
                            onClick = { sheetState = Triple(MoneyEntryType.ADVANCE, false, null) },
                            colors = ButtonDefaults.buttonColors(containerColor = HalfDayAmber, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("money_add_advance_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.addAdvanceTitle, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = { sheetState = Triple(MoneyEntryType.BONUS, false, null) },
                            colors = ButtonDefaults.buttonColors(containerColor = PresentGreen, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("money_add_bonus_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(s.bonusLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = { sheetState = Triple(MoneyEntryType.DEDUCTION, false, null) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("money_add_deduction_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(s.deductionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (selectedTab) {
                    0 -> {
                        if (state.snapshot.closedPeriods.isEmpty()) {
                            item { EmptyMoneyCard(message = s.emptyPaymentsMsg, showIllustration = true) }
                        } else {
                            items(state.snapshot.closedPeriods, key = { it.paymentEntry.id }) { period ->
                                PaymentHistoryCard(
                                    period = period,
                                    lang = lang,
                                    onEdit = {
                                        sheetState = Triple(MoneyEntryType.PAYMENT, false, period.paymentEntry)
                                    },
                                    onDelete = { pendingDeleteId = period.paymentEntry.id },
                                )
                            }
                        }
                    }
                    1 -> {
                        if (advances.isEmpty()) {
                            item { EmptyMoneyCard(message = s.emptyAdvancesMsg, showIllustration = false) }
                        } else {
                            items(advances, key = { it.id }) { entry ->
                                SimpleMoneyEntryCard(
                                    entry = entry,
                                    badgeText = s.advanceLabel,
                                    badgeColor = HalfDayAmber,
                                    lang = lang,
                                    onEdit = { sheetState = Triple(MoneyEntryType.ADVANCE, false, entry) },
                                    onDelete = { pendingDeleteId = entry.id },
                                )
                            }
                        }
                    }
                    else -> {
                        if (bonusAndCuts.isEmpty()) {
                            item { EmptyMoneyCard(message = s.emptyBonusCutMsg, showIllustration = false) }
                        } else {
                            items(bonusAndCuts, key = { it.id }) { entry ->
                                val isBonus = MoneyEntryType.fromString(entry.type) == MoneyEntryType.BONUS
                                SimpleMoneyEntryCard(
                                    entry = entry,
                                    badgeText = if (isBonus) s.bonusLabel else s.deductionLabel,
                                    badgeColor = if (isBonus) PresentGreen else AbsentRed,
                                    lang = lang,
                                    onEdit = {
                                        sheetState = Triple(MoneyEntryType.fromString(entry.type), true, entry)
                                    },
                                    onDelete = { pendingDeleteId = entry.id },
                                )
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    sheetState?.let { (type, allowSwitch, existing) ->
        MoneyEntrySheet(
            initialType = type,
            allowTypeSwitch = allowSwitch,
            existing = existing,
            suggestedAmount = if (existing == null && type == MoneyEntryType.PAYMENT && state.snapshot.currentPeriod.pendingAmount > 0) {
                state.snapshot.currentPeriod.pendingAmount
            } else null,
            lang = lang,
            onDismiss = { sheetState = null },
            onSave = onSaveMoneyEntry,
        )
    }

    pendingDeleteId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(s.deleteBtn, fontWeight = FontWeight.Bold) },
            text = { Text(s.confirmDelete) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteMoneyEntry(id)
                    pendingDeleteId = null
                }) {
                    Text(s.deleteBtn, color = AbsentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(s.cancelBtn)
                }
            },
        )
    }
}

@Composable
private fun PaymentHistoryCard(
    period: ClosedPayPeriod,
    lang: AppLanguage,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = AppStrings.of(lang)
    val payDate = WorkDate.parse(period.paymentEntry.dateIso)?.formatMedium(lang) ?: period.paymentEntry.dateIso
    val rangeText = "${period.startDate.formatShort(lang)} → ${period.endDate.formatShort(lang)}"
    val balColor = if (period.balanceAfterPayment >= -0.005) PresentGreen else AbsentRed

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = CoinGold,
                        modifier = Modifier.size(26.dp),
                    )
                    Column {
                        Text(
                            text = formatRupees(period.paymentEntry.amount),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = payDate,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = s.editBtn)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = s.deleteBtn, tint = AbsentRed)
                    }
                }
            }

            if (period.paymentEntry.reason.isNotBlank()) {
                Text(
                    text = period.paymentEntry.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("${s.periodCovered}: $rangeText", style = MaterialTheme.typography.labelMedium)
                Text(
                    "${s.daysWorked}: ${formatNumberClean(period.daysWorked)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${s.earnedSoFar}: ${formatRupees(period.periodEarned)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = balColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "${s.balanceAfterPayment}: ${formatRupees(period.balanceAfterPayment)}",
                        color = balColor,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleMoneyEntryCard(
    entry: MoneyEntryEntity,
    badgeText: String,
    badgeColor: Color,
    lang: AppLanguage,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val s = AppStrings.of(lang)
    val dateLabel = WorkDate.parse(entry.dateIso)?.formatMedium(lang) ?: entry.dateIso

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = badgeText,
                        color = badgeColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = formatRupees(entry.amount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (entry.reason.isNotBlank()) "$dateLabel • ${entry.reason}" else dateLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = s.editBtn)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = s.deleteBtn, tint = AbsentRed)
                }
            }
        }
    }
}

@Composable
private fun EmptyMoneyCard(message: String, showIllustration: Boolean) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (showIllustration) {
                Image(
                    painter = painterResource(id = R.drawable.img_ledger_banner),
                    contentDescription = "Ledger illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
