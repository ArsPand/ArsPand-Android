package io.github.crazyfull.arspand.data

import org.json.JSONObject

/** One connection of the user (a RADIUS session) from the `sessions` API. Bytes are from the user's point of view. */
data class SessionEntry(
    val id: Long,
    val active: Boolean,
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val framedIp: String,
    val downloadBytes: Long,
    val uploadBytes: Long,
    val terminateCause: String,
)

/** A page of the history. [nextBefore] is 0 on the last page, else the value to ask for the next (older) page. */
data class SessionsPage(val sessions: List<SessionEntry>, val nextBefore: Long) {
    companion object {
        /** Parses the whole answer ({"ok":true,"data":{...}}); null when it is not one. */
        fun parse(answer: String?): SessionsPage? {
            if (answer.isNullOrBlank())
                return null
            return try {
                val root = JSONObject(answer)
                if (!root.optBoolean("ok", false))
                    return null
                val data = root.optJSONObject("data") ?: return null
                val array = data.optJSONArray("sessions")
                val list = ArrayList<SessionEntry>()
                if (array != null) {
                    for (i in 0 until array.length()) {
                        val s = array.optJSONObject(i) ?: continue
                        list.add(
                            SessionEntry(
                                id = s.optLong("id"),
                                active = s.optBoolean("active", false),
                                startedAt = s.optLong("startedAt"),
                                endedAt = s.optLong("endedAt"),
                                durationSeconds = s.optLong("durationSeconds"),
                                framedIp = s.optString("framedIp", ""),
                                downloadBytes = s.optLong("downloadBytes"),
                                uploadBytes = s.optLong("uploadBytes"),
                                terminateCause = s.optString("terminateCause", ""),
                            )
                        )
                    }
                }
                SessionsPage(list, data.optLong("nextBefore", 0L))
            } catch (e: Exception) {
                null
            }
        }
    }
}

/** The `code` of an error answer ("weak_password", ...), "" when there is none. */
fun errorCodeOf(answer: String?): String =
    try { if (answer.isNullOrBlank()) "" else JSONObject(answer).optString("code", "") } catch (e: Exception) { "" }
