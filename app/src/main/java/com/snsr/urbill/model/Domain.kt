package com.snsr.urbill.model

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/* ------------------------------------------------------------------ */
/* Units                                                              */
/* ------------------------------------------------------------------ */

@Serializable
enum class SellUnit(val key: String, val short: String) {
    PC("piece", "pcs"),
    KG("kilogram", "kg"),
    G("gram", "g"),
    MG("milligram", "mg"),
    L("litre", "L"),
    ML("millilitre", "ml"),
    M("metre", "m"),
    CM("centimetre", "cm"),
    FT("foot", "ft"),
    DOZEN("dozen", "dozen"),
    PAIR("pair", "pair"),
    PACKET("packet", "packet"),
    BOX("box", "box"),
    MINUTE("minute", "min"),
    HOUR("hour", "hour"),
    DAY("day", "day"),
    CUSTOM("custom unit", "unit"),
    OPEN("open price", "");

    /** Measured (fractional) units use up to three decimals. */
    val isFractional: Boolean
        get() = this in setOf(KG, G, MG, L, ML, M, CM, FT, OPEN, MINUTE, HOUR, DAY, CUSTOM)
}

/** Units where the owner types the amount and the price is decided at billing time. */
fun isWeighted(unit: SellUnit) = unit.isFractional
fun isOpenPrice(unit: SellUnit) = unit == SellUnit.OPEN

fun unitSuffix(unit: SellUnit, customUnit: String? = null): String = when (unit) {
    SellUnit.PC, SellUnit.OPEN -> ""
    SellUnit.CUSTOM -> "/" + (customUnit?.ifBlank { "unit" } ?: "unit")
    else -> "/" + unit.short
}

fun unitShort(unit: SellUnit, customUnit: String? = null): String = when (unit) {
    SellUnit.CUSTOM -> customUnit?.ifBlank { "unit" } ?: "unit"
    else -> unit.short
}

/** "1.250 kg", "3 pcs", "× 2". */
fun fmtQty(milli: Long, unit: SellUnit, customUnit: String? = null): String = when (unit) {
    SellUnit.KG -> if (milli in 1 until 1000) "${milli} g" else "${Qty.text(milli)} kg"
    SellUnit.L -> if (milli in 1 until 1000) "${milli} ml" else "${Qty.text(milli)} L"
    SellUnit.PC, SellUnit.OPEN -> "× " + Qty.text(milli)
    SellUnit.CUSTOM -> Qty.text(milli) + " " + (customUnit?.ifBlank { "unit" } ?: "unit")
    else -> Qty.text(milli) + " " + unit.short
}

/* ------------------------------------------------------------------ */
/* Money display                                                      */
/* ------------------------------------------------------------------ */

/**
 * Render whole minor units as money text.
 *
 * [currency] defaults to the active shop currency. A screen that shows a *saved* bill passes that
 * bill's own snapshot (`bill.currency`) so history keeps its original symbol and precision.
 */
fun inr(paise: Long, exact: Boolean = false, currency: Currency = Money.active): String =
    Money.inr(paise, exact, currency)

/* ------------------------------------------------------------------ */
/* Products                                                           */
/* ------------------------------------------------------------------ */

@Serializable
data class PriceRule(val qtyMilli: Long = 1000L, val pricePaise: Long = 0L)

@Serializable
data class Visual(val kind: String = "emoji", val value: String = "\uD83D\uDED2")

@Serializable
data class Product(
    val id: String,
    val name: String,
    /** Unit price in paise. */
    val pricePaise: Long,
    val unit: SellUnit = SellUnit.PC,
    val customUnit: String? = null,
    val visual: Visual = Visual(),
    val color: String = "mint",
    val cats: List<String> = emptyList(),
    /** MRP in paise, informational. */
    val mrpPaise: Long? = null,
    /** Cost in paise, informational (profit statistics). */
    val costPaise: Long? = null,
    val rules: List<PriceRule> = emptyList(),
    val specialPricing: Boolean = false,
    val barcodes: List<String> = emptyList(),
    val archived: Boolean = false,
    /** Stock tracking is off by default and never blocks billing. */
    val trackStock: Boolean = false,
    val stockMilli: Long = 0L,
    val lowStockMilli: Long? = null,
    val currency: Currency = Currencies.INR
)

