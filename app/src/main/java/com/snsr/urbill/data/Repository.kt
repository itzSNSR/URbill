package com.snsr.urbill.data

import android.content.Context
import androidx.room.withTransaction
import com.snsr.urbill.model.*
import com.snsr.urbill.state.AppState
import com.snsr.urbill.state.resetDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class Draft(
    val cart: List<CartLine> = emptyList(),
    val discount: Discount? = null,
    val customer: Customer = Customer(),
    val manualCharges: Map<String, String> = emptyMap(),
    val payMethod: PayMethod = PayMethod.CASH,
    val cashReceived: String = "",
    val creditPaid: String = "",
    val customPayName: String = "",
    val lastScan: LastScan? = null,
    val excludedCharges: Set<String> = emptySet(),
    val currency: Currency = Currencies.INR
) {
    fun applyTo(s: AppState): AppState {
        require(currency == s.currency || (cart.isEmpty() && discount == null && manualCharges.isEmpty() &&
            cashReceived.isBlank() && creditPaid.isBlank())) { "Draft currency mismatch" }
        return s.copy(cart = cart, discount = discount, customer = customer,
        manualCharges = manualCharges, payMethod = payMethod, cashReceived = cashReceived,
        creditPaid = creditPaid, customPayName = customPayName, lastScan = lastScan, excludedCharges = excludedCharges)
    }
}

fun AppState.draft() = Draft(cart, discount, customer, manualCharges, payMethod, cashReceived,
    creditPaid, customPayName, lastScan, excludedCharges, currency)

class Repository(private val context: Context, private val db: UrbillDatabase = UrbillDatabase.get(context)) {
    private val dao = db.dao()
    private var checkedOrphans = false

    private fun AppState.pictureReferences() = mediaNamesOf(BackupPayload(
        settings = this, products = products, draft = draft(), bills = bills + deletedSales
    ))
    private val prefs = AppPreferences(context)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun diagnostic(e: Exception) = when (e) {
        is kotlinx.serialization.SerializationException -> "Unreadable stored record."
        is IllegalStateException, is IllegalArgumentException -> e.message?.substringBefore('\n')?.take(120)
        else -> null
    } ?: e.javaClass.simpleName

    // Settings are the serializable part of AppState. Room-owned fields are @Transient.
    // A pending preference write is committed alongside the records. Replay after an
    // interrupted DataStore edit is safe, including an interruption during first import.
    private suspend fun publishSettings() {
        val pending = dao.meta(PENDING) ?: return
        prefs.putString(AppPreferences.Keys.settings, pending)
        db.withTransaction {
            if (dao.meta(PENDING) == pending) dao.removeMeta(PENDING)
        }
    }

    private suspend fun initialize() {
        if (dao.meta(READY) != null) return
        val legacy = LegacyReader.read(context.filesDir)
        db.withTransaction {
            if (dao.meta(READY) != null) return@withTransaction
            val current = dao.snapshot()
            val occupied = current.products.isNotEmpty() || current.bills.isNotEmpty() ||
                current.charges.isNotEmpty() || current.categories.isNotEmpty() || current.tombstones.isNotEmpty() ||
                dao.meta("draft.cart") != null || dao.meta(COUNTER_BILL) != null
            check(legacy == null || !occupied) { "Both Room and legacy records exist. Review before merging." }
            val initial = legacy?.state ?: prefs.settings()?.let { json.decodeFromString<AppState>(it) }
                ?: AppState(setupDone = occupied)
            if (legacy != null) {
                dao.writeSnapshot(legacy.snapshot)
                val saved = dao.snapshot()
                check(saved == legacy.snapshot) { "Imported records failed verification" }
            }
            val snapshot = legacy?.snapshot ?: current
            val next = nextSequence(snapshot, maxOf(initial.billSeq, dao.meta(COUNTER_BILL)?.toLong() ?: FIRST_BILL))
            dao.putMeta(MetaEntity(COUNTER_BILL, next.toString()))
            val draft = if (occupied) readOldDraft() else initial.draft()
            dao.putMeta(MetaEntity(DRAFT, json.encodeToString(draft)))
            dao.putMeta(MetaEntity(PENDING, json.encodeToString(initial)))
            dao.putMeta(MetaEntity(REVISION, "0"))
            dao.putMeta(MetaEntity(READY, if (legacy == null) "new" else "v12"))
        }
    }

    private suspend fun readOldDraft(): Draft = Draft(
        cart = json.decodeFromString(dao.meta("draft.cart") ?: "[]"),
        discount = json.decodeFromString<DiscountHolder>(dao.meta("draft.discount") ?: "{}").discount,
        customer = json.decodeFromString(dao.meta("draft.customer") ?: "{}"),
        manualCharges = json.decodeFromString<Map<String, Long>>(dao.meta("draft.manual") ?: "{}")
            .mapValues { Moneys.text(it.value, Currencies.INR) }
    )

