package io.github.crazyfull.arspand.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * The look of the app in one place (the same tokens are in docs/UI_SPEC.md for the iOS app).
 * Near-black graphite surfaces, one green for "connected" / the Connect button, a muted red for Disconnect and errors, amber
 * for warnings. There is NO blue.
 *
 * The app is dark only ([ALWAYS_DARK]); the light scheme is kept so that switching back is a one-line change here.
 */
const val ALWAYS_DARK = true

@Immutable
class ArsColors(
    val success: Color,         // green text, ring and dots
    val onSuccess: Color,
    val connect: Color,         // the Connect button
    val onConnect: Color,
    val danger: Color,          // the Disconnect button
    val onDanger: Color,
    val warning: Color,
    val upload: Color,          // the "uploaded" arrow
    val surfaceMuted: Color,
    val selected: Color,        // the selected server row
    val ringTrack: Color,       // the empty part of the traffic ring
    val accent: Color,
)

private val LightExtra = ArsColors(
    success = Color(0xFF1E9E5A),
    onSuccess = Color(0xFFFFFFFF),
    connect = Color(0xFF0F9A48),
    onConnect = Color(0xFFFFFFFF),
    danger = Color(0xFFC2454A),
    onDanger = Color(0xFFFFFFFF),
    warning = Color(0xFFC98A12),
    upload = Color(0xFFD98A0B),
    surfaceMuted = Color(0xFFEFEFEA),
    selected = Color(0xFFE6E6E0),
    ringTrack = Color(0xFFDCDCD5),
    accent = Color(0xFF232321),
)

private val DarkExtra = ArsColors(
    success = Color(0xFF4CD97B),
    onSuccess = Color(0xFF06240F),
    connect = Color(0xFF0F9A48),
    onConnect = Color(0xFFFFFFFF),
    danger = Color(0xFFC2454A),
    onDanger = Color(0xFFFFFFFF),
    warning = Color(0xFFE0A93B),
    upload = Color(0xFFF5A524),
    surfaceMuted = Color(0xFF2A2A2E),
    selected = Color(0xFF3A3B41),
    ringTrack = Color(0xFF4A4A4F),
    accent = Color(0xFF4CD97B),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF0F9A48),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E6E0),
    onPrimaryContainer = Color(0xFF232321),
    secondary = Color(0xFF6B6B66),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F6F4),
    onBackground = Color(0xFF1B1B19),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1B19),
    surfaceVariant = Color(0xFFEFEFEA),
    onSurfaceVariant = Color(0xFF6B6B66),
    outline = Color(0xFFDCDCD5),
    outlineVariant = Color(0xFFE6E6E0),
    error = Color(0xFFC73E3E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF8E3E3),
    onErrorContainer = Color(0xFF7A1F1F),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF0F9A48),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1F3D2B),
    onPrimaryContainer = Color(0xFFE6F7EC),
    secondary = Color(0xFF9C9CA3),
    onSecondary = Color(0xFF121214),
    background = Color(0xFF121214),
    onBackground = Color(0xFFF3F3F5),
    surface = Color(0xFF1A1A1D),
    onSurface = Color(0xFFF3F3F5),
    surfaceVariant = Color(0xFF2A2A2E),
    onSurfaceVariant = Color(0xFF9C9CA3),
    outline = Color(0xFF3F3F45),
    outlineVariant = Color(0xFF2A2A2F),
    error = Color(0xFFEF6B6B),
    onError = Color(0xFF2A0D0D),
    errorContainer = Color(0xFF3F2124),
    onErrorContainer = Color(0xFFF8CFCF),
)

private val ArsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val LocalArsColors = staticCompositionLocalOf { DarkExtra }

object Ars {
    val colors: ArsColors
        @Composable get() = LocalArsColors.current
}

@Composable
fun ArsPandTheme(dark: Boolean = ALWAYS_DARK || isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalArsColors provides (if (dark) DarkExtra else LightExtra)) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            shapes = ArsShapes,
            content = content,
        )
    }
}
