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
 * Usage: the traffic and the time of the current plan, and the list of the sessions of the user. The sessions have no
 * API in the server yet: the area shows an empty state until it has.
 */
@Composable
fun UsageScreen() {
    val snapshot by Repository.snapshot.collectAsStateWithLifecycle()
    val profile = snapshot.account?.currentProfile
    val res = LocalContext.current.resources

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

        Text(
            text = stringResource(R.string.sessions_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 4.dp),
        )
        // The sessions API is not there yet: the list will replace this.
        EmptyState(title = stringResource(R.string.sessions_empty_title), body = stringResource(R.string.sessions_empty_body))
        Spacer(Modifier.height(12.dp))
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
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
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