@Serializable
data class Category(val id: String, val name: String)

/** A cart line. [ratePaise] is the price per unit at the time of billing. */
@Serializable
data class CartLine(
    val id: String,
    val productId: String,
    val name: String,
    val visual: Visual,
    val color: String,
    val unit: SellUnit,
    val customUnit: String? = null,
    val qtyMilli: Long,
    val ratePaise: Long,
    val rules: List<PriceRule> = emptyList(),
    /** Shop-entered final amount for this line in paise, overriding the calculation. */
    val overridePaise: Long? = null,
    val costPaise: Long? = null,
    val originalRatePaise: Long? = null,
    val stockDeducted: Boolean = false,
    /**
     * True for a Temporary Item: a one-off line the owner typed at billing time. It has no
     * catalogue product, so it never changes stock, never appears in Items, and its cost is
     * unknown rather than guessed.
     */
    val temporary: Boolean = false
) {
    /** A temporary line has no catalogue product behind it. */
    val isTemporary: Boolean get() = temporary || productId.startsWith(TEMP_PREFIX)
}

/** Prefix of the synthetic product id a Temporary Item carries while it sits in the cart. */
const val TEMP_PREFIX = "temp-item-"

@Serializable
enum class PayMethod(val key: String) {
    CASH("cash"), UPI("upi"), CARD("card"), CREDIT("credit"), CUSTOM("custom");

    companion object {
        fun of(key: String?): PayMethod? = entries.firstOrNull { it.key == key }
    }
}

@Serializable
enum class BillStatus { PAID, PARTIAL, UNPAID, REFUNDED, CANCELLED, PENDING, FAILED }

/**
 * Ledger entry types. The ledger is append-only; nothing is ever updated in place.
 * A [CORRECTION] is metadata only: it records a new payment method for an earlier
 * payment and never moves money. [LedgerEntry.ref] holds the corrected entry id.
 */
@Serializable
enum class LedgerKind { PAYMENT, REFUND, ADJUSTMENT, WRITE_OFF, CORRECTION }

@Serializable
data class LedgerEntry(
    val id: String,
    /** Server-independent monotonic order. */
    val seq: Long,
    val kind: LedgerKind,
    val amountPaise: Long,
    val method: PayMethod = PayMethod.CASH,
    val methodName: String? = null,
    val ref: String? = null,
    val note: String? = null,
    val atEpochMs: Long,
    /** True when the owner confirmed a digital transfer by hand. */
    val manual: Boolean = false
)

@Serializable
data class BillCharge(
    val id: String,
    val name: String,
    /** "tax" or "extra". */
    val kind: String = "tax",
    /** "pct" (value = basis points), "fixed" or "manual". */
    val method: String = "pct",
    val value: Long = 0L,
    val amountPaise: Long = 0L,
    val regName: String = "",
    val regNumber: String = "",
    val showRegOnReceipt: Boolean = false
)

@Serializable
data class SaleDetails(
    val method: PayMethod,
    val methodName: String? = null,
    val receivedPaise: Long? = null,
    val ref: String? = null,
    val manualConfirm: Boolean = false,
    val store: Store? = null,
    val footer: String? = null,
    val showLogo: Boolean = false,
    val template: ReceiptTemplate? = null,
    val paper: PaperSize? = null,
    val legacyDate: String? = null,
    val legacyTime: String? = null,
    val uncertainDemo: Boolean = false,
    val zoneId: String? = null,
    val signature: List<List<Float>> = emptyList(),
    val signatureImage: String? = null,
    val showSignature: Boolean = false,
    val signaturePaidOnly: Boolean = true,
    /**
     * Calling code the customer's number was entered under, digits only ("91", "1", "971").
     * Snapshotted so a later country change never rewrites how an old bill's number reads.
     * NULL means the number predates international entry and is Indian.
     */
    val dial: String? = null
)

@Serializable
enum class PaperSize(val key: String, val widthMm: Int) {
    A4("a4", 210), A5("a5", 148), MM58("mm58", 58), MM80("mm80", 80)
}

@Serializable
enum class ReceiptTemplate { MODERN, MINIMAL, THERMAL }

/**
 * A completed sale. Everything the receipt needs is copied in, so later catalogue edits,
 * price changes, charge changes or product deletion never rewrite history.
 */
