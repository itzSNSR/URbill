package com.snsr.urbill.model

import kotlinx.serialization.Serializable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/* ------------------------------------------------------------------ */
/* Units                                                              */
/* ------------------------------------------------------------------ */

@Serializable
enum class SellUnit(val label: String, val short: String) {
    PC("piece", "pc"),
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
    OPEN("open price", "")
}

val WEIGHTED_UNITS = setOf(SellUnit.KG, SellUnit.G, SellUnit.MG, SellUnit.L, SellUnit.ML, SellUnit.M, SellUnit.CM, SellUnit.FT, SellUnit.OPEN)

fun isWeighted(u: SellUnit) = u in WEIGHTED_UNITS

fun unitSuffix(u: SellUnit, customUnit: String? = null): String = when (u) {
    SellUnit.PC, SellUnit.OPEN -> ""
    SellUnit.CUSTOM -> "/${customUnit?.ifBlank { "unit" } ?: "unit"}"
    else -> "/${u.short}"
}

fun unitShort(u: SellUnit, customUnit: String? = null): String = when (u) {
    SellUnit.CUSTOM -> customUnit?.ifBlank { "unit" } ?: "unit"
    SellUnit.PC -> "pcs"
    else -> u.short
}

/* ------------------------------------------------------------------ */
/* Money and quantity                                                 */
/* ------------------------------------------------------------------ */

private val groupFmt = DecimalFormat("#,##,##0.##", DecimalFormatSymbols(Locale("en", "IN")))
private val groupFmt2 = DecimalFormat("#,##,##0.00", DecimalFormatSymbols(Locale("en", "IN")))

fun round2(v: Double): Double = (v * 100).roundToInt() / 100.0
fun round3(v: Double): Double = (v * 1000).roundToInt() / 1000.0

fun inr(value: Double, exact: Boolean = false): String {
    val r = round2(value)
    val body = if (exact || abs(r - r.toLong()) > 0.0001) groupFmt2.format(r) else groupFmt.format(r)
    return "₹$body"
}

fun fmtQty(q: Double, u: SellUnit, customUnit: String? = null): String {
    fun r(x: Double) = round3(x).let { if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString() }
    return when (u) {
        SellUnit.KG -> if (q < 1) "${r(q * 1000)} g" else "${r(q)} kg"
        SellUnit.L -> if (q < 1) "${r(q * 1000)} ml" else "${r(q)} L"
        SellUnit.PC, SellUnit.OPEN -> "× ${r(q)}"
        SellUnit.CUSTOM -> "${r(q)} ${customUnit?.ifBlank { "unit" } ?: "unit"}"
        else -> "${r(q)} ${u.short}"
    }
}

/* ------------------------------------------------------------------ */
/* Domain                                                             */
/* ------------------------------------------------------------------ */

@Serializable
data class PriceRule(val qty: Double = 1.0, val price: Double = 0.0)

@Serializable
data class Visual(
    /** emoji, image or none. Images are simulated in this UI testing build. */
    val kind: String = "emoji",
    val value: String = "🛒"
)

@Serializable
data class Product(
    val id: String,
    val name: String,
    val price: Double,
    val unit: SellUnit = SellUnit.PC,
    val customUnit: String? = null,
    val visual: Visual = Visual(),
    val color: String = "mint",
    val cats: List<String> = emptyList(),
    val mrp: Double? = null,
    val cost: Double? = null,
    val rules: List<PriceRule> = emptyList(),
    val specialPricing: Boolean = false,
    val barcodes: List<String> = emptyList(),
    val archived: Boolean = false
)

@Serializable
data class Category(val id: String, val name: String)

@Serializable
data class CartLine(
    val id: String,
    val productId: String,
    val name: String,
    val visual: Visual,
    val color: String,
    val unit: SellUnit,
    val customUnit: String? = null,
    val qty: Double,
    val rate: Double,
    val rules: List<PriceRule> = emptyList(),
    /** Shop-defined final total for this line, or null for the calculated total. */
    val custom: Double? = null
)

@Serializable
enum class PayMethod(val label: String) {
    CASH("Cash"), UPI("UPI"), CREDIT("Credit"), CUSTOM("Custom")
}

@Serializable
enum class BillStatus(val label: String, val short: String, val tone: String) {
    PAID("PAID", "Paid", "green"),
    UNPAID("UNPAID", "Unpaid", "amber"),
    PARTIAL("PARTIALLY PAID", "Part paid", "blue"),
    PENDING("PENDING", "Pending", "amber"),
    REFUNDED("REFUNDED", "Refunded", "purple"),
    CANCELLED("CANCELLED", "Cancelled", "grey"),
    FAILED("FAILED", "Failed", "red")
}

@Serializable
enum class ReceiptTemplate { MODERN, MINIMAL, THERMAL }

@Serializable
enum class PaperSize(val label: String, val widthMm: Int) {
    A4("A4", 210), A5("A5", 148), MM58("58 mm", 58), MM80("80 mm", 80)
}

