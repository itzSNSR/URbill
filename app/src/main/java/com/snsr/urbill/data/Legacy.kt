package com.snsr.urbill.data

import com.snsr.urbill.model.*
import com.snsr.urbill.state.AppState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import java.io.File

/* ------------------------------------------------------------------ */
/* v1.2 saved state: read-only mirror                                 */
/* ------------------------------------------------------------------ */

// Decode numeric tokens from the original text, avoiding a binary floating point round trip.
@Serializable
private data class LegacyRule(val qty: JsonPrimitive, val price: JsonPrimitive)

@Serializable
private data class LegacyVisual(val kind: String = "emoji", val value: String = "\uD83D\uDED2")

@Serializable
private data class LegacyProduct(
    val id: String = "",
    val name: String = "",
    val price: JsonPrimitive,
    val unit: String = "PC",
    val customUnit: String? = null,
    val visual: LegacyVisual = LegacyVisual(),
    val color: String = "mint",
    val cats: List<String> = emptyList(),
    val mrp: JsonPrimitive? = null,
    val cost: JsonPrimitive? = null,
    val rules: List<LegacyRule> = emptyList(),
    val specialPricing: Boolean = false,
    val barcodes: List<String> = emptyList(),
    val archived: Boolean = false,
    val trackStock: Boolean = false,
    val stock: JsonPrimitive = JsonPrimitive(0),
    val lowStock: JsonPrimitive? = null
)

@Serializable
private data class LegacyCategory(val id: String = "", val name: String = "")

@Serializable
private data class LegacyLine(
    val id: String = "",
    val productId: String = "",
    val name: String = "",
    val visual: LegacyVisual = LegacyVisual(),
    val color: String = "mint",
    val unit: String = "PC",
    val customUnit: String? = null,
    val qty: JsonPrimitive,
    val rate: JsonPrimitive,
    val rules: List<LegacyRule> = emptyList(),
    val custom: JsonPrimitive? = null
)

@Serializable
private data class LegacyCharge(
    val id: String = "",
    val name: String = "",
    val kind: String = "tax",
    val method: String = "pct",
    val value: JsonPrimitive = JsonPrimitive(0),
    val enabled: Boolean = false
)

@Serializable
private data class LegacyBillCharge(
    val id: String = "",
    val name: String = "",
    val kind: String = "tax",
    val method: String = "pct",
    val value: JsonPrimitive = JsonPrimitive(0),
    val amount: JsonPrimitive
)

@Serializable
private data class LegacyBill(
    val no: String = "",
    val date: String = "",
    val time: String = "",
    val dayOffset: Int = 0,
    val customer: String? = null,
    val phone: String? = null,
    val items: List<LegacyLine> = emptyList(),
    val discount: JsonPrimitive = JsonPrimitive(0),
    val total: JsonPrimitive,
    val method: String = "CASH",
    val methodName: String? = null,
    val status: String = "PAID",
    val ref: String? = null,
    val received: JsonPrimitive? = null,
    val paid: JsonPrimitive? = null,
    val archived: Boolean = false,
    val demo: Boolean = false,
    val manualConfirm: Boolean = false,
    val charges: List<LegacyBillCharge> = emptyList(),
    val subtotal: JsonPrimitive = JsonPrimitive(0),
    val epoch: Long = 0L
)

@Serializable
private data class LegacyDiscount(val kind: String, val value: JsonPrimitive)

@Serializable
private data class LegacyState(
    val cart: List<LegacyLine> = emptyList(),
    val discount: LegacyDiscount? = null,
    val manualCharges: Map<String, String> = emptyMap(),
    val payMethod: PayMethod = PayMethod.CASH,
    val cashReceived: String = "",
    val creditPaid: String = "",
    val customPayName: String = "",
    val products: List<LegacyProduct>,
    val categories: List<LegacyCategory> = emptyList(),
    val bills: List<LegacyBill>,
    val billSeq: Long = Repository.FIRST_BILL,
    val charges: List<LegacyCharge> = emptyList(),
    val taxOn: Boolean = false,
    val taxName: String = "GST",
    val taxRate: JsonPrimitive = JsonPrimitive(5),
    val tax2On: Boolean = false,
    val tax2Name: String = "Sales Tax",
    val tax2Rate: JsonPrimitive = JsonPrimitive(2)
)

