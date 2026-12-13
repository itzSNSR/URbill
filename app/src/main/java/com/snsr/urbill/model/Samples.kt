package com.snsr.urbill.model

import java.time.LocalDate
import java.time.ZoneId

/* ------------------------------------------------------------------ */
/* Practice catalogue                                                 */
/* ------------------------------------------------------------------ */

/*
 * Everything in this file is PRACTICE data. It is stored with `demo = true` on every bill and
 * every product id carries the `demo-` prefix, so the live shop can be cleared of it in one
 * action without touching a single real record.
 */

val SAMPLE_CATEGORIES = listOf(
    Category("grocery", "Grocery"),
    Category("meat", "Meat"),
    Category("veg", "Vegetables"),
    Category("drinks", "Drinks"),
    Category("bakery", "Bakery")
)

private const val DEMO = "demo-"

val SAMPLE_PRODUCTS: List<Product> = listOf(
    Product(
        id = DEMO + "chicken", name = "Chicken", pricePaise = 16000, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83C\uDF57"), color = "peach", cats = listOf("meat"),
        costPaise = 12800, barcodes = listOf("2100160000004"),
        specialPricing = true, rules = listOf(PriceRule(1000, 16000), PriceRule(2000, 30000), PriceRule(5000, 72000))
    ),
    Product(
        id = DEMO + "fish", name = "Pomfret Fish", pricePaise = 18000, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83D\uDC1F"), color = "blue", cats = listOf("meat"), costPaise = 14000
    ),
    Product(
        id = DEMO + "milk", name = "Milk", pricePaise = 2800, unit = SellUnit.PC,
        visual = Visual("emoji", "\uD83E\uDD5B"), color = "lavender", cats = listOf("grocery", "drinks"),
        mrpPaise = 3000, costPaise = 2500, barcodes = listOf("8901262010016")
    ),
    Product(
        id = DEMO + "tomato", name = "Tomato", pricePaise = 4000, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83C\uDF45"), color = "coral", cats = listOf("veg"), costPaise = 2800
    ),
    Product(
        id = DEMO + "carrot", name = "Carrot", pricePaise = 6000, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83E\uDD55"), color = "yellow", cats = listOf("veg"), costPaise = 4400
    ),
    Product(
        id = DEMO + "rice", name = "Rice", pricePaise = 5500, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83C\uDF5A"), color = "neutral", cats = listOf("grocery"), costPaise = 4600
    ),
    Product(
        id = DEMO + "egg", name = "Egg", pricePaise = 700, unit = SellUnit.PC,
        visual = Visual("emoji", "\uD83E\uDD5A"), color = "yellow", cats = listOf("grocery"),
        costPaise = 550, barcodes = listOf("8906001200017")
    ),
    Product(
        id = DEMO + "bread", name = "Bread", pricePaise = 4000, unit = SellUnit.PC,
        visual = Visual("emoji", "\uD83C\uDF5E"), color = "peach", cats = listOf("bakery", "grocery"),
        mrpPaise = 4500, costPaise = 3200, barcodes = listOf("8904004400113")
    ),
    Product(
        id = DEMO + "legpiece", name = "Chicken Leg Piece", pricePaise = 22000, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83C\uDF56"), color = "pink", cats = listOf("meat"), costPaise = 18000
    ),
    Product(
        id = DEMO + "sardine", name = "Sardine", pricePaise = 14000, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83D\uDC20"), color = "blue", cats = listOf("meat"), costPaise = 11000
    ),
    Product(
        id = DEMO + "onion", name = "Onion", pricePaise = 3500, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83E\uDDC5"), color = "lavender", cats = listOf("veg"), costPaise = 2600
    ),
    Product(
        id = DEMO + "atta", name = "Atta", pricePaise = 4800, unit = SellUnit.KG,
        visual = Visual("emoji", "\uD83C\uDF3E"), color = "mint", cats = listOf("grocery"),
        costPaise = 4000, barcodes = listOf("8901030700187")
    ),
    Product(
        id = DEMO + "oil", name = "Coconut Oil 1 L", pricePaise = 21000, unit = SellUnit.PC,
        visual = Visual("none", ""), color = "#BFE3D0", cats = listOf("grocery"),
        mrpPaise = 23000, costPaise = 18500, barcodes = listOf("0890123456782")
    ),
    Product(
        id = DEMO + "banana", name = "Banana", pricePaise = 6000, unit = SellUnit.DOZEN,
        visual = Visual("emoji", "\uD83C\uDF4C"), color = "yellow", cats = listOf("veg"), costPaise = 4500
    ),
    Product(
        id = DEMO + "cola", name = "Cola 750 ml", pricePaise = 4000, unit = SellUnit.PC,
        visual = Visual("emoji", "\uD83E\uDD64"), color = "pink", cats = listOf("drinks"),
        mrpPaise = 4000, costPaise = 3200, barcodes = listOf("8901764012273")
    ),
    Product(
        id = DEMO + "tea", name = "Tea Powder 250 g", pricePaise = 12000, unit = SellUnit.PACKET,
        visual = Visual("emoji", "\u2615"), color = "peach", cats = listOf("grocery", "drinks"),
        mrpPaise = 13000, costPaise = 9800, barcodes = listOf("8901725181222")
    ),
    Product(
        id = DEMO + "potato", name = "Potato", pricePaise = 3000, unit = SellUnit.KG,
        visual = Visual("none", ""), color = "neutral", cats = listOf("veg"), costPaise = 2200
    ),
    Product(
        id = DEMO + "choco", name = "Dark Chocolate", pricePaise = 9900, unit = SellUnit.PC,
        visual = Visual("emoji", "\uD83C\uDF6B"), color = "#5B3A29", cats = listOf("bakery"),
        mrpPaise = 11000, costPaise = 7500, barcodes = listOf("8901233021232")
    ),
    Product(
        id = DEMO + "rusk", name = "Milk Rusk", pricePaise = 3500, unit = SellUnit.PACKET,
        visual = Visual("emoji", "\uD83E\uDD56"), color = "peach", cats = listOf("bakery"),
        costPaise = 2700, barcodes = listOf("8901063019485")
    ),
    Product(
        id = DEMO + "water", name = "Water 1 L", pricePaise = 2000, unit = SellUnit.PC,
        visual = Visual("emoji", "\uD83D\uDCA7"), color = "blue", cats = listOf("drinks"),
        mrpPaise = 2000, costPaise = 1200, barcodes = listOf("8906017290019")
    )
)

