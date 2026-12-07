package com.rompicker.glass.util

import android.content.Context
import com.rompicker.glass.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Long.relativeTime(context: Context): String {
    if (this <= 0L) return AppLocale.string(context, R.string.time_never)
    val diff = System.currentTimeMillis() - this
    if (diff < 60_000) return AppLocale.string(context, R.string.time_now)
    val minutes = diff / 60_000
    if (minutes < 60) return AppLocale.string(context, R.string.time_minutes, minutes)
    val hours = minutes / 60
    if (hours < 24) return AppLocale.string(context, R.string.time_hours, hours)
    val days = hours / 24
    if (days < 7) return AppLocale.string(context, R.string.time_days, days)
    return shortDate(context)
}

fun Long.shortDate(context: Context): String {
    val locale = Locale.getDefault()
    val zoned = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault())
    val date = zoned.toLocalDate()
    val today = LocalDate.now()
    return when {
        date == today -> zoned.format(DateTimeFormatter.ofPattern("HH:mm", locale))
        date == today.minusDays(1) -> AppLocale.string(context, R.string.date_yesterday)
        date.year == today.year -> date.format(DateTimeFormatter.ofPattern("d MMM", locale))
        else -> date.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
    }
}

fun Long.fullDate(context: Context): String {
    if (this <= 0L) return AppLocale.string(context, R.string.date_unknown)
    val locale = Locale.getDefault()
    val zoned = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault())
    return zoned.format(DateTimeFormatter.ofPattern("d MMMM yyyy · HH:mm", locale))
}

fun formatBytes(bytes: Long): String {
    val locale = Locale.getDefault()
    if (bytes <= 0) return String.format(locale, "0 MB")
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1 -> String.format(locale, "%.2f GB", gb)
        mb >= 1 -> String.format(locale, "%.1f MB", mb)
        else -> String.format(locale, "%.0f KB", kb)
    }
}

fun formatCount(value: Int): String = when {
    value >= 1000 -> String.format(Locale.getDefault(), "%.1fK", value / 1000f)
    else -> value.toString()
}
