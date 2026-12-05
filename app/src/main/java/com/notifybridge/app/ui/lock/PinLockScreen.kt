package com.notifybridge.app.ui.lock

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.notifybridge.app.security.PinLockState
import com.notifybridge.app.security.PinVerifyResult
import com.notifybridge.app.ui.theme.JetBrainsMono
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PinLockScreen(
    pinState: PinLockState,
    onVerifyPin: (String) -> PinVerifyResult,
    modifier: Modifier = Modifier
) {
    var enteredPin by remember(pinState.isLocked) { mutableStateOf("") }
    var errorMessage by remember(pinState.isLocked) { mutableStateOf<String?>(null) }
    var lockoutRemainingSec by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(pinState.lockoutUntilMs) {
        while (true) {
            val diff = pinState.lockoutUntilMs - System.currentTimeMillis()
            if (diff > 0L) {
                lockoutRemainingSec = ((diff + 999L) / 1000L).toInt()
                delay(500L)
            } else {
                lockoutRemainingSec = 0
                break
            }
        }
    }

    fun triggerShake() {
        scope.launch {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val offsets = listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 45))
            }
        }
    }

    fun onDigitPressed(digit: String) {
        if (lockoutRemainingSec > 0) return
        if (enteredPin.length >= pinState.pinLength) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        errorMessage = null
        val updated = enteredPin + digit
        enteredPin = updated

        if (updated.length == pinState.pinLength) {
            when (val result = onVerifyPin(updated)) {
                is PinVerifyResult.Success -> {
                    enteredPin = ""
                    errorMessage = null
                }
                is PinVerifyResult.Incorrect -> {
                    enteredPin = ""
                    errorMessage = "Incorrect PIN • ${result.remainingBeforeLockout} attempts left"
                    triggerShake()
                }
                is PinVerifyResult.LockedOut -> {
                    enteredPin = ""
                    lockoutRemainingSec = result.remainingSeconds
                    errorMessage = null
                    triggerShake()
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .testTag("pin_lock_screen")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 400.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "NotifyBridge locked",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = "NotifyBridge Locked",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Enter your ${pinState.pinLength}-digit passcode",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    PinDotsRow(
                        totalDigits = pinState.pinLength,
                        filledDigits = enteredPin.length,
                        isError = errorMessage != null || lockoutRemainingSec > 0,
                        modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    )

                    val statusText = when {
                        lockoutRemainingSec > 0 -> "Too many attempts. Try again in ${lockoutRemainingSec}s"
                        errorMessage != null -> errorMessage.orEmpty()
                        else -> " "
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lockoutRemainingSec > 0 || errorMessage != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center
                    )
                }

                PinNumericKeypad(
                    enabled = lockoutRemainingSec == 0,
                    onDigit = ::onDigitPressed,
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            enteredPin = enteredPin.dropLast(1)
                        }
                    },
                    onClear = { enteredPin = "" }
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Background forwarding stays active",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PinDotsRow(
    totalDigits: Int,
    filledDigits: Int,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        repeat(totalDigits) { index ->
            val filled = index < filledDigits
            val dotColor by animateColorAsState(
                targetValue = when {
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "pinDotColor"
            )
            Box(
                modifier = Modifier
                    .size(if (filled) 16.dp else 14.dp)
                    .clip(CircleShape)
                    .background(if (filled) dotColor else dotColor.copy(alpha = 0.25f))
            )
        }
    }
}