/* ------------------------------------------------------------------ */
/* Practice bills                                                     */
/* ------------------------------------------------------------------ */

private fun demoProduct(id: String): Product = SAMPLE_PRODUCTS.first { it.id == DEMO + id }

private fun dayStart(daysAgo: Long): Long {
    val zone = ZoneId.systemDefault()
    return LocalDate.now(zone).minusDays(daysAgo).atStartOfDay(zone).toInstant().toEpochMilli()
}

private fun at(daysAgo: Long, hour: Int, minute: Int): Long =
    dayStart(daysAgo) + (hour * 60L + minute) * 60_000L

private class DemoPayment(val amountPaise: Long, val method: PayMethod, val ref: String? = null)

private fun demoBill(
    number: Long,
    daysAgo: Long,
    hour: Int,
    minute: Int,
    lines: List<Triple<String, Long, Long?>>,
    status: BillStatus,
    payment: DemoPayment? = null,
    customer: String? = null,
    phone: String? = null,
    discountPaise: Long = 0L
): Bill {
    val created = at(daysAgo, hour, minute)
    val items = lines.map { (id, qtyMilli, override) ->
        val product = demoProduct(id)
        lineFrom(product, qtyMilli, override = override).copy(id = "demo-line-$number-$id")
    }
    val subtotal = cartSubtotal(items)
    return Bill(
        no = "MS-$number",
        id = "demo-bill-$number",
        seq = number,
        createdAtMs = created,
        localDate = localDateOf(created),
        items = items,
        subtotalPaise = subtotal,
        discountPaise = discountPaise,
        charges = emptyList(),
        chargesPaise = 0L,
        totalPaise = subtotal - discountPaise,
        customer = customer,
        phone = phone,
        status = status,
        cancelledAtMs = if (status == BillStatus.CANCELLED) created else null,
        cancelReason = if (status == BillStatus.CANCELLED) "Practice bill" else null,
        details = SaleDetails(payment?.method ?: if (status == BillStatus.UNPAID) PayMethod.CREDIT else PayMethod.CASH,
            ref = payment?.ref),
        payments = if (status !in listOf(BillStatus.PAID, BillStatus.PARTIAL, BillStatus.REFUNDED)) emptyList()
            else listOf(LedgerEntry("demo-pay-$number", 1, LedgerKind.PAYMENT,
                if (status == BillStatus.PARTIAL) checkNotNull(payment).amountPaise else subtotal - discountPaise,
                payment?.method ?: PayMethod.CASH, ref = payment?.ref, atEpochMs = created, note = "Practice data")) +
                if (status == BillStatus.REFUNDED) listOf(LedgerEntry("demo-refund-$number", 2, LedgerKind.REFUND,
                    subtotal - discountPaise, payment?.method ?: PayMethod.CASH, atEpochMs = created)) else emptyList(),
        demo = true
    )
}

