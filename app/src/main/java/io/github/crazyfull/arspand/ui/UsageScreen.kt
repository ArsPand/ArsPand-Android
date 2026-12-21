package io.github.crazyfull.arspand.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import io.github.crazyfull.arspand.ArsPandNative
import io.github.crazyfull.arspand.data.SessionEntry
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.Format
import io.github.crazyfull.arspand.data.Profile
import io.github.crazyfull.arspand.data.Repository

/**
 * Usage: the traffic and the time of the current plan, and the list of the sessions (connection history) of the user. The
 * history is asked for when this screen opens, never in the background; "Show more" loads older pages.
 */
@Composable
fun UsageScreen() {
    val snapshot by Repository.snapshot.collectAsStateWithLifecycle()
    val profile = snapshot.account?.currentProfile
    val res = LocalContext.current.resources
    val sessions by Repository.sessions.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { Repository.openSessions() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScreenTitle(stringResource(R.string.usage_title))

        if (profile == null) {
            EmptyState(title = stringResource(R.string.plan_none), body = stringResource(R.string.plan_none_body))
        } else {
            TrafficCard(profile)
            ArsCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatRow(
                        label = stringResource(R.string.usage_time_left),
                        value = when {
                            profile.isExpired -> stringResource(R.string.plan_expired)
                            profile.isWaiting -> stringResource(R.string.plan_waiting)
                            profile.timeUnlimited -> stringResource(R.string.plan_unlimited_time)
                            else -> Format.duration(res, secondsLeft(profile))
                        },
                    )
                    if (profile.downloadLimit > 0)
                        StatRow(stringResource(R.string.usage_download), Format.bytes(profile.downloadRemaining.coerceAtLeast(0)))
                    if (profile.uploadLimit > 0)
                        StatRow(stringResource(R.string.usage_upload), Format.bytes(profile.uploadRemaining.coerceAtLeast(0)))
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.sessions_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (!sessions.loading) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable { Repository.openSessions() },
                    contentAlignment = Alignment.Center,
                ) { AppIcon(R.drawable.ic_refresh, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 22.dp) }
            }
        }
        SessionsSection(sessions)
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SessionsSection(state: Repository.SessionsUi) {
    when {
        state.items.isEmpty() && state.loading ->
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            }
        state.items.isEmpty() && state.error ->
            ErrorCard(
                text = stringResource(if (state.status == ArsPandNative.UNSUPPORTED) R.string.sessions_unsupported else R.string.sessions_error),
                onRetry = if (state.status == ArsPandNative.UNSUPPORTED) null else ({ Repository.openSessions() }),
            )
        state.items.isEmpty() ->
            EmptyState(title = stringResource(R.string.sessions_empty_title), body = stringResource(R.string.sessions_empty_body))
        else -> {
            ArsCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    state.items.forEachIndexed { index, session ->
                        if (index > 0)
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                        SessionRow(session)
                    }
                }
            }
            if (state.error)
                ErrorCard(text = stringResource(R.string.sessions_error), onRetry = { Repository.moreSessions() })
            else if (state.loading)
                Box(modifier = Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                }
            else if (state.nextBefore != 0L)
                OutlinedButton(
                    onClick = { Repository.moreSessions() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text(stringResource(R.string.sessions_more)) }
        }
    }
}

/** One connection: when it started, how long it lasted (or "Online now"), the traffic and why it ended. */
@Composable
private fun SessionRow(session: SessionEntry) {
    val res = LocalContext.current.resources
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = Format.dateTime(session.startedAt),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            if (session.active) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Ars.colors.success))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.session_online),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ars.colors.success,
                )
            } else {
                Text(
                    text = Format.duration(res, session.durationSeconds),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(R.drawable.ic_arrow_down, tint = Ars.colors.success, size = 16.dp)
            Text(
                text = Format.bytes(session.downloadBytes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, end = 12.dp),
            )
            AppIcon(R.drawable.ic_arrow_up, tint = Ars.colors.upload, size = 16.dp)
            Text(
                text = Format.bytes(session.uploadBytes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp),
            )
            val cause = causeLabel(session.terminateCause)
            if (cause != null) {
                Text(
                    text = stringResource(cause),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                )
            }
        }
    }
}

/** The RADIUS terminate cause in words; null for an empty (online) or unknown one (not shown: the raw code means nothing to the user). */
private fun causeLabel(cause: String): Int? = when (cause) {
    "User-Request" -> R.string.cause_user_request
    "Session-Timeout", "Idle-Timeout" -> R.string.cause_timeout
    "Lost-Carrier", "Lost-Service", "NAS-Error" -> R.string.cause_lost
    "Admin-Reset", "Admin-Reboot", "NAS-Reboot" -> R.string.cause_admin
    else -> null
}

@Composable
private fun ErrorCard(text: String, onRetry: (() -> Unit)?) {
    ArsCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (onRetry != null)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
        }
    }
}

@Composable
private fun TrafficCard(profile: Profile) {
    ArsCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = stringResource(R.string.usage_traffic),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrafficRing(profile, size = 120)
                Spacer(Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (profile.hasTotalLimit) {
                        StatRow(stringResource(R.string.usage_used), Format.bytes(profile.totalUsed))
                        StatRow(stringResource(R.string.usage_remaining), Format.bytes(profile.totalRemaining.coerceAtLeast(0)))
                        StatRow(stringResource(R.string.traffic_total), Format.bytes(profile.totalLimit))
                    } else {
                        StatRow(stringResource(R.string.traffic_total), stringResource(R.string.traffic_unlimited))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

/** A quiet card for "nothing here yet". */
@Composable
fun EmptyState(title: String, body: String) {
    ArsCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.size(48.dp).clip(MaterialTheme.shapes.medium),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(R.drawable.ic_usage, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 32.dp)
            }
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
