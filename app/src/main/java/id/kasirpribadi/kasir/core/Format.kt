package id.kasirpribadi.kasir.core

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToLong

object Fmt {
    private val localeId = Locale("id", "ID")
    private val currencyFmt = NumberFormat.getCurrencyInstance(localeId).apply {
        maximumFractionDigits = 0
    }

    fun money(v: Double): String {
        val rounded = v.roundToLong()
        return currencyFmt.format(rounded).replace("Rp", "Rp ").replace("Rp  ", "Rp ")
    }

    fun shortMoney(v: Double): String = when {
        v >= 1_000_000 -> {
            val jt = String.format(localeId, "%.1f", v / 1_000_000.0).replace(",0", "")
            "$jt jt"
        }
        v >= 1_000 -> "${(v / 1_000.0).roundToLong()} rb"
        v > 0 -> v.roundToLong().toString()
        else -> ""
    }

    fun qty(v: Double): String {
        return if (v % 1.0 == 0.0) v.toLong().toString() else String.format(localeId, "%.2f", v)
    }

    private fun parseIso(iso: String?): Date? {
        if (iso.isNullOrBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (p in patterns) {
            try {
                val sdf = SimpleDateFormat(p, Locale.US)
                if (p.endsWith("'Z'")) sdf.timeZone = TimeZone.getTimeZone("UTC")
                return sdf.parse(iso)
            } catch (_: Exception) {}
        }
        return null
    }

    fun dateTime(iso: String?): String {
        val d = parseIso(iso) ?: return iso ?: "-"
        return SimpleDateFormat("d MMM yyyy, HH.mm", localeId).format(d)
    }

    fun dayTitle(date: Date = Date()): String {
        return SimpleDateFormat("EEEE, d MMMM yyyy", localeId).format(date)
    }

    fun chartDay(day: String): Pair<String, String> {
        val d = parseIso(day) ?: return "" to day.takeLast(2)
        val wd = SimpleDateFormat("EEE", localeId).format(d)
        val num = SimpleDateFormat("d", localeId).format(d)
        return wd to num
    }
}
