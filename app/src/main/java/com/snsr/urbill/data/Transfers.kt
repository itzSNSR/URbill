package com.snsr.urbill.data

import com.snsr.urbill.model.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

/**
 * Real bill and product exchange files.
 *
 * The JSON wrapper is lossless: every bill line, charge, tender snapshot and payment event is
 * included. CSV and XLSX carry the same fields; complex sub-records (items, charges, details,
 * payments) are JSON text inside one cell. This keeps a spreadsheet editable without inventing
 * data: an import never guesses a total or a payment, it validates the values it was given.
 */
object TransferJson {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
        prettyPrint = false
    }
}

data class TransferParse<T>(val items: List<T>, val invalid: List<String>) {
    val ok: Boolean get() = invalid.isEmpty()
}

@Serializable
private data class BillFile(
    val format: String = "urbill.bills",
    val version: Int = 1,
    val exportedAtMs: Long = 0L,
    val bills: List<Bill> = emptyList()
)

@Serializable
private data class ProductFile(
    val format: String = "urbill.products",
    val version: Int = 1,
    val exportedAtMs: Long = 0L,
    val categories: List<Category> = emptyList(),
    val products: List<Product> = emptyList()
)

private val BILL_HEADERS = listOf(
    "Bill ID", "Bill number", "Seq", "Created at", "Local date", "Customer", "Phone", "Status",
    "Method", "Method name", "Subtotal", "Discount", "Discount kind", "Discount value",
    "Charges total", "Total", "Paid", "Refunded", "Demo", "Archived", "Note",
    "Items", "Charges", "Details", "Payments", "Currency", "Symbol", "Decimals", "National number"
)

private val PRODUCT_HEADERS = listOf(
    "Product ID", "Name", "Price", "Unit", "Custom unit", "Visual kind", "Visual value",
    "Colour", "Categories", "Category names", "MRP", "Cost", "Price rules", "Special pricing",
    "Barcodes", "Archived", "Track stock", "Stock", "Low stock", "Currency", "Symbol", "Decimals"
)

private fun headerIndex(row: List<String>): Map<String, Int> =
    row.mapIndexed { index, raw -> raw.trim().lowercase(Locale.US).replace('_', ' ') to index }
        .toMap()

private fun List<String>.at(headers: Map<String, Int>, name: String): String =
    headers[name]?.let { getOrNull(it) }.orEmpty()

private fun yes(value: Boolean): String = if (value) "yes" else "no"
private fun flag(value: String): Boolean = value.trim().lowercase(Locale.US) in setOf("yes", "true", "1", "y")
// Column names and decimal points are a stable interchange format in every UI language.
private fun List<String>.currency(headers: Map<String, Int>): Currency {
    if ("currency" !in headers) return Currencies.INR
    val code = at(headers, "currency").trim().uppercase(Locale.ROOT)
    val places = requireNotNull(at(headers, "decimals").toIntOrNull()) { "Missing currency precision" }
    val symbol = Csv.unguard(at(headers, "symbol"))
    val result = requireNotNull(Currencies.entry(code, symbol, places)) { "Invalid currency" }
    require(result.symbol == symbol && result.decimals == places) { "Currency mismatch" }
    return result
}

private fun List<String>.minor(headers: Map<String, Int>, name: String, currency: Currency): Long? {
    val raw = at(headers, name).trim().ifBlank { return null }
    return requireNotNull(Money.parse(raw, currency = currency)) { "Invalid $name" }
}

object BillTransfer {

    fun json(bills: List<Bill>, at: Long = nowMs()): ByteArray =
        TransferJson.json.encodeToString(BillFile(exportedAtMs = at, bills = bills)).toByteArray(Charsets.UTF_8)