data class LegacyImport(val snapshot: Snapshot, val state: AppState)

object LegacyReader {
    const val FILE_NAME = "urbill_state.json"
    private val json = Json { ignoreUnknownKeys = true }

    fun file(filesDir: File) = File(filesDir, FILE_NAME)

    fun read(filesDir: File): LegacyImport? {
        val source = file(filesDir)
        if (!source.exists()) return null
        val bytes = source.readBytes()
        val digest = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        val copy = File(filesDir, "urbill_state_recovery_$digest.json")
        if (!copy.exists()) {
            val temp = File.createTempFile("recovery", ".tmp", filesDir)
            temp.outputStream().use { it.write(bytes); it.fd.sync() }
            check(temp.renameTo(copy) || copy.exists()) { "Cannot save recovery copy" }
        }
        check(copy.readBytes().contentEquals(bytes)) { "Recovery copy verification failed" }
        return parse(bytes.decodeToString(throwOnInvalidSequence = true))
    }

    private fun JsonPrimitive.scaled(scale: Int): Long {
        require(content.length <= 40)
        val decimal = content.toBigDecimal()
        require(decimal.scale() in -30..30)
        return Money.roundHalfUp(decimal.movePointRight(scale))
    }

    private fun JsonPrimitive.money(): Long = scaled(2).also {
        require(Money.isValid(it) && content.toBigDecimal().signum() >= 0) { "Invalid legacy amount" }
    }

    private fun LegacyRule.convert() = PriceRule(qty.scaled(3), price.money()).also {
        require(it.qtyMilli in 1..Qty.MAX_MILLI)
    }

    private fun LegacyLine.convert(): CartLine {
        require(id.isNotBlank() && productId.isNotBlank() && qty.scaled(3) in 1..Qty.MAX_MILLI)
        return CartLine(id, productId, name, Visual(visual.kind, visual.value), color,
            SellUnit.valueOf(unit), customUnit, qty.scaled(3), rate.money(),
            rules.map { it.convert() }, custom?.money())
    }

    private fun unique(ids: List<String>) {
        require(ids.none { it.isBlank() } && ids.distinct().size == ids.size) { "Duplicate or missing legacy ID" }
    }