    suspend fun load(): AppState = withContext(Dispatchers.IO) {
        initialize()
        publishSettings()
        db.withTransaction {
            val raw = dao.meta(PENDING) ?: checkNotNull(prefs.settings()) { "Settings are missing" }
            val s = json.decodeFromString<AppState>(raw)
            val snapshot = dao.snapshot()
            val hidden = snapshot.tombstones.mapTo(hashSetOf()) { it.billId }
            val records = snapshot.bills.map { bill ->
                bill.copy(status = statusOf(bill, snapshot.ledger), payments = snapshot.ledger[bill.id].orEmpty())
            }
            val categories = listOf(Category("all", "All")) + snapshot.categories.filterNot { it.id == "all" }
            val draft = json.decodeFromString<Draft>(checkNotNull(dao.meta(DRAFT)))
            draft.applyTo(s).copy(
                products = snapshot.products, categories = categories, bills = records.filterNot { it.id in hidden },
                deletedSales = records.filter { it.id in hidden }, charges = snapshot.charges,
                activeCat = s.defaultCat.takeIf { id -> categories.any { it.id == id } } ?: "all",
                billSeq = checkNotNull(dao.meta(COUNTER_BILL)).toLong(),
                revision = checkNotNull(dao.meta(REVISION)).toLong()
            ).also { it.totals }
        }.also { loaded ->
            if (!checkedOrphans) {
                recoverProductPhotos(context, loaded.pictureReferences())
                checkedOrphans = true
            }
        }
    }

    private suspend fun mutate(before: AppState, block: suspend () -> AppState) = withContext(Dispatchers.IO) {
        db.withTransaction {
            check(dao.meta(REVISION)?.toLong() == before.revision) { "Data changed. Reload the shop." }
            val after = block()
            if (before.products !== after.products) {
                validateProducts(after.products)
                val old = before.products.withIndex().associateBy { it.value.id }
                val keep = after.products.mapTo(hashSetOf()) { it.id }
                for (id in old.keys - keep) dao.deleteProduct(id)
                dao.putProducts(after.products.mapIndexedNotNull { index, p ->
                    if (old[p.id] == IndexedValue(index, p)) null else p.toEntity(index)
                })
            }
            if (before.categories !== after.categories) {
                dao.clearCategories()
                dao.putCategories(after.categories.filterNot { it.id == "all" }.mapIndexed { i, c -> c.toEntity(i) })
            }
            if (before.charges !== after.charges) {
                dao.clearCharges()
                dao.putCharges(after.charges.mapIndexed { i, c -> c.toEntity(i) })
            }
            if (before.draft() != after.draft()) dao.putMeta(MetaEntity(DRAFT, json.encodeToString(after.draft())))
            val settings = json.encodeToString(after)
            if (settings != json.encodeToString(before)) dao.putMeta(MetaEntity(PENDING, settings))
            dao.putMeta(MetaEntity(REVISION, Math.incrementExact(before.revision).toString()))
        }
        publishSettings()
    }

    suspend fun save(before: AppState, after: AppState) {
        saveRecords(before, after)
        // Both the Room transaction and the settings handoff succeeded. Only collect superseded
        // product files, including after bulk delete. Tombstoned sales and the open cart count.
        if (before.products !== after.products) withContext(Dispatchers.IO) {
            val remaining = after.products.mapTo(hashSetOf()) { it.visual }
            val used by lazy { after.pictureReferences() }
            before.products.forEach { product ->
                val visual = product.visual
                if (visual.kind == "image" && visual !in remaining && visual.value.startsWith("img-") &&
                    visual.value !in used) deleteStoredImage(context, visual.value)
            }
        }
    }

    private suspend fun saveRecords(before: AppState, after: AppState) = mutate(before) {
        require(before.bills === after.bills && before.billSeq == after.billSeq)
        require(before.currency == after.currency || (!before.hasPricedDraft && !after.hasPricedDraft)) {
            "Finish or clear the current bill first"
        }
        if (after.cart !== before.cart && after.cart.isNotEmpty()) {
            val catalogue = after.products.associateBy { it.id }
            require(after.cart.all { it.isTemporary || catalogue[it.productId]?.currency == after.currency }) {
                "Cart currency mismatch"
            }
        }
        after.totals
        after
    }

