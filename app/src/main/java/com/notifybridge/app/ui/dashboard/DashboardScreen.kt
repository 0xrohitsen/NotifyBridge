package com.notifybridge.app.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.notifybridge.app.R
import com.notifybridge.app.model.NotificationRecord
import com.notifybridge.app.ui.components.AppIconBadge
import com.notifybridge.app.ui.components.DeliveryStatusBadge
import com.notifybridge.app.ui.components.SectionHeader
import com.notifybridge.app.ui.components.formatRelativeOrTime
import com.notifybridge.app.ui.theme.LocalSemanticColors
import com.notifybridge.app.utils.PermissionUtils
import com.notifybridge.app.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onToggleMasterForwarding: (Boolean) -> Unit,
    onSyncPendingNow: () -> Unit,
    onNavigateToTelegram: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current

    val isReady = uiState.isListenerEnabled &&
        uiState.telegramConfig.isVerified &&
        uiState.settings.masterForwardingEnabled

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Brand Header + Master Control Hero Card
        item {
            HeroStatusCard(
                isReady = isReady,
                masterEnabled = uiState.settings.masterForwardingEnabled,
                listenerEnabled = uiState.isListenerEnabled,
                telegramConnected = uiState.telegramConfig.isVerified,
                botUsername = uiState.telegramConfig.botUsername,
                chatTitle = uiState.telegramConfig.chatTitle,
                enabledAppsCount = uiState.enabledAppsCount,
                onToggleMaster = onToggleMasterForwarding
            )
        }

        // Quick Setup Alerts when Listener or Telegram or Apps aren't configured
        if (!uiState.isListenerEnabled || !uiState.telegramConfig.isVerified || uiState.enabledAppsCount == 0) {
            item {
                SetupChecklistCard(
                    listenerEnabled = uiState.isListenerEnabled,
                    telegramVerified = uiState.telegramConfig.isVerified,
                    enabledAppsCount = uiState.enabledAppsCount,
                    onOpenListenerSettings = {
                        PermissionUtils.safeStartActivity(
                            context,
                            PermissionUtils.createNotificationListenerSettingsIntent()
                        )
                    },
                    onOpenTelegramSetup = onNavigateToTelegram,
                    onOpenAppsSetup = onNavigateToApps
                )
            }
        }

        // Dual Connectivity Status Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickStatusPillCard(
                    title = "Notification Access",
                    value = if (uiState.isListenerEnabled) "Active" else "Permission Needed",
                    icon = if (uiState.isListenerEnabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.NotificationsOff
                    },
                    accentColor = if (uiState.isListenerEnabled) semantic.delivered else semantic.pending,
                    onClick = {
                        PermissionUtils.safeStartActivity(
                            context,
                            PermissionUtils.createNotificationListenerSettingsIntent()
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_listener_card")
                )

                QuickStatusPillCard(
                    title = "Telegram Bot",
                    value = if (uiState.telegramConfig.isVerified) {
                        uiState.telegramConfig.botUsername.ifBlank { "Connected" }
                    } else {
                        "Not Configured"
                    },
                    icon = if (uiState.telegramConfig.isVerified) {
                        Icons.Rounded.CloudDone
                    } else {
                        Icons.Rounded.CloudOff
                    },
                    accentColor = if (uiState.telegramConfig.isVerified) semantic.delivered else semantic.failed,
                    onClick = onNavigateToTelegram,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_telegram_card")
                )
            }
        }

        // 2x2 Metrics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MetricCard(
                        label = "Notifications",
                        value = uiState.metrics.totalCount.toString(),
                        icon = Icons.Rounded.NotificationsActive,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateToHistory,
                        modifier = Modifier.weight(1f).testTag("metric_total_card")
                    )
                    MetricCard(
                        label = "Forwarded",
                        value = uiState.metrics.forwardedCount.toString(),
                        icon = Icons.AutoMirrored.Rounded.Send,
                        accent = semantic.delivered,
                        onClick = onNavigateToHistory,
                        modifier = Modifier.weight(1f).testTag("metric_forwarded_card")
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MetricCard(
                        label = "Pending",
                        value = uiState.metrics.pendingCount.toString(),
                        icon = Icons.Rounded.Schedule,
                        accent = semantic.pending,
                        onClick = onNavigateToHistory,
                        modifier = Modifier.weight(1f).testTag("metric_pending_card")
                    )
                    MetricCard(
                        label = "Failed",
                        value = uiState.metrics.failedCount.toString(),
                        icon = Icons.Rounded.ErrorOutline,
                        accent = semantic.failed,
                        onClick = onNavigateToHistory,
                        modifier = Modifier.weight(1f).testTag("metric_failed_card")
                    )
                }
            }
        }

        // Pending Offline Queue Banner
        item {
            AnimatedVisibility(visible = uiState.metrics.pendingCount > 0) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = semantic.pendingContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Pending sync",
                                tint = semantic.pending
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${uiState.metrics.pendingCount} queued in offline buffer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (uiState.isNetworkOnline) {
                                        "Ready to sync to Telegram"
                                    } else {
                                        "Waiting for internet connection"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = onSyncPendingNow,
                            modifier = Modifier.testTag("sync_now_button")
                        ) {
                            Text("Sync")
                        }
                    }
                }
            }
        }

        // Recent Notifications Header
        item {
            SectionHeader(
                title = "Recent notifications",
                subtitle = "${uiState.enabledAppsCount} apps authorized • ${uiState.metrics.filteredCount} filtered",
                trailing = {
                    TextButton(
                        onClick = onNavigateToHistory,
                        modifier = Modifier.testTag("view_all_history_button")
                    ) {
                        Text("View all")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            )
        }

        if (uiState.recentNotifications.isEmpty()) {
            item {
                EmptyRecentNotificationsCard(
                    onNavigateToApps = onNavigateToApps
                )
            }
        } else {
            items(uiState.recentNotifications, key = { it.id }) { record ->
                RecentNotificationRow(
                    record = record,
                    onClick = onNavigateToHistory
                )
            }
        }
    }
}