    fun rows(bills: List<Bill>): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()
        rows.add(BILL_HEADERS.map { Cell.text(it) })
        for (bill in bills) {
            val currency = bill.currency
            fun numberCell(minor: Long) = Cell.number(Moneys.text(minor, currency))
            val subtotal = if (bill.subtotalPaise != 0L) bill.subtotalPaise else bill.items.sumOf { lineAmount(it) }
            val charges = if (bill.chargesPaise != 0L) bill.chargesPaise else bill.charges.sumOf { it.amountPaise }
            rows.add(listOf(
                Cell.text(bill.id), Cell.text(bill.no), Cell.number(bill.seq), Cell.number(bill.createdAtMs),
                Cell.text(bill.localDate), Cell.text(bill.customer.orEmpty()), Cell.text(bill.fullPhone().orEmpty()),
                Cell.text(bill.status.name), Cell.text(bill.method.key), Cell.text(bill.methodName.orEmpty()),
                numberCell(subtotal), numberCell(bill.discountPaise), Cell.text(bill.discountKind.orEmpty()),
                if (bill.discountKind == "pct") Cell.number(Money.bpText(bill.discountValue.toInt())) else numberCell(bill.discountValue), numberCell(charges), numberCell(bill.totalPaise),
                numberCell(bill.paid), numberCell(bill.refunded), Cell.text(yes(bill.demo)),
                Cell.text(yes(bill.archived)), Cell.text(bill.note.orEmpty()),
                Cell.text(TransferJson.json.encodeToString(bill.items)),
                Cell.text(TransferJson.json.encodeToString(bill.charges)),
                Cell.text(bill.details?.let { TransferJson.json.encodeToString(it) }.orEmpty()),
                Cell.text(TransferJson.json.encodeToString(bill.payments)),
                Cell.text(currency.code), Cell.text(currency.symbol), Cell.number(currency.decimals.toLong()),
                Cell.text(bill.phone.orEmpty())
            ))
        }
        return rows
    }

    fun csv(bills: List<Bill>): ByteArray = Csv.encode(rows(bills)).toByteArray(Charsets.UTF_8)

    fun xlsx(bills: List<Bill>): ByteArray = Xlsx.encode("Bills", rows(bills))

    fun parse(format: String, bytes: ByteArray): TransferParse<Bill> {
        return when (format.lowercase(Locale.US)) {
            "json" -> parseJson(bytes)
            "csv" -> parseRows(Csv.parse(bytes.toString(Charsets.UTF_8)))
            "xlsx" -> parseRows(Xlsx.parse(bytes))
            else -> TransferParse(emptyList(), listOf("This format is not supported"))
        }
    }

    private fun parseJson(bytes: ByteArray): TransferParse<Bill> {
        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return TransferParse(emptyList(), listOf("The file is empty"))
        val raw = try {
            if (text.startsWith("[")) TransferJson.json.decodeFromString<List<Bill>>(text)
            else TransferJson.json.decodeFromString<BillFile>(text).bills
        } catch (error: Exception) {
            return TransferParse(emptyList(), listOf("This is not a valid bill JSON file"))
        }
        return validate(raw.mapIndexed { index, bill -> index + 1 to bill })
    }

    private fun parseRows(rows: List<List<String>>): TransferParse<Bill> {
        if (rows.size < 2) return TransferParse(emptyList(), listOf("The file has no bill rows"))
        val headers = headerIndex(rows.first())
        if (!headers.containsKey("bill number") && !headers.containsKey("bill no"))
            return TransferParse(emptyList(), listOf("The first row must name the columns"))
        val parsed = mutableListOf<Pair<Int, Bill>>()
        val invalid = mutableListOf<String>()
        rows.drop(1).forEachIndexed { index, row ->
            val line = index + 2
            if (row.all { it.isBlank() }) return@forEachIndexed
            try {
                parsed += line to fromRow(row, headers)
            } catch (error: Exception) {
                invalid += "Row $line: " + (error.message ?: "invalid bill")
            }
        }
        val checked = validate(parsed)
        return TransferParse(checked.items, invalid + checked.invalid)
    }

    private fun fromRow(row: List<String>, headers: Map<String, Int>): Bill {
        val currency = row.currency(headers)
        val no = row.at(headers, "bill number").ifBlank { row.at(headers, "bill no") }.trim()
        require(no.isNotEmpty()) { "bill number is missing" }
        val id = Csv.unguard(row.at(headers, "bill id")).trim()
            .ifBlank { "import-" + no.replace(Regex("[^A-Za-z0-9._-]"), "_") }
        val seq = row.at(headers, "seq").toLongOrNull() ?: 0L
        val created = row.at(headers, "created at").toLongOrNull() ?: 0L
        val date = Csv.unguard(row.at(headers, "local date")).trim()
        val items = decodeList<CartLine>(row.at(headers, "items"))
        val charges = decodeList<BillCharge>(row.at(headers, "charges"))
        val details = row.at(headers, "details").takeIf { it.isNotBlank() }?.let {
            try { TransferJson.json.decodeFromString<SaleDetails>(it) } catch (_: Exception) { throw IllegalArgumentException("details are unreadable") }
        }
        val payments = decodeList<LedgerEntry>(row.at(headers, "payments"))
        val subtotal = row.minor(headers, "subtotal", currency) ?: items.sumOf { lineAmount(it) }
        require(items.isNotEmpty() || subtotal == 0L) { "items are missing" }
        val discount = row.minor(headers, "discount", currency) ?: 0L
        val kind = row.at(headers, "discount kind").trim().ifBlank { null }
        require(kind in listOf(null, "pct", "fixed")) { "discount kind is invalid" }
        val discountValue = if (kind == "pct") requireNotNull(Money.parseBp(row.at(headers, "discount value"))).toLong()
        else row.minor(headers, "discount value", currency) ?: 0L
        val chargesTotal = row.minor(headers, "charges total", currency) ?: charges.sumOf { it.amountPaise }
        val total = row.minor(headers, "total", currency) ?: (subtotal - discount + chargesTotal)
        val status = runCatching { BillStatus.valueOf(row.at(headers, "status").trim().uppercase(Locale.US)) }
            .getOrDefault(BillStatus.UNPAID)
        return Bill(
            no = no, id = id, seq = seq, createdAtMs = created, localDate = date,
            items = items, subtotalPaise = subtotal, discountPaise = discount, discountKind = kind,
            discountValue = discountValue, charges = charges, chargesPaise = chargesTotal,
            totalPaise = total, customer = Csv.unguard(row.at(headers, "customer")).ifBlank { null },
            phone = Csv.unguard(row.at(headers, if ("national number" in headers) "national number" else "phone")).ifBlank { null },
            currencyCode = currency.code, currencySnapshot = currency, status = status,
            demo = flag(row.at(headers, "demo")), note = Csv.unguard(row.at(headers, "note")).ifBlank { null },
            archived = flag(row.at(headers, "archived")), details = details, payments = payments
        )
    }

    private inline fun <reified T> decodeList(text: String): List<T> {
        if (text.isBlank()) return emptyList()
        return try {
            TransferJson.json.decodeFromString<List<T>>(text)
        } catch (_: Exception) {
            throw IllegalArgumentException("a list in this row is unreadable")
        }
    }

    private fun validate(rows: List<Pair<Int, Bill>>): TransferParse<Bill> {
        val valid = mutableListOf<Bill>()
        val invalid = mutableListOf<String>()
        val ids = hashSetOf<String>()
        val numbers = hashSetOf<String>()
        for ((line, bill) in rows) {
            try {
                bill.currency
                require(bill.id.isNotBlank() && ids.add(bill.id)) { "duplicate bill id" }
                require(bill.no.isNotBlank() && numbers.add(bill.no)) { "duplicate bill number $bill.no" }
                require(Money.isValid(bill.subtotalPaise) && Money.isValid(bill.totalPaise)) { "invalid amount" }
                require(bill.items.all { it.qtyMilli in 1..Qty.MAX_MILLI && Money.isValid(it.ratePaise) }) {
                    "invalid item quantity or rate"
                }
                val computedSubtotal = if (bill.items.isEmpty()) bill.subtotalPaise else bill.items.sumOf { lineAmount(it) }
                require(computedSubtotal == bill.subtotalPaise) { "subtotal does not match the items" }
                require(bill.charges.sumOf { it.amountPaise } == bill.chargesPaise) { "charge total does not match its rows" }
                require(bill.subtotalPaise - bill.discountPaise + bill.chargesPaise == bill.totalPaise) {
                    "total does not equal subtotal minus discount plus charges"
                }
                require(bill.payments.all { if (it.kind == LedgerKind.CORRECTION) it.amountPaise == 0L else it.amountPaise in 1..Money.MAX_PAISE }) { "invalid payment amount" }
                require(bill.payments.map { it.id }.distinct().size == bill.payments.size) { "duplicate payment id" }
                valid += bill
            } catch (error: Exception) {
                invalid += "Row $line: " + (error.message ?: "invalid bill")
            }
        }
        return TransferParse(valid, invalid)
    }
}