    /**
     * Records a real sale. [convertSampleIds] must list every sample product in the cart: the
     * owner confirmed the Demo badge comes off and the bill is a real financial record. Nothing
     * is converted silently, and a sample cart is never saved as a demonstration bill.
     */
    suspend fun recordSale(
        s: AppState,
        method: PayMethod,
        manual: Boolean = false,
        convertSampleIds: Set<String> = emptySet()
    ) = mutate(s) {
        require(s.cart.isNotEmpty() && s.draft() == json.decodeFromString<Draft>(checkNotNull(dao.meta(DRAFT))))
        val sampleIds = s.cart.filter { !it.isTemporary && it.productId in s.demoProducts }
            .map { it.productId }.toSet()
        require(sampleIds.isEmpty() || sampleIds == convertSampleIds) { "Confirm sample products before billing" }
        val products = dao.products().associateBy { it.id }
        require(dao.charges().map { it.toDomain() } == s.charges) { "Charges changed during checkout" }
        val lines = s.cart.map { line ->
            require(line.qtyMilli in 1..Qty.MAX_MILLI && Money.isValid(lineAmount(line)))
            if (line.isTemporary) {
                // A Temporary Item has no catalogue product: no unit to compare, no stock to move
                // and no cost to carry, so profit stays unknown instead of being invented.
                line.copy(stockDeducted = false, costPaise = null)
            } else {
                val p = requireNotNull(products[line.productId]) { "Cart product is missing" }
                require(p.toDomain().currency == s.currency) { "Product currency mismatch" }
                require(p.unit == line.unit.name) { "Selling unit changed. Re-add the item." }
                line.copy(stockDeducted = p.trackStock, costPaise = line.costPaise ?: p.costPaise)
            }
        }
        val totals = s.totals
        val total = totals.totalPaise
        require(s.discount?.kind != "fixed" || s.discount.value <= totals.subtotalPaise)
        val paid = if (method == PayMethod.CREDIT) Money.parse(s.creditPaid.ifBlank { "0" }, total, s.currency) else total
        requireNotNull(paid)
        val tender = if (method == PayMethod.CASH && s.cashReceived.isNotBlank()) {
            requireNotNull(Money.parse(s.cashReceived, currency = s.currency)).also { require(it >= total) }
        } else paid
        require(method != PayMethod.UPI || (manual && s.currency.isRupee))
        val custom = if (method == PayMethod.CUSTOM) s.customPayName.trim().take(30).ifBlank { "Other payment" } else null
        val seq = dao.nextCounter(COUNTER_BILL, FIRST_BILL)
        check(seq == s.billSeq) { "Bill number changed. Reload before checkout." }
        val at = nowMs()
        val bill = Bill(
            no = s.billPrefix + seq, id = newId("bill"), seq = seq, createdAtMs = at,
            localDate = localDateOf(at), items = lines, subtotalPaise = totals.subtotalPaise,
            discountPaise = totals.discountPaise, discountKind = s.discount?.kind,
            discountValue = s.discount?.value ?: 0L, charges = totals.charges, chargesPaise = totals.chargesPaise,
            totalPaise = total, customer = s.customer.name.trim().ifBlank { null },
            phone = s.customer.phone.trim().ifBlank { null }, demo = false,
            details = SaleDetails(method, custom, tender, manualConfirm = manual, store = s.store,
                footer = if (s.showReceiptFooter) s.thanks else "", showLogo = s.showLogo,
                template = s.receiptTemplate, paper = s.paper, zoneId = zone().id,
                signature = s.signature.map { it.points }, signatureImage = s.signatureImage,
                showSignature = s.showSignature, signaturePaidOnly = s.signaturePaidOnly,
                dial = if (s.customer.phone.isBlank()) null else s.customer.dial ?: s.country.dial),
            currencyCode = s.currencyCode, currencySnapshot = s.currency
        )
        check(dao.tombstones().none { it.no == bill.no })
        dao.insertBill(bill.toEntity())
        if (paid > 0) append(bill.id, LedgerKind.PAYMENT, paid, method, custom, manual, at)
        val updated = moveStock(s.products, lines, false)
        s.resetDraft().copy(products = updated, lastBill = bill.no,
            // Only the samples named in the confirmation lose their Demo badge.
            demoProducts = s.demoProducts - convertSampleIds - sampleIds,
            customPayMethods = if (custom != null && s.customPayMethods.none { it.equals(custom, true) })
                s.customPayMethods + custom else s.customPayMethods)
    }

    private suspend fun append(id: String, kind: LedgerKind, amount: Long, method: PayMethod,
        name: String? = null, manual: Boolean = true, at: Long = nowMs()) {
        require(amount in 1..Money.MAX_PAISE)
        val entry = LedgerEntry(newId("pay"), dao.maxLedgerSeq(id) + 1, kind, amount, method,
            methodName = name, atEpochMs = at, manual = manual)
        dao.insertLedger(entry.toEntity(id))
    }

    private suspend fun stored(bill: Bill): Bill {
        val row = checkNotNull(dao.bill(bill.id)).toDomain()
        val entries = dao.ledgerFor(bill.id).map { it.toDomain() }
        check(entries == bill.payments) { "Payment already changed" }
        return row.copy(status = statusOf(row, mapOf(row.id to entries)), payments = entries)
    }

