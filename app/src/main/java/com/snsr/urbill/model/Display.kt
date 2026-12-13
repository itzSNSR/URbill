package com.snsr.urbill.model

/*
 * Display projections.
 *
 * The authoritative model stores money as integer paise and quantities as thousandths
 * (`Product.pricePaise`, `CartLine.qtyMilli`, `Bill.totalPaise`, ...). Screens need to *show*
 * those numbers, so this file exposes read-only rupee/double views under the older property
 * names. These are one-way projections: nothing written by the UI is ever read back through
 * them for money arithmetic, and `Money.inr(Double)` converts back to paise with HALF_UP so a
 * displayed amount is always the exact integer it came from.
 */

/** Rupees for a paise amount. 12345 -> 123.45. Reversible via [Money.fromRupees]. */
fun Long.asRupees(): Double = this / 100.0

/** Thousandths of a unit as a number. 1250 -> 1.25. */
fun Long.asQty(): Double = this / 1000.0

fun Long.asPercent(): Double = this / 100.0

/**
 * Formats a display projection, e.g. `inr(product.price)`.
 *
 * This is a *formatting* helper only. Anything typed into a field is parsed with
 * [Money.parse], so a user-entered amount never travels through `Double`.
 */
fun inr(rupees: Double, exact: Boolean = false): String = Money.inr(Money.fromRupees(rupees), exact)

/* ---------------- product ---------------- */

val Product.price: Double get() = pricePaise.asRupees()
val Product.mrp: Double? get() = mrpPaise?.asRupees()
val Product.cost: Double? get() = costPaise?.asRupees()
val Product.stock: Double get() = stockMilli.asQty()
val Product.lowStock: Double? get() = lowStockMilli?.asQty()
val Product.stockPaiseLabel: String get() = fmtQty(stockMilli, unit, customUnit)

/* ---------------- cart line ---------------- */

val CartLine.qty: Double get() = qtyMilli.asQty()
val CartLine.rate: Double get() = ratePaise.asRupees()
val CartLine.custom: Double? get() = overridePaise?.asRupees()
val CartLine.qtyText: String get() = fmtQty(qtyMilli, unit, customUnit)

/* ---------------- charges ---------------- */

val Charge.valueNumber: Double get() = value.asPercent()
val BillCharge.valueNumber: Double get() = value.asPercent()
val BillCharge.amount: Double get() = amountPaise.asRupees()

/* ---------------- discount ---------------- */

val Discount.valueNumber: Double get() = value.asPercent()

/* ---------------- customer ---------------- */

val Customer.sameWa: Boolean get() = sameWhatsapp

/* ---------------- labels ---------------- */

val SellUnit.label: String get() = key

val PayMethod.label: String
    get() = when (this) {
        PayMethod.CASH -> "Cash"
        PayMethod.UPI -> "UPI"
        PayMethod.CARD -> "Card"
        PayMethod.CREDIT -> "Credit"
        PayMethod.CUSTOM -> "Custom"
    }

val BillStatus.label: String
    get() = when (this) {
        BillStatus.PAID -> "PAID"
        BillStatus.PARTIAL -> "PARTIALLY PAID"
        BillStatus.UNPAID -> "UNPAID"
        BillStatus.REFUNDED -> "REFUNDED"
        BillStatus.CANCELLED -> "CANCELLED"
        BillStatus.PENDING -> "PENDING"
        BillStatus.FAILED -> "FAILED"
    }

val BillStatus.short: String
    get() = when (this) {
        BillStatus.PAID -> "Paid"
        BillStatus.PARTIAL -> "Part paid"
        BillStatus.UNPAID -> "Unpaid"
        BillStatus.REFUNDED -> "Refunded"
        BillStatus.CANCELLED -> "Cancelled"
        BillStatus.PENDING -> "Pending"
        BillStatus.FAILED -> "Failed"
    }

val BillStatus.tone: String
    get() = when (this) {
        BillStatus.PAID -> "green"
        BillStatus.UNPAID -> "amber"
        BillStatus.PARTIAL -> "blue"
        BillStatus.PENDING -> "amber"
        BillStatus.REFUNDED -> "purple"
        BillStatus.CANCELLED -> "grey"
        BillStatus.FAILED -> "red"
    }

val PaperSize.label: String
    get() = when (this) {
        PaperSize.A4 -> "A4"
        PaperSize.A5 -> "A5"
        PaperSize.MM58 -> "58 mm"
        PaperSize.MM80 -> "80 mm"
    }