/** Products plus any categories the file names that the shop does not have yet. */
data class ProductImport(val products: List<Product>, val categories: List<Category>, val invalid: List<String>)

object ProductTransfer {

    fun json(products: List<Product>, categories: List<Category>, at: Long = nowMs()): ByteArray =
        TransferJson.json.encodeToString(
            ProductFile(exportedAtMs = at, categories = categories.filterNot { it.id == "all" }, products = products)
        ).toByteArray(Charsets.UTF_8)

    fun rows(products: List<Product>, categories: List<Category>): List<List<Cell>> {
        val names = categories.associate { it.id to it.name }
        val rows = mutableListOf<List<Cell>>()
        rows.add(PRODUCT_HEADERS.map { Cell.text(it) })
        for (p in products) {
            fun numberCell(minor: Long) = Cell.number(Moneys.text(minor, p.currency))
            rows.add(listOf(
                Cell.text(p.id), Cell.text(p.name), numberCell(p.pricePaise), Cell.text(p.unit.name),
                Cell.text(p.customUnit.orEmpty()), Cell.text(p.visual.kind), Cell.text(p.visual.value),
                Cell.text(p.color), Cell.text(TransferJson.json.encodeToString(p.cats)),
                Cell.text(TransferJson.json.encodeToString(p.cats.map { names[it] ?: "" })),
                p.mrpPaise?.let { numberCell(it) } ?: Cell.text(""),
                p.costPaise?.let { numberCell(it) } ?: Cell.text(""),
                Cell.text(TransferJson.json.encodeToString(p.rules)), Cell.text(yes(p.specialPricing)),
                Cell.text(TransferJson.json.encodeToString(p.barcodes)), Cell.text(yes(p.archived)),
                Cell.text(yes(p.trackStock)), Cell.number(Qty.text(p.stockMilli)),
                p.lowStockMilli?.let { Cell.number(Qty.text(it)) } ?: Cell.text(""),
                Cell.text(p.currency.code), Cell.text(p.currency.symbol), Cell.number(p.currency.decimals.toLong())
            ))
        }
        return rows
    }

