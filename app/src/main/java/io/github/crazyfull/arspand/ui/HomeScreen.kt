package io.github.crazyfull.arspand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.crazyfull.arspand.ArsPandNative
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.Account
import io.github.crazyfull.arspand.data.Format
import io.github.crazyfull.arspand.data.Notice
import io.github.crazyfull.arspand.data.Profile
import io.github.crazyfull.arspand.data.Repository
import io.github.crazyfull.arspand.data.ServerEntry
import io.github.crazyfull.arspand.vpn.FailReason
import io.github.crazyfull.arspand.vpn.VpnState
import io.github.crazyfull.arspand.vpn.VpnStatus
import kotlinx.coroutines.delay

/**
 * Home: the account, the plan, the servers to choose from and the connect button. The address, port, protocol and SNI of the
 * servers are private to the seller and are never shown here (see ServerEntry).
 */
@Composable
fun HomeScreen(onConnect: () -> Unit, onDisconnect: () -> Unit) {
    val snapshot by Repository.snapshot.collectAsStateWithLifecycle()
    val selectedId by Repository.selectedServerId.collectAsStateWithLifecycle()
    val vpn by VpnStatus.state.collectAsStateWithLifecycle()
    val sync by Repository.syncInfo.collectAsStateWithLifecycle()

    val account = snapshot.account
    val now = System.currentTimeMillis() / 1000
    val clockNow = if (snapshot.serverTime > 0) maxOf(snapshot.serverTime, now) else now
    val notices = snapshot.notices.filter { it.endsAt == 0L || it.endsAt > clockNow }
    var showNotices by remember { mutableStateOf(false) }

    val busy = vpn is VpnState.Connecting || vpn is VpnState.Connected
    val disabled = account != null && !account.enable
    val noServer = snapshot.servers.isEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        HomeHeader(hasNotices = notices.isNotEmpty(), onBell = { showNotices = true })

        if (account != null) {
            AccountCard(account)
            PlanCard(account.currentProfile)
        }

        if (disabled)
            WarningCard(stringResource(R.string.account_disabled_hint))
        else if (account?.currentProfile?.isExpired == true && account.profiles.none { it.isActive })
            WarningCard(stringResource(R.string.plan_expired_hint))

        ServersSection(
            servers = snapshot.servers,
            selectedId = selectedId,
            locked = busy,
            refreshing = sync.syncing,
            onSelect = { Repository.selectServer(it) },
            onRefresh = { Repository.refresh() },
        )

        ConnectArea(
            vpn = vpn,
            enabled = !disabled && !noServer,
            onConnect = onConnect,
            onDisconnect = onDisconnect,
        )

        if (sync.status != -1 && sync.status != ArsPandNative.OK && sync.status != ArsPandNative.ACCOUNT_DISABLED && !sync.syncing) {
            Text(
                text = stringResource(R.string.sync_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (notices.isNotEmpty())
            NoticeBanner(notice = notices.last(), onClick = { showNotices = true })

        Spacer(Modifier.height(12.dp))
    }

    if (showNotices && notices.isNotEmpty()) {
        // they are on the screen now: the server counts them
        notices.forEach { n -> Repository.noticeShown(n.id) }
        AlertDialog(
            onDismissRequest = { showNotices = false },
            title = { Text(stringResource(R.string.notices_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    notices.forEach { NoticeContent(it) }
                }
            },
            confirmButton = { TextButton(onClick = { showNotices = false }) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}

@Composable
private fun HomeHeader(hasNotices: Boolean, onBell: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AppMark(size = 48.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBell),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(R.drawable.ic_bell, tint = MaterialTheme.colorScheme.onBackground)
            if (hasNotices) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 9.dp, end = 10.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                )
            }
        }
    }
}

@Composable
private fun AccountCard(account: Account) {
    ArsCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(R.drawable.ic_person, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 28.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.username,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dot = if (account.enable) Ars.colors.success else MaterialTheme.colorScheme.error
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dot))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (account.enable) R.string.account_active else R.string.account_disabled),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = account.sharedUsers.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.shared_users),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Seconds left of a plan, from its end time when it has one (the number of the last sync gets old). */
fun secondsLeft(profile: Profile): Long {
    if (profile.expiresAt > 0)
        return (profile.expiresAt - System.currentTimeMillis() / 1000).coerceAtLeast(0)
    return profile.remainingSeconds.coerceAtLeast(0)
}

