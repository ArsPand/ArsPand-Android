package io.github.crazyfull.arspand.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        else -> stringResource(R.string.status_expired) to MaterialTheme.colorScheme.onSurfaceVariant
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
                val traffic = if (profile.isExpired)
                    Format.bytes(profile.totalLimit)
                else
                    Format.bytes(profile.totalRemaining.coerceAtLeast(0)) + " " + stringResource(R.string.traffic_of, Format.bytes(profile.totalLimit))
                Detail(stringResource(R.string.usage_traffic), traffic)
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
                Detail(stringResource(R.string.plan_ends, Format.dateTime(profile.expiresAt)), null)
        }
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
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
