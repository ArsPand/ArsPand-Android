package io.github.crazyfull.arspand.data

import android.content.Context
import io.github.crazyfull.arspand.ArsPandNative
import io.github.crazyfull.arspand.vpn.TunnelVpnService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The account of the app: the saved sign-in, the data of the server and the timer that refreshes it (ArsPandCore's ArsPandAuth).
 * One instance for the whole process; the screens observe the flows, the VPN service reads [authHandle].
 */
object Repository : ArsPandNative.AuthListener {
    enum class Phase { Loading, NoAccount, NeedsPassword, Ready }

    enum class FailureKind { InvalidServer, InvalidCredentials, Disabled, TooManyAttempts, Network, Server, Other }

    sealed interface SignInResult {
        object Success : SignInResult
        object NeedSeller : SignInResult
        data class Failure(val kind: FailureKind, val detail: String) : SignInResult
    }

    /** What the Sessions list on the Usage screen shows. [status] is an ArsPandNative result when [error] is set. */
    data class SessionsUi(
        val items: List<SessionEntry> = emptyList(),
        val nextBefore: Long = 0L,
        val loading: Boolean = false,
        val loaded: Boolean = false,
        val error: Boolean = false,
        val status: Int = -1,
    )

    enum class PasswordOutcome { Changed, Weak, WrongSaved, TooManyAttempts, Disabled, Network, Server, Unknown, Unsupported }

    /** The last sync: [status] is an ArsPandNative result (-1 before the first). */
    data class SyncInfo(val syncing: Boolean = false, val status: Int = -1, val message: String = "", val atMillis: Long = 0L)

    /**
     * The loading page that is shown while the app starts and asks the server for the account ([Phase.Loading]).
     * [failed]: the first sync did not work ([status] says why); [hasSavedData]: the data of the last run is there and is used.
     */
    data class LoadState(val failed: Boolean = false, val hasSavedData: Boolean = false, val status: Int = -1)

    private const val STARTUP_TIMEOUT_MS = 15000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var appContext: Context
    private lateinit var store: AccountStore
    private var initialized = false
    private val shownNotices = HashSet<Long>()
    private var startupJob: Job? = null

    @Volatile
    var authHandle: Long = 0L
        private set

    private val mutablePhase = MutableStateFlow(Phase.Loading)
    private val mutableSnapshot = MutableStateFlow(VpnSnapshot.Empty)
    private val mutableSyncInfo = MutableStateFlow(SyncInfo())
    private val mutableSelected = MutableStateFlow(0L)
    private val mutableUsername = MutableStateFlow("")
    private val mutableLoad = MutableStateFlow(LoadState())
    private val mutableSeen = MutableStateFlow<Set<Long>>(emptySet())
    private val mutableSessions = MutableStateFlow(SessionsUi())
    private var sessionsJob: Job? = null

    val phase: StateFlow<Phase> = mutablePhase
    val snapshot: StateFlow<VpnSnapshot> = mutableSnapshot
    val syncInfo: StateFlow<SyncInfo> = mutableSyncInfo
    val selectedServerId: StateFlow<Long> = mutableSelected
    val username: StateFlow<String> = mutableUsername
    val loadState: StateFlow<LoadState> = mutableLoad

    /** The notices the user has already opened (saved: the red dot does not come back after a restart). */
    val seenNotices: StateFlow<Set<Long>> = mutableSeen

    /** The connection history (Usage screen). Asked for only when that screen is opened, never in the background. */
    val sessions: StateFlow<SessionsUi> = mutableSessions

    val savedServer: String get() = store.server
    val savedUsername: String get() = store.username

    @Synchronized
    fun init(context: Context) {
        if (initialized)
            return
        initialized = true
        appContext = context.applicationContext
        ArsPandNative.initLibrary()
        store = AccountStore(appContext)
        mutableUsername.value = store.username
        mutableSeen.value = store.seenNotices

        if (!store.hasAccount) {
            mutablePhase.value = Phase.NoAccount
            return
        }
        if (store.needsPassword || store.password.isEmpty()) {
            mutablePhase.value = Phase.NeedsPassword
            return
        }

        val handle = ArsPandNative.createAuth(store.server, store.username, store.password)
        if (handle == 0L) {
            // the saved address is not acceptable (should not happen): start again from the sign-in screen
            mutablePhase.value = Phase.NeedsPassword
            return
        }
        if (store.seller.isNotEmpty())
            ArsPandNative.setSeller(handle, store.seller)
        if (store.dataJson.isNotEmpty())
            ArsPandNative.restoreData(handle, store.dataJson)

        mutableSnapshot.value = readSnapshot(store.dataJson)
        mutableSelected.value = pickServer(mutableSnapshot.value, store.selectedServerId)
        // the app stays on the loading page until the first sync answers (handleSync) or the time is up
        beginStartup()
        attach(handle)
    }

    // ------------------------------------------------------------------------------------------ startup

    private fun beginStartup() {
        mutableLoad.value = LoadState(failed = false, hasSavedData = mutableSnapshot.value.account != null)
        startupJob?.cancel()
        startupJob = scope.launch {
            delay(STARTUP_TIMEOUT_MS)
            startupFailed(ArsPandNative.NETWORK_ERROR)
        }
    }

    /** The first sync worked (or the account is disabled, which is an answer too): show the app. */
    private fun startupDone() {
        startupJob?.cancel()
        mutablePhase.value = Phase.Ready
    }

    /**
     * The first sync did not work. The loading page stays and says why, with Try again, and with data from the last run also
     * Continue with saved data ([continueWithSavedData]). A later successful sync opens the app by itself.
     */
    private fun startupFailed(status: Int) {
        if (mutablePhase.value != Phase.Loading || mutableLoad.value.failed)
            return
        startupJob?.cancel()
        mutableLoad.value = LoadState(failed = true, hasSavedData = mutableLoad.value.hasSavedData, status = status)
    }

    /** The Continue button of the loading page: open the app with the data of the last run. */
    fun continueWithSavedData() {
        if (mutablePhase.value == Phase.Loading && mutableLoad.value.hasSavedData)
            startupDone()
    }

    /** The Try again button of the loading page. */
    fun retryStartup() {
        if (mutablePhase.value != Phase.Loading)
            return
        beginStartup()
        refresh()
    }

    // ------------------------------------------------------------------------------------------ sign in / out

    /**
     * Signs in (one sync, blocking: runs on the IO dispatcher). On success the account is saved and the refresh timer starts.
     * For a new password of the same account pass the saved server and user name.
     */
    suspend fun signIn(server: String, username: String, password: String, seller: String): SignInResult = withContext(Dispatchers.IO) {
        val address = server.trim()
        if (address.isEmpty() || username.isEmpty() || password.isEmpty())
            return@withContext SignInResult.Failure(FailureKind.Other, "")
        if (!ArsPandNative.isServerAcceptable(address))
            return@withContext SignInResult.Failure(FailureKind.InvalidServer, ArsPandNative.error())

        val handle = ArsPandNative.createAuth(address, username, password)
        if (handle == 0L)
            return@withContext SignInResult.Failure(FailureKind.InvalidServer, ArsPandNative.error())
        if (seller.isNotEmpty())
            ArsPandNative.setSeller(handle, seller)

        val status = ArsPandNative.authSync(handle)
        val detail = ArsPandNative.error()
        when (status) {
            ArsPandNative.OK, ArsPandNative.ACCOUNT_DISABLED -> {
                val json = ArsPandNative.dataJson(handle) ?: ""
                store.server = address
                store.username = username
                store.password = password
                store.seller = seller
                store.dataJson = json
                store.needsPassword = false
                store.disabled = status == ArsPandNative.ACCOUNT_DISABLED
                mutableUsername.value = username
                shownNotices.clear()

                val snapshot = readSnapshot(json)
                mutableSnapshot.value = snapshot
                mutableSelected.value = pickServer(snapshot, store.selectedServerId)
                replaceHandle(handle)
                mutablePhase.value = Phase.Ready
                SignInResult.Success
            }
            ArsPandNative.SELLER_REQUIRED -> {
                ArsPandNative.authDestroy(handle)
                SignInResult.NeedSeller
            }
            else -> {
                ArsPandNative.authDestroy(handle)
                val kind = when (status) {
                    ArsPandNative.INVALID_CREDENTIALS -> FailureKind.InvalidCredentials
                    ArsPandNative.TOO_MANY_ATTEMPTS -> FailureKind.TooManyAttempts
                    ArsPandNative.NETWORK_ERROR -> FailureKind.Network
                    ArsPandNative.SERVER_ERROR -> FailureKind.Server
                    else -> FailureKind.Other
                }
                SignInResult.Failure(kind, detail)
            }
        }
    }

    fun signOut() {
        TunnelVpnService.requestStop(appContext)
        val old = authHandle
        authHandle = 0L
        scope.launch(Dispatchers.IO) {
            if (old != 0L) {
                ArsPandNative.authStop(old)
                ArsPandNative.authDestroy(old)
            }
        }
        store.clear()
        sessionsJob?.cancel()
        mutableSessions.value = SessionsUi()
        mutableSeen.value = emptySet()
        mutableUsername.value = ""
        mutableSnapshot.value = VpnSnapshot.Empty
        mutableSelected.value = 0L
        mutableSyncInfo.value = SyncInfo()
        mutableLoad.value = LoadState()
        startupJob?.cancel()
        shownNotices.clear()
        mutablePhase.value = Phase.NoAccount
    }

    // ------------------------------------------------------------------------------------------ refresh

    /** Asks the timer for a sync now (app start, back to the app, the user pulled to refresh). */
    fun refresh() {
        val handle = authHandle
        if (handle == 0L)
            return
        mutableSyncInfo.value = mutableSyncInfo.value.copy(syncing = true)
        scope.launch {
            // the library may skip a request that comes too soon after the last sync and then calls nothing back
            delay(20000)
            if (mutableSyncInfo.value.syncing)
                mutableSyncInfo.value = mutableSyncInfo.value.copy(syncing = false)
        }
        scope.launch(Dispatchers.IO) {
            if (!ArsPandNative.authRequestNow(handle)) {
                // the timer is not running: one sync from this thread
                val status = ArsPandNative.authSync(handle)
                handleSync(handle, status, true, status == ArsPandNative.INVALID_CREDENTIALS, ArsPandNative.error())
            }
        }
    }

    override fun onSync(status: Int, httpStatus: Int, changed: Boolean, cleared: Boolean, message: ByteArray?) {
        handleSync(authHandle, status, changed, cleared, ArsPandNative.message(message))
    }

    private fun handleSync(handle: Long, status: Int, changed: Boolean, cleared: Boolean, message: String) {
        if (handle == 0L || handle != authHandle)
            return

        if (status == ArsPandNative.OK || status == ArsPandNative.ACCOUNT_DISABLED) {
            store.disabled = status == ArsPandNative.ACCOUNT_DISABLED
            val json = ArsPandNative.dataJson(handle)
            if (!json.isNullOrEmpty())
                store.dataJson = json
            val snapshot = readSnapshot(store.dataJson)
            mutableSnapshot.value = snapshot
            mutableSelected.value = pickServer(snapshot, mutableSelected.value)
            // suspended, or the last plan ran out with none waiting: a running tunnel must not keep trying (and asking RADIUS)
            if (store.disabled || snapshot.account?.canConnect == false)
                TunnelVpnService.requestStop(appContext)
        }

        if (cleared || status == ArsPandNative.INVALID_CREDENTIALS) {
            accountNoLongerValid(handle)
            return
        }
        mutableSyncInfo.value = SyncInfo(false, status, message, System.currentTimeMillis())

        if (mutablePhase.value == Phase.Loading) {
            if (status == ArsPandNative.OK || status == ArsPandNative.ACCOUNT_DISABLED)
                startupDone()
            else
                startupFailed(status)
        }
    }

    /** 401 on a refresh: the seller changed the password or removed the user. Keep the address and the user name, ask for a new password. */
    private fun accountNoLongerValid(handle: Long) {
        startupJob?.cancel()
        TunnelVpnService.requestStop(appContext)
        store.needsPassword = true
        store.password = ""
        store.dataJson = ""
        mutableSnapshot.value = VpnSnapshot.Empty
        mutableSelected.value = 0L
        mutableSyncInfo.value = SyncInfo(false, ArsPandNative.INVALID_CREDENTIALS, "", System.currentTimeMillis())
        mutablePhase.value = Phase.NeedsPassword
        authHandle = 0L
        // the handle must not be destroyed from its own callback
        scope.launch(Dispatchers.IO) {
            delay(200)
            ArsPandNative.authStop(handle)
            ArsPandNative.authDestroy(handle)
        }
    }

    // ------------------------------------------------------------------------------------------ servers and notices

    fun selectServer(id: Long) {
        store.selectedServerId = id
        mutableSelected.value = id
    }

    /** A notice is on the screen: the server counts it (once per app run for each notice). */
    fun noticeShown(id: Long) {
        if (id !in mutableSeen.value) {
            val seen = mutableSeen.value + id
            mutableSeen.value = seen
            store.seenNotices = seen
        }
        val handle = authHandle
        if (handle == 0L || !shownNotices.add(id))
            return
        scope.launch(Dispatchers.IO) { ArsPandNative.authMarkNoticesShown(handle, longArrayOf(id)) }
    }

    // ------------------------------------------------------------------------------------------ sessions

    private const val SESSIONS_PAGE = 30

    /** The Usage screen was opened (or the user asked again): load the first page. */
    fun openSessions() = loadSessions(first = true)

    /** The "Show more" button: the next (older) page. */
    fun moreSessions() = loadSessions(first = false)

    private fun loadSessions(first: Boolean) {
        val handle = authHandle
        val current = mutableSessions.value
        if (handle == 0L || current.loading || (!first && current.nextBefore == 0L))
            return
        val before = if (first) 0L else current.nextBefore
        mutableSessions.value = if (first) SessionsUi(loading = true) else current.copy(loading = true, error = false)
        sessionsJob = scope.launch(Dispatchers.IO) {
            val (status, answer) = ArsPandNative.sessions(handle, SESSIONS_PAGE, before)
            val page = if (status == ArsPandNative.OK) SessionsPage.parse(answer) else null
            if (handle != authHandle)
                return@launch
            if (page != null) {
                val items = if (first) page.sessions else mutableSessions.value.items + page.sessions
                mutableSessions.value = SessionsUi(items = items, nextBefore = page.nextBefore, loaded = true)
            } else {
                val old = mutableSessions.value
                mutableSessions.value = old.copy(loading = false, error = true, status = status)
                // 401: the password changed or the account is gone; a sync handles it (the same rule as a refresh)
                if (status == ArsPandNative.INVALID_CREDENTIALS)
                    refresh()
            }
        }
    }

    // ------------------------------------------------------------------------------------------ change password

    /**
     * Changes the password of the account. [current] is what the user typed: it is compared with the saved password here (the
     * saved one is what the server gets as the old password), so a typo never reaches the server. Blocking: IO dispatcher.
     * On success the new password is saved first of all and the VPN is stopped (its tunnels log in with the old one).
     */
    suspend fun changePassword(current: String, new: String): PasswordOutcome = withContext(Dispatchers.IO) {
        val handle = authHandle
        if (handle == 0L || current != store.password)
            return@withContext PasswordOutcome.WrongSaved
        val (status, answer) = ArsPandNative.changePassword(handle, new)
        when (status) {
            ArsPandNative.OK -> {
                store.password = new                    // before anything else
                store.needsPassword = false
                TunnelVpnService.requestStop(appContext)
                PasswordOutcome.Changed
            }
            ArsPandNative.BAD_REQUEST -> if (errorCodeOf(answer) == "weak_password") PasswordOutcome.Weak else PasswordOutcome.Server
            ArsPandNative.INVALID_CREDENTIALS -> {
                refresh()                               // the saved password is not valid any more: a sync asks for a new one
                PasswordOutcome.WrongSaved
            }
            ArsPandNative.TOO_MANY_ATTEMPTS -> PasswordOutcome.TooManyAttempts
            ArsPandNative.ACCOUNT_DISABLED -> PasswordOutcome.Disabled
            ArsPandNative.NETWORK_ERROR -> PasswordOutcome.Network
            ArsPandNative.PASSWORD_UNKNOWN -> PasswordOutcome.Unknown
            ArsPandNative.UNSUPPORTED -> PasswordOutcome.Unsupported
            else -> PasswordOutcome.Server
        }
    }

    // ------------------------------------------------------------------------------------------ internals

    /**
     * The saved data as the screens see it. A 403 account_disabled answer brings no new data, so the saved account still
     * says enabled: the flag of that answer overrides it.
     */
    private fun readSnapshot(json: String): VpnSnapshot {
        val snapshot = VpnSnapshot.parse(json)
        if (!store.disabled)
            return snapshot
        val account = snapshot.account ?: Account(store.username, false, 1, emptyList())
        return snapshot.copy(account = account.copy(enable = false))
    }

    private fun pickServer(snapshot: VpnSnapshot, wanted: Long): Long {
        if (snapshot.servers.any { it.id == wanted })
            return wanted
        return snapshot.servers.firstOrNull()?.id ?: 0L
    }

    private fun attach(handle: Long) {
        authHandle = handle
        ArsPandNative.authSetListener(handle, this)
        ArsPandNative.authStart(handle)
    }

    private fun replaceHandle(handle: Long) {
        val old = authHandle
        attach(handle)
        if (old != 0L) {
            ArsPandNative.authStop(old)
            ArsPandNative.authDestroy(old)
        }
    }
}
