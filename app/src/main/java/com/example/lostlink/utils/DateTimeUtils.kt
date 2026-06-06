package com.example.lostlink.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatTimestamp(isoString: String?): String {
    if (isoString.isNullOrBlank()) return "Baru saja"
    return try {
        val cleanIso = isoString.replace("Z", "+0000")
        val sdf = if (cleanIso.contains(".")) {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.getDefault())
        } else if (cleanIso.contains("+")) {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.getDefault())
        } else {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        }

        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val date = sdf.parse(cleanIso) ?: return "Baru saja"

        val now = Date()
        val diffMs = now.time - date.time
        val diffSec = diffMs / 1000
        val diffMin = diffSec / 60
        val diffHour = diffMin / 60
        val diffDay = diffHour / 24

        when {
            diffSec < 60 -> "Baru saja"
            diffMin < 60 -> "$diffMin menit yang lalu"
            diffHour < 24 -> "$diffHour jam yang lalu"
            diffDay < 7 -> "$diffDay hari yang lalu"
            else -> {
                val outSdf = SimpleDateFormat("d MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID"))
                outSdf.timeZone = TimeZone.getDefault()
                outSdf.format(date)
            }
        }
    } catch (e: Exception) {
        try {
            val parts = isoString.split("T")
            val datePart = parts[0]
            val timePart = parts[1].substring(0, 5)
            "$datePart • $timePart"
        } catch (ex: Exception) {
            "Baru saja"
        }
    }
}