/** Practice bills and their ledger rows. Generated once per app process, relative to today. */
fun demoBillsAndLedger(): Pair<List<Bill>, Map<String, List<LedgerEntry>>> {
    val bills = listOf(
        demoBill(
            1048, 0, 11, 42,
            listOf(Triple("chicken", 1500, null), Triple("onion", 1000, null), Triple("tomato", 500, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.UPI, "534812907766"), "Anil Kumar", "98470 12345"
        ),
        demoBill(
            1047, 0, 11, 5,
            listOf(Triple("milk", 2000, null), Triple("bread", 1000, null), Triple("egg", 12000, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.CASH)
        ),
        demoBill(
            1046, 0, 10, 31,
            listOf(Triple("rice", 5000, null), Triple("atta", 5000, null), Triple("oil", 1000, null), Triple("tea", 1000, null)),
            BillStatus.UNPAID, null, "Fathima Stores", "94461 77881"
        ),
        demoBill(
            1045, 0, 9, 58,
            listOf(Triple("fish", 1000, null), Triple("sardine", 500, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.UPI), "Priya Menon"
        ),
        demoBill(
            1044, 1, 19, 12,
            listOf(Triple("chicken", 2000, 30000L), Triple("legpiece", 500, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.CASH), discountPaise = 1000
        ),
        demoBill(
            1043, 1, 17, 40,
            listOf(Triple("cola", 3000, null), Triple("water", 2000, null), Triple("choco", 1000, null)),
            BillStatus.REFUNDED, DemoPayment(0, PayMethod.UPI), "Rahul Nair"
        ),
        demoBill(
            1042, 2, 13, 15,
            listOf(Triple("banana", 1000, null), Triple("carrot", 1000, null), Triple("potato", 2000, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.CASH)
        ),
        demoBill(
            1041, 3, 18, 22,
            listOf(Triple("rice", 10000, null), Triple("oil", 2000, null)),
            BillStatus.UNPAID, null, "Suresh Hotel", "90370 44210"
        ),
        demoBill(
            1040, 4, 8, 5,
            listOf(Triple("milk", 4000, null), Triple("rusk", 2000, null)),
            BillStatus.CANCELLED
        ),
        demoBill(
            1039, 5, 12, 48,
            listOf(Triple("chicken", 3000, null), Triple("egg", 30000, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.UPI), "Hotel Malabar"
        ),
        demoBill(
            1038, 6, 16, 10,
            listOf(Triple("tea", 1000, null), Triple("rusk", 1000, null)),
            BillStatus.PARTIAL, DemoPayment(10000, PayMethod.CREDIT), "Maya Bhavan", "98950 66112"
        ),
        demoBill(
            1037, 8, 10, 20,
            listOf(Triple("chicken", 1000, null), Triple("onion", 2000, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.CASH)
        ),
        demoBill(
            1036, 12, 18, 45,
            listOf(Triple("milk", 3000, null), Triple("bread", 2000, null)),
            BillStatus.PAID, DemoPayment(0, PayMethod.UPI), "Anu Joseph", "98460 33120"
        )
    )
    val ledger = bills.associate { bill -> bill.id to bill.payments }
    return bills to ledger
}

/** Old name kept for screens that only need the catalogue counts. */
val SAMPLE_BILLS: List<Bill> get() = demoBillsAndLedger().first

/* ------------------------------------------------------------------ */
/* Emoji suggestions                                                  */
/* ------------------------------------------------------------------ */

private val EMOJI_DB = linkedMapOf(
    "chicken" to listOf("\uD83C\uDF57", "\uD83D\uDC14", "\uD83C\uDF56", "\uD83E\uDD69", "\uD83D\uDC13"),
    "fish" to listOf("\uD83D\uDC1F", "\uD83D\uDC20", "\uD83E\uDD88", "\uD83C\uDF64", "\uD83E\uDD90"),
    "milk" to listOf("\uD83E\uDD5B", "\uD83C\uDF7C", "\uD83D\uDC04", "\uD83E\uDDC8"),
    "tomato" to listOf("\uD83C\uDF45", "\uD83E\uDD6B", "\uD83C\uDF36"),
    "egg" to listOf("\uD83E\uDD5A", "\uD83C\uDF73", "\uD83D\uDC23"),
    "bread" to listOf("\uD83C\uDF5E", "\uD83E\uDD56", "\uD83E\uDD50", "\uD83E\uDD6A"),
    "rice" to listOf("\uD83C\uDF5A", "\uD83C\uDF3E", "\uD83C\uDF59", "\uD83C\uDF58"),
    "apple" to listOf("\uD83C\uDF4E", "\uD83C\uDF4F", "\uD83C\uDF50"),
    "mango" to listOf("\uD83E\uDD6D", "\uD83C\uDF51"),
    "tea" to listOf("\u2615", "\uD83C\uDF75", "\uD83E\uDED6"),
    "onion" to listOf("\uD83E\uDDC5", "\uD83E\uDDC4"),
    "carrot" to listOf("\uD83E\uDD55", "\uD83E\uDD6C"),
    "banana" to listOf("\uD83C\uDF4C"),
    "default" to listOf("\uD83D\uDED2", "\uD83D\uDCE6", "\uD83C\uDFF7", "\uD83D\uDECD")
)

fun suggestEmojis(name: String): List<String> {
    val n = name.lowercase()
    val key = EMOJI_DB.keys.firstOrNull { it != "default" && (n.contains(it) || (n.length >= 3 && it.startsWith(n))) }
    return EMOJI_DB[key ?: "default"]!!
}
