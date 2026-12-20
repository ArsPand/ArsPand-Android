package io.github.crazyfull.arspand.data

import android.content.res.Resources
import io.github.crazyfull.arspand.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale

object Format {
    /** 1536 -> "1.5 KB". */
    fun bytes(value: Long): String {
        if (value < 1024)
            return "$value B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var v = value.toDouble()
        var unit = -1
        while (v >= 1024.0 && unit < units.size - 1) {
            v /= 1024.0
            unit++
        }
        val digits = if (v >= 100.0) 0 else if (v >= 10.0) 1 else 2
        return String.format(Locale.getDefault(), "%.${digits}f %s", v, units[unit])
    }

    /** The largest whole unit: "25 days", "3 hours", "12 minutes". */
    fun duration(res: Resources, seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return when {
            s >= 2 * 86400 -> res.getQuantityString(R.plurals.duration_days, (s / 86400).toInt(), (s / 86400).toInt())
            s >= 3600 -> res.getQuantityString(R.plurals.duration_hours, (s / 3600).toInt(), (s / 3600).toInt())
            else -> {
                val m = maxOf(1, (s / 60).toInt())
                res.getQuantityString(R.plurals.duration_minutes, m, m)
            }
        }
    }

    /** "1:05:09" or "5:09". */
    fun clock(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, sec) else String.format(Locale.US, "%d:%02d", m, sec)
    }

    /** "00:12:34" (always hours, minutes and seconds). */
    fun clockFull(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60)
    }

    fun dateTime(unixSeconds: Long): String =
        if (unixSeconds <= 0) "-" else DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(unixSeconds * 1000))

    fun date(unixSeconds: Long): String =
        if (unixSeconds <= 0) "-" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(unixSeconds * 1000))

    /** "DE" -> the flag emoji (regional indicators); "" -> a globe. */
    fun flag(country: String): String {
        val c = country.trim().uppercase(Locale.US)
        if (c.length != 2 || c.any { it < 'A' || it > 'Z' })
            return "🌐"
        val first = 0x1F1E6 + (c[0] - 'A')
        val second = 0x1F1E6 + (c[1] - 'A')
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }
}
