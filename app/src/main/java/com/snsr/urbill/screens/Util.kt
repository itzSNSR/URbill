package com.snsr.urbill.screens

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
    val cleaned = raw.filter { it.isDigit() || it == '.' }
    val firstDot = cleaned.indexOf('.')
    if (firstDot < 0) return cleaned.take(9)
    val before = cleaned.substring(0, firstDot)
    val after = cleaned.substring(firstDot + 1).replace(".", "")
    return "$before.${after.take(3)}".take(12)
}

fun initialsOf(name: String): String =
    name.filter { it.isLetter() }.take(2).uppercase().ifEmpty { name.take(1).uppercase() }

fun todayLongDate(): String =
    SimpleDateFormat("d MMM yyyy, h:mm a", Locale.US).format(Date())

fun moneyShort(v: Double): String {
    return when {
        v >= 100000 -> "₹${trimNum(Math.round(v / 1000.0) / 100.0)}L"
        v >= 1000 -> "₹${trimNum(Math.round(v / 100.0) / 10.0)}k"
        else -> "₹${trimNum(v)}"
    }
}