@Serializable
data class Bill(
    /** Public, shop-facing number, e.g. "MS-1049". Unique among non-demo bills. */
    val no: String,
    /** Internal immutable identity. Survives renumbering and imports. */
    val id: String,
    /** Monotonic order key from the database. */
    val seq: Long = 0L,
    val createdAtMs: Long = 0L,
    /** Business day in the shop's local zone: yyyy-MM-dd. */
    val localDate: String = "",
    val items: List<CartLine> = emptyList(),
    val subtotalPaise: Long = 0L,
    /** Discount actually granted, in paise. */
    val discountPaise: Long = 0L,
    /** The discount the owner asked for (basis points when [discountKind] is "pct"). */
    val discountKind: String? = null,
    val discountValue: Long = 0L,
    val charges: List<BillCharge> = emptyList(),
    val chargesPaise: Long = 0L,
    val totalPaise: Long = 0L,
    val customer: String? = null,
    val phone: String? = null,
    val status: BillStatus = BillStatus.UNPAID,
    val cancelledAtMs: Long? = null,
    val cancelReason: String? = null,
    /** True when the owner marked this bill as practice/demo data. */
    val demo: Boolean = false,
    val note: String? = null,
    /** Hidden from the live history list; the ledger and stock are untouched. */
    val archived: Boolean = false,
    val details: SaleDetails? = null,
    val payments: List<LedgerEntry> = emptyList(),
    /**
     * The currency this bill was priced in, copied at the moment of sale.
     *
     * Null on bills saved before currency support existed, which were all in rupees. Every
     * display path reads this snapshot rather than the shop's current setting, so changing the
     * shop currency never relabels an old bill and never converts its amounts.
     */
    val currencyCode: String? = null,
    val currencySnapshot: Currency? = null
) {
    /** The currency this bill must be printed and totalled in. */
    val currency: Currency
        get() = Currencies.resolve(currencyCode, currencySnapshot)

    /** Calling code this bill's customer number belongs to. Pre-8D bills are Indian. */
    val dial: String
        get() = details?.dial?.takeIf { it.isNotBlank() } ?: Countries.INDIA.dial

    /** Customer number with its country code, ready to paste into WhatsApp. */
    fun fullPhone(): String? = phone?.let { Moneys.phoneParts(dial, it) }

    val method get() = details?.method ?: payments.firstOrNull { it.kind == LedgerKind.PAYMENT }?.method ?: PayMethod.CREDIT
    val methodName get() = details?.methodName ?: payments.firstOrNull { it.kind == LedgerKind.PAYMENT }?.methodName
    /** How the first recorded payment was actually made, after any correction. */
    val settledMethod: PayMethod? get() = payments.firstOrNull { it.kind == LedgerKind.PAYMENT }
        ?.let { effectiveMethod(it, payments) }
    val settledMethodName: String? get() = payments.firstOrNull { it.kind == LedgerKind.PAYMENT }
        ?.let { effectiveMethodName(it, payments) }
    val ref get() = details?.ref ?: payments.firstOrNull { it.kind == LedgerKind.PAYMENT }?.ref
    val manualConfirm get() = details?.manualConfirm ?: (payments.firstOrNull { it.kind == LedgerKind.PAYMENT }?.manual == true)
    val paid get() = paidPaise(payments)
    val outstanding get() = if (status in listOf(BillStatus.UNPAID, BillStatus.PARTIAL)) balancePaise(payments) else 0L
    val liveSale get() = !demo && details?.uncertainDemo != true && status in listOf(BillStatus.PAID, BillStatus.PARTIAL, BillStatus.UNPAID)
    val date get() = localDate.ifBlank { details?.legacyDate.orEmpty().takeUnless { it == "Today" }.orEmpty().ifBlank { "Unknown date" } }
    val time get() = if (createdAtMs > 0) timeLabel(createdAtMs, details?.zoneId?.let(ZoneId::of) ?: zone()) else details?.legacyTime.orEmpty()

    /** Payments minus refunds, computed from the ledger. */
    fun paidPaise(ledger: List<LedgerEntry>): Long = Money.sum(ledger.map(::entryDelta))

    fun balancePaise(ledger: List<LedgerEntry>): Long {
        // A return reduces the sale and the cash retained equally. A correction reopens the debt.
        val refunded = Money.sum(ledger.filter { it.kind == LedgerKind.REFUND }.map { it.amountPaise })
        return (totalPaise - refunded - paidPaise(ledger)).coerceAtLeast(0L)
    }

    val refunded get() = Money.sum(payments.filter { it.kind == LedgerKind.REFUND }.map { it.amountPaise })
    val netSale get() = if (liveSale) totalPaise - refunded else 0L


}