@Composable
private fun PlanCard(profile: Profile?) {
    val res = LocalContext.current.resources
    ArsCard(modifier = Modifier.fillMaxWidth()) {
        if (profile == null) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(R.drawable.ic_calendar, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 28.dp)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringResource(R.string.plan_none), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.plan_none_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@ArsCard
        }

        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(R.drawable.ic_calendar, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 30.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val timeLine = when {
                    profile.isExpired -> stringResource(R.string.plan_expired)
                    profile.isWaiting -> stringResource(R.string.plan_waiting)
                    profile.timeUnlimited -> stringResource(R.string.plan_unlimited_time)
                    else -> stringResource(R.string.plan_expires_in, Format.duration(res, secondsLeft(profile)))
                }
                Text(
                    text = timeLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (profile.isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (profile.expiresAt > 0 && !profile.isWaiting) {
                    Text(
                        text = Format.dateTime(profile.expiresAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            TrafficRing(profile, size = 92)
        }
    }
}

/** The traffic left of a plan as a ring: the number in the middle, "left" under it. */
@Composable
fun TrafficRing(profile: Profile, size: Int) {
    val limited = profile.hasTotalLimit
    val leftFraction = if (limited) 1f - profile.usedFraction else 1f
    val color = when {
        !limited -> Ars.colors.success
        leftFraction < 0.1f -> MaterialTheme.colorScheme.error
        leftFraction < 0.25f -> Ars.colors.warning
        else -> MaterialTheme.colorScheme.primary
    }
    ProgressRing(
        fraction = leftFraction,
        modifier = Modifier.size(size.dp),
        color = color,
        stroke = (size / 10).dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (limited) Format.bytes(profile.totalRemaining) else stringResource(R.string.traffic_unlimited),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.traffic_left),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WarningCard(text: String) {
    ArsCard(modifier = Modifier.fillMaxWidth(), color = Ars.colors.warning.copy(alpha = 0.12f)) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(R.drawable.ic_warning, tint = Ars.colors.warning, size = 22.dp)
            Spacer(Modifier.width(12.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ServersSection(
    servers: List<ServerEntry>,
    selectedId: Long,
    locked: Boolean,
    refreshing: Boolean,
    onSelect: (Long) -> Unit,
    onRefresh: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            AppIcon(R.drawable.ic_servers, tint = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.servers_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable(enabled = !refreshing, onClick = onRefresh),
                contentAlignment = Alignment.Center,
            ) {
                if (refreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    AppIcon(R.drawable.ic_refresh, tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        if (servers.isEmpty()) {
            Text(
                text = stringResource(R.string.servers_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        servers.forEach { server ->
            ServerRow(server = server, selected = server.id == selectedId, enabled = !locked, onClick = { onSelect(server.id) })
        }
        if (locked && servers.size > 1) {
            Text(
                text = stringResource(R.string.servers_locked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ServerRow(server: ServerEntry, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    ArsCard(
        modifier = Modifier.fillMaxWidth(),
        selected = selected,
        onClick = if (enabled) onClick else null,
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = null, enabled = enabled)
            Spacer(Modifier.width(12.dp))
            Text(
                text = server.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Text(text = Format.flag(server.country), style = MaterialTheme.typography.titleLarge)
            if (server.country.isNotEmpty()) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = server.country.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ConnectArea(vpn: VpnState, enabled: Boolean, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    val connectedSince = (vpn as? VpnState.Connected)?.sinceMillis
    val elapsed by produceState(initialValue = 0L, key1 = connectedSince) {
        while (connectedSince != null) {
            value = (System.currentTimeMillis() - connectedSince) / 1000
            delay(1000)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        when (vpn) {
            is VpnState.Connected -> {
                Button(
                    onClick = onDisconnect,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Ars.colors.success, contentColor = Ars.colors.onSuccess),
                ) {
                    Text(text = stringResource(R.string.action_disconnect), style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = stringResource(R.string.connected_for, Format.clock(elapsed)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ars.colors.success,
                )
            }
            is VpnState.Connecting -> {
                Button(
                    onClick = onDisconnect,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.width(12.dp))
                    Text(text = stringResource(R.string.connecting), style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = stringResource(R.string.tap_to_cancel),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> {
                Button(
                    onClick = onConnect,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = CircleShape,
                ) {
                    AppIcon(R.drawable.ic_bolt, tint = MaterialTheme.colorScheme.onPrimary, size = 22.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(text = stringResource(R.string.connect), style = MaterialTheme.typography.titleMedium)
                }
                if (vpn is VpnState.Failed) {
                    Text(
                        text = stringResource(failText(vpn.reason)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

private fun failText(reason: FailReason): Int = when (reason) {
    FailReason.Permission -> R.string.fail_permission
    FailReason.Engine -> R.string.fail_engine
    FailReason.Core -> R.string.fail_core
    FailReason.Account -> R.string.fail_account
    FailReason.NoServer -> R.string.fail_no_server
}

@Composable
private fun NoticeBanner(notice: Notice, onClick: () -> Unit) {
    // the first line of the message, as plain text; the whole message opens in the dialog
    val firstLine = notice.body.lineSequence().firstOrNull { it.isNotBlank() }?.replace("*", "")?.replace("`", "")?.replace("~~", "") ?: ""
    ArsCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(R.drawable.ic_bell, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 26.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (notice.title.isNotEmpty()) {
                    Text(
                        text = notice.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = firstLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppIcon(R.drawable.ic_chevron, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
