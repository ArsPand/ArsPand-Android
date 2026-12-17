package io.github.crazyfull.arspand.data

import android.util.Base64
import org.json.JSONObject

/**
 * The import code: Base64 of a JSON object with the server, the user name and the password,
 *   {"server":"https://vpn.example.com:2053","username":"moj","password":"secret"}
 * (optionally "seller"). The key names `user` / `pass` / `url` are accepted too. A plain JSON text pasted by mistake works as well.
 */
object ImportCode {
    data class Account(val server: String, val username: String, val password: String, val seller: String)

    fun parse(input: String): Account? {
        var text = input.trim().trim('"', '\'', '`')
        if (text.isEmpty())
            return null

        val json = if (text.startsWith("{")) text else decodeBase64(text) ?: return null
        return try {
            val o = JSONObject(json)
            val server = firstString(o, "server", "url", "host", "address")
            val user = firstString(o, "username", "user", "login")
            val password = firstString(o, "password", "pass", "pwd")
            if (server.isEmpty() || user.isEmpty() || password.isEmpty())
                null
            else
                Account(server.trim(), user, password, firstString(o, "seller"))
        } catch (e: Exception) {
            null
        }
    }

    private fun firstString(o: JSONObject, vararg names: String): String {
        for (name in names) {
            val value = o.optString(name, "")
            if (value.isNotEmpty())
                return value
        }
        return ""
    }

    private fun decodeBase64(input: String): String? {
        // tolerate line breaks, spaces, the URL-safe alphabet and missing padding
        val cleaned = StringBuilder()
        for (c in input) {
            when {
                c.isWhitespace() -> {}
                c == '-' -> cleaned.append('+')
                c == '_' -> cleaned.append('/')
                else -> cleaned.append(c)
            }
        }
        while (cleaned.length % 4 != 0)
            cleaned.append('=')
        return try {
            String(Base64.decode(cleaned.toString(), Base64.DEFAULT), Charsets.UTF_8)
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