/** The live ledger rows for a bill, in order. Keys are bill ids. */
fun ledgerFor(ledger: Map<String, List<LedgerEntry>>, billId: String): List<LedgerEntry> =
    ledger[billId].orEmpty()

/** The latest method correction recorded for [entry], if any. */
fun correctionFor(entry: LedgerEntry, ledger: List<LedgerEntry>): LedgerEntry? =
    ledger.lastOrNull { it.kind == LedgerKind.CORRECTION && it.ref == entry.id }

/** The method that applies to [entry] after any recorded correction. Corrections move no money. */
fun effectiveMethod(entry: LedgerEntry, ledger: List<LedgerEntry>): PayMethod =
    correctionFor(entry, ledger)?.method ?: entry.method

fun effectiveMethodName(entry: LedgerEntry, ledger: List<LedgerEntry>): String? =
    correctionFor(entry, ledger)?.methodName ?: entry.methodName

/** Net recorded money for one payment method after corrections and refunds. */
data class MethodAmount(val method: PayMethod, val methodName: String?, val paise: Long)

/** Money moved by one ledger row: payments add, refunds and returns subtract. */
fun entryDelta(entry: LedgerEntry): Long = when (entry.kind) {
    LedgerKind.PAYMENT -> entry.amountPaise
    LedgerKind.REFUND, LedgerKind.ADJUSTMENT, LedgerKind.WRITE_OFF -> -entry.amountPaise
    LedgerKind.CORRECTION -> 0L
}

/** Net money recorded by [ledger], regardless of the sale date. */
fun netCollected(ledger: List<LedgerEntry>): Long = Money.sum(ledger.map(::entryDelta))

/**
 * Payments minus refunds/returns per method. A correction changes which method an earlier
 * payment is credited to; the amount itself is never touched.
 */
fun netMethodAmounts(ledger: List<LedgerEntry>): List<MethodAmount> {
    val totals = LinkedHashMap<Pair<PayMethod, String?>, Long>()
    for (entry in ledger) {
        val key = when (entry.kind) {
            LedgerKind.PAYMENT -> effectiveMethod(entry, ledger) to effectiveMethodName(entry, ledger)
            LedgerKind.REFUND, LedgerKind.ADJUSTMENT, LedgerKind.WRITE_OFF -> entry.method to entry.methodName
            LedgerKind.CORRECTION -> continue
        }
        totals[key] = Math.addExact(totals[key] ?: 0L, entryDelta(entry))
    }
    return totals.map { MethodAmount(it.key.first, it.key.second, it.value) }
}

/**
 * Net collected per payment label across [bills], used by Statistics. Corrections are resolved
 * against the bill's full ledger, while [include] decides which ledger rows fall in the range.
 */
fun netByMethod(bills: List<Bill>, include: (LedgerEntry) -> Boolean = { true }): List<Pair<String, Long>> {
    val totals = LinkedHashMap<String, Long>()
    for (bill in bills) for (entry in bill.payments) {
        if (!include(entry)) continue
        val label = when (entry.kind) {
            LedgerKind.PAYMENT -> effectiveMethodName(entry, bill.payments) ?: effectiveMethod(entry, bill.payments).label
            LedgerKind.REFUND, LedgerKind.ADJUSTMENT, LedgerKind.WRITE_OFF -> entry.methodName ?: entry.method.label
            LedgerKind.CORRECTION -> continue
        }
        totals[label] = Math.addExact(totals[label] ?: 0L, entryDelta(entry))
    }
    return totals.entries.filter { it.value != 0L }.map { it.key to it.value }
}