    suspend fun addPayment(s: AppState, bill: Bill, amount: Long,
        method: PayMethod = PayMethod.CASH, methodName: String? = null) =
        addLedger(s, bill, LedgerKind.PAYMENT, amount, method, methodName)

    suspend fun addLedger(s: AppState, bill: Bill, kind: LedgerKind, amount: Long, method: PayMethod,
        methodName: String? = null) = mutate(s) {
        require(kind != LedgerKind.CORRECTION) { "Use a method correction for a correction" }
        val current = stored(bill)
        require(method != PayMethod.UPI || current.currency.isRupee)
        require(current.status in listOf(BillStatus.PAID, BillStatus.PARTIAL, BillStatus.UNPAID))
        val limit = if (kind == LedgerKind.PAYMENT) current.outstanding else current.paid
        require(amount in 1..limit) { "Amount exceeds available balance" }
        append(current.id, kind, amount, method, paymentName(method, methodName))
        s
    }

    /**
     * Records a new payment method for an earlier payment. The original row and its amount stay
     * untouched; this appends a [LedgerKind.CORRECTION] that points at it. No money moves and no
     * total changes, so a correction is not a refund.
     */
    suspend fun correctPayment(s: AppState, bill: Bill, entryId: String, method: PayMethod,
        methodName: String? = null) = mutate(s) {
        val current = stored(bill)
        require(method != PayMethod.UPI || current.currency.isRupee)
        require(current.status in listOf(BillStatus.PAID, BillStatus.PARTIAL, BillStatus.UNPAID)) {
            "A closed bill cannot be corrected"
        }
        val target = current.payments.firstOrNull { it.id == entryId && it.kind == LedgerKind.PAYMENT }
            ?: error("Choose a recorded payment")
        val name = paymentName(method, methodName)
        val oldMethod = effectiveMethod(target, current.payments)
        val oldName = effectiveMethodName(target, current.payments)
        require(oldMethod != method || oldName != name) { "This payment already uses that method" }
        val note = "Corrected from " + (oldName?.ifBlank { null } ?: oldMethod.label)
        dao.insertLedger(
            LedgerEntry(newId("fix"), dao.maxLedgerSeq(current.id) + 1, LedgerKind.CORRECTION, 0L,
                method = method, methodName = name, ref = target.id, note = note,
                atEpochMs = nowMs(), manual = true).toEntity(current.id)
        )
        s
    }

    // The confirmation explicitly covers any money returned and the stock return. Cancelling an
    // already cancelled bill changes nothing, so a repeated tap cannot refund twice.
    suspend fun cancelBill(s: AppState, bill: Bill, returnStock: Boolean = true) = mutate(s) {
        val current = stored(bill)
        if (current.status == BillStatus.CANCELLED) return@mutate s
        if (current.paid > 0) append(current.id, LedgerKind.REFUND, current.paid,
            if (current.method == PayMethod.CREDIT) PayMethod.CASH else current.method, current.methodName)
        dao.setBillStatus(current.id, BillStatus.CANCELLED.name, nowMs(), "Owner confirmed cancellation")
        if (returnStock) s.copy(products = moveStock(s.products, current.items, true)) else s
    }

    suspend fun confirmLive(s: AppState, bill: Bill) = mutate(s) {
        val current = stored(bill)
        val details = requireNotNull(current.details)
        require(details.uncertainDemo && !current.demo)
        dao.updateBill(current.copy(details = details.copy(uncertainDemo = false)).toEntity())
        s
    }

    suspend fun archive(s: AppState, bill: Bill, archived: Boolean) = mutate(s) {
        dao.setBillArchived(bill.id, archived)
        s
    }

    /** Hides or restores several bills in one transaction. The ledger and stock are untouched. */
    suspend fun archiveAll(s: AppState, bills: List<Bill>, archived: Boolean) = mutate(s) {
        for (bill in bills) dao.setBillArchived(bill.id, archived)
        s
    }

    suspend fun deleteArchived(s: AppState, bills: List<Bill>) = mutate(s) {
        for (bill in bills) {
            val b = stored(bill)
            require(b.archived && b.outstanding == 0L)
            // Keep the original document and ledger available for audit.
            dao.putTombstone(Tombstone(b.id, b.no, b.totalPaise, nowMs(), items = b.items).toEntity())
        }
        s
    }

    suspend fun clearDemo(s: AppState) = mutate(s) {
        for (b in dao.billsByDemo(true)) dao.deleteLedgerFor(b.id)
        dao.deleteDemoBills()
        s.withoutDemo()
    }

