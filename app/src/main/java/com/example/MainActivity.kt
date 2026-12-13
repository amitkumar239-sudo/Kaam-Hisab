package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.CalendarHomeScreen
import com.example.ui.screens.MoneyScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KaamHisabTheme
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.AppStrings
import kotlinx.coroutines.launch

private enum class AppTab {
    CALENDAR, MONEY, REPORTS, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val isDark = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            KaamHisabTheme(themeMode = state.settings.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    if (!state.isUnlocked && state.settings.pinEnabled) {
                        val s = AppStrings.of(state.settings.language)
                        PinLockScreen(
                            promptText = s.enterPinPrompt,
                            lang = state.settings.language,
                            onPinEntered = { viewModel.unlockWithPin(it) },
                        )
                    } else {
                        KaamHisabAppShell(
                            viewModel = viewModel,
                            isDark = isDark,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KaamHisabAppShell(
    viewModel: MainViewModel,
    isDark: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = state.settings.language
    val s = AppStrings.of(lang)
    var currentTab by remember { mutableStateOf(AppTab.CALENDAR) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    if (currentTab != AppTab.CALENDAR) {
        BackHandler { currentTab = AppTab.CALENDAR }
    }

    val navItems = listOf(
        Triple(AppTab.CALENDAR, s.navCalendar, Icons.Filled.CalendarMonth to Icons.Outlined.CalendarMonth),
        Triple(AppTab.MONEY, s.navMoney, Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet),
        Triple(AppTab.REPORTS, s.navReports, Icons.Filled.Assessment to Icons.Outlined.Assessment),
        Triple(AppTab.SETTINGS, s.navSettings, Icons.Filled.Settings to Icons.Outlined.Settings),
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = s.appTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = viewModel::toggleLanguage,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("language_toggle_btn"),
                        ) {
                            Icon(Icons.Default.Translate, contentDescription = s.languageSetting)
                            Text(
                                text = if (lang == AppLanguage.EN) " हिं" else " EN",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                            )
                        }
                    }
                }

                val showMsg: (String) -> Unit = { msg ->
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                when (currentTab) {
                    AppTab.CALENDAR -> CalendarHomeScreen(
                        state = state,
                        isDark = isDark,
                        onPrevMonth = viewModel::goToPrevMonth,
                        onNextMonth = viewModel::goToNextMonth,
                        onToday = viewModel::goToToday,
                        onSelectMonthYear = viewModel::setMonthYear,
                        onToggleMultiSelect = viewModel::toggleMultiSelectMode,
                        onToggleDateSelection = viewModel::toggleDateSelected,
                        onQuickTodayPresent = viewModel::quickMarkTodayPresent,
                        onQuickTodayAbsent = viewModel::quickMarkTodayAbsent,
                        onSaveSingleAttendance = viewModel::saveAttendance,
                        onClearSingleAttendance = viewModel::clearAttendance,
                        onSaveBatchAttendance = viewModel::saveAttendanceForDates,
                        onClearBatchAttendance = viewModel::clearAttendanceBatch,
                        onSaveMoneyEntry = viewModel::saveMoneyEntry,
                        onShowMessage = showMsg,
                    )
                    AppTab.MONEY -> MoneyScreen(
                        state = state,
                        onSaveMoneyEntry = viewModel::saveMoneyEntry,
                        onDeleteMoneyEntry = viewModel::deleteMoneyEntry,
                    )
                    AppTab.REPORTS -> ReportsScreen(
                        state = state,
                        onShowMessage = showMsg,
                    )
                    AppTab.SETTINGS -> SettingsScreen(
                        state = state,
                        repository = viewModel.repository,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSaveDefaultRates = viewModel::saveDefaultRates,
                        onSaveReminder = viewModel::saveReminder,
                        onSavePin = viewModel::savePin,
                        onShowMessage = showMsg,
                    )
                }
            }
        }
    }
}
