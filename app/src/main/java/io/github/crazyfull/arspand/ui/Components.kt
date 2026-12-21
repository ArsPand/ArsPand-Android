package io.github.crazyfull.arspand.ui

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.crazyfull.arspand.data.Format
import androidx.compose.ui.unit.sp
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.Account
import io.github.crazyfull.arspand.data.Markdown
import io.github.crazyfull.arspand.data.Notice

/** A drawable (the vector icons of res/drawable) tinted like text. */
@Composable
fun AppIcon(@DrawableRes id: Int, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, size: Dp = 24.dp) {
    Icon(painter = painterResource(id), contentDescription = null, modifier = modifier.size(size), tint = tint)
}

/** The flag of a server's country, or a globe when it has none. */
@Composable
fun ServerFlag(country: String, modifier: Modifier = Modifier) {
    if (Format.hasFlag(country))
        Text(text = Format.flag(country), fontSize = 22.sp, modifier = modifier)
    else
        AppIcon(R.drawable.ic_globe, modifier = modifier, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 24.dp)
}

/** Small phones (an iPhone 6s is 667 pt tall; many Androids are 640-720 dp): the screens use tighter spacing and smaller art. */
@Composable
fun isCompactHeight(): Boolean = LocalConfiguration.current.screenHeightDp < 700

/** The line under the user name: Active / Disabled / No active plan, with the color of its dot. */
class AccountStatus(@StringRes val label: Int, val color: Color)

@Composable
fun accountStatus(account: Account): AccountStatus = when {
    !account.enable -> AccountStatus(R.string.account_disabled, MaterialTheme.colorScheme.error)
    account.hasActivePlan -> AccountStatus(R.string.account_active, Ars.colors.success)
    account.hasWaitingPlan -> AccountStatus(R.string.account_plan_ready, Ars.colors.success)
    else -> AccountStatus(R.string.account_no_plan, MaterialTheme.colorScheme.error)
}

/** The rounded surface all the cards use: flat, a thin outline, no shadow. */
@Composable
fun ArsCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    color: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    val border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val shape = MaterialTheme.shapes.large
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, border = border) { content() }
    } else {
        Surface(modifier = modifier, shape = shape, color = color, border = border) { content() }
    }
}

/** A circle that fills up: [fraction] 0..1 of the circle is drawn in [color]. The content is centered. */
@Composable
fun ProgressRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.surfaceVariant,
    stroke: Dp = 9.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            val inset = width / 2f
            val arc = Size(size.width - width, size.height - width)
            drawArc(
                color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arc, style = Stroke(width = width, cap = StrokeCap.Round),
            )
            val sweep = 360f * fraction.coerceIn(0f, 1f)
            if (sweep > 0f) {
                drawArc(
                    color = color, startAngle = -90f, sweepAngle = sweep, useCenter = false,
                    topLeft = Offset(inset, inset), size = arc, style = Stroke(width = width, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** The mark of the app (a placeholder shield) on a quiet rounded square. */
@Composable
fun AppMark(size: Dp = 52.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(R.drawable.ic_shield, tint = Ars.colors.success, size = size * 0.58f)
    }
}

@Composable
fun StatusChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = text, color = color, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun ScreenTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/** A notice: the title and the body (Markdown subset). The text direction follows the notice's `direction`. */
@Composable
fun NoticeContent(notice: Notice) {
    val direction = when (notice.direction) {
        "rtl" -> LayoutDirection.Rtl
        "ltr" -> LayoutDirection.Ltr
        else -> detectDirection(notice.title + notice.body)
    }
    val linkColor = Ars.colors.success
    val codeBackground = MaterialTheme.colorScheme.surfaceVariant
    val text = remember(notice.id, notice.body, linkColor, codeBackground) { Markdown.render(notice.body, linkColor, codeBackground) }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        Column {
            if (notice.title.isNotEmpty()) {
                Text(
                    text = notice.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            ClickableText(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Start),
                onClick = { offset ->
                    val link = text.getStringAnnotations(Markdown.LINK_TAG, offset, offset).firstOrNull()
                    if (link != null && Markdown.isAllowedLink(link.item)) {
                        try {
                            uriHandler.openUri(link.item)
                        } catch (e: Exception) {
                            Toast.makeText(context, link.item, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )
        }
    }
}

/** "auto": the direction of the first letter that has one. */
fun detectDirection(text: String): LayoutDirection {
    for (c in text) {
        when (Character.getDirectionality(c)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> return LayoutDirection.Rtl
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> return LayoutDirection.Ltr
            else -> {}
        }
    }
    return LayoutDirection.Ltr
}