    /* ---------------- tutorial practice ----------------
     *
     * A tutorial walks through billing, a quantity sheet, checkout and a receipt. Everything it
     * touches is practice data: the catalogue is copied with practice ids, and a practice bill is
     * built here in memory instead of by [recordSale]. No practice product, bill, payment, counter
     * or stock movement is ever written, so History, Statistics, the ledger, the catalogue and the
     * bill counter of the real shop are unchanged when the tour closes.
     */

    /** Products and categories that exist only while a tour is open. */
    fun practiceCatalogue(currency: Currency = Currencies.INR): Pair<List<Product>, List<Category>> {
        val cats = SAMPLE_CATEGORIES.map { it.copy(id = PRACTICE + it.id) }
        val products = SAMPLE_PRODUCTS.take(8).map { it.sampleFor(currency) }.map { p ->
            p.copy(
                id = PRACTICE + p.id.removePrefix(PRACTICE_DEMO_PREFIX),
                barcodes = emptyList(),
                cats = p.cats.map { PRACTICE + it },
                trackStock = false,
                stockMilli = 0L,
                lowStockMilli = null
            )
        }
        return products to cats
    }

    /**
     * Builds the receipt of a bill completed during a tour. The number carries a practice marker the
     * shop counter never issues, the bill is never inserted, and no stock moves.
     */
    fun practiceSale(s: AppState, method: PayMethod, manual: Boolean, seq: Int): Bill {
        val totals = s.totals
        val total = totals.totalPaise
        val custom = if (method == PayMethod.CUSTOM) {
            s.customPayName.trim().take(30).ifBlank { "Other payment" }
        } else null
        val at = nowMs()
        val paid = when (method) {
            PayMethod.CREDIT -> Money.parse(s.creditPaid.ifBlank { "0" }, total, s.currency) ?: 0L
            else -> total
        }
        val lines = s.cart.map { line ->
            line.copy(stockDeducted = false, costPaise = line.costPaise
                ?: s.products.firstOrNull { it.id == line.productId }?.costPaise)
        }
        val payments = if (paid > 0) listOf(
            LedgerEntry(PRACTICE_PAY + seq, 1L, LedgerKind.PAYMENT, paid, method,
                methodName = custom, atEpochMs = at, manual = manual)
        ) else emptyList()

        return Bill(
            no = s.billPrefix + PRACTICE_NO + seq, id = PRACTICE_BILL + seq, seq = 0L,
            createdAtMs = at, localDate = localDateOf(at), items = lines,
            subtotalPaise = totals.subtotalPaise, discountPaise = totals.discountPaise,
            discountKind = s.discount?.kind, discountValue = s.discount?.value ?: 0L,
            charges = totals.charges, chargesPaise = totals.chargesPaise,
            totalPaise = total, customer = s.customer.name.trim().ifBlank { null },
            phone = s.customer.phone.trim().ifBlank { null }, demo = true,
            details = SaleDetails(method, custom, if (method == PayMethod.CASH) total else paid,
                manualConfirm = manual, store = s.store,
                footer = if (s.showReceiptFooter) s.thanks else "", showLogo = s.showLogo,
                template = s.receiptTemplate, paper = s.paper, zoneId = zone().id,
                signature = s.signature.map { it.points }, signatureImage = s.signatureImage,
                showSignature = s.showSignature, signaturePaidOnly = s.signaturePaidOnly,
                dial = if (s.customer.phone.isBlank()) null else s.customer.dial ?: s.country.dial),
            payments = payments, currencyCode = s.currencyCode, currencySnapshot = s.currency
        )
    }

    /* ---------------- portable backup and restore ---------------- */

    /** Everything a full backup needs, read from the committed records. */
    suspend fun backupPayload(settings: AppState): BackupPayload = withContext(Dispatchers.IO) {
        val snapshot = dao.snapshot()
        val draft = try {
            json.decodeFromString<Draft>(dao.meta(DRAFT) ?: "{}")
        } catch (_: Exception) {
            settings.draft()
        }
        BackupPayload(
            settings = settings,
            counterBill = dao.meta(COUNTER_BILL)?.toLongOrNull() ?: FIRST_BILL,
            draft = draft,
            products = snapshot.products,
            categories = snapshot.categories,
            bills = snapshot.bills.map { bill ->
                bill.copy(payments = snapshot.ledger[bill.id].orEmpty(), status = statusOf(bill, snapshot.ledger))
            },
            charges = snapshot.charges,
            tombstones = snapshot.tombstones
        )
    }