@Serializable
data class Bill(
    val no: String,
    val date: String = "Today",
    val time: String = "",
    val dayOffset: Int = 0,
    val customer: String? = null,
    val phone: String? = null,
    val items: List<CartLine> = emptyList(),
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val method: PayMethod = PayMethod.CASH,
    val methodName: String? = null,
    val status: BillStatus = BillStatus.PAID,
    val ref: String? = null,
    val received: Double? = null,
    val paid: Double? = null,
    val archived: Boolean = false,
    val demo: Boolean = false,
    val manualConfirm: Boolean = false
)

@Serializable
data class Discount(val kind: String = "pct", val value: Double = 5.0)

@Serializable
data class Customer(val name: String = "", val phone: String = "", val sameWa: Boolean = true)

@Serializable
data class Store(
    val name: String = "My Store",
    val address: String = "Near Bus Stand, MG Road, Thrissur, Kerala 680001",
    val phone: String = "+91 98470 55210",
    val gstin: String = "32ABCDE1234F1Z5",
    val upiId: String = "mystore@okaxis",
    val hasLogo: Boolean = false,
    val logoEmoji: String = "🛍️"
)

@Serializable
data class Printer(val connected: Boolean = true, val name: String = "RPP02N · 58 mm", val paper: String = "58")

@Serializable
data class BarcodePrefs(
    val enabled: Boolean = false,
    val continuous: Boolean = true,
    val sound: Boolean = true,
    val vibrate: Boolean = true
)

@Serializable
data class LastScan(
    val productId: String = "",
    val code: String = "",
    val added: Double = 1.0,
    val at: Long = 0L
)

@Serializable
data class TaxPart(val key: String, val name: String, val rate: Double, val amount: Double)

/* ------------------------------------------------------------------ */
/* Totals and matching                                                */
/* ------------------------------------------------------------------ */

fun hitRule(qty: Double, rules: List<PriceRule>): PriceRule? =
    rules.firstOrNull { abs(it.qty - qty) < 0.0001 }

fun autoTotal(qty: Double, rate: Double, rules: List<PriceRule>): Double =
    hitRule(qty, rules)?.price ?: round2(qty * rate)

fun lineTotal(l: CartLine): Double = l.custom ?: autoTotal(l.qty, l.rate, l.rules)
fun cartSubtotal(cart: List<CartLine>): Double = round2(cart.sumOf { lineTotal(it) })

fun lineFrom(p: Product, qty: Double, custom: Double? = null, rate: Double = p.price): CartLine =
    CartLine(
        id = "${p.id}-${System.nanoTime().toString(36).takeLast(5)}",
        productId = p.id,
        name = p.name,
        visual = p.visual,
        color = p.color,
        unit = p.unit,
        customUnit = p.customUnit,
        qty = qty,
        rate = rate,
        rules = p.rules,
        custom = custom
    )

/* ------------------------------------------------------------------ */
/* Look and feel constants                                            */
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
    "neutral" to "#FFFFFF",
    "surface2" to "#EFF2EC",
    "lavenderSoft" to "#E6DFFF"
)

val COLOR_HEX_DARK = mapOf(
    "mint" to "#2B3A22",
    "blue" to "#1F3149",
    "lavender" to "#2D2846",
    "coral" to "#47231F",
    "peach" to "#45321A",
    "yellow" to "#403816",
    "pink" to "#452130",
    "neutral" to "#232823",
    "surface2" to "#232823",
    "lavenderSoft" to "#2D2846"
)

fun isHexColor(c: String) = Regex("^#[0-9a-fA-F]{6}$").matches(c)

fun colorHex(c: String, dark: Boolean): String =
    if (c.startsWith("#")) c else (if (dark) COLOR_HEX_DARK[c] else COLOR_HEX[c]) ?: (if (dark) "#232823" else "#FFFFFF")

fun luminance(hex: String): Double {
    val h = hex.removePrefix("#")
    if (h.length != 6) return 1.0
    fun part(i: Int): Double {
        val v = h.substring(i, i + 2).toIntOrNull(16)?.div(255.0) ?: 1.0
        return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * part(0) + 0.7152 * part(2) + 0.0722 * part(4)
}

/** Text ink for a pastel or custom colour. */
fun inkOn(color: String, dark: Boolean, appInk: Long): Long =
    if (color.startsWith("#")) (if (luminance(color) > 0.33) 0xFF202420 else 0xFFFFFFFF)
    else appInk

/* ------------------------------------------------------------------ */
/* Barcodes                                                           */
/* ------------------------------------------------------------------ */

/** Barcodes stay strings: leading zeroes are significant. */
fun normBarcode(raw: String) = raw.replace(Regex("\\s+"), "")

fun findByBarcode(products: List<Product>, code: String): Product? {
    val c = normBarcode(code)
    if (c.isEmpty()) return null
    return products.firstOrNull { it.barcodes.contains(c) }
}

/* ------------------------------------------------------------------ */
/* Time helpers                                                       */
/* ------------------------------------------------------------------ */

fun nowTime(): String =
    java.text.SimpleDateFormat("h:mm a", Locale.US).format(java.util.Date()).uppercase(Locale.US)

fun nextBillNo(prefix: String, bills: List<Bill>): String {
    val last = bills.maxOfOrNull { b -> b.no.filter { it.isDigit() }.toIntOrNull() ?: 0 } ?: 1048
    return "$prefix${maxOf(1048, last) + 1}"
}