    fun csv(products: List<Product>, categories: List<Category>): ByteArray =
        Csv.encode(rows(products, categories)).toByteArray(Charsets.UTF_8)

    fun xlsx(products: List<Product>, categories: List<Category>): ByteArray =
        Xlsx.encode("Products", rows(products, categories))

    fun parse(format: String, bytes: ByteArray, categoryIds: Set<String>): ProductImport {
        return when (format.lowercase(Locale.US)) {
            "json" -> parseJson(bytes, categoryIds)
            "csv" -> parseRows(Csv.parse(bytes.toString(Charsets.UTF_8)), categoryIds)
            "xlsx" -> parseRows(Xlsx.parse(bytes), categoryIds)
            else -> ProductImport(emptyList(), emptyList(), listOf("This format is not supported"))
        }
    }

    private fun parseJson(bytes: ByteArray, categoryIds: Set<String>): ProductImport {
        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return ProductImport(emptyList(), emptyList(), listOf("The file is empty"))
        val file = try {
            if (text.startsWith("[")) ProductFile(products = TransferJson.json.decodeFromString<List<Product>>(text))
            else TransferJson.json.decodeFromString<ProductFile>(text)
        } catch (_: Exception) {
            return ProductImport(emptyList(), emptyList(), listOf("This is not a valid product JSON file"))
        }
        val added = file.categories.filterNot { it.id == "all" || it.id in categoryIds || it.name.isBlank() }
        val mapped = file.products.map { p ->
            p.copy(cats = p.cats.filter { it in categoryIds || added.any { c -> c.id == it } })
        }
        val checked = validate(mapped.mapIndexed { index, product -> index + 1 to product })
        return ProductImport(checked.items, added, checked.invalid)
    }