@Composable
fun PinNumericKeypad(
    enabled: Boolean = true,
    compact: Boolean = false,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keySize = if (compact) 56.dp else 72.dp
    val rowSpacing = if (compact) 10.dp else 14.dp
    val colSpacing = if (compact) 16.dp else 22.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
        modifier = modifier
    ) {
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        ).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(colSpacing)) {
                row.forEach { digit ->
                    KeypadDigitButton(
                        digit = digit,
                        enabled = enabled,
                        size = keySize,
                        onClick = { onDigit(digit) }
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(colSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(keySize)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onClear)
                    .testTag("pin_key_clear")
            ) {
                Text(
                    text = "CLR",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            KeypadDigitButton(
                digit = "0",
                enabled = enabled,
                size = keySize,
                onClick = { onDigit("0") }
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(keySize)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onBackspace)
                    .testTag("pin_key_backspace")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Delete digit",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    digit: String,
    enabled: Boolean,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("pin_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

enum class PinManageMode {
    SETUP,
    CHANGE,
    DISABLE
}

private enum class PinManageStep {
    VERIFY_CURRENT,
    ENTER_NEW,
    CONFIRM_NEW
}

@Composable
fun PinManageDialog(
    mode: PinManageMode,
    currentPinLength: Int,
    onVerifyCurrentPin: (String) -> PinVerifyResult,
    onSaveNewPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onDismiss: () -> Unit
) {
    var step by remember(mode) {
        mutableStateOf(
            if (mode == PinManageMode.SETUP) PinManageStep.ENTER_NEW else PinManageStep.VERIFY_CURRENT
        )
    }
    var selectedLength by remember(mode, currentPinLength) {
        mutableIntStateOf(if (mode == PinManageMode.SETUP) 4 else currentPinLength)
    }
    var firstPin by remember { mutableStateOf("") }
    var inputPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val activeDigitCount = when (step) {
        PinManageStep.VERIFY_CURRENT -> currentPinLength
        PinManageStep.ENTER_NEW, PinManageStep.CONFIRM_NEW -> selectedLength
    }

    val title = when (step) {
        PinManageStep.VERIFY_CURRENT -> if (mode == PinManageMode.DISABLE) "Verify Passcode to Disable" else "Verify Current Passcode"
        PinManageStep.ENTER_NEW -> "Set New Passcode"
        PinManageStep.CONFIRM_NEW -> "Confirm Passcode"
    }

    fun handleDigit(digit: String) {
        if (inputPin.length >= activeDigitCount) return
        errorText = null
        val updated = inputPin + digit
        inputPin = updated

        if (updated.length == activeDigitCount) {
            when (step) {
                PinManageStep.VERIFY_CURRENT -> {
                    when (val res = onVerifyCurrentPin(updated)) {
                        is PinVerifyResult.Success -> {
                            inputPin = ""
                            if (mode == PinManageMode.DISABLE) {
                                onDisablePin()
                            } else {
                                step = PinManageStep.ENTER_NEW
                            }
                        }
                        is PinVerifyResult.Incorrect -> {
                            inputPin = ""
                            errorText = "Incorrect PIN (${res.remainingBeforeLockout} left)"
                        }
                        is PinVerifyResult.LockedOut -> {
                            inputPin = ""
                            errorText = "Locked out for ${res.remainingSeconds}s"
                        }
                    }
                }
                PinManageStep.ENTER_NEW -> {
                    firstPin = updated
                    inputPin = ""
                    step = PinManageStep.CONFIRM_NEW
                }
                PinManageStep.CONFIRM_NEW -> {
                    if (updated == firstPin) {
                        onSaveNewPin(updated)
                    } else {
                        firstPin = ""
                        inputPin = ""
                        step = PinManageStep.ENTER_NEW
                        errorText = "PINs did not match. Enter again."
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (step == PinManageStep.ENTER_NEW) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(4, 6).forEach { len ->
                            FilterChip(
                                selected = selectedLength == len,
                                onClick = {
                                    selectedLength = len
                                    inputPin = ""
                                    errorText = null
                                },
                                label = { Text("$len-digit") },
                                modifier = Modifier.testTag("pin_length_${len}_chip")
                            )
                        }
                    }
                }

                Text(
                    text = when (step) {
                        PinManageStep.VERIFY_CURRENT -> "Enter your current $currentPinLength-digit PIN"
                        PinManageStep.ENTER_NEW -> "Enter a $selectedLength-digit PIN"
                        PinManageStep.CONFIRM_NEW -> "Re-enter your $selectedLength-digit PIN"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                PinDotsRow(
                    totalDigits = activeDigitCount,
                    filledDigits = inputPin.length,
                    isError = errorText != null
                )

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                PinNumericKeypad(
                    compact = true,
                    onDigit = ::handleDigit,
                    onBackspace = {
                        if (inputPin.isNotEmpty()) inputPin = inputPin.dropLast(1)
                    },
                    onClear = { inputPin = "" }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