/** Status derived from the ledger, never stored stale. */
fun statusOf(bill: Bill, ledger: Map<String, List<LedgerEntry>>): BillStatus {
    if (bill.status in listOf(BillStatus.CANCELLED, BillStatus.REFUNDED, BillStatus.FAILED, BillStatus.PENDING)) return bill.status
    val entries = ledgerFor(ledger, bill.id)
    val paid = bill.paidPaise(entries)
    require(paid in 0..bill.totalPaise) { "Invalid stored payment balance" }
    if (entries.any { it.kind == LedgerKind.REFUND } && bill.balancePaise(entries) == 0L && paid == 0L)
        return BillStatus.REFUNDED
    return when {
        paid == 0L && bill.totalPaise > 0L -> BillStatus.UNPAID
        bill.balancePaise(entries) == 0L -> BillStatus.PAID
        else -> BillStatus.PARTIAL
    }
}

/* ------------------------------------------------------------------ */
/* Charges and totals                                                 */
/* ------------------------------------------------------------------ */

@Serializable
data class Charge(
    val id: String,
    val name: String,
    /** "tax" or "extra". */
    val kind: String = "tax",
    /** "pct" | "fixed" | "manual" */
    val method: String = "pct",
    /** Basis points for "pct", paise for "fixed", ignored for "manual". */
    val value: Long = 0L,
    val enabled: Boolean = false,
    /** Optional registration details shown on the receipt when filled in. */
    val regName: String = "",
    val regNumber: String = "",
    val showRegOnReceipt: Boolean = false,
    val currency: Currency = Currencies.INR
) {
    fun appliesTo(shop: Currency) = method != "fixed" || currency == shop
    val isManual: Boolean get() = method == "manual"
}

/** What the owner typed for manual charges on the bill being built, in paise. */
fun manualChargeAmount(manual: Map<String, Long>, id: String): Long = manual[id] ?: 0L

/**
 * Computes the paper trail for a cart. Percentages always apply to the discounted subtotal and
 * never compound, so cart, receipt, statistics and exports share one answer.
 */
data class Totals(
    val subtotalPaise: Long,
    val discountPaise: Long,
    val charges: List<BillCharge>,
    val chargesPaise: Long,
    val totalPaise: Long
)

fun computeTotals(
    cart: List<CartLine>,
    charges: List<Charge>,
    manualAmounts: Map<String, Long>,
    discountKind: String?,
    discountValue: Long
): Totals {
    require(cart.all { it.qtyMilli in 1..Qty.MAX_MILLI && Money.isValid(it.ratePaise) && Money.isValid(lineAmount(it)) })
    val subtotal = cartSubtotal(cart)
    require(Money.isValid(subtotal) && Money.isValid(discountValue))
    require(discountKind in listOf(null, "pct", "fixed") && (discountKind != "pct" || discountValue <= Money.MAX_BP))
    val discount = when (discountKind) {
        "pct" -> Money.percentOf(subtotal, discountValue.toInt().coerceIn(0, Money.MAX_BP))
        "fixed" -> discountValue.coerceIn(0L, subtotal)
        else -> 0L
    }.coerceIn(0L, subtotal)
    val base = subtotal - discount
    val frozen = mutableListOf<BillCharge>()
    for (charge in charges) {
        if (!charge.enabled) continue
        require(charge.name.isNotBlank() && Money.isValid(charge.value))
        require(charge.method != "pct" || charge.value <= Money.MAX_BP)
        val amount = when (charge.method) {
            "pct" -> Money.percentOf(base, charge.value.toInt().coerceIn(0, Money.MAX_BP))
            "fixed" -> charge.value.coerceAtLeast(0L)
            "manual" -> manualChargeAmount(manualAmounts, charge.id).also { require(Money.isValid(it)) }
            else -> error("Unknown charge method")
        }
        val tax = charge.kind == "tax"
        val hasRegistration = charge.regName.isNotBlank() || charge.regNumber.isNotBlank()
        frozen += BillCharge(
            id = charge.id,
            name = charge.name.trim(),
            kind = if (tax) "tax" else "fee",
            method = charge.method,
            value = charge.value,
            amountPaise = amount,
            regName = if (tax) charge.regName.trim() else "",
            regNumber = if (tax) charge.regNumber.trim() else "",
            showRegOnReceipt = tax && charge.showRegOnReceipt && hasRegistration
        )
    }
    val chargesTotal = Money.sum(frozen.map { it.amountPaise })
    return Totals(
        subtotalPaise = subtotal,
        discountPaise = discount,
        charges = frozen,
        chargesPaise = chargesTotal,
        totalPaise = Math.addExact(base, chargesTotal).also { require(Money.isValid(it)) { "Bill exceeds amount limit" } }
    )
}