@Composable
private fun HeroStatusCard(
    isReady: Boolean,
    masterEnabled: Boolean,
    listenerEnabled: Boolean,
    telegramConnected: Boolean,
    botUsername: String,
    chatTitle: String,
    enabledAppsCount: Int,
    onToggleMaster: (Boolean) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val semantic = LocalSemanticColors.current
    val statusColor = when {
        !masterEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
        isReady -> semantic.delivered
        else -> semantic.pending
    }
    val statusHeadline = when {
        !masterEnabled -> "Forwarding Paused"
        isReady -> "Bridge Active & Listening"
        !listenerEnabled -> "Waiting for Notification Access"
        !telegramConnected -> "Telegram Setup Required"
        else -> "Bridge Standby"
    }
    val statusDetail = when {
        !masterEnabled -> "Master switch is off. Notifications are paused."
        isReady -> "Forwarding $enabledAppsCount apps to ${chatTitle.ifBlank { botUsername }}"
        else -> "Complete the setup checklist below to start forwarding."
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_bridge_banner),
                    contentDescription = "NotifyBridge status banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x660F172A),
                                    Color(0xDD0F172A)
                                )
                            )
                        )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "NotifyBridge",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Notification synchronization",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .alpha(if (isReady) pulseAlpha else 1f)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (masterEnabled && isReady) "Active" else if (!masterEnabled) "Paused" else "Setup",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = masterEnabled,
                    onCheckedChange = onToggleMaster,
                    modifier = Modifier.testTag("master_forwarding_switch")
                )
            }
        }
    }
}

@Composable
private fun SetupChecklistCard(
    listenerEnabled: Boolean,
    telegramVerified: Boolean,
    enabledAppsCount: Int,
    onOpenListenerSettings: () -> Unit,
    onOpenTelegramSetup: () -> Unit,
    onOpenAppsSetup: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = "Setup required",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Quick Start Checklist",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            ChecklistActionRow(
                stepLabel = "1. Grant Notification Listener Access",
                done = listenerEnabled,
                actionText = "Grant",
                onClick = onOpenListenerSettings,
                testTag = "setup_listener_button"
            )
            ChecklistActionRow(
                stepLabel = "2. Connect Telegram Bot & Group",
                done = telegramVerified,
                actionText = "Connect",
                onClick = onOpenTelegramSetup,
                testTag = "setup_telegram_button"
            )
            ChecklistActionRow(
                stepLabel = "3. Authorize Apps to Forward",
                done = enabledAppsCount > 0,
                actionText = "Select Apps",
                onClick = onOpenAppsSetup,
                testTag = "setup_apps_button"
            )
        }
    }
}

@Composable
private fun ChecklistActionRow(
    stepLabel: String,
    done: Boolean,
    actionText: String,
    onClick: () -> Unit,
    testTag: String
) {
    val semantic = LocalSemanticColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                contentDescription = if (done) "Completed" else "Pending",
                tint = if (done) semantic.delivered else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        if (!done) {
            Button(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(actionText, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun QuickStatusPillCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RecentNotificationRow(
    record: NotificationRecord,
    onClick: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            AppIconBadge(
                packageName = record.packageName,
                appName = record.appName,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = record.appName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeOrTime(record.receivedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = record.title.ifBlank { record.message },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.message.isNotBlank() && record.title.isNotBlank()) {
                    Text(
                        text = record.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                DeliveryStatusBadge(status = record.status)
            }
        }
    }
}

@Composable
private fun EmptyRecentNotificationsCard(
    onNavigateToApps: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = "No notifications yet",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "No notifications captured yet",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Authorize apps and connect your Telegram bot to automatically log and forward notifications here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            FilledTonalButton(
                onClick = onNavigateToApps,
                modifier = Modifier.testTag("empty_select_apps_button")
            ) {
                Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Choose Apps")
            }
        }
    }
}
