package com.snsr.urbill.data

import com.snsr.urbill.model.Bill
import com.snsr.urbill.model.BillCharge
import com.snsr.urbill.model.BillStatus
import com.snsr.urbill.model.CartLine
import com.snsr.urbill.model.Currencies
import com.snsr.urbill.model.Currency
import com.snsr.urbill.model.Category
import com.snsr.urbill.model.Charge
import com.snsr.urbill.model.LedgerEntry
import com.snsr.urbill.model.LedgerKind
import com.snsr.urbill.model.PayMethod
import com.snsr.urbill.model.PriceRule
import com.snsr.urbill.model.Product
import com.snsr.urbill.model.SellUnit
import com.snsr.urbill.model.Visual
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

/**
 * JSON payloads inside rows use a strict reader: a damaged payload fails loudly rather than
 * silently becoming an empty list, because an empty list can destroy a bill's contents.
 */
private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private inline fun <reified T> decode(raw: String?): T {
    require(!raw.isNullOrBlank()) { "Missing record data" }
    return try {
        json.decodeFromString<T>(raw)
    } catch (error: Exception) {
        throw IllegalStateException("Stored record is unreadable: ${error.message}", error)
    }
}

/** Uses an explicit serializer: the plain `encodeToString(value)` overload is not visible here. */
private inline fun <reified T> encode(value: T): String = json.encodeToString(serializer<T>(), value)

internal val lineList = ListSerializer(CartLine.serializer())
internal val chargeList = ListSerializer(BillCharge.serializer())

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    name = name,
    pricePaise = pricePaise,
    unit = SellUnit.valueOf(unit),
    customUnit = customUnit,
    visual = Visual(visualKind, visualValue),
    color = color,
    cats = decode(catsJson),
    mrpPaise = mrpPaise,
    costPaise = costPaise,
    rules = decode(rulesJson),
    specialPricing = specialPricing,
    barcodes = decode(barcodesJson),
    archived = archived,
    trackStock = trackStock,
    stockMilli = stockMilli,
    lowStockMilli = lowStockMilli,
    currency = currencyJson?.let { decode<Currency>(it) } ?: Currencies.INR
)

fun Product.toEntity(index: Int): ProductEntity = ProductEntity(
    id = id,
    name = name,
    pricePaise = pricePaise,
    unit = unit.name,
    customUnit = customUnit,
    visualKind = visual.kind,
    visualValue = visual.value,
    color = color,
    catsJson = encode(cats),
    mrpPaise = mrpPaise,
    costPaise = costPaise,
    rulesJson = encode(rules),
    specialPricing = specialPricing,
    barcodesJson = encode(barcodes),
    archived = archived,
    trackStock = trackStock,
    stockMilli = stockMilli,
    lowStockMilli = lowStockMilli,
    sortIndex = index,
    currencyJson = encode(currency)
)

fun CategoryEntity.toDomain(): Category = Category(id, name)

fun Category.toEntity(index: Int): CategoryEntity = CategoryEntity(id, name, index)

fun BillEntity.toDomain(): Bill = Bill(
    no = no,
    details = detailsJson?.let { json.decodeFromString<com.snsr.urbill.model.SaleDetails>(it) },
    id = id,
    seq = seq,
    createdAtMs = createdAtMs,
    localDate = localDate,
    items = decode(itemsJson),
    subtotalPaise = subtotalPaise,
    discountPaise = discountPaise,
    discountKind = discountKind,
    discountValue = discountValue,
    charges = decode(chargesJson),
    chargesPaise = chargesPaise,
    totalPaise = totalPaise,
    customer = customer,
    phone = phone,
    status = BillStatus.valueOf(status),
    cancelledAtMs = cancelledAtMs,
    cancelReason = cancelReason,
    demo = demo,
    note = note,
    archived = archived,
    currencyCode = currencyCode,
    currencySnapshot = currencyJson?.let { decode<Currency>(it) }
)

fun Bill.toEntity(): BillEntity = BillEntity(
    id = id,
    no = no,
    seq = seq,
    createdAtMs = createdAtMs,
    localDate = localDate,
    detailsJson = details?.let { encode(it) },
    itemsJson = json.encodeToString(lineList, items),
    subtotalPaise = subtotalPaise,
    discountPaise = discountPaise,
    discountKind = discountKind,
    discountValue = discountValue,
    chargesJson = json.encodeToString(chargeList, charges),
    chargesPaise = chargesPaise,
    totalPaise = totalPaise,
    customer = customer,
    phone = phone,
    status = status.name,
    cancelledAtMs = cancelledAtMs,
    cancelReason = cancelReason,
    demo = demo,
    note = note,
    archived = archived,
    currencyCode = currencyCode,
    currencyJson = currencySnapshot?.let { encode(it) }
)