    /**
     * Applies a verified backup. The records are replaced or merged in one Room transaction; the
     * settings are published only after that commit. Any failure rolls the records and settings
     * back to the state that was on disk, so a damaged file can never leave a half shop.
     */
    suspend fun restore(s: AppState, payload: BackupPayload, mode: RestoreMode): RestoreResult =
        withContext(Dispatchers.IO) {
            validateBackupPayload(payload)
            val oldSnapshot = dao.snapshot()
            val oldCounter = dao.meta(COUNTER_BILL)
            val oldDraft = dao.meta(DRAFT)
            val oldPending = dao.meta(PENDING)
            val oldRevision = dao.meta(REVISION)
            val result: RestoreResult
            try {
                result = db.withTransaction {
                    check(dao.meta(REVISION)?.toLong() == s.revision) { "Data changed. Reload the shop." }
                    val revision = Math.incrementExact(s.revision)
                    if (mode == RestoreMode.REPLACE) {
                        val snapshot = Snapshot(
                            products = payload.products,
                            categories = payload.categories.filterNot { it.id == "all" },
                            bills = payload.bills,
                            ledger = payload.bills.associate { bill -> bill.id to bill.payments },
                            charges = payload.charges,
                            tombstones = payload.tombstones
                        )
                        dao.writeSnapshot(snapshot)
                        val counter = maxOf(payload.counterBill, nextSequence(snapshot, FIRST_BILL))
                        dao.putMeta(MetaEntity(COUNTER_BILL, counter.toString()))
                        dao.putMeta(MetaEntity(DRAFT, json.encodeToString(validDraft(payload.draft, payload.products))))
                        val settings = json.encodeToString(payload.settings.copy(setupDone = true))
                        dao.putMeta(MetaEntity(PENDING, settings))
                        dao.putMeta(MetaEntity(REVISION, revision.toString()))
                        RestoreResult(mode, payload.products.size, 0, payload.bills.size, 0, 0)
                    } else {
                        val merged = mergeInto(s, payload)
                        dao.putMeta(MetaEntity(REVISION, revision.toString()))
                        merged
                    }
                }
                publishSettings()
                result
            } catch (error: Exception) {
                // Put the old records and settings back. Media files already written are new
                // flat names; unreferenced pictures are harmless and can be deleted later.
                try {
                    db.withTransaction {
                        dao.writeSnapshot(oldSnapshot)
                        if (oldCounter != null) dao.putMeta(MetaEntity(COUNTER_BILL, oldCounter))
                        if (oldDraft != null) dao.putMeta(MetaEntity(DRAFT, oldDraft))
                        if (oldPending != null) dao.putMeta(MetaEntity(PENDING, oldPending))
                        if (oldRevision != null) dao.putMeta(MetaEntity(REVISION, oldRevision))
                    }
                    if (oldPending != null) prefs.putString(AppPreferences.Keys.settings, oldPending)
                } catch (_: Exception) {
                    // The original error is the one the owner must hear about.
                }
                throw error
            }
        }

    private fun validDraft(draft: Draft, products: List<Product>): Draft {
        val ids = products.mapTo(hashSetOf()) { it.id }
        // A Temporary Item has no catalogue row by design, so it must not invalidate the draft.
        return if (draft.cart.all { it.isTemporary || it.productId in ids }) draft
        else draft.copy(cart = emptyList())
    }

    /** Adds missing records. Stable ids, bill numbers and barcodes decide a duplicate. */
    private suspend fun mergeInto(s: AppState, payload: BackupPayload): RestoreResult {
        val current = dao.snapshot()
        val productIds = current.products.mapTo(hashSetOf()) { it.id }
        val codes = current.products.flatMapTo(hashSetOf()) { it.barcodes }
        val products = payload.products.filter { p ->
            p.id !in productIds && p.barcodes.none { it in codes }
        }
        if (products.isNotEmpty()) {
            dao.putProducts(products.mapIndexed { index, product ->
                product.toEntity(current.products.size + index)
            })
        }
        val categoryIds = current.categories.mapTo(hashSetOf()) { it.id }
        val categoryNames = current.categories.mapTo(hashSetOf()) { it.name.lowercase() }
        val categories = payload.categories.filter { c ->
            c.id != "all" && c.id !in categoryIds && c.name.lowercase() !in categoryNames
        }
        if (categories.isNotEmpty()) {
            dao.putCategories(categories.mapIndexed { index, category ->
                category.toEntity(current.categories.size + index)
            })
        }
        val chargeIds = current.charges.mapTo(hashSetOf()) { it.id }
        val charges = payload.charges.filter { it.id !in chargeIds }
        if (charges.isNotEmpty()) {
            dao.putCharges(charges.mapIndexed { index, charge -> charge.toEntity(current.charges.size + index) })
        }
        val billIds = current.bills.mapTo(hashSetOf()) { it.id }
        val billNumbers = (current.bills.map { it.no } + current.tombstones.map { it.no }).toHashSet()
        val freshBills = mutableListOf<Bill>()
        for (bill in payload.bills) {
            if (bill.id in billIds || bill.no in billNumbers) continue
            dao.insertBill(bill.toEntity())
            dao.putLedger(bill.payments.map { it.toEntity(bill.id) })
            freshBills += bill
            billIds += bill.id
            billNumbers += bill.no
        }
        val tombstoneIds = current.tombstones.mapTo(hashSetOf()) { it.billId }
        val importedIds = freshBills.mapTo(hashSetOf()) { it.id }
        for (tombstone in payload.tombstones) {
            if (tombstone.billId in tombstoneIds || (tombstone.billId !in importedIds &&
                    (tombstone.no in billNumbers || tombstone.billId in billIds))) continue
            dao.putTombstone(tombstone.toEntity())
            tombstoneIds += tombstone.billId
            billNumbers += tombstone.no
        }
        val counter = maxOf(
            dao.meta(COUNTER_BILL)?.toLongOrNull() ?: FIRST_BILL,
            payload.counterBill,
            nextSequence(dao.snapshot(), FIRST_BILL)
        )
        dao.putMeta(MetaEntity(COUNTER_BILL, counter.toString()))
        // Demo provenance travels with the settings so practice records stay clearly separate.
        val addedProductIds = products.mapTo(hashSetOf()) { it.id }
        val addedCategoryIds = categories.mapTo(hashSetOf()) { it.id }
        val mergedSettings = s.copy(
            setupDone = true,
            demoProducts = s.demoProducts + payload.settings.demoProducts.filter { it in addedProductIds },
            demoCategories = s.demoCategories + payload.settings.demoCategories.filter { it in addedCategoryIds }
        )
        dao.putMeta(MetaEntity(PENDING, json.encodeToString(mergedSettings)))
        return RestoreResult(
            mode = RestoreMode.MERGE,
            productsAdded = products.size,
            productsSkipped = payload.products.size - products.size,
            billsAdded = freshBills.size,
            billsSkipped = payload.bills.size - freshBills.size,
            mediaWritten = 0
        )
    }

