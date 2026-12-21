package io.github.crazyfull.arspand.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.crazyfull.arspand.ArsPandNative
import io.github.crazyfull.arspand.R
import io.github.crazyfull.arspand.data.Repository
import io.github.crazyfull.arspand.data.Repository.Phase
import io.github.crazyfull.arspand.vpn.TunnelVpnService
import kotlinx.coroutines.launch

private enum class Tab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Home(R.string.tab_home, R.drawable.ic_home),
    Usage(R.string.tab_usage, R.drawable.ic_usage),
    Plans(R.string.tab_plans, R.drawable.ic_plans),
    Account(R.string.tab_account, R.drawable.ic_person),
}

/**
 * The first thing the app shows follows the state of the account: loading → the loading page; no account → add one; password
 * refused → ask again; else the main screens.
 */
@Composable
fun AppRoot() {
    val phase by Repository.phase.collectAsStateWithLifecycle()
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (phase) {
            Phase.Loading -> LoadingScreen()
            Phase.NoAccount -> AddAccountScreen(reauth = false)
            Phase.NeedsPassword -> AddAccountScreen(reauth = true)
            Phase.Ready -> MainScreen()
        }
    }
}

/** The bottom bar: the selected tab is green with a short green line at the bottom edge, the others are muted. */
@Composable
private fun ArsNavBar(selected: Int, onSelect: (Int) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
            Row(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Tab.values().forEachIndexed { index, tab ->
                    val active = index == selected
                    val color = if (active) Ars.colors.success else MaterialTheme.colorScheme.onSurfaceVariant
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(role = Role.Tab, onClick = { onSelect(index) }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AppIcon(tab.icon, tint = color)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(tab.label), style = MaterialTheme.typography.labelMedium, color = color)
                        }
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .width(44.dp)
                                    .height(3.dp)
                                    .background(Ars.colors.success, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shown from the start of the app until the server has answered the first request. If it cannot be reached the page stays
 * and says so in words (it never closes by itself): Try again, and with data from the last run also Continue with saved data.
 */
@Composable
private fun LoadingScreen() {
    val state by Repository.loadState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AppMark(size = 72.dp)
        Spacer(Modifier.height(28.dp))
        if (!state.failed) {
            CircularProgressIndicator(color = Ars.colors.success)
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.loading_account),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            AppIcon(R.drawable.ic_warning, tint = Ars.colors.warning, size = 32.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(loadErrorText(state.status)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { Repository.retryStartup() },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.medium,
            ) { Text(stringResource(R.string.action_retry), style = MaterialTheme.typography.titleMedium) }
            if (state.hasSavedData) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { Repository.continueWithSavedData() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text(stringResource(R.string.action_continue_saved), style = MaterialTheme.typography.titleMedium) }
            } else {
                TextButton(onClick = { Repository.signOut() }) { Text(stringResource(R.string.action_use_other_account)) }
            }
        }
    }
}

private fun loadErrorText(status: Int): Int = when (status) {
    ArsPandNative.NETWORK_ERROR -> R.string.error_network
    ArsPandNative.SERVER_ERROR -> R.string.error_server_side
    ArsPandNative.TOO_MANY_ATTEMPTS -> R.string.error_too_many
    else -> R.string.error_other
}

@Composable
private fun MainScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var changingPassword by rememberSaveable { mutableStateOf(false) }
    val permissionDenied = stringResource(R.string.vpn_permission_denied)

    fun startVpn() = TunnelVpnService.requestStart(context)

    val vpnPermission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK)
            startVpn()
        else
            scope.launch { snackbar.showSnackbar(permissionDenied) }
    }

    fun askVpnPermission() {
        val intent = VpnService.prepare(context)
        if (intent == null)
            startVpn()
        else
            vpnPermission.launch(intent)
    }

    // The notification of the running tunnel needs this on Android 13+; the tunnel works without it, so a "no" does not stop us.
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        askVpnPermission()
    }

    fun connect() {
        if (Build.VERSION.SDK_INT >= 33 && !hasPermission(context, Manifest.permission.POST_NOTIFICATIONS))
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else
            askVpnPermission()
    }

    // Change password is a page of its own, without the tab bar: with the keyboard open nothing may sit between the fields and the keyboard
    if (changingPassword) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding()
                .imePadding(),
        ) {
            ChangePasswordScreen(onClose = { changingPassword = false })
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            ArsNavBar(selected = tabIndex, onSelect = { tabIndex = it })
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (Tab.values()[tabIndex]) {
                Tab.Home -> HomeScreen(
                    onConnect = { connect() },
                    onDisconnect = { TunnelVpnService.requestStop(context) },
                )
                Tab.Usage -> UsageScreen()
                Tab.Plans -> PlansScreen()
                Tab.Account -> AccountScreen(onSignOut = { Repository.signOut() }, onChangePassword = { changingPassword = true })
            }
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
