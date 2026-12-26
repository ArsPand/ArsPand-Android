package io.github.crazyfull.arspand.data

import android.content.Context
import android.content.SharedPreferences

/**
 * The saved account: server address, user name and password, the seller (when the server asked for it), the last data of the
 * server (so the app opens with the servers and the plan before the first sync) and the server the user picked.
 * Stored in the app's private preferences (the app has allowBackup off).
 */
class AccountStore(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("account", Context.MODE_PRIVATE)

    var server: String
        get() = prefs.getString("server", "") ?: ""
        set(value) { prefs.edit().putString("server", value).apply() }

    var username: String
        get() = prefs.getString("username", "") ?: ""
        set(value) { prefs.edit().putString("username", value).apply() }

    var password: String
        get() = prefs.getString("password", "") ?: ""
        set(value) { prefs.edit().putString("password", value).apply() }

    var seller: String
        get() = prefs.getString("seller", "") ?: ""
        set(value) { prefs.edit().putString("seller", value).apply() }

    var dataJson: String
        get() = prefs.getString("data", "") ?: ""
        set(value) { prefs.edit().putString("data", value).apply() }

    var selectedServerId: Long
        get() = prefs.getLong("selectedServer", 0L)
        set(value) { prefs.edit().putLong("selectedServer", value).apply() }

    /** The seller switched the account off (403 account_disabled): the saved data still says enabled. */
    var disabled: Boolean
        get() = prefs.getBoolean("disabled", false)
        set(value) { prefs.edit().putBoolean("disabled", value).apply() }

    /** The server said the password is no longer valid: keep the address and the user name, ask for a new password. */
    var needsPassword: Boolean
        get() = prefs.getBoolean("needsPassword", false)
        set(value) { prefs.edit().putBoolean("needsPassword", value).apply() }

    /** The ids of the notices the user has opened (the red dot of the bell is for the others). */
    var seenNotices: Set<Long>
        get() = (prefs.getString("seenNotices", "") ?: "").split(',').mapNotNull { it.toLongOrNull() }.toSet()
        set(value) { prefs.edit().putString("seenNotices", value.joinToString(",")).apply() }

    val hasAccount: Boolean get() = server.isNotEmpty() && username.isNotEmpty()

    /** Sign out: everything goes but the server address, which stays filled in on the sign-in screen. */
    fun clear() {
        val address = server
        prefs.edit().clear().putString("server", address).apply()
    }
}
