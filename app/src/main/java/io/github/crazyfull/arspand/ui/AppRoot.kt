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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

/**
 * Shown from the start of the app until the server has answered the first request. If it cannot be reached the page says so
 * in words; with the data of the last run the app then opens with that data, without it the page offers Try again.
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
            Spacer(Modifier.height(8.dp))
            if (state.hasSavedData) {
                Text(
                    text = stringResource(R.string.loading_using_saved),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { Repository.retryStartup() },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = MaterialTheme.shapes.medium,
                ) { Text(stringResource(R.string.action_retry), style = MaterialTheme.typography.titleMedium) }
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                Tab.values().forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = tabIndex == index,
                        onClick = { tabIndex = index },
                        icon = { AppIcon(tab.icon, tint = MaterialTheme.colorScheme.onSurface) },
                        label = { Text(stringResource(tab.label)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSurface,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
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
                Tab.Account -> AccountScreen(onSignOut = { Repository.signOut() })
            }
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
