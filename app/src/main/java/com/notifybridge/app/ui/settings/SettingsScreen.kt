package com.notifybridge.app.ui.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.notifybridge.app.model.ThemeMode
import com.notifybridge.app.security.PinVerifyResult
import com.notifybridge.app.ui.lock.PinManageDialog
import com.notifybridge.app.ui.lock.PinManageMode
import com.notifybridge.app.ui.theme.LocalSemanticColors
import com.notifybridge.app.utils.PermissionUtils
import com.notifybridge.app.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onMasterForwardingChanged: (Boolean) -> Unit,
    onAutoStartChanged: (Boolean) -> Unit,
    onOfflineSyncChanged: (Boolean) -> Unit,
    onDuplicatePreventionChanged: (Boolean) -> Unit,
    onDuplicateWindowChanged: (Int) -> Unit,
    onFilterOtpChanged: (Boolean) -> Unit,
    onFilterCredentialsChanged: (Boolean) -> Unit,
    onRespectProtectedChanged: (Boolean) -> Unit,
    onBlockedKeywordsChanged: (String) -> Unit,
    onIncludePreviewChanged: (Boolean) -> Unit,
    onIncludeDeviceNameChanged: (Boolean) -> Unit,
    onRetentionDaysChanged: (Int) -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onStatusAlertsChanged: (Boolean) -> Unit,
    onVerifyPin: (String) -> PinVerifyResult,
    onSavePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onLockOnBackgroundChanged: (Boolean) -> Unit,
    onLockAppNow: () -> Unit,
    onDeleteAllData: () -> Unit,
    onConsumeDataClearedToast: () -> Unit,
    onRefreshPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var showManufacturerDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }
    var pinManageMode by remember { mutableStateOf<PinManageMode?>(null) }
    var keywordsDraft by remember {
        mutableStateOf(uiState.settings.customBlockedKeywords)
    }
    LaunchedEffect(uiState.settings.customBlockedKeywords) {
        if (uiState.settings.customBlockedKeywords.isEmpty() && keywordsDraft.isNotEmpty()) {
            keywordsDraft = ""
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshPermissions()
        onStatusAlertsChanged(granted)
    }

    LaunchedEffect(uiState.dataClearedToast) {
        if (uiState.dataClearedToast) {
            Toast.makeText(context, "All stored data deleted.", Toast.LENGTH_SHORT).show()
            onConsumeDataClearedToast()
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // 1. Service & Automation
        item {
            SettingsGroupCard(
                title = "Service & Automation",
                icon = Icons.Rounded.Sync
            ) {
                SettingsSwitchRow(
                    title = "Master forwarding",
                    subtitle = "Immediately pause or resume all Telegram forwarding",
                    checked = uiState.settings.masterForwardingEnabled,
                    onCheckedChange = onMasterForwardingChanged,
                    testTag = "settings_master_switch"
                )
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Auto-start after reboot",
                    subtitle = "Resume listener and sync queue when device restarts",
                    checked = uiState.settings.autoStartOnBoot,
                    onCheckedChange = onAutoStartChanged,
                    testTag = "settings_autostart_switch"
                )
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Offline synchronization",
                    subtitle = "Queue notifications locally and sync when internet reconnects",
                    checked = uiState.settings.offlineSyncEnabled,
                    onCheckedChange = onOfflineSyncChanged,
                    testTag = "settings_offline_sync_switch"
                )
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Duplicate prevention",
                    subtitle = "Drop identical notifications repeated within window",
                    checked = uiState.settings.duplicatePreventionEnabled,
                    onCheckedChange = onDuplicatePreventionChanged,
                    testTag = "settings_dedup_switch"
                )
                if (uiState.settings.duplicatePreventionEnabled) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(30 to "30s", 60 to "60s", 300 to "5m").forEach { (sec, label) ->
                            FilterChip(
                                selected = uiState.settings.duplicateWindowSeconds == sec,
                                onClick = { onDuplicateWindowChanged(sec) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        // 2. Permissions & Battery Optimization
        item {
            SettingsGroupCard(
                title = "System Access & Battery",
                icon = Icons.Rounded.BatteryChargingFull
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            PermissionUtils.safeStartActivity(
                                context,
                                PermissionUtils.createNotificationListenerSettingsIntent()
                            )
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notification listener access",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (uiState.isListenerEnabled) "Granted" else "Not enabled — tap to grant",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isListenerEnabled) semantic.delivered else semantic.failed
                        )
                    }
                    TextButton(
                        onClick = {
                            PermissionUtils.safeStartActivity(
                                context,
                                PermissionUtils.createNotificationListenerSettingsIntent()
                            )
                        }
                    ) {
                        Text("Open")
                    }
                }

                HorizontalDivider()

                SettingsSwitchRow(
                    title = "Delivery failure alerts",
                    subtitle = "Post an Android notification if Telegram delivery fails permanently",
                    checked = uiState.settings.statusAlertsEnabled,
                    onCheckedChange = { wantEnable ->
                        if (wantEnable &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !uiState.hasPostNotifications
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onStatusAlertsChanged(wantEnable)
                        }
                    },
                    testTag = "settings_status_alerts_switch"
                )

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery optimization",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (uiState.isBatteryUnrestricted) {
                                "Unrestricted background operation"
                            } else {
                                "Optimized — may delay background sync"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isBatteryUnrestricted) semantic.delivered else semantic.pending
                        )
                    }
                    TextButton(
                        onClick = {
                            PermissionUtils.safeStartActivity(
                                context,
                                PermissionUtils.createBatteryOptimizationSettingsIntent(context)
                            )
                        }
                    ) {
                        Text("Configure")
                    }
                }

                OutlinedButton(
                    onClick = { showManufacturerDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manufacturer_guide_button")
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.detectedGuide?.let {
                            "Background Guide (${it.displayName})"
                        } ?: "Manufacturer Background Guide"
                    )
                }
            }
        }

        // 3. Privacy & Content Filters
        item {
            SettingsGroupCard(
                title = "Privacy & Content Filters",
                icon = Icons.Rounded.Security
            ) {
                SettingsSwitchRow(
                    title = "Filter OTPs & 2FA codes",
                    subtitle = "Exclude one-time passwords and verification codes",
                    checked = uiState.settings.filterOtpEnabled,
                    onCheckedChange = onFilterOtpChanged,
                    testTag = "settings_filter_otp_switch"
                )
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Filter passwords & financial keys",
                    subtitle = "Exclude passwords, seed phrases, private keys, CVV, PINs",
                    checked = uiState.settings.filterCredentialsEnabled,
                    onCheckedChange = onFilterCredentialsChanged,
                    testTag = "settings_filter_creds_switch"
                )
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Respect protected notifications",
                    subtitle = "Never bypass Android-protected or VISIBILITY_SECRET alerts",
                    checked = uiState.settings.respectProtectedNotifications,
                    onCheckedChange = onRespectProtectedChanged,
                    testTag = "settings_protected_switch"
                )
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Include message preview",
                    subtitle = "Global default for showing title and message body",
                    checked = uiState.settings.includeMessagePreview,
                    onCheckedChange = onIncludePreviewChanged,
                    testTag = "settings_preview_switch"
                )
                HorizontalDivider()
                SettingsSwitchRow(
                    title = "Include device name",
                    subtitle = "Append device label to forwarded Telegram messages",
                    checked = uiState.settings.includeDeviceName,
                    onCheckedChange = onIncludeDeviceNameChanged,
                    testTag = "settings_device_name_switch"
                )
                OutlinedTextField(
                    value = keywordsDraft,
                    onValueChange = {
                        keywordsDraft = it
                        onBlockedKeywordsChanged(it)
                    },
                    label = { Text("Global blocked keywords (comma-separated)") },
                    placeholder = { Text("otp, secret, token") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_blocked_keywords_input")
                )
            }
        }

        // 4. Storage & Theme
        item {
            SettingsGroupCard(
                title = "History & Appearance",
                icon = Icons.Rounded.Palette
            ) {
                Text(
                    text = "History retention",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(7 to "7d", 30 to "30d", 90 to "90d", 0 to "Forever").forEach { (days, label) ->
                        FilterChip(
                            selected = uiState.settings.historyRetentionDays == days,
                            onClick = { onRetentionDaysChanged(days) },
                            label = { Text(label) }
                        )
                    }
                }

                HorizontalDivider()

                Text(
                    text = "App theme",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.settings.themeMode == mode,
                            onClick = { onThemeModeChanged(mode) },
                            label = {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    }
                                )
                            }
                        )
                    }
                }
            }
        }

        // 4b. App Passcode Lock
        item {
            SettingsGroupCard(
                title = "App Passcode Lock",
                icon = Icons.Rounded.Lock
            ) {
                SettingsSwitchRow(
                    title = "Require 4 or 6-digit PIN",
                    subtitle = if (uiState.pinState.isPinEnabled) {
                        "Active (${uiState.pinState.pinLength}-digit passcode protects this app)"
                    } else {
                        "Lock opening NotifyBridge without affecting background sync"
                    },
                    checked = uiState.pinState.isPinEnabled,
                    onCheckedChange = { wantEnable ->
                        pinManageMode = if (wantEnable) {
                            PinManageMode.SETUP
                        } else {
                            PinManageMode.DISABLE
                        }
                    },
                    testTag = "settings_pin_lock_switch"
                )

                if (uiState.pinState.isPinEnabled) {
                    HorizontalDivider()
                    SettingsSwitchRow(
                        title = "Auto-lock on background",
                        subtitle = "Require passcode again whenever you leave the app",
                        checked = uiState.pinState.lockOnBackground,
                        onCheckedChange = onLockOnBackgroundChanged,
                        testTag = "settings_pin_background_switch"
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = { pinManageMode = PinManageMode.CHANGE },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("change_pin_button")
                        ) {
                            Text("Change PIN")
                        }
                        OutlinedButton(
                            onClick = onLockAppNow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_now_button")
                        ) {
                            Text("Lock Now")
                        }
                    }
                }
            }
        }

        // 5. Data & Security Wipe
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Zero-Analytics & Local Encryption",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "NotifyBridge uses zero third-party analytics or tracking SDKs. All local records and Telegram credentials are encrypted with Android Keystore AES-256-GCM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showWipeDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_all_data_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete All Stored Data")
                    }
                }
            }
        }
    }

    if (showManufacturerDialog) {
        ManufacturerGuideDialog(
            detectedGuide = uiState.detectedGuide,
            allGuides = uiState.allGuides,
            onOpenBatterySettings = {
                PermissionUtils.safeStartActivity(
                    context,
                    PermissionUtils.createBatteryOptimizationSettingsIntent(context)
                )
            },
            onDismiss = { showManufacturerDialog = false }
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("Delete all stored data?") },
            text = {
                Text("This permanently erases your encrypted Telegram credentials, app rules, notification history, and settings.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeDialog = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_all_data_button")
                ) {
                    Text("Wipe Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val activePinMode = pinManageMode
    if (activePinMode != null) {
        PinManageDialog(
            mode = activePinMode,
            currentPinLength = uiState.pinState.pinLength,
            onVerifyCurrentPin = onVerifyPin,
            onSaveNewPin = { newPin ->
                onSavePin(newPin)
                pinManageMode = null
                Toast.makeText(context, "Passcode saved.", Toast.LENGTH_SHORT).show()
            },
            onDisablePin = {
                onDisablePin()
                pinManageMode = null
                Toast.makeText(context, "Passcode lock disabled.", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { pinManageMode = null }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
