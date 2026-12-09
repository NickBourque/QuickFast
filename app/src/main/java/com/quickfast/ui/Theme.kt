package com.quickfast.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Red and green carry meaning (stop / eat), so they stay fixed instead of following the
 * wallpaper. Everything else uses Material You dynamic color.
 */
@Immutable
data class StatusColors(
    val fasting: Color,
    val onFasting: Color,
    val eating: Color,
    val onEating: Color,
    val fastingTrack: Color,
    val eatingTrack: Color,
)

private val LightStatus = StatusColors(
    fasting = Color(0xFFC62828),
    onFasting = Color.White,
    eating = Color(0xFF2E7D32),
    onEating = Color.White,
    fastingTrack = Color(0xFFF6C9C4),
    eatingTrack = Color(0xFF3F9A47),
)

private val DarkStatus = StatusColors(
    fasting = Color(0xFFB3261E),
    onFasting = Color.White,
    eating = Color(0xFF2E7D32),
    onEating = Color.White,
    fastingTrack = Color(0xFF5C2A27),
    eatingTrack = Color(0xFF59B860),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatus }

// Fallback scheme for Android 8–11, which have no dynamic color. Seeded from QuickFast green.
private val FallbackLight = lightColorScheme(
    primary = Color(0xFF3B6939),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBCF0B4),
    onPrimaryContainer = Color(0xFF002204),
    secondary = Color(0xFF52634F),
    secondaryContainer = Color(0xFFD5E8CF),
    onSecondaryContainer = Color(0xFF101F10),
    surface = Color(0xFFF7FBF1),
    surfaceContainer = Color(0xFFECEFE6),
    surfaceContainerHigh = Color(0xFFE6E9E0),
)

private val FallbackDark = darkColorScheme(
    primary = Color(0xFFA1D39A),
    onPrimary = Color(0xFF0A390F),
    primaryContainer = Color(0xFF235024),
    onPrimaryContainer = Color(0xFFBCF0B4),
    secondary = Color(0xFFB9CCB4),
    secondaryContainer = Color(0xFF3B4B39),
    onSecondaryContainer = Color(0xFFD5E8CF),
    surface = Color(0xFF10140F),
    surfaceContainer = Color(0xFF1C201B),
    surfaceContainerHigh = Color(0xFF272B25),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickFastTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> FallbackDark
        else -> FallbackLight
    }
    CompositionLocalProvider(LocalStatusColors provides if (dark) DarkStatus else LightStatus) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}