fun LedgerEntity.toDomain(): LedgerEntry = LedgerEntry(
    id = id,
    seq = seq,
    kind = LedgerKind.valueOf(kind),
    amountPaise = amountPaise,
    method = requireNotNull(PayMethod.of(method)),
    methodName = methodName,
    ref = ref,
    note = note,
    atEpochMs = atEpochMs,
    manual = manual
)

fun LedgerEntry.toEntity(billId: String): LedgerEntity = LedgerEntity(
    id = id,
    billId = billId,
    seq = seq,
    kind = kind.name,
    amountPaise = amountPaise,
    method = method.key,
    methodName = methodName,
    ref = ref,
    note = note,
    atEpochMs = atEpochMs,
    manual = manual
)

fun ChargeEntity.toDomain(): Charge = Charge(
    id = id,
    name = name,
    kind = kind,
    method = method,
    value = value,
    enabled = enabled,
    regName = regName,
    regNumber = regNumber,
    showRegOnReceipt = showRegOnReceipt,
    currency = currencyJson?.let { decode<Currency>(it) } ?: Currencies.INR
)

fun Charge.toEntity(index: Int): ChargeEntity = ChargeEntity(
    id = id,
    name = name,
    kind = kind,
    method = method,
    value = value,
    enabled = enabled,
    regName = regName,
    regNumber = regNumber,
    showRegOnReceipt = showRegOnReceipt,
    sortIndex = index,
    currencyJson = encode(currency)
)

/** A permanently deleted bill. Kept forever so a bill number is never silently reused. */
@Serializable
data class Tombstone(
    val billId: String,
    val no: String,
    val totalPaise: Long,
    val deletedAtMs: Long,
    val deletedBy: String = "owner",
    val reason: String? = null,
    val items: List<CartLine> = emptyList()
)

fun TombstoneEntity.toDomain(): Tombstone = Tombstone(
    billId = billId,
    no = no,
    totalPaise = totalPaise,
    deletedAtMs = deletedAtMs,
    deletedBy = deletedBy,
    reason = reason,
    items = decode(itemsJson)
)

fun Tombstone.toEntity(): TombstoneEntity = TombstoneEntity(
    billId = billId,
    no = no,
    totalPaise = totalPaise,
    deletedAtMs = deletedAtMs,
    deletedBy = deletedBy,
    reason = reason,
    itemsJson = json.encodeToString(lineList, items)
)

/** The full store snapshot read in one pass. */
data class Snapshot(
    val products: List<Product>,
    val categories: List<Category>,
    val bills: List<Bill>,
    val ledger: Map<String, List<LedgerEntry>>,
    val charges: List<Charge>,
    val tombstones: List<Tombstone> = emptyList()
)

suspend fun UrbillDao.snapshot(): Snapshot {
    val grouped = LinkedHashMap<String, MutableList<LedgerEntry>>()
    for (row in ledger()) grouped.getOrPut(row.billId) { mutableListOf() }.add(row.toDomain())
    return Snapshot(
        products = products().map { it.toDomain() },
        categories = categories().map { it.toDomain() },
        bills = bills().map { it.toDomain() },
        ledger = grouped,
        charges = charges().map { it.toDomain() },
        tombstones = tombstones().map { it.toDomain() }
    )
}

suspend fun UrbillDao.writeSnapshot(snapshot: Snapshot) {
    replaceAll(
        products = snapshot.products.mapIndexed { index, product -> product.toEntity(index) },
        categories = snapshot.categories.mapIndexed { index, category -> category.toEntity(index) },
        bills = snapshot.bills.map { it.toEntity() },
        ledger = snapshot.ledger.flatMap { (billId, entries) -> entries.map { it.toEntity(billId) } },
        charges = snapshot.charges.mapIndexed { index, charge -> charge.toEntity(index) }
    )
    clearTombstones()
    for (tombstone in snapshot.tombstones) putTombstone(tombstone.toEntity())
}
