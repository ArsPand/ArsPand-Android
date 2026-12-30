package io.github.crazyfull.arspand.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.crazyfull.arspand.ArsPandNative
import io.github.crazyfull.arspand.AppInfo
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
 * Home. While the VPN is connected it is the connected page ([ConnectedScreen]); otherwise it is the page with the messages,
 * the account, the plan, the servers to choose from and the Connect button, which stays at the bottom of the screen.
 * The address, port, protocol and SNI of the servers are private to the seller and are never shown here (see ServerEntry).
 */
@Composable
fun HomeScreen(onConnect: () -> Unit, onDisconnect: () -> Unit) {
    val vpn by VpnStatus.state.collectAsStateWithLifecycle()
    if (vpn is VpnState.Connected)
        ConnectedScreen(onDisconnect = onDisconnect)
    else
        IdleHome(vpn = vpn, onConnect = onConnect, onDisconnect = onDisconnect)
}

@Composable
private fun IdleHome(vpn: VpnState, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    val snapshot by Repository.snapshot.collectAsStateWithLifecycle()
    val selectedId by Repository.selectedServerId.collectAsStateWithLifecycle()
    val sync by Repository.syncInfo.collectAsStateWithLifecycle()
    val seen by Repository.seenNotices.collectAsStateWithLifecycle()
    val compact = isCompactHeight()
    val gap = if (compact) 12.dp else 16.dp

    val account = snapshot.account
    val now = System.currentTimeMillis() / 1000
    val clockNow = if (snapshot.serverTime > 0) maxOf(snapshot.serverTime, now) else now
    val notices = snapshot.notices.filter { it.endsAt == 0L || it.endsAt > clockNow }
    var showNotices by remember { mutableStateOf(false) }

    val busy = vpn is VpnState.Connecting
    val disabled = account != null && !account.enable
    val planExpired = account != null && account.enable && account.currentProfile?.isExpired == true && !account.hasActivePlan
    val noServer = snapshot.servers.isEmpty()
    // no connecting without an active plan (and an enabled account)
    val canConnect = account?.canConnect == true && !noServer

    // suspended or no usable plan: the seller is probably changing that in the panel; look again from time to time
    val waitingForPlan = account != null && !account.canConnect
    LaunchedEffect(waitingForPlan) {
        while (waitingForPlan) {
            delay(30000)
            Repository.refresh()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Spacer(Modifier.height(4.dp))
            HomeHeader(hasUnread = notices.any { it.id !in seen }, compact = compact, onBell = { showNotices = true })

            // the messages of the provider come first: they are what the user must not miss
            if (notices.isNotEmpty())
                NoticeBanner(notice = notices.last(), onClick = { showNotices = true })

            if (account != null) {
                AccountCard(account)
                PlanCard(account.currentProfile, startsOnConnect = !account.hasActivePlan, compact = compact)
            }

            if (disabled)
                WarningCard(stringResource(R.string.account_disabled_hint))
            else if (planExpired)
                WarningCard(stringResource(R.string.plan_expired_hint))

            ServersSection(
                servers = snapshot.servers,
                selectedId = selectedId,
                locked = busy,
                refreshing = sync.syncing,
                compact = compact,
                onSelect = { Repository.selectServer(it) },
                onRefresh = { Repository.refresh() },
            )

            if (sync.status != -1 && sync.status != ArsPandNative.OK && sync.status != ArsPandNative.ACCOUNT_DISABLED && !sync.syncing) {
                Text(
                    text = stringResource(R.string.sync_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        // the button never scrolls away: it is reachable on the smallest screens too
        Box(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
            ConnectArea(vpn = vpn, enabled = canConnect, onConnect = onConnect, onDisconnect = onDisconnect)
        }
    }

    if (showNotices && notices.isNotEmpty()) {
        // they are on the screen now: they count as read (the red dot goes away for good) and the server counts them
        LaunchedEffect(notices) { notices.forEach { n -> Repository.noticeShown(n.id) } }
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
private fun HomeHeader(hasUnread: Boolean, compact: Boolean, onBell: () -> Unit) {
    var showSettings by remember { mutableStateOf(false) }
    if (showSettings)
        SettingsDialog(onDismiss = { showSettings = false })

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AppMark(size = if (compact) 40.dp else 48.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = AppInfo.versionName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = { showSettings = true }),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(R.drawable.ic_settings, tint = MaterialTheme.colorScheme.onBackground)
        }
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onBell),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(R.drawable.ic_bell, tint = MaterialTheme.colorScheme.onBackground)
            if (hasUnread) {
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

/** Settings: the versions and the diagnostic log (for support). More settings can be added here later. */
@Composable
private fun SettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val logCopied = stringResource(R.string.log_copied)
    val coreVersion = remember { ArsPandNative.coreVersion() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column {
                    Text(stringResource(R.string.settings_app_version), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(AppInfo.versionName, style = MaterialTheme.typography.bodyLarge)
                }
                if (coreVersion.isNotEmpty()) {
                    Column {
                        Text(stringResource(R.string.settings_core_version), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(coreVersion, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(ArsPandNative.log()))
                        Toast.makeText(context, logCopied, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text(stringResource(R.string.settings_copy_logs)) }
                Text(
                    stringResource(R.string.settings_copy_logs_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
    )
}

@Composable
private fun AccountCard(account: Account) {
    val status = accountStatus(account)
    val narrow = LocalConfiguration.current.screenWidthDp < 400
    // the state under the name and the "Shared users" words are the same size (smaller on narrow phones)
    val smallText = if (narrow) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    ArsCard(modifier = Modifier.fillMaxWidth(), color = Ars.colors.accountCard) {
        Row(
            modifier = Modifier.padding(horizontal = if (narrow) 12.dp else 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(if (narrow) 46.dp else 56.dp).clip(CircleShape).background(Ars.colors.avatar),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(R.drawable.ic_person, tint = Ars.colors.success, size = if (narrow) 26.dp else 30.dp)
            }
            Spacer(Modifier.width(if (narrow) 10.dp else 14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.username,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(status.color))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(status.label),
                        style = smallText,
                        color = status.color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(if (narrow) 8.dp else 12.dp))
            Box(modifier = Modifier.width(1.dp).height(40.dp).background(MaterialTheme.colorScheme.outline))
            Spacer(Modifier.width(if (narrow) 10.dp else 14.dp))
            if (narrow) {
                // icon + number, the words under them
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(R.drawable.ic_people, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 22.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = account.sharedUsers.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.shared_users),
                        style = smallText,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            } else {
                AppIcon(R.drawable.ic_people, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 26.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${account.sharedUsers} " + stringResource(R.string.shared_users),
                    style = smallText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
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
private fun PlanCard(profile: Profile?, startsOnConnect: Boolean, compact: Boolean) {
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
                    profile.isWaiting && startsOnConnect -> stringResource(R.string.plan_starts_on_connect)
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
            TrafficRing(profile, size = if (compact) 64 else 72)
        }
    }
}

/** The traffic left of a plan as a ring: the number in the middle, "left" under it. */
@Composable
fun TrafficRing(profile: Profile, size: Int) {
    val limited = profile.hasTotalLimit
    val leftFraction = if (limited) 1f - profile.usedFraction else 1f
    val color = when {
        profile.isExpired -> MaterialTheme.colorScheme.error
        !limited -> Ars.colors.success
        leftFraction < 0.1f -> MaterialTheme.colorScheme.error
        leftFraction < 0.25f -> Ars.colors.warning
        else -> Ars.colors.success
    }
    val small = size < 100       // Home: a small ring with small numbers; Usage: the big one
    ProgressRing(
        fraction = leftFraction,
        modifier = Modifier.size(size.dp),
        color = color,
        track = Ars.colors.ringTrack,
        stroke = (size / 16).dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (limited) Format.bytes(profile.totalRemaining.coerceAtLeast(0)) else stringResource(R.string.traffic_unlimited),
                style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.traffic_left),
                style = MaterialTheme.typography.labelSmall,
                color = color,      // green like the ring (amber / red when the traffic is nearly gone)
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
    compact: Boolean,
    onSelect: (Long) -> Unit,
    onRefresh: () -> Unit,
) {
    // one card: a small "Server" title with the refresh icon, then the rows between thin lines (like the design)
    ArsCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().height(44.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.connection_server),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable(enabled = !refreshing, onClick = onRefresh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Ars.colors.success)
                    } else {
                        AppIcon(R.drawable.ic_refresh, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 20.dp)
                    }
                }
            }
            if (servers.isEmpty()) {
                Divider()
                Text(
                    text = stringResource(R.string.servers_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            servers.forEach { server ->
                Divider()
                ServerRow(server = server, selected = server.id == selectedId, enabled = !locked, compact = compact, onClick = { onSelect(server.id) })
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
}

/**
 * A server row: no background and no border of its own. The selected one has a green bar on the card's edge and a green check
 * at the end; the flag (or a globe when the server has no country) is always there. Lower than the Connect button (56 dp).
 */
@Composable
private fun ServerRow(server: ServerEntry, selected: Boolean, enabled: Boolean, compact: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 42.dp else 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            // locked while connecting: faded, so that it does not look as if another server could be chosen
            .alpha(if (enabled) 1f else if (selected) 0.6f else 0.35f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(3.dp).fillMaxHeight().background(if (selected) Ars.colors.success else Color.Transparent))
        Spacer(Modifier.width(13.dp))
        Text(
            text = server.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        ServerFlag(server.country)
        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            if (selected)
                AppIcon(R.drawable.ic_check, tint = Ars.colors.success, size = 22.dp)
        }
    }
}

@Composable
private fun ConnectArea(vpn: VpnState, enabled: Boolean, onConnect: () -> Unit, onDisconnect: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (vpn is VpnState.Connecting) {
            // The core retries by itself; it says when the next try is (milliseconds, as of the last second).
            val retryMs by VpnStatus.nextRetryMs.collectAsStateWithLifecycle()
            // Connecting: an outlined green button (a tap cancels). It must not look like the selected server row or a disabled button.
            Button(
                onClick = onDisconnect,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Ars.colors.success),
                border = BorderStroke(1.5.dp, Ars.colors.success),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = Ars.colors.success)
                Spacer(Modifier.width(12.dp))
                Text(text = stringResource(R.string.connecting), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                // under the button: when the core will try again (or that it is trying right now)
                text = if (retryMs > 0) stringResource(R.string.connecting_next_try, (retryMs + 999) / 1000) else stringResource(R.string.connecting_trying),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Button(
                onClick = onConnect,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Ars.colors.connect,
                    contentColor = Ars.colors.onConnect,
                    // disabled: plain grey without any green, so it cannot be taken for the button that works
                    disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                ),
            ) {
                AppIcon(R.drawable.ic_bolt, tint = LocalContentColor.current, size = 22.dp)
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