    /** Imports bill rows without touching settings, stock or the current draft. */
    suspend fun mergeBills(s: AppState, bills: List<Bill>): MergeResult = withContext(Dispatchers.IO) {
        validateBackupPayload(BackupPayload(settings = s, counterBill = maxOf(1L, s.billSeq), bills = bills))
        db.withTransaction {
            check(dao.meta(REVISION)?.toLong() == s.revision) { "Data changed. Reload the shop." }
            val current = dao.snapshot()
            val ids = current.bills.mapTo(hashSetOf()) { it.id }
            val numbers = (current.bills.map { it.no } + current.tombstones.map { it.no }).toHashSet()
            var added = 0
            for (bill in bills) {
                if (bill.id in ids || bill.no in numbers) continue
                dao.insertBill(bill.toEntity())
                dao.putLedger(bill.payments.map { it.toEntity(bill.id) })
                ids += bill.id
                numbers += bill.no
                added++
            }
            val counter = maxOf(
                dao.meta(COUNTER_BILL)?.toLongOrNull() ?: FIRST_BILL,
                nextSequence(dao.snapshot(), FIRST_BILL)
            )
            dao.putMeta(MetaEntity(COUNTER_BILL, counter.toString()))
            dao.putMeta(MetaEntity(REVISION, Math.incrementExact(s.revision).toString()))
            MergeResult(added = added, skipped = bills.size - added)
        }
    }

    /** Imports products and the categories the file names. Barcodes are unique, never guessed. */
    suspend fun mergeProducts(s: AppState, products: List<Product>, categories: List<Category>): MergeResult =
        withContext(Dispatchers.IO) {
            validateBackupPayload(
                BackupPayload(settings = s, counterBill = maxOf(1L, s.billSeq), products = products, categories = categories)
            )
            db.withTransaction {
                check(dao.meta(REVISION)?.toLong() == s.revision) { "Data changed. Reload the shop." }
                val current = dao.snapshot()
                val categoryIds = current.categories.mapTo(hashSetOf()) { it.id }
                val categoryNames = current.categories.mapTo(hashSetOf()) { it.name.lowercase() }
                val freshCategories = categories.filter {
                    it.id != "all" && it.id !in categoryIds && it.name.lowercase() !in categoryNames
                }
                if (freshCategories.isNotEmpty()) {
                    dao.putCategories(freshCategories.mapIndexed { index, category ->
                        category.toEntity(current.categories.size + index)
                    })
                }
                val ids = current.products.mapTo(hashSetOf()) { it.id }
                val codes = current.products.flatMapTo(hashSetOf()) { it.barcodes }
                val names = current.products.mapTo(hashSetOf()) { it.name.lowercase() + "|" + it.unit.name }
                val fresh = products.filter { p ->
                    p.id !in ids && p.barcodes.none { it in codes } &&
                        (p.name.lowercase() + "|" + p.unit.name) !in names
                }
                if (fresh.isNotEmpty()) {
                    dao.putProducts(fresh.mapIndexed { index, product ->
                        product.toEntity(current.products.size + index)
                    })
                }
                dao.putMeta(MetaEntity(REVISION, Math.incrementExact(s.revision).toString()))
                MergeResult(added = fresh.size, skipped = products.size - fresh.size)
            }
        }

