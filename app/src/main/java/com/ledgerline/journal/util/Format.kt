package com.ledgerline.journal.util

import java.util.Locale
import kotlin.math.abs

/** Number formatting. Locale-stable (US grouping) so amounts never jitter between devices. */
object Format {

    private val symbols = mapOf(
        "USD" to "$", "USDT" to "$", "EUR" to "€", "GBP" to "£", "ETB" to "Br",
        "KES" to "KSh ", "NGN" to "₦", "ZAR" to "R", "INR" to "₹", "CAD" to "CA$",
        "AUD" to "A$", "JPY" to "¥", "CHF" to "CHF ", "CNY" to "¥", "TRY" to "₺",
    )

    fun symbol(code: String): String {
        val key = code.trim().uppercase()
        return symbols[key] ?: "$key "
    }

    fun grouped(value: Double, decimals: Int = 2): String =
        String.format(Locale.US, "%,.${decimals}f", value)

    /** "1,234.50" with the currency symbol and no sign. */
    fun money(value: Double, code: String = "USD", decimals: Int = 2): String =
        symbol(code) + grouped(value, decimals)

    /** "+$1,234.50" / "−$120.00" — the typographic minus reads better in dense tables. */
    fun moneySigned(value: Double, code: String = "USD", decimals: Int = 2): String {
        val sign = when {
            value > 0.005 -> "+"
            value < -0.005 -> "−"
            else -> ""
        }
        return sign + symbol(code) + grouped(abs(value), decimals)
    }

    /** Compact money for tight spaces: "+$12.4K". */
    fun compact(value: Double, code: String = "USD", signed: Boolean = true): String {
        val sign = when {
            signed && value > 0.005 -> "+"
            value < -0.005 -> "−"
            else -> ""
        }
        val a = abs(value)
        val body = when {
            a >= 1_000_000_000 -> trimZero(a / 1_000_000_000.0) + "B"
            a >= 1_000_000 -> trimZero(a / 1_000_000.0) + "M"
            a >= 10_000 -> trimZero(a / 1_000.0) + "K"
            else -> grouped(a, 2)
        }
        return sign + symbol(code) + body
    }

    private fun trimZero(v: Double): String {
        val s = String.format(Locale.US, "%.1f", v)
        return if (s.endsWith(".0")) s.dropLast(2) else s
    }

    /** Instrument price — precision scales with magnitude, trailing zeros trimmed. */
    fun price(value: Double): String {
        if (value == 0.0) return "0"
        val a = abs(value)
        val decimals = when {
            a >= 1_000 -> 2
            a >= 1 -> 3
            a >= 0.01 -> 5
            else -> 7
        }
        return String.format(Locale.US, "%,.${decimals}f", value).trimEnd('0').trimEnd('.')
    }

    /** Position size — whole numbers stay whole. */
    fun quantity(value: Double): String {
        if (value == value.toLong().toDouble()) return value.toLong().toString()
        return String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')
    }

    fun percent(value: Double, decimals: Int = 1): String =
        String.format(Locale.US, "%,.${decimals}f", value) + "%"

    fun percentOf(part: Int, total: Int): String =
        if (total == 0) "—" else percent(part * 100.0 / total)

    /** R-multiple: "+2.40R", "−1.00R", "∞R". */
    fun r(value: Double?): String = when {
        value == null || value.isNaN() -> "—"
        value == Double.POSITIVE_INFINITY -> "∞R"
        value == Double.NEGATIVE_INFINITY -> "−∞R"
        value > 0 -> "+" + String.format(Locale.US, "%.2f", value) + "R"
        else -> "−" + String.format(Locale.US, "%.2f", abs(value)) + "R"
    }

    /** Plain ratio such as profit factor: "2.31" or "∞". */
    fun ratio(value: Double?): String = when {
        value == null || value.isNaN() -> "—"
        value == Double.POSITIVE_INFINITY -> "∞"
        else -> String.format(Locale.US, "%.2f", value)
    }

    /** Signed short number with no currency symbol, for tight spots: "+1.2K", "−45". */
    fun shortSigned(value: Double): String {
        val sign = when {
            value > 0.005 -> "+"
            value < -0.005 -> "−"
            else -> ""
        }
        val a = abs(value)
        val body = when {
            a >= 1_000_000 -> trimZero(a / 1_000_000.0) + "M"
            a >= 1_000 -> trimZero(a / 1_000.0) + "K"
            else -> a.toLong().toString()
        }
        return sign + body
    }

    fun count(n: Int, singular: String = "trade", plural: String = "trades"): String =
        if (n == 1) "1 $singular" else "$n $plural"

    /** "2h 15m" style short duration, or "—" when unknown. */
    fun duration(millis: Long?): String = TimeUtils.formatDuration(millis)
}
