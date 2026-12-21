package io.github.crazyfull.arspand.data

import android.content.res.Resources
import io.github.crazyfull.arspand.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Format {
    /** "512 B", "1 GB", "1.5 GB", "12.34 GB": at most 2 decimals, never a trailing zero. */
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
        var number = String.format(Locale.US, "%.${digits}f", v)
        if (number.contains('.'))
            number = number.trimEnd('0').trimEnd('.')
        return "$number ${units[unit]}"
    }

    /**
     * The two largest non-zero units: "2 days 11 hours", "1 day", "5 hours 3 minutes", "12 minutes". A unit that is 0 is left out;
     * under a minute is "1 minute".
     */
    fun duration(res: Resources, seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val days = (s / 86400).toInt()
        val hours = ((s % 86400) / 3600).toInt()
        val minutes = ((s % 3600) / 60).toInt()
        val parts = ArrayList<String>()
        fun add(plural: Int, n: Int) { parts.add(res.getQuantityString(plural, n, n)) }
        when {
            days > 0 -> { add(R.plurals.duration_days, days); if (hours > 0) add(R.plurals.duration_hours, hours) }
            hours > 0 -> { add(R.plurals.duration_hours, hours); if (minutes > 0) add(R.plurals.duration_minutes, minutes) }
            else -> add(R.plurals.duration_minutes, maxOf(1, minutes))
        }
        return parts.joinToString(" ")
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

    // Every date in the app is year-month-day with Latin digits, whatever the language: 2026-12-21
    private val dateFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dateTimeFormat get() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    /** "2026-12-21 08:45" (the time of the phone). */
    fun dateTime(unixSeconds: Long): String =
        if (unixSeconds <= 0) "-" else dateTimeFormat.format(Date(unixSeconds * 1000))

    /** "2026-12-21". */
    fun date(unixSeconds: Long): String =
        if (unixSeconds <= 0) "-" else dateFormat.format(Date(unixSeconds * 1000))

    /** true when [country] is a two-letter code that has a flag; otherwise the UI draws a globe. */
    fun hasFlag(country: String): Boolean {
        val c = country.trim()
        return c.length == 2 && c.all { it in 'A'..'Z' || it in 'a'..'z' }
    }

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
