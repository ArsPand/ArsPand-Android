package io.github.crazyfull.arspand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.Format
import io.github.crazyfull.arspand.data.Profile
import io.github.crazyfull.arspand.data.Repository

/** Plans: every plan of the account, the active one first. */
@Composable
fun PlansScreen() {
    val snapshot by Repository.snapshot.collectAsStateWithLifecycle()
    val profiles = snapshot.account?.profiles.orEmpty().sortedWith(
        compareBy<Profile> { if (it.isActive) 0 else if (it.isWaiting) 1 else 2 }.thenByDescending { it.startedAt }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.plans_title))
        if (profiles.isEmpty())
            EmptyState(title = stringResource(R.string.plan_none), body = stringResource(R.string.plans_empty))
        profiles.forEach { PlanItem(it) }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PlanItem(profile: Profile) {
    val res = LocalContext.current.resources
    val (statusText, statusColor) = when {
        profile.isActive -> stringResource(R.string.status_active) to Ars.colors.success
        profile.isWaiting -> stringResource(R.string.status_waiting) to Ars.colors.warning
        else -> stringResource(R.string.status_expired) to MaterialTheme.colorScheme.error      // expired: the red family
    }
    ArsCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                StatusChip(statusText, statusColor)
            }
            if (profile.hasTotalLimit) {
                // how much was used out of how much (the same for an expired plan)
                Detail(
                    stringResource(R.string.usage_traffic),
                    stringResource(R.string.traffic_used_of, Format.bytes(profile.totalUsed), Format.bytes(profile.totalLimit)),
                )
                val barColor = when {
                    profile.isExpired -> MaterialTheme.colorScheme.outline
                    profile.usedFraction > 0.9f -> MaterialTheme.colorScheme.error
                    profile.usedFraction > 0.75f -> Ars.colors.warning
                    else -> Ars.colors.success
                }
                UsageBar(profile.usedFraction, barColor)
            } else {
                Detail(stringResource(R.string.usage_traffic), stringResource(R.string.traffic_unlimited))
            }
            if (profile.validitySeconds > 0)
                Detail(stringResource(R.string.plan_valid_for, Format.duration(res, profile.validitySeconds)), null)
            if (profile.startedAt > 0)
                Detail(stringResource(R.string.plan_started, Format.dateTime(profile.startedAt)), null)
            if (profile.isExpired && profile.endedAt > 0)
                Detail(stringResource(R.string.plan_expired_on, Format.dateTime(profile.endedAt)), null)
            else if (profile.isActive && profile.expiresAt > 0)
                Detail(stringResource(R.string.plan_time_left, Format.duration(res, secondsLeft(profile))), null)
        }
    }
}

/** A thin bar: [fraction] 0..1 of it is filled. */
@Composable
private fun UsageBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/** One line: "label  value", or only a sentence when the value is null. */
@Composable
private fun Detail(label: String, value: String?) {
    if (value == null) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
