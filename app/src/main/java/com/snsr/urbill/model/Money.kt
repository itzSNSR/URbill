package com.snsr.urbill.model

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Money rules for URbill. Legacy Paise field names hold minor units.
 *
 * All authoritative amounts are **integer paise** (`Long`). Nothing financial is ever stored or
 * calculated with `Double`/`Float`.
 *
 * Rounding policy (single policy, used everywhere: cart, receipt, stats, exports):
 *  - a line amount is `qty x rate`, rounded HALF_UP to the nearest paise;
 *  - percentages are expressed in basis points (1% = 100 bp, 0.01% = 1 bp) and applied to the
 *    discounted subtotal, rounded HALF_UP to the nearest paise, never compounding;
 *  - flat and manual amounts are already paise, so they are never re-rounded;
 *  - a bill total is `sum(lines) - discount + sum(charges)` in exact integer arithmetic.
 */
object Money {

    /**
     * The currency the shop bills in right now.
     *
     * Set once by the store when settings load and whenever the owner changes it. Display helpers
     * read it, so every screen follows the setting without threading a currency parameter through
     * hundreds of call sites. A completed bill does **not** read this: it carries its own
     * snapshot, so an old rupee bill keeps printing in rupees after the shop switches to dollars.
     */
    @Volatile
    var active: Currency = Currencies.INR
        private set

    /** Only the store calls this, so a screen can never change the shop currency by accident. */
    var language: String = "en"
        private set

    fun setActive(currency: Currency, locale: String = "en") {
        language = locale
        active = currency
    }

    /** ₹9,99,99,99,999.99 — a hard ceiling that keeps sums far from Long overflow. */
    const val MAX_PAISE: Long = 999_999_999_999L
    const val MAX_BP: Int = 10_000

    private val HUNDRED = BigDecimal(100)
    private val THOUSAND = BigDecimal(1000)
    private val TEN_K = BigDecimal(10_000)

    fun roundHalfUp(value: BigDecimal): Long =
        value.setScale(0, RoundingMode.HALF_UP).longValueExact()

    fun isValid(value: Long): Boolean = value in 0..MAX_PAISE

    /** Exact `qty x rate` in paise. [qtyMilli] is thousandths of a unit. */
    fun lineAmount(qtyMilli: Long, ratePaise: Long): Long {
        require(qtyMilli in 0..Qty.MAX_MILLI && isValid(ratePaise))
        return roundedMulDiv(BigDecimal(qtyMilli), BigDecimal(ratePaise), THOUSAND)
    }

    /** [bp] basis points of [base] in paise (5% = 500 bp). */
    fun percentOf(base: Long, bp: Int): Long {
        require(base >= 0 && bp in 0..MAX_BP)
        return roundedMulDiv(BigDecimal(base), BigDecimal(bp), TEN_K)
    }

    private fun roundedMulDiv(a: BigDecimal, b: BigDecimal, divisor: BigDecimal): Long {
        val exact = a.multiply(b).divide(divisor, 0, RoundingMode.HALF_UP)
        return exact.longValueExact().coerceAtLeast(0L)
    }

    /** Basis points displayed as a human percentage: 500 -> "5", 425 -> "4.25". */
    fun bpText(bp: Int): String {
        return BigDecimal.valueOf(bp.toLong(), 2).stripTrailingZeros().toPlainString()
    }

    /** Percentage text -> basis points. Accepts "5", "5.5", "4,25". Null when unusable. */
    fun parseBp(raw: String, max: Int = MAX_BP): Int? {
        val bp = parse(raw.replace(',', '.'), max.toLong(), Currencies.INR)?.toInt() ?: return null
        return if (bp in 0..max) bp else null
    }

