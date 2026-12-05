package com.notifybridge.app.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.notifybridge.app.model.AppRule
import com.notifybridge.app.ui.components.AppIconBadge
import com.notifybridge.app.viewmodel.AppsUiState

@Composable
fun AppsScreen(
    uiState: AppsUiState,
    onSearchQueryChanged: (String) -> Unit,
    onShowSystemAppsChanged: (Boolean) -> Unit,
    onRefreshApps: () -> Unit,
    onToggleApp: (String, Boolean) -> Unit,
    onToggleAll: (Boolean) -> Unit,
    onConfirmConsent: () -> Unit,
    onDismissConsent: () -> Unit,
    onEditRule: (AppRule) -> Unit,
    onDismissRuleEditor: () -> Unit,
    onSaveRule: (AppRule) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (uiState.isRefreshing) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Summary & Select All Header
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = "Application selection",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${uiState.enabledCount} enabled of ${uiState.totalVisibleCount} apps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            IconButton(
                                onClick = onRefreshApps,
                                modifier = Modifier.testTag("refresh_apps_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh installed apps"
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Select all apps",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Authorize forwarding across all listed applications",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.allEnabled,
                                onCheckedChange = onToggleAll,
                                modifier = Modifier.testTag("select_all_apps_switch")
                            )
                        }
                    }
                }
            }

            // Search & System Apps Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChanged,
                        placeholder = { Text("Search WhatsApp, Gmail, Telegram...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChanged("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apps_search_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.showSystemApps,
                            onClick = { onShowSystemAppsChanged(!uiState.showSystemApps) },
                            label = { Text("Include system notifications") },
                            modifier = Modifier.testTag("toggle_system_apps_chip")
                        )
                    }
                }
            }

            if (uiState.apps.isEmpty()) {
                item {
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
                                .padding(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No matching applications",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Try clearing your search or enabling system notifications.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.apps, key = { it.packageName }) { rule ->
                    AppRuleCard(
                        rule = rule,
                        onToggle = { enabled -> onToggleApp(rule.packageName, enabled) },
                        onOpenSettings = { onEditRule(rule) }
                    )
                }
            }
        }
    }

    // Explicit Forwarding Consent Dialog
    if (uiState.pendingConsentAction != null) {
        AlertDialog(
            onDismissRequest = onDismissConsent,
            icon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
            title = { Text("Authorize Notification Forwarding") },
            text = {
                Text(
                    "By enabling forwarding, you authorize NotifyBridge to read notifications from selected apps and transmit permitted content to your private Telegram group. OTP codes, passwords, recovery phrases, and Android-protected sensitive notifications are automatically excluded."
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmConsent,
                    modifier = Modifier.testTag("confirm_forwarding_consent_button")
                ) {
                    Text("I Authorize")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissConsent) {
                    Text("Cancel")
                }
            }
        )
    }

    // Per-App Privacy Settings Dialog
    val editing = uiState.editingRule
    if (editing != null) {
        PerAppPrivacyDialog(
            rule = editing,
            onDismiss = onDismissRuleEditor,
            onSave = onSaveRule
        )
    }
}

@Composable
private fun AppRuleCard(
    rule: AppRule,
    onToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (rule.isEnabled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            AppIconBadge(
                packageName = rule.packageName,
                appName = rule.appName,
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.appName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = rule.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (rule.includePreviewOverride != null || rule.excludedKeywords.isNotBlank()) {
                    Text(
                        text = "Custom privacy rules active",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("app_privacy_${rule.packageName}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Privacy settings for ${rule.appName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = rule.isEnabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("app_switch_${rule.packageName}")
            )
        }
    }
}

@Composable
private fun PerAppPrivacyDialog(
    rule: AppRule,
    onDismiss: () -> Unit,
    onSave: (AppRule) -> Unit
) {
    var previewOverride by remember(rule) { mutableStateOf(rule.includePreviewOverride) }
    var strictFilter by remember(rule) { mutableStateOf(rule.strictSensitiveFilter) }
    var excludedKeywords by remember(rule) { mutableStateOf(rule.excludedKeywords) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${rule.appName} Privacy") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Message preview mode",
                    style = MaterialTheme.typography.labelLarge
                )
                listOf(
                    null to "Use global setting",
                    true to "Always include message preview",
                    false to "Hide title & message content"
                ).forEach { (value, label) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = previewOverride == value,
                            onClick = { previewOverride = value }
                        )
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Strict OTP & credential filter",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Block verification codes even if global filter is relaxed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = strictFilter,
                        onCheckedChange = { strictFilter = it }
                    )
                }

                OutlinedTextField(
                    value = excludedKeywords,
                    onValueChange = { excludedKeywords = it },
                    label = { Text("Muted keywords (comma-separated)") },
                    placeholder = { Text("promo, sale, typing") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        rule.copy(
                            includePreviewOverride = previewOverride,
                            strictSensitiveFilter = strictFilter,
                            excludedKeywords = excludedKeywords.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_app_privacy_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
