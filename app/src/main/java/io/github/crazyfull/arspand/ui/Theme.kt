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
 * The app follows the theme of the phone: the dark palette is the design of the screenshots, the light palette uses the same
 * layout and the same greens and reds on a white and light-grey base.
 */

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
    val selectedBorder: Color,  // its 1 dp border, a little lighter than the fill
    val ringTrack: Color,       // the empty part of the traffic ring
    val accent: Color,
    val accountCard: Color,     // the account card on Home (a little green in it)
    val avatar: Color,          // the circle behind the user icon
)

private val LightExtra = ArsColors(
    success = Color(0xFF3EA857),
    onSuccess = Color(0xFFFFFFFF),
    connect = Color(0xFF409456),
    onConnect = Color(0xFFFFFFFF),
    danger = Color(0xFFC2454A),
    onDanger = Color(0xFFFFFFFF),
    warning = Color(0xFFB7791F),
    upload = Color(0xFFD97706),
    surfaceMuted = Color(0xFFE8E9ED),
    selected = Color(0xFFE4E6EB),
    selectedBorder = Color(0xFFC3C6CF),
    ringTrack = Color(0xFFD9DBE1),
    accent = Color(0xFF3EA857),
    accountCard = Color(0xFFEAF4EE),
    avatar = Color(0xFFD3E9DA),
)

private val DarkExtra = ArsColors(
    success = Color(0xFF3EA857),
    onSuccess = Color(0xFF06240F),
    connect = Color(0xFF409456),
    onConnect = Color(0xFFFFFFFF),
    danger = Color(0xFFC2454A),
    onDanger = Color(0xFFFFFFFF),
    warning = Color(0xFFE0A93B),
    upload = Color(0xFFF5A524),
    surfaceMuted = Color(0xFF2A2A2E),
    selected = Color(0xFF3A3B41),
    selectedBorder = Color(0xFF55565E),
    ringTrack = Color(0xFF4A4A4F),
    accent = Color(0xFF3EA857),
    accountCard = Color(0xFF121C1E),
    avatar = Color(0xFF263230),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF3EA857),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDF3E5),
    onPrimaryContainer = Color(0xFF0B5A2B),
    secondary = Color(0xFF666A73),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F4F6),
    onBackground = Color(0xFF17181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17181B),
    surfaceVariant = Color(0xFFE8E9ED),
    onSurfaceVariant = Color(0xFF666A73),
    outline = Color(0xFFC9CBD2),
    outlineVariant = Color(0xFFE3E4E9),
    error = Color(0xFFC73E3E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE4E4),
    onErrorContainer = Color(0xFF7A1F1F),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF3EA857),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1E3A28),
    onPrimaryContainer = Color(0xFFE6F7EC),
    secondary = Color(0xFFA7AAAF),
    onSecondary = Color(0xFF0C1014),
    background = Color(0xFF0C1014),
    onBackground = Color(0xFFF3F3F5),
    surface = Color(0xFF1B1E23),
    onSurface = Color(0xFFF3F3F5),
    surfaceVariant = Color(0xFF262A30),
    onSurfaceVariant = Color(0xFFA7AAAF),
    outline = Color(0xFF2A2D32),
    outlineVariant = Color(0xFF24282B),
    error = Color(0xFFEF6B6B),
    onError = Color(0xFF2A0D0D),
    errorContainer = Color(0xFF3F2124),
    onErrorContainer = Color(0xFFF8CFCF),
)

private val ArsShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

private val LocalArsColors = staticCompositionLocalOf { DarkExtra }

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