    /**
     * Finishes a fresh setup. Exactly four editable sample products are seeded once, with the
     * existing Demo badge. No demo bill, payment, stock movement or counter is created, and a
     * shop that is already set up (an upgrade or a restore) is never touched.
     */
    suspend fun finishSetup(s: AppState) = mutate(s) {
        if (s.setupDone) return@mutate s
        val usedCodes = s.products.flatMap { it.barcodes }.toSet()
        val products = FRESH_SAMPLE_PRODUCTS.filter { p -> s.products.none { it.id == p.id } }
            .map { it.sampleFor(s.currency).copy(barcodes = it.barcodes - usedCodes) }
        val categories = SAMPLE_CATEGORIES.filter { c ->
            s.categories.none { it.id == c.id } && products.any { c.id in it.cats }
        }
        s.copy(setupDone = true, products = s.products + products,
            categories = s.categories + categories,
            demoProducts = s.demoProducts + products.map { it.id },
            demoCategories = s.demoCategories + categories.map { it.id })
    }

    companion object {
        const val FIRST_BILL = 1049L
        const val COUNTER_BILL = "counter.bill"
        private const val DRAFT = "draft.v2"
        private const val REVISION = "revision"
        private const val READY = "storage.initialized"
        private const val PENDING = "settings.pending"

        /** Marks every product and category that only exists during a guided practice tour. */
        const val PRACTICE = "practice-"

        /** Sample ids carry a demo prefix; practice ids swap it for [PRACTICE]. */
        const val PRACTICE_DEMO_PREFIX = "demo-"

        /** A practice bill is numbered inside this band so it can never collide with a real bill. */
        const val PRACTICE_NO = "P-"
        const val PRACTICE_BILL = "practice-bill-"
        const val PRACTICE_PAY = "practice-pay-"

        fun get(context: Context) = Repository(context.applicationContext)
    }
}

@Serializable
data class DiscountHolder(val discount: Discount? = null)

fun nextSequence(snapshot: Snapshot, floor: Long): Long {
    val numbers = snapshot.bills.map { it.no } + snapshot.tombstones.map { it.no }
    val highest = numbers.mapNotNull { it.takeLastWhile(Char::isDigit).ifBlank { null }?.toLong() }.maxOrNull() ?: 0L
    return maxOf(Repository.FIRST_BILL, floor, Math.incrementExact(highest))
}

/** A custom method keeps a short display name; standard methods use their built-in label. */
fun paymentName(method: PayMethod, name: String?): String? =
    if (method == PayMethod.CUSTOM) name?.trim()?.take(30)?.ifBlank { "Other payment" } ?: "Other payment"
    else null

fun validateProducts(products: List<Product>) {
    val codes = hashSetOf<String>()
    val ids = hashSetOf<String>()
    for (p in products) {
        require(p.id.isNotBlank() && ids.add(p.id) && p.name.isNotBlank() && Money.isValid(p.pricePaise)) { "Invalid or duplicate product" }
        require(p.barcodes.all { it.isNotBlank() && codes.add(normBarcode(it)) }) { "Duplicate or empty barcode" }
    }
}

fun moveStock(products: List<Product>, lines: List<CartLine>, returning: Boolean): List<Product> {
    val movements = lines.filter { it.stockDeducted && !it.isTemporary }.groupBy { it.productId }
    return products.map { p ->
        val sold = movements[p.id] ?: return@map p
        val delta = Money.sum(sold.map { it.qtyMilli })
        p.copy(stockMilli = Math.addExact(p.stockMilli, if (returning) delta else -delta))
    }
}

fun AppState.withoutDemo(): AppState {
    val remaining = products.filterNot { it.id in demoProducts }
    val cats = categories.filter { c -> c.id !in demoCategories || remaining.any { c.id in it.cats } }
    val draft = if (cart.any { it.productId in demoProducts }) resetDraft() else this
    return draft.copy(sampleMode = false, keepSamples = false, products = remaining,
        demoProducts = emptySet(), demoCategories = emptySet(), categories = cats,
        defaultCat = defaultCat.takeIf { id -> cats.any { it.id == id } } ?: "all",
        activeCat = activeCat.takeIf { id -> cats.any { it.id == id } } ?: "all")
}


// Only bundled examples have nominal prices. Never apply this to a saved product.
internal fun Product.sampleFor(target: Currency): Product {
    fun example(value: Long) = (value * target.scale + 50) / 100
    return copy(currency = target, pricePaise = example(pricePaise),
        mrpPaise = mrpPaise?.let(::example), costPaise = costPaise?.let(::example),
        rules = rules.map { it.copy(pricePaise = example(it.pricePaise)) })
}
