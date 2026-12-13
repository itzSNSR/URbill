package com.snsr.urbill.screens

import com.snsr.urbill.model.Currency
import com.snsr.urbill.model.Money
import com.snsr.urbill.model.Moneys
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Show a number without a trailing .0 and with at most 3 decimals. */
fun trimNum(v: Double): String {
    val r = Math.round(v * 1000.0) / 1000.0
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString()
}

fun trimNum(v: Int): String = v.toString()

/** Keep only digits and one decimal point. */
fun filterNumber(raw: String): String {
    val cleaned = raw.replace(',', '.').replace('٫', '.').mapNotNull {
        if (it == '.') it else it.digitToIntOrNull()?.digitToChar()
    }.joinToString("")
    val firstDot = cleaned.indexOf('.')
    if (firstDot < 0) return cleaned.take(12)
    val before = cleaned.substring(0, firstDot)
    val after = cleaned.substring(firstDot + 1).replace(".", "")
    return "$before.${after.take(4)}".take(17)
}

fun initialsOf(name: String): String =
    name.filter { it.isLetter() }.take(2).uppercase().ifEmpty { name.take(1).uppercase() }

fun todayLongDate(): String =
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US).format(Date())

/**
 * Compact stat figure. Rupees keep the lakh/crore wording shopkeepers read; every other currency
 * uses thousand/million/billion. Both come from [Moneys.short], so this never relabels a foreign
 * total with a rupee sign.
 */
fun moneyShort(minor: Long, currency: Currency = Money.active): String = Moneys.short(minor, currency)
