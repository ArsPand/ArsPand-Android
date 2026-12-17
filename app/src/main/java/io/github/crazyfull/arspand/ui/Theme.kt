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
 * Neutral graphite and warm greys, one green for "connected", amber and red for warnings. There is NO blue: the brand
 * color is not decided yet, so changing it later means changing `accent` here (and the icon / the name in the resources).
 */
@Immutable
class ArsColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val surfaceMuted: Color,
    val accent: Color,
)

private val LightExtra = ArsColors(
    success = Color(0xFF1E9E5A),
    onSuccess = Color(0xFFFFFFFF),
    warning = Color(0xFFC98A12),
    surfaceMuted = Color(0xFFEFEFEA),
    accent = Color(0xFF232321),
)

private val DarkExtra = ArsColors(
    success = Color(0xFF3DBE7C),
    onSuccess = Color(0xFF0B1F14),
    warning = Color(0xFFE0A93B),
    surfaceMuted = Color(0xFF262624),
    accent = Color(0xFFF1F1EE),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF232321),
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
    primary = Color(0xFFF1F1EE),
    onPrimary = Color(0xFF1B1B19),
    primaryContainer = Color(0xFF33332F),
    onPrimaryContainer = Color(0xFFF1F1EE),
    secondary = Color(0xFFA5A59F),
    onSecondary = Color(0xFF1B1B19),
    background = Color(0xFF121211),
    onBackground = Color(0xFFF1F1EE),
    surface = Color(0xFF1C1C1A),
    onSurface = Color(0xFFF1F1EE),
    surfaceVariant = Color(0xFF262624),
    onSurfaceVariant = Color(0xFFA5A59F),
    outline = Color(0xFF3A3A37),
    outlineVariant = Color(0xFF2D2D2A),
    error = Color(0xFFE26B6B),
    onError = Color(0xFF2A0D0D),
    errorContainer = Color(0xFF4A2020),
    onErrorContainer = Color(0xFFF4CACA),
)

private val ArsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val LocalArsColors = staticCompositionLocalOf { LightExtra }

object Ars {
    val colors: ArsColors
        @Composable get() = LocalArsColors.current
}

@Composable
fun ArsPandTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalArsColors provides (if (dark) DarkExtra else LightExtra)) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            shapes = ArsShapes,
            content = content,
        )
    }
}
