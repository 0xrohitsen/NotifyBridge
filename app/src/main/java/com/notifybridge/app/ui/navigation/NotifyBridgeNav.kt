package com.notifybridge.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.notifybridge.app.di.AppContainer
import com.notifybridge.app.ui.apps.AppsScreen
import com.notifybridge.app.ui.dashboard.DashboardScreen
import com.notifybridge.app.ui.history.HistoryScreen
import com.notifybridge.app.ui.settings.SettingsScreen
import com.notifybridge.app.ui.telegram.TelegramScreen
import com.notifybridge.app.viewmodel.AppsViewModel
import com.notifybridge.app.viewmodel.DashboardViewModel
import com.notifybridge.app.viewmodel.HistoryViewModel
import com.notifybridge.app.viewmodel.SettingsViewModel
import com.notifybridge.app.viewmodel.TelegramViewModel
import kotlinx.serialization.Serializable

@Serializable data object DashboardRoute
@Serializable data object AppsRoute
@Serializable data object TelegramRoute
@Serializable data object HistoryRoute
@Serializable data object SettingsRoute

private data class TopLevelDestination<T : Any>(
    val route: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = DashboardRoute,
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = AppsRoute,
        label = "Apps",
        selectedIcon = Icons.Rounded.Apps,
        unselectedIcon = Icons.Outlined.Apps,
        testTag = "nav_apps"
    ),
    TopLevelDestination(
        route = TelegramRoute,
        label = "Telegram",
        selectedIcon = Icons.Rounded.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "nav_telegram"
    ),
    TopLevelDestination(
        route = HistoryRoute,
        label = "History",
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_history"
    ),
    TopLevelDestination(
        route = SettingsRoute,
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

@Composable
fun NotifyBridgeRoot(
    container: AppContainer
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val dashboardViewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory(container))
    val appsViewModel: AppsViewModel = viewModel(factory = AppsViewModel.Factory(container))
    val telegramViewModel: TelegramViewModel = viewModel(factory = TelegramViewModel.Factory(container))
    val historyViewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory(container))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(container))

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dashboardViewModel.refreshSystemStatus(context)
                settingsViewModel.refreshPermissions(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        dashboardViewModel.refreshSystemStatus(context)
        settingsViewModel.refreshPermissions(context)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navigateToTopLevel: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hasRoute(dest.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) {
                        composable<DashboardRoute> {
                            val state by dashboardViewModel.uiState.collectAsStateWithLifecycle()
                            DashboardScreen(
                                uiState = state,
                                onToggleMasterForwarding = dashboardViewModel::toggleMasterForwarding,
                                onSyncPendingNow = dashboardViewModel::syncPendingNow,
                                onNavigateToTelegram = { navigateToTopLevel(TelegramRoute) },
                                onNavigateToApps = { navigateToTopLevel(AppsRoute) },
                                onNavigateToHistory = { navigateToTopLevel(HistoryRoute) }
                            )
                        }
                        composable<AppsRoute> {
                            val state by appsViewModel.uiState.collectAsStateWithLifecycle()
                            AppsScreen(
                                uiState = state,
                                onSearchQueryChanged = appsViewModel::onSearchQueryChanged,
                                onShowSystemAppsChanged = appsViewModel::onShowSystemAppsChanged,
                                onRefreshApps = appsViewModel::refreshInstalledApps,
                                onToggleApp = appsViewModel::requestToggleApp,
                                onToggleAll = appsViewModel::requestToggleAll,
                                onConfirmConsent = appsViewModel::confirmConsent,
                                onDismissConsent = appsViewModel::dismissConsent,
                                onEditRule = appsViewModel::openRuleEditor,
                                onDismissRuleEditor = appsViewModel::closeRuleEditor,
                                onSaveRule = appsViewModel::saveRule
                            )
                        }
                        composable<TelegramRoute> {
                            val state by telegramViewModel.uiState.collectAsStateWithLifecycle()
                            TelegramScreen(
                                uiState = state,
                                onBotTokenChanged = telegramViewModel::onBotTokenChanged,
                                onGroupChatIdChanged = telegramViewModel::onGroupChatIdChanged,
                                onTopicIdChanged = telegramViewModel::onTopicIdChanged,
                                onDeviceNameChanged = telegramViewModel::onDeviceNameChanged,
                                onIncludeDeviceNameChanged = telegramViewModel::onIncludeDeviceNameChanged,
                                onIncludePreviewChanged = telegramViewModel::onIncludePreviewChanged,
                                onValidateAndConnect = telegramViewModel::validateAndConnect,
                                onSendTestNotification = telegramViewModel::sendTestNotification,
                                onClearCredentials = telegramViewModel::clearCredentials
                            )
                        }
                        composable<HistoryRoute> {
                            val state by historyViewModel.uiState.collectAsStateWithLifecycle()
                            HistoryScreen(
                                uiState = state,
                                onSearchQueryChanged = historyViewModel::onSearchQueryChanged,
                                onStatusFilterSelected = historyViewModel::onStatusFilterSelected,
                                onDateFilterSelected = historyViewModel::onDateFilterSelected,
                                onRetryRecord = historyViewModel::retryRecord,
                                onRetryAllFailed = historyViewModel::retryAllFailed,
                                onDeleteRecord = historyViewModel::deleteRecord,
                                onClearAllHistory = historyViewModel::clearAllHistory
                            )
                        }
                        composable<SettingsRoute> {
                            val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                uiState = state,
                                onMasterForwardingChanged = settingsViewModel::updateMasterForwarding,
                                onAutoStartChanged = settingsViewModel::updateAutoStartOnBoot,
                                onOfflineSyncChanged = settingsViewModel::updateOfflineSync,
                                onDuplicatePreventionChanged = settingsViewModel::updateDuplicatePrevention,
                                onDuplicateWindowChanged = settingsViewModel::updateDuplicateWindow,
                                onFilterOtpChanged = settingsViewModel::updateFilterOtp,
                                onFilterCredentialsChanged = settingsViewModel::updateFilterCredentials,
                                onRespectProtectedChanged = settingsViewModel::updateRespectProtected,
                                onBlockedKeywordsChanged = settingsViewModel::updateBlockedKeywords,
                                onIncludePreviewChanged = settingsViewModel::updateIncludePreview,
                                onIncludeDeviceNameChanged = settingsViewModel::updateIncludeDeviceName,
                                onRetentionDaysChanged = settingsViewModel::updateRetentionDays,
                                onThemeModeChanged = settingsViewModel::updateThemeMode,
                                onStatusAlertsChanged = settingsViewModel::updateStatusAlerts,
                                onVerifyPin = settingsViewModel::verifyPin,
                                onSavePin = settingsViewModel::setPin,
                                onDisablePin = settingsViewModel::disablePin,
                                onLockOnBackgroundChanged = settingsViewModel::updateLockOnBackground,
                                onLockAppNow = settingsViewModel::lockAppNow,
                                onDeleteAllData = settingsViewModel::deleteAllStoredData,
                                onConsumeDataClearedToast = settingsViewModel::consumeDataClearedToast,
                                onRefreshPermissions = { settingsViewModel.refreshPermissions(context) }
                            )
                        }
                    }
                }
            }
        }
    }
}
