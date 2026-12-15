package com.snsr.urbill.model

import kotlinx.serialization.Serializable
import java.util.Locale

/*
 * Small non-financial model types that have no home in Domain.kt.
 *
 * Everything that touches money or quantities lives in Domain.kt/Money.kt with integer
 * paise and thousandths. The types below are device preferences and short time labels:
 * they are never used for arithmetic that reaches a bill.
 */

/** Printer state shown in Settings. Real printing goes through Android's PrintManager. */
@Serializable
data class Printer(val connected: Boolean = true, val name: String = "RPP02N · 58 mm", val paper: String = "58")

@Serializable
data class BarcodePrefs(
    // Fresh installs show the centre scanner and Barcode billing mode by default. Existing saved
    // states keep their own stored value, so an owner who turned it off stays off after update.
    val enabled: Boolean = true,
    val continuous: Boolean = true,
    val sound: Boolean = true,
    val vibrate: Boolean = true
)

/** What the last successful scan added, so the scanner can offer an undo. */
@Serializable
data class LastScan(
    val productId: String = "",
    val code: String = "",
    val addedMilli: Long = 1000L,
    val at: Long = 0L
)

/* ------------------------------------------------------------------ */
/* Time labels                                                        */
/* ------------------------------------------------------------------ */

fun nowTime(): String =
    java.text.SimpleDateFormat("h:mm a", Locale.US).format(java.util.Date()).uppercase(Locale.US)

/** Real calendar date for a new bill. */
fun todayStamp(): String =
    java.text.SimpleDateFormat("d MMM yyyy", Locale.US).format(java.util.Date())