    /**
     * Rupees as a number -> paise, HALF_UP.
     *
     * Only for values that came back out of a display projection ([asRupees]); UI text is parsed
     * with [parse] so no floating point ever reaches the ledger.
     */
    fun fromRupees(rupees: Double): Long {
        if (!rupees.isFinite()) return 0L
        return BigDecimal.valueOf(rupees).multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).longValueExactOrNull() ?: 0L
    }

    /**
     * Typed amount -> whole minor units. "1,234.5" -> 123450 in a 2-decimal currency.
     *
     * [currency] defaults to the active shop currency, so a three-decimal currency keeps its
     * thousandths and a zero-decimal currency stores whole units. Extra fraction digits are
     * rounded half-up, never truncated and never held as a `Double`.
     */
    fun parse(raw: String, max: Long = MAX_PAISE, currency: Currency = active): Long? {
        val cleaned = cleanNumber(raw) ?: return null
        val dec = cleaned.toBigDecimalOrNull() ?: return null
        if (dec.signum() < 0) return null
        // Rounding is explicit and half-up, so a typed 123.445 in a 2-decimal currency becomes
        // exactly 12345 minor units instead of a floating-point approximation.
        val minor = dec.multiply(BigDecimal.valueOf(currency.scale)).setScale(0, RoundingMode.HALF_UP)
            .longValueExactOrNull() ?: return null
        return if (minor in 0..max) minor else null
    }

    private fun BigDecimal.longValueExactOrNull(): Long? = try {
        longValueExact()
    } catch (_: ArithmeticException) {
        null
    }

    fun cleanNumber(raw: String): String? {
        val text = raw.trim()
        if (text.length !in 1..32) return null
        return when {
            text.matches(Regex("""(?:\d+\.?\d*|\.\d+)""")) -> text
            text.matches(Regex("""\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d{1,2}(?:,\d{2})+,\d{3}(?:\.\d+)?""")) -> text.replace(",", "")
            else -> null
        }
    }

    fun text(paise: Long): String = Moneys.text(paise, active)

    /**
     * "1234.5" -> "₹1,234.50" for a rupee shop, "$1,234.50" for a dollar shop.
     *
     * [currency] defaults to the active shop currency. Pass a bill's own snapshot when rendering
     * history so old bills keep their original money.
     */
    fun inr(paise: Long, exact: Boolean = false, currency: Currency = active): String =
        Moneys.format(paise, currency, exact)

    /** Compact form for stat cards: ₹1.2L, $3.4k. */
    fun inrShort(paise: Long, currency: Currency = active): String = Moneys.short(paise, currency)

    private fun trimZeros(v: Double): String {
        val s = String.format(java.util.Locale.US, "%.1f", v)
        return s.trimEnd('0').trimEnd('.')
    }

    /** Indian digit grouping: 12,34,567. */
    fun groupIndian(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val head = digits.substring(0, digits.length - 3)
        val tail = digits.substring(digits.length - 3)
        val sb = StringBuilder()
        var count = 0
        for (i in head.length - 1 downTo 0) {
            sb.append(head[i])
            count++
            if (count % 2 == 0 && i != 0) sb.append(',')
        }
        return sb.reverse().toString() + "," + tail
    }

    /** Sum that refuses to overflow silently. */
    fun sum(values: Iterable<Long>): Long {
        return values.fold(0L) { total, value -> Math.addExact(total, value) }
    }
}

/**
 * Quantities are exact thousandths of the selling unit (`qtyMilli`), never `Double`.
 * 1 piece = 1000; 1.250 kg = 1250.
 */
object Qty {
    const val SCALE: Long = 1000L
    const val MAX_MILLI: Long = 999_999_999L

    /** Trimmed text: 2000 -> "2", 1250 -> "1.25", 1 -> "0.001". */
    fun text(milli: Long): String {
        val negative = milli < 0
        val abs = if (negative) -milli else milli
        val whole = abs / SCALE
        val frac = (abs % SCALE).toInt()
        val base = if (frac == 0) whole.toString()
        else (whole.toString() + "." + frac.toString().padStart(3, '0').trimEnd('0'))
        return if (negative) "-$base" else base
    }

    fun parse(raw: String, maxMilli: Long = MAX_MILLI): Long? {
        val cleaned = Money.cleanNumber(raw) ?: return null
        val dec = cleaned.toBigDecimalOrNull() ?: return null
        if (dec.signum() < 0) return null
        val milli = try { Money.roundHalfUp(dec.movePointRight(3)) } catch (_: ArithmeticException) { return null }
        return if (milli in 0..maxMilli) milli else null
    }

    fun stock(raw: String): Long? {
        val value = parse(raw.removePrefix("-"), Long.MAX_VALUE) ?: return null
        return if (raw.startsWith("-")) -value else value
    }

    /** Quantity as a `Double` only for non-financial display helpers (chart scaling). */
    fun toDouble(milli: Long): Double = milli / SCALE.toDouble()

}