/**
 * Registration lines printed on a receipt. Only taxes can register, each tax is independent,
 * and taxes that share the same name/number print it once.
 */
fun registrationLines(charges: List<BillCharge>): List<String> =
    charges.filter { it.kind == "tax" && it.showRegOnReceipt }
        .map { listOf(it.regName.trim(), it.regNumber.trim()).filter(String::isNotEmpty).joinToString(" ") }
        .filter(String::isNotBlank)
        .distinct()

/** The amount of a single cart line, honouring an explicit override. */
fun lineAmount(line: CartLine): Long =
    line.overridePaise ?: autoAmount(line.qtyMilli, line.ratePaise, line.rules)

fun autoAmount(qtyMilli: Long, ratePaise: Long, rules: List<PriceRule>): Long {
    val hit = rules.firstOrNull { it.qtyMilli == qtyMilli }
    return hit?.pricePaise ?: Money.lineAmount(qtyMilli, ratePaise)
}

fun cartSubtotal(cart: List<CartLine>): Long = Money.sum(cart.map { lineAmount(it) })

fun lineFrom(product: Product, qtyMilli: Long, ratePaise: Long = product.pricePaise, override: Long? = null): CartLine =
    CartLine(
        id = newId("line"),
        productId = product.id,
        name = product.name,
        visual = product.visual,
        color = product.color,
        unit = product.unit,
        customUnit = product.customUnit,
        qtyMilli = qtyMilli,
        ratePaise = ratePaise,
        rules = if (product.specialPricing && ratePaise == product.pricePaise) product.rules else emptyList(),
        costPaise = product.costPaise,
        originalRatePaise = product.pricePaise,
        overridePaise = override
    )

/**
 * A Temporary Item: a one-off line typed at billing time with no catalogue product behind it.
 *
 * It is bill-only. Nothing is created in Items, no stock moves, and [CartLine.costPaise] stays
 * null because the shop has not told us a cost, so profit is reported as unknown instead of
 * guessed.
 */
fun temporaryLine(
    name: String,
    qtyMilli: Long,
    unit: SellUnit,
    customUnit: String?,
    ratePaise: Long,
    override: Long? = null,
    unitLabel: String? = null
): CartLine = CartLine(
    id = newId("line"),
    productId = newId(TEMP_PREFIX),
    name = name.trim(),
    visual = Visual("none", ""),
    color = "neutral",
    unit = unit,
    customUnit = unitLabel?.trim()?.takeIf { it.isNotEmpty() } ?: customUnit,
    qtyMilli = qtyMilli,
    ratePaise = ratePaise,
    overridePaise = override,
    costPaise = null,
    originalRatePaise = null,
    temporary = true
)

/* ------------------------------------------------------------------ */
/* Shop profile                                                       */
/* ------------------------------------------------------------------ */

@Serializable
data class Store(
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    /** Optional taxpayer registration details for the receipt footer. */
    val taxId: String = "",
    val upiId: String = "",
    val hasLogo: Boolean = false,
    val logoPath: String? = null,
    val logoEmoji: String = "\uD83C\uDFEA",
    val showLogoOnReceipt: Boolean = false
)

@Serializable
data class Customer(
    val name: String = "",
    val phone: String = "",
    val sameWhatsapp: Boolean = true,
    /**
     * Calling code the number was typed under, digits only.
     *
     * NULL means the number was entered before international support and is Indian. Kept with the
     * customer so switching shop country later never silently reinterprets an old number.
     */
    val dial: String? = null
)

/** The discount the owner asked for: basis points when [kind] is "pct", paise when "fixed". */
@Serializable
data class Discount(val kind: String = "pct", val value: Long = 500L)

/* ------------------------------------------------------------------ */
/* Identifiers and time                                               */
/* ------------------------------------------------------------------ */

