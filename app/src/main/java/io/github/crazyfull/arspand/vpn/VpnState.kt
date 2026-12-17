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

/** The state of the VPN service for the screens. The service writes it, the UI observes it. */
object VpnStatus {
    private val mutableState = MutableStateFlow<VpnState>(VpnState.Disconnected)
    val state: StateFlow<VpnState> = mutableState

    internal fun set(value: VpnState) {
        mutableState.value = value
    }
}
