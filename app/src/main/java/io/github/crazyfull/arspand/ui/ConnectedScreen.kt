package io.github.crazyfull.arspand.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.Format
import io.github.crazyfull.arspand.data.Repository
import io.github.crazyfull.arspand.vpn.VpnState
import io.github.crazyfull.arspand.vpn.VpnStatus
import kotlinx.coroutines.delay

/**
 * Home while the VPN is connected: the green shield, the server, the account, the time and the traffic of this connection.
 * The Disconnect button stays at the bottom. Only the name and the flag of the server are shown, never its address.
 */
@Composable
fun ConnectedScreen(onDisconnect: () -> Unit) {
    val snapshot by Repository.snapshot.collectAsStateWithLifecycle()
    val selectedId by Repository.selectedServerId.collectAsStateWithLifecycle()
    val vpn by VpnStatus.state.collectAsStateWithLifecycle()
    val traffic by VpnStatus.traffic.collectAsStateWithLifecycle()
    val compact = isCompactHeight()

    val server = snapshot.servers.firstOrNull { it.id == selectedId }
    val username = snapshot.account?.username ?: ""

    val connectedSince = (vpn as? VpnState.Connected)?.sinceMillis
    val elapsed by produceState(initialValue = 0L, key1 = connectedSince) {
        while (connectedSince != null) {
            value = (System.currentTimeMillis() - connectedSince) / 1000
            delay(1000)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 22.dp),
        ) {
            Spacer(Modifier.height(if (compact) 4.dp else 20.dp))
            ConnectedBadge(size = if (compact) 150.dp else 200.dp)
            Text(
                text = stringResource(R.string.connected),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Ars.colors.success,
            )

            ArsCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    InfoRow(R.drawable.ic_globe, stringResource(R.string.connection_server)) {
                        Text(
                            text = server?.name ?: "",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (server != null) {
                            Spacer(Modifier.width(8.dp))
                            ServerFlag(server.country)
                        }
                    }
                    InfoRow(R.drawable.ic_person, stringResource(R.string.account_title)) {
                        Text(
                            text = username,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    InfoRow(R.drawable.ic_clock, stringResource(R.string.connection_duration)) {
                        Text(
                            text = Format.clockFull(elapsed),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )

                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 10.dp)) {
                        TrafficCell(
                            icon = R.drawable.ic_arrow_down,
                            tint = Ars.colors.success,
                            label = stringResource(R.string.traffic_downloaded),
                            value = Format.bytes(traffic.downloaded),
                            modifier = Modifier.weight(1f),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant),
                        )
                        TrafficCell(
                            icon = R.drawable.ic_arrow_up,
                            tint = Ars.colors.upload,
                            label = stringResource(R.string.traffic_uploaded),
                            value = Format.bytes(traffic.uploaded),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        Box(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) {
            Button(
                onClick = onDisconnect,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = Ars.colors.danger, contentColor = Ars.colors.onDanger),
            ) {
                AppIcon(R.drawable.ic_stop, tint = Ars.colors.onDanger, size = 22.dp)
                Spacer(Modifier.width(12.dp))
                Text(text = stringResource(R.string.action_disconnect), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** The big green shield: a glow, a ring and the shield with a check mark. */
@Composable
private fun ConnectedBadge(size: Dp) {
    val green = Ars.colors.success
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val half = this.size.minDimension / 2f
            drawCircle(color = green.copy(alpha = 0.07f), radius = half)
            drawCircle(color = green.copy(alpha = 0.16f), radius = half - 2.dp.toPx(), style = Stroke(width = 1.dp.toPx()))
            val ring = half * 0.68f
            drawCircle(color = green.copy(alpha = 0.16f), radius = ring)
            drawCircle(color = green, radius = ring, style = Stroke(width = 5.dp.toPx()))
        }
        AppIcon(R.drawable.ic_shield_check, tint = green, size = size * 0.36f)
    }
}

/** One line of the card: icon, label at the start, the value (any content) at the end. */
@Composable
private fun InfoRow(@DrawableRes icon: Int, label: String, value: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(icon, tint = MaterialTheme.colorScheme.onSurfaceVariant, size = 26.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
        )
        Spacer(Modifier.width(8.dp))
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) { value() }
    }
}

@Composable
private fun TrafficCell(@DrawableRes icon: Int, tint: Color, label: String, value: String, modifier: Modifier) {
    Row(modifier = modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.width(4.dp))
        AppIcon(icon, tint = tint, size = 28.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