    fun parse(raw: String): LegacyImport {
        val obj = json.parseToJsonElement(raw).jsonObject
        val legacy = json.decodeFromJsonElement<LegacyState>(obj)
        val prefs = json.decodeFromJsonElement<AppState>(JsonObject(obj - setOf("demoProducts", "demoCategories")))
        val shop = obj["store"]?.jsonObject
        val customer = obj["customer"]?.jsonObject
        val products = legacy.products.map { p ->
            Product(p.id, p.name, p.price.money(), SellUnit.valueOf(p.unit), p.customUnit,
                Visual(p.visual.kind, p.visual.value), p.color, p.cats, p.mrp?.money(), p.cost?.money(),
                p.rules.map { it.convert() }, p.specialPricing, p.barcodes.map(::normBarcode), p.archived,
                p.trackStock, p.stock.scaled(3), p.lowStock?.scaled(3))
        }
        validateProducts(products)
        unique(legacy.categories.map { it.id })
        val categories = legacy.categories.filterNot { it.id == "all" }.map { Category(it.id, it.name) }
        val charges = legacy.charges.map {
            Charge(it.id, it.name, it.kind, it.method, it.value.money(), it.enabled)
        }.toMutableList()
        if (legacy.taxOn) charges += Charge("ch-legacy-1", legacy.taxName, value = legacy.taxRate.money(), enabled = true)
        if (legacy.tax2On) charges += Charge("ch-legacy-2", legacy.tax2Name, value = legacy.tax2Rate.money(), enabled = true)
        unique(charges.map { it.id })
        unique(legacy.bills.map { it.no })
        val ledger = linkedMapOf<String, List<LedgerEntry>>()
        val bills = legacy.bills.sortedByDescending { it.epoch }.mapIndexed { index, item ->
            val id = "v12-" + java.util.UUID.nameUUIDFromBytes(item.no.toByteArray())
            val method = PayMethod.valueOf(item.method)
            val status = BillStatus.valueOf(item.status)
            val lines = item.items.map { it.convert() }
            unique(lines.map { it.id })
            val subtotal = item.subtotal.money().takeIf { it > 0 } ?: cartSubtotal(lines)
            val discounts = item.discount.money()
            val fees = item.charges.map {
                BillCharge(it.id, it.name, it.kind, it.method, it.value.money(), it.amount.money())
            }
            val feeTotal = Money.sum(fees.map { it.amountPaise })
            val total = item.total.money()
            require(subtotal == cartSubtotal(lines) && discounts <= subtotal &&
                Math.addExact(subtotal - discounts, feeTotal) == total) { "Legacy bill totals disagree" }
            val paid = item.paid?.money() ?: when (status) {
                BillStatus.PAID -> total
                BillStatus.PARTIAL -> error("Legacy partial payment has no amount")
                else -> 0L
            }
            require(paid <= total && when (status) {
                BillStatus.PAID -> paid == total
                BillStatus.PARTIAL -> paid in 1 until total
                BillStatus.UNPAID -> paid == 0L
                else -> true
            }) { "Legacy payment needs review" }
            val at = item.epoch.coerceAtLeast(0)
            if (paid > 0) ledger[id] = listOf(LedgerEntry("pay-$id", 1, LedgerKind.PAYMENT, paid, method,
                item.methodName, item.ref, "Imported from v1.2", at, item.manualConfirm))
            Bill(no = item.no, id = id, seq = (legacy.bills.size - index).toLong(), createdAtMs = at,
                localDate = if (at > 0) localDateOf(at) else "", items = lines,
                subtotalPaise = subtotal, discountPaise = discounts, charges = fees, chargesPaise = feeTotal,
                totalPaise = total, customer = item.customer, phone = item.phone, status = status,
                archived = item.archived, details = SaleDetails(method, item.methodName, item.received?.money(),
                    item.ref, item.manualConfirm, legacyDate = item.date, legacyTime = item.time,
                    uncertainDemo = item.demo, zoneId = zone().id))
        }
        val cart = legacy.cart.map { it.convert() }
        unique(cart.map { it.id })
        val snapshot = Snapshot(products, categories, bills, ledger, charges)
        val state = prefs.copy(
            store = prefs.store.copy(taxId = shop?.get("gstin")?.jsonPrimitive?.content ?: prefs.store.taxId),
            cart = cart, discount = legacy.discount?.let { Discount(if (it.kind == "flat") "fixed" else it.kind, it.value.money()) },
            customer = customer?.let { json.decodeFromJsonElement<Customer>(it).copy(
                sameWhatsapp = it["sameWa"]?.jsonPrimitive?.boolean ?: true) } ?: Customer(),
            payMethod = legacy.payMethod, cashReceived = legacy.cashReceived, creditPaid = legacy.creditPaid,
            customPayName = legacy.customPayName, manualCharges = legacy.manualCharges,
            billSeq = nextSequence(snapshot, legacy.billSeq), charges = charges,
            lastBackup = prefs.lastBackup.takeUnless { it.startsWith("Today, 9:02 AM") }.orEmpty()
        )
        state.totals
        return LegacyImport(snapshot, state)
    }
}
