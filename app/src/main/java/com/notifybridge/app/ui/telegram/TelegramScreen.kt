package com.notifybridge.app.ui.telegram

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.notifybridge.app.ui.theme.JetBrainsMono
import com.notifybridge.app.ui.theme.LocalSemanticColors
import com.notifybridge.app.viewmodel.TelegramUiState

@Composable
fun TelegramScreen(
    uiState: TelegramUiState,
    onBotTokenChanged: (String) -> Unit,
    onGroupChatIdChanged: (String) -> Unit,
    onTopicIdChanged: (String) -> Unit,
    onDeviceNameChanged: (String) -> Unit,
    onIncludeDeviceNameChanged: (Boolean) -> Unit,
    onIncludePreviewChanged: (Boolean) -> Unit,
    onValidateAndConnect: () -> Unit,
    onSendTestNotification: () -> Unit,
    onClearCredentials: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tokenVisible by remember { mutableStateOf(false) }
    val semantic = LocalSemanticColors.current

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header Status Card
        item {
            val connected = uiState.savedConfig.isVerified
            val accent = if (connected) semantic.delivered else semantic.pending
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = if (connected) Icons.Rounded.CloudDone else Icons.Rounded.Forum,
                            contentDescription = "Telegram connection status",
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (connected) "Connected successfully" else "Telegram setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (connected) {
                                "${uiState.savedConfig.botUsername} → ${uiState.savedConfig.chatTitle}"
                            } else {
                                uiState.savedConfig.lastError
                                    ?: "Enter your @BotFather token and private group chat ID."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.savedConfig.lastError != null && !connected) {
                                semantic.failed
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // Credentials Form Card
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Bot & Group Credentials",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = uiState.botTokenInput,
                        onValueChange = onBotTokenChanged,
                        label = { Text("Bot token") },
                        placeholder = { Text("123456789:ABCdefGHIjklMNO...") },
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { tokenVisible = !tokenVisible }) {
                                Icon(
                                    imageVector = if (tokenVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (tokenVisible) "Hide token" else "Show token"
                                )
                            }
                        },
                        visualTransformation = if (tokenVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bot_token_input")
                    )

                    OutlinedTextField(
                        value = uiState.groupChatIdInput,
                        onValueChange = onGroupChatIdChanged,
                        label = { Text("Group chat ID") },
                        placeholder = { Text("-1001234567890") },
                        supportingText = {
                            Text("Add your bot to a private Telegram group and enter its negative chat ID.")
                        },
                        leadingIcon = { Icon(Icons.Rounded.Forum, contentDescription = null) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_chat_id_input")
                    )

                    OutlinedTextField(
                        value = uiState.topicIdInput,
                        onValueChange = onTopicIdChanged,
                        label = { Text("Topic ID (optional)") },
                        placeholder = { Text("e.g. 42 for forum supergroups") },
                        leadingIcon = { Icon(Icons.Rounded.Tag, contentDescription = null) },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("topic_id_input")
                    )

                    AnimatedVisibility(visible = uiState.feedbackMessage != null) {
                        val isErr = uiState.isFeedbackError
                        Surface(
                            color = if (isErr) semantic.failedContainer else semantic.deliveredContainer,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isErr) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isErr) semantic.failed else semantic.delivered,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = uiState.feedbackMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onValidateAndConnect,
                            enabled = !uiState.isValidating && uiState.botTokenInput.isNotBlank() && uiState.groupChatIdInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("validate_connect_button")
                        ) {
                            if (uiState.isValidating) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(if (uiState.isValidating) "Verifying..." else "Verify & Connect")
                        }

                        FilledTonalButton(
                            onClick = onSendTestNotification,
                            enabled = !uiState.isSendingTest && uiState.savedConfig.botToken.isNotBlank() && uiState.savedConfig.groupChatId.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("send_test_button")
                        ) {
                            if (uiState.isSendingTest) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text("Send Test")
                        }
                    }

                    if (uiState.botTokenInput.isNotBlank() || uiState.groupChatIdInput.isNotBlank()) {
                        OutlinedButton(
                            onClick = onClearCredentials,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_credentials_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Stored Credentials")
                        }
                    }
                }
            }
        }

        // Message Format Options Card
        item {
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
                    Text(
                        text = "Forwarded Message Format",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = uiState.deviceNameInput,
                        onValueChange = onDeviceNameChanged,
                        label = { Text("Device label") },
                        leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("device_name_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Include device name",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Adds 📲 Device line to each forwarded message.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.includeDeviceName,
                            onCheckedChange = onIncludeDeviceNameChanged,
                            modifier = Modifier.testTag("include_device_switch")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Include message preview",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Disable to send only app name and timestamp.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.includeMessagePreview,
                            onCheckedChange = onIncludePreviewChanged,
                            modifier = Modifier.testTag("include_preview_switch")
                        )
                    }
                }
            }
        }

        // Security & Privacy Notice (Mandatory PRD disclosure)
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Security notice",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Encryption & Telegram Privacy Notice",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Your bot token, chat ID, and offline notification queue are encrypted on-device with Android Keystore AES-256-GCM. Messages sent via the Telegram Bot API use HTTPS transport encryption, but Telegram bot chats are NOT end-to-end encrypted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
