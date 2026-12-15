package com.motorcycletracker.domain.format

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object AppFormatters {
    private val indonesianLocale = Locale.forLanguageTag("id-ID")

    fun formatRupiah(amountIdr: Long): String =
        "Rp ${NumberFormat.getNumberInstance(indonesianLocale).format(amountIdr)}"

    fun formatDate(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        formatDate(Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate(), zoneId)

    fun formatDate(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val locale = Locale.getDefault()
        val pattern = if (locale.language.lowercase(Locale.ROOT) == "id") "d MMM yyyy" else "yyyy-MM-dd"
        return date.format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun formatDateTime(
        epochMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val locale = Locale.getDefault()
        val pattern = if (locale.language.lowercase(Locale.ROOT) == "id") "d MMM yyyy, HH:mm" else "yyyy-MM-dd HH:mm"
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId)
            .format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}
