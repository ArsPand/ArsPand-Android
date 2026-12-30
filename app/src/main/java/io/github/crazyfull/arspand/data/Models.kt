package io.github.crazyfull.arspand.data

import org.json.JSONArray
import org.json.JSONObject

/** One plan of the account (account.profiles[] of the server's answer). Times are Unix seconds, volumes bytes; 0 = not set / unlimited. */
data class Profile(
    val id: Long,
    val name: String,
    val status: String,             // active | waiting | expired
    val startedAt: Long,
    val expiresAt: Long,
    val endedAt: Long,
    val remainingSeconds: Long,     // -1 = time is not limited
    val validitySeconds: Long,
    val totalLimit: Long,
    val totalRemaining: Long,
    val downloadLimit: Long,
    val downloadRemaining: Long,
    val uploadLimit: Long,
    val uploadRemaining: Long,
) {
    // time over or a volume used up: over, also when a panel still says "active"
    private val isUsedUp get() = remainingSeconds == 0L || (totalLimit > 0 && totalRemaining <= 0) ||
        (downloadLimit > 0 && downloadRemaining <= 0) || (uploadLimit > 0 && uploadRemaining <= 0)
    val isActive get() = status == "active" && !isUsedUp
    val isWaiting get() = status == "waiting"
    val isExpired get() = status == "expired" || (status == "active" && isUsedUp)
    val timeUnlimited get() = remainingSeconds < 0 && !isExpired
    val hasTotalLimit get() = totalLimit > 0
    val totalUsed get() = if (totalLimit > 0) (totalLimit - totalRemaining).coerceAtLeast(0) else 0L
    val usedFraction: Float
        get() = if (totalLimit > 0) (totalUsed.toFloat() / totalLimit.toFloat()).coerceIn(0f, 1f) else 0f
}

data class Account(
    val username: String,
    val enable: Boolean,
    val sharedUsers: Int,
    val profiles: List<Profile>,
) {
    val hasActivePlan: Boolean get() = profiles.any { it.isActive }

    val hasWaitingPlan: Boolean get() = profiles.any { it.isWaiting }

    /**
     * Connecting needs an enabled account and a plan that is active, or one that waits and starts with the connection.
     * Only an account with no plan at all, or with expired plans only, cannot connect.
     */
    val canConnect: Boolean get() = enable && (hasActivePlan || hasWaitingPlan)

    /** The plan to show first: the active one, else the next that waits, else the newest. */
    val currentProfile: Profile?
        get() = profiles.firstOrNull { it.isActive } ?: profiles.firstOrNull { it.isWaiting } ?: profiles.firstOrNull()
}

/**
 * A VPN server as the user sees it. The address, port, protocol and SNI of the server entry are private to the
 * seller: they are not read here, so no screen can show them (ArsPandCore uses them itself, from its own copy).
 */
data class ServerEntry(val id: Long, val name: String, val country: String)

data class Notice(val id: Long, val title: String, val body: String, val direction: String, val endsAt: Long)

/** Everything the screens need from arspand_auth_data_json(); [raw] is the whole JSON for anything else. */
data class VpnSnapshot(
    val account: Account?,
    val servers: List<ServerEntry>,
    val notices: List<Notice>,
    val serverTime: Long,
    val refreshIntervalSeconds: Long,
    val raw: String,
) {
    companion object {
        val Empty = VpnSnapshot(null, emptyList(), emptyList(), 0L, 0L, "")

        fun parse(json: String): VpnSnapshot {
            if (json.isBlank())
                return Empty
            return try {
                val root = JSONObject(json)
                val accountJson = root.optJSONObject("account")
                val settings = root.optJSONObject("settings")
                VpnSnapshot(
                    account = accountJson?.let { parseAccount(it) },
                    servers = parseServers(root.optJSONArray("configs")),
                    notices = parseNotices(root.optJSONArray("notices")),
                    serverTime = root.optLong("serverTime", 0L),
                    refreshIntervalSeconds = settings?.optLong("refreshIntervalSeconds", 0L) ?: 0L,
                    raw = json,
                )
            } catch (e: Exception) {
                Empty
            }
        }

        private fun parseAccount(json: JSONObject): Account {
            val list = ArrayList<Profile>()
            val array = json.optJSONArray("profiles")
            if (array != null) {
                for (i in 0 until array.length()) {
                    val p = array.optJSONObject(i) ?: continue
                    val forUsers = p.optString("nameForUsers", "")
                    list.add(
                        Profile(
                            id = p.optLong("id"),
                            name = if (forUsers.isNotEmpty()) forUsers else p.optString("name", ""),
                            status = p.optString("status", ""),
                            startedAt = p.optLong("startedAt"),
                            expiresAt = p.optLong("expiresAt"),
                            endedAt = p.optLong("endedAt"),
                            remainingSeconds = p.optLong("remainingSeconds", -1L),
                            validitySeconds = p.optLong("validitySeconds"),
                            totalLimit = p.optLong("totalLimit"),
                            totalRemaining = p.optLong("totalRemaining"),
                            downloadLimit = p.optLong("downloadLimit"),
                            downloadRemaining = p.optLong("downloadRemaining"),
                            uploadLimit = p.optLong("uploadLimit"),
                            uploadRemaining = p.optLong("uploadRemaining"),
                        )
                    )
                }
            }
            return Account(
                username = json.optString("username", ""),
                enable = json.optBoolean("enable", true),
                sharedUsers = json.optInt("sharedUsers", 1),
                profiles = list,
            )
        }

        private fun parseServers(array: JSONArray?): List<ServerEntry> {
            val list = ArrayList<ServerEntry>()
            if (array == null)
                return list
            for (i in 0 until array.length()) {
                val c = array.optJSONObject(i) ?: continue
                list.add(ServerEntry(c.optLong("id"), c.optString("name", ""), c.optString("country", "")))
            }
            return list
        }

        private fun parseNotices(array: JSONArray?): List<Notice> {
            val list = ArrayList<Notice>()
            if (array == null)
                return list
            for (i in 0 until array.length()) {
                val n = array.optJSONObject(i) ?: continue
                list.add(Notice(n.optLong("id"), n.optString("title", ""), n.optString("body", ""), n.optString("direction", "auto"), n.optLong("endsAt")))
            }
            return list.sortedBy { it.id }
        }
    }
}
