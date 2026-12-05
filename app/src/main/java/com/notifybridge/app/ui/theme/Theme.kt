package com.notifybridge.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.notifybridge.app.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = StatusFailed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusFailed,
    onError = Color.White
)

val NotifyBridgeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class SemanticStatusColors(
    val delivered: Color,
    val deliveredContainer: Color,
    val pending: Color,
    val pendingContainer: Color,
    val sending: Color,
    val sendingContainer: Color,
    val failed: Color,
    val failedContainer: Color,
    val filtered: Color,
    val filteredContainer: Color
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticStatusColors(
        delivered = StatusDelivered,
        deliveredContainer = StatusDeliveredContainerLight,
        pending = StatusPending,
        pendingContainer = StatusPendingContainerLight,
        sending = StatusSending,
        sendingContainer = StatusSendingContainerLight,
        failed = StatusFailed,
        failedContainer = StatusFailedContainerLight,
        filtered = StatusFiltered,
        filteredContainer = StatusFilteredContainerLight
    )
}

@Composable
fun NotifyBridgeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (isDark) {
        SemanticStatusColors(
            delivered = StatusDelivered,
            deliveredContainer = StatusDeliveredContainerDark,
            pending = StatusPending,
            pendingContainer = StatusPendingContainerDark,
            sending = StatusSending,
            sendingContainer = StatusSendingContainerDark,
            failed = StatusFailed,
            failedContainer = StatusFailedContainerDark,
            filtered = StatusFiltered,
            filteredContainer = StatusFilteredContainerDark
        )
    } else {
        SemanticStatusColors(
            delivered = StatusDelivered,
            deliveredContainer = StatusDeliveredContainerLight,
            pending = StatusPending,
            pendingContainer = StatusPendingContainerLight,
            sending = StatusSending,
            sendingContainer = StatusSendingContainerLight,
            failed = StatusFailed,
            failedContainer = StatusFailedContainerLight,
            filtered = StatusFiltered,
            filteredContainer = StatusFilteredContainerLight
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NotifyBridgeTypography,
            shapes = NotifyBridgeShapes,
            content = content
        )
    }
}
