package io.github.crazyfull.arspand.vpn

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Why a connection ended without the user asking for it. */
enum class FailReason { Permission, Engine, Core, Account, NoServer }

sealed interface VpnState {
    object Disconnected : VpnState
    object Connecting : VpnState
    data class Connected(val sinceMillis: Long) : VpnState
    data class Failed(val reason: FailReason) : VpnState
}

/** The payload of the current connection in bytes (all tunnels together, since it started); zeros when not connected. */
data class TrafficStats(val uploaded: Long = 0L, val downloaded: Long = 0L)

/** The state of the VPN service for the screens. The service writes it, the UI observes it. */
object VpnStatus {
    private val mutableState = MutableStateFlow<VpnState>(VpnState.Disconnected)
    private val mutableTraffic = MutableStateFlow(TrafficStats())
    val state: StateFlow<VpnState> = mutableState
    val traffic: StateFlow<TrafficStats> = mutableTraffic

    private val mutableRetry = MutableStateFlow(-1)

    /** While connecting: milliseconds until the core's next try (as of the last poll); -1 when none is waiting. */
    val nextRetryMs: StateFlow<Int> = mutableRetry

    internal fun set(value: VpnState) {
        mutableState.value = value
    }

    internal fun setNextRetry(ms: Int) {
        mutableRetry.value = ms
    }

    internal fun setTraffic(value: TrafficStats) {
        mutableTraffic.value = value
    }
}