/** Time-sortable, collision-resistant id. Not a copy of the bill number. */
fun newId(prefix: String): String =
    prefix + "-" + java.lang.Long.toString(System.currentTimeMillis(), 36) +
        "-" + java.lang.Long.toString((Math.random() * 1_000_000_000L).toLong(), 36)

fun nowMs(): Long = System.currentTimeMillis()

fun zone(): ZoneId = ZoneId.systemDefault()

fun localDateOf(epochMs: Long, zone: ZoneId = zone()): String =
    Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate().toString()

fun todayLocalDate(zone: ZoneId = zone()): String = LocalDate.now(zone).toString()

/** Stable, locale-independent date for grouping and comparison. */
fun dateLabel(epochMs: Long, zone: ZoneId = zone()): String =
    LocalDate.parse(localDateOf(epochMs, zone)).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US))

fun timeLabel(epochMs: Long, zone: ZoneId = zone()): String =
    Instant.ofEpochMilli(epochMs).atZone(zone)
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.US)).uppercase(Locale.US)

fun stampLabel(epochMs: Long, zone: ZoneId = zone()): String =
    Instant.ofEpochMilli(epochMs).atZone(zone)
        .format(DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.US))

/** Calendar difference in days between two yyyy-MM-dd strings. */
fun daysBetween(from: String, to: String): Long = try {
    java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(from), LocalDate.parse(to))
} catch (_: Exception) {
    Long.MAX_VALUE
}

/* ------------------------------------------------------------------ */
/* Barcodes                                                           */
/* ------------------------------------------------------------------ */

/** Barcodes stay strings: leading zeros are significant. */
fun normBarcode(raw: String): String = raw.replace(Regex("\\s+"), "")

fun findProductByBarcode(products: List<Product>, code: String): Product? {
    val normalised = normBarcode(code)
    if (normalised.isEmpty()) return null
    return products.firstOrNull { product -> !product.archived && product.barcodes.contains(normalised) }
}

/**
 * Finds a product by barcode even when it is hidden. Billing and the scanner still use
 * [findProductByBarcode], so a hidden product is never added silently; this lookup lets the
 * scanner name it and offer the safe Unhide route.
 */
fun findProductByBarcodeIncludingHidden(products: List<Product>, code: String): Product? {
    val normalised = normBarcode(code)
    if (normalised.isEmpty()) return null
    return products.firstOrNull { product -> product.barcodes.contains(normalised) }
}

/* ------------------------------------------------------------------ */
/* Palettes                                                           */
/* ------------------------------------------------------------------ */

val COLOR_KEYS = listOf("mint", "blue", "lavender", "coral", "peach", "yellow", "pink", "neutral")

val COLOR_HEX = mapOf(
    "mint" to "#E0EDC9",
    "blue" to "#D6E8FF",
    "lavender" to "#E6DFFF",
    "coral" to "#FFDAD6",
    "peach" to "#FFE4BF",
    "yellow" to "#FFF0C2",
    "pink" to "#FFD8E4",
    "neutral" to "#FFFFFF"
)

val COLOR_HEX_DARK = mapOf(
    "mint" to "#2B3A22",
    "blue" to "#1F3149",
    "lavender" to "#2D2846",
    "coral" to "#47231F",
    "peach" to "#45321A",
    "yellow" to "#403816",
    "pink" to "#452130",
    "neutral" to "#232823"
)

fun isHexColor(color: String) = Regex("^#[0-9a-fA-F]{6}$").matches(color)

fun colorHex(color: String, dark: Boolean): String =
    if (color.startsWith("#")) color
    else (if (dark) COLOR_HEX_DARK[color] else COLOR_HEX[color]) ?: (if (dark) "#232823" else "#FFFFFF")

fun luminance(hex: String): Double {
    val raw = hex.removePrefix("#")
    if (raw.length != 6) return 1.0
    fun channel(index: Int): Double {
        val value = raw.substring(index, index + 2).toIntOrNull(16)?.div(255.0) ?: 1.0
        return if (value <= 0.03928) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * channel(0) + 0.7152 * channel(2) + 0.0722 * channel(4)
}

/** Text ink for a pastel or custom colour. */
fun inkOn(color: String, dark: Boolean, appInk: Long): Long =
    if (color.startsWith("#")) (if (luminance(color) > 0.33) 0xFF202420 else 0xFFFFFFFF) else appInk