    private fun parseRows(rows: List<List<String>>, categoryIds: Set<String>): ProductImport {
        if (rows.size < 2) return ProductImport(emptyList(), emptyList(), listOf("The file has no product rows"))
        val headers = headerIndex(rows.first())
        if (!headers.containsKey("name") || !headers.containsKey("price"))
            return ProductImport(emptyList(), emptyList(), listOf("The first row must name the columns"))
        val parsed = mutableListOf<Pair<Int, Product>>()
        val invalid = mutableListOf<String>()
        val known = categoryIds.toMutableSet()
        val added = LinkedHashMap<String, Category>()
        rows.drop(1).forEachIndexed { index, row ->
            val line = index + 2
            if (row.all { it.isBlank() }) return@forEachIndexed
            try {
                val product = fromRow(row, headers)
                val names = decodeList<String>(row.at(headers, "category names"))
                val cats = product.cats.mapIndexedNotNull { i, id ->
                    when {
                        id in known -> id
                        else -> names.getOrNull(i)?.trim()?.takeIf { it.isNotEmpty() }?.let { name ->
                            val newId = "cat-import-" + name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-")
                            added.getOrPut(newId) { Category(newId, name) }
                            known.add(newId)
                            newId
                        }
                    }
                }
                parsed += line to product.copy(cats = cats)
            } catch (error: Exception) {
                invalid += "Row $line: " + (error.message ?: "invalid product")
            }
        }
        val checked = validate(parsed)
        return ProductImport(checked.items, added.values.toList(), invalid + checked.invalid)
    }

    private fun fromRow(row: List<String>, headers: Map<String, Int>): Product {
        val name = Csv.unguard(row.at(headers, "name")).trim()
        require(name.isNotEmpty()) { "name is missing" }
        val currency = row.currency(headers)
        val price = requireNotNull(row.minor(headers, "price", currency)) { "price is invalid" }
        val unitName = row.at(headers, "unit").trim().uppercase(Locale.US).ifBlank { SellUnit.PC.name }
        val unit = runCatching { SellUnit.valueOf(unitName) }.getOrDefault(SellUnit.PC)
        val stockText = row.at(headers, "stock").trim()
        val stock = if (stockText.isBlank()) 0L else requireNotNull(Qty.stock(stockText)) { "stock is invalid" }
        val visualKind = row.at(headers, "visual kind").trim().ifBlank { "emoji" }
        val visualValue = Csv.unguard(row.at(headers, "visual value")).ifBlank { "\uD83D\uDECD" }
        return Product(
            id = row.at(headers, "product id").trim()
                .ifBlank { "import-" + name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-") },
            name = name, pricePaise = price, unit = unit, currency = currency,
            customUnit = Csv.unguard(row.at(headers, "custom unit")).ifBlank { null },
            visual = Visual(visualKind, visualValue), color = row.at(headers, "colour").ifBlank { "mint" },
            cats = decodeList<String>(row.at(headers, "categories")),
            mrpPaise = row.minor(headers, "mrp", currency),
            costPaise = row.minor(headers, "cost", currency),
            rules = decodeList<PriceRule>(row.at(headers, "price rules")),
            specialPricing = flag(row.at(headers, "special pricing")),
            barcodes = decodeList<String>(row.at(headers, "barcodes")).map { normBarcode(it) }.filter { it.isNotEmpty() },
            archived = flag(row.at(headers, "archived")),
            trackStock = flag(row.at(headers, "track stock")),
            stockMilli = stock,
            lowStockMilli = row.at(headers, "low stock").trim().takeIf { it.isNotEmpty() }?.let { Qty.stock(it) }
        )
    }

    private inline fun <reified T> decodeList(text: String): List<T> {
        if (text.isBlank()) return emptyList()
        return try {
            TransferJson.json.decodeFromString<List<T>>(text)
        } catch (_: Exception) {
            throw IllegalArgumentException("a list in this row is unreadable")
        }
    }

    private fun validate(rows: List<Pair<Int, Product>>): TransferParse<Product> {
        val valid = mutableListOf<Product>()
        val invalid = mutableListOf<String>()
        val ids = hashSetOf<String>()
        val codes = hashSetOf<String>()
        for ((line, product) in rows) {
            try {
                Currencies.resolve(product.currency.code, product.currency)
                require(product.id.isNotBlank() && ids.add(product.id)) { "duplicate product id" }
                require(product.name.isNotBlank()) { "name is missing" }
                require(Money.isValid(product.pricePaise)) { "price is invalid" }
                require(product.costPaise == null || Money.isValid(product.costPaise)) { "cost is invalid" }
                require(product.barcodes.all { it.isNotBlank() && codes.add(normBarcode(it)) }) {
                    "duplicate or empty barcode"
                }
                valid += product
            } catch (error: Exception) {
                invalid += "Row $line: " + (error.message ?: "invalid product")
            }
        }
        return TransferParse(valid, invalid)
    }
}
