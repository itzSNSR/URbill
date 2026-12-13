package com.snsr.urbill.model

import android.net.Uri

/**
 * UPI intent payload.
 *
 * Every field except [note] is part of the standard `upi://pay` deep link that a UPI app reads.
 * The reference is the shop's own bill number. It is **not** a bank transaction id and the app
 * never pretends a payment happened: the shopkeeper confirms the money by hand afterwards.
 */
data class UpiPayment(
    val uri: String,
    val payeeId: String,
    val payeeName: String,
    val amountPaise: Long,
    val reference: String
) {
    /** "1234.50" — a plain decimal, the only amount form a UPI app accepts. */
    val amountText: String get() = upiAmountText(amountPaise)
}

/** UPI money format: always two decimals, never grouped or prefixed. */
fun upiAmountText(paise: Long): String {
    val safe = if (paise < 0) 0L else paise
    return "${safe / 100}.${(safe % 100).toString().padStart(2, '0')}"
}

private val UPI_HANDLE = Regex("""[A-Za-z0-9._-]{1,40}""")
private val UPI_BANK = Regex("""[A-Za-z0-9.]{2,40}""")

/**
 * A UPI ID is `handle@bank`, for example `shop@okhdfcbank` or `9847012345@ybl`.
 * Free text is rejected rather than guessed, so a wrong QR is never shown.
 */
fun isValidUpiId(raw: String): Boolean {
    val value = raw.trim()
    if (value.length !in 3..81) return false
    if (value.count { it == '@' } != 1) return false
    val handle = value.substringBefore('@')
    val bank = value.substringAfter('@')
    return UPI_HANDLE.matches(handle) && UPI_BANK.matches(bank)
}

/** Bill numbers and notes stay inside the characters a UPI app can carry. */
fun upiReference(raw: String): String =
    raw.trim().replace(Regex("""[^A-Za-z0-9._-]"""), "").take(35)

/**
 * Builds the real payment link, or null when the shop has no valid UPI ID or the amount is zero.
 * The amount is fixed by the bill, so the customer cannot mistype it.
 */
fun buildUpiPayment(
    upiId: String,
    payeeName: String,
    amountPaise: Long,
    billNumber: String
): UpiPayment? {
    val id = upiId.trim()
    if (!isValidUpiId(id)) return null
    if (amountPaise <= 0) return null
    val name = payeeName.trim().ifBlank { "Shop" }.take(60)
    val reference = upiReference(billNumber)
    val note = ("Bill " + reference).take(50).trim()
    val builder = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", id)
        .appendQueryParameter("pn", name)
        .appendQueryParameter("am", upiAmountText(amountPaise))
        .appendQueryParameter("cu", "INR")
    if (note.length > 5) builder.appendQueryParameter("tn", note)
    if (reference.isNotEmpty()) builder.appendQueryParameter("tr", reference)
    return UpiPayment(
        uri = builder.build().toString(),
        payeeId = id,
        payeeName = name,
        amountPaise = amountPaise,
        reference = reference
    )
}
