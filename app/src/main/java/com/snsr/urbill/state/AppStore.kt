package com.snsr.urbill.state

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.snsr.urbill.model.*
import com.snsr.urbill.ui.Accent
import com.snsr.urbill.ui.ThemeMode
import com.snsr.urbill.data.AnnouncementNotifier
import com.snsr.urbill.data.AnnouncementStore
import com.snsr.urbill.data.BackupPayload
import com.snsr.urbill.data.MergeResult
import com.snsr.urbill.data.Repository
import com.snsr.urbill.data.RestoreMode
import com.snsr.urbill.data.RestoreResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/* ------------------------------------------------------------------ */
/* Navigation                                                         */
/* ------------------------------------------------------------------ */

sealed interface Route {
    data object Cart : Route
    data object Checkout : Route
    data object Upi : Route
    data class Complete(val no: String) : Route
    data class Receipt(val no: String) : Route
    data class BillDetail(val no: String) : Route
    data class Editor(val productId: String? = null, val name: String = "") : Route
    data object Gallery : Route
    data object Crop : Route
    data class Scanner(val mode: String = "bill") : Route
    data class Settings(val page: String = "home") : Route
    data object Signature : Route
    data object Stats : Route
    data object Archived : Route
    data class HistExport(val format: String = "json") : Route
    data object HistImport : Route
    data object ProductIO : Route
    data object QuickGuide : Route
}

sealed interface SheetRoute {
    data class Qty(
        val productId: String,
        val lineId: String? = null,
        val fromCat: String? = null,
        val fromScan: String? = null
    ) : SheetRoute

    data class CatMenu(val catId: String) : SheetRoute
    data class CatRename(val catId: String) : SheetRoute
    data object CatReorder : SheetRoute
    data class CatAddProducts(val catId: String, val fresh: Boolean = false) : SheetRoute
    data object CatCreate : SheetRoute
    data object Overflow : SheetRoute
    data object Discount : SheetRoute
    data object Customer : SheetRoute
    data class Share(val mode: String = "pdf", val no: String = "") : SheetRoute
    data object HistFilter : SheetRoute
    data object HistMenu : SheetRoute
    data object HistSort : SheetRoute
    data class BillRow(val no: String) : SheetRoute
    data class ItemMenu(val productId: String) : SheetRoute
    data class ImageMore(val productId: String) : SheetRoute
    data class ImageUrl(val productId: String) : SheetRoute
    data object ProductIO : SheetRoute
    data object LogoPick : SheetRoute
    data object TutorialList : SheetRoute
    data class ChargeEdit(val id: String? = null) : SheetRoute
}

sealed interface DialogRoute {
    data object ClearCart : DialogRoute
    data class CatDelete(val catId: String) : DialogRoute
    data class CatRemove(val catId: String, val productId: String) : DialogRoute
    data class ProductDelete(val productId: String) : DialogRoute
    data class DupBarcode(val productId: String, val code: String) : DialogRoute
    data object PaymentConfirm : DialogRoute
    data object PrinterOff : DialogRoute
    data class BillVoid(val no: String) : DialogRoute
    data class MarkPaid(val no: String, val methodKey: String = "cash") : DialogRoute
    data class Refund(val no: String, val amountPaise: Long, val methodKey: String) : DialogRoute
    data class BillDelete(val no: String) : DialogRoute
    data object ArchivedDelete : DialogRoute
    data object KeepCustomTotal : DialogRoute
    data object ResetBarcode : DialogRoute
    data object ClearDemo : DialogRoute
    data class ChargeDelete(val id: String) : DialogRoute
}

data class Snack(val msg: String, val action: String? = null, val undo: (() -> Unit)? = null)

/* ------------------------------------------------------------------ */
/* Persisted state                                                    */
/* ------------------------------------------------------------------ */

@Serializable
data class Stroke(val points: List<Float> = emptyList())

@Serializable
data class AppState(
    val theme: ThemeMode = ThemeMode.LIGHT,
    val accent: Accent = Accent.GREEN,
    val layout: String = "grid",
    val tutorialsSeen: List<String> = emptyList(),
    val announcementsRead: List<String> = emptyList(),
    val announcementsCleared: List<String> = emptyList(),
    val setupDone: Boolean = false,
    val sampleMode: Boolean = false,
    val keepSamples: Boolean = false,
    val store: Store = Store(),
    @Transient val products: List<Product> = emptyList(),
    @Transient val categories: List<Category> = listOf(Category("all", "All")),
    val defaultCat: String = "all",
    val activeCat: String = "all",
    @Transient val cart: List<CartLine> = emptyList(),
    @Transient val discount: Discount? = null,
    @Transient val customer: Customer = Customer(),
    @Transient val payMethod: PayMethod = PayMethod.CASH,
    @Transient val cashReceived: String = "",
    @Transient val creditPaid: String = "",
    val customPayMethods: List<String> = emptyList(),
    @Transient val customPayName: String = "",
    @Transient val excludedCharges: Set<String> = emptySet(),
    @Transient val deletedSales: List<Bill> = emptyList(),
    @Transient val bills: List<Bill> = emptyList(),
    val lastBill: String? = null,
    val histFilter: String = "all",
    val histSort: String = "new",
    val salesRange: String = "month",
    val language: String = "en",
    val receiptTemplate: ReceiptTemplate = ReceiptTemplate.MODERN,
    val paper: PaperSize = PaperSize.A4,
    val showLogo: Boolean = false,
    val showSignature: Boolean = false,
    val signaturePaidOnly: Boolean = true,
    val signature: List<Stroke> = emptyList(),
    val signatureImage: String? = null,
    val showReceiptFooter: Boolean = true,
    val billPrefix: String = "MS-",
    @Transient val billSeq: Long = 1049,
    val thanks: String = "Thank you! Visit again.",
    @Transient val charges: List<Charge> = emptyList(),
    @Transient val manualCharges: Map<String, String> = emptyMap(),
    val taxRegName: String = "",
    val taxRegNumber: String = "",
    val showTaxId: Boolean = false,
    val methods: List<PayMethod> = PayMethod.entries.toList(),
    val barcode: BarcodePrefs = BarcodePrefs(),
    val notifAnnouncements: Boolean = true,
    val notifSystem: Boolean = true,
    val notifBackground: Boolean = true,
    val notifSound: Boolean = true,
    val printer: Printer = Printer(),
    val online: Boolean = true,
    val imagesState: String = "ok",
    val lastBackup: String = "",
    val demoProducts: Set<String> = emptySet(),
    val demoCategories: Set<String> = emptySet(),
    @Transient val revision: Long = 0,
    @Transient val lastScan: LastScan? = null
) {
    val sales get() = (bills + deletedSales).filter { it.liveSale }
    val totals get() = computeTotals(cart, charges.filterNot { it.id in excludedCharges }, manualCharges.mapValues {
        if (it.value.isBlank()) 0L else requireNotNull(Money.parse(it.value)) { "Invalid charge" }
    }, discount?.kind, discount?.value ?: 0L)
    val flatAmount get() = totals.discountPaise
    val chargeLines get() = totals.charges
    val chargeTotal get() = totals.chargesPaise
    val total get() = totals.totalPaise

    fun qtyOf(productId: String) = linesOf(productId).sumOf { it.qtyMilli }
    fun linesOf(productId: String): List<CartLine> = cart.filter { it.productId == productId }
}

/* ------------------------------------------------------------------ */
/* Store                                                              */
/* ------------------------------------------------------------------ */

class AppStore(app: Application) : AndroidViewModel(app) {

    private val repository = Repository.get(app)
    private val writes = Mutex()
    var loading by mutableStateOf(true)
        private set
    var saving by mutableStateOf(false)
        private set
    var storageError by mutableStateOf<String?>(null)
        private set
    var state by mutableStateOf(AppState())
        private set

    var stack by mutableStateOf<List<Route>>(emptyList())
    var sheet by mutableStateOf<SheetRoute?>(null)
    var dialog by mutableStateOf<DialogRoute?>(null)
    var snack by mutableStateOf<Snack?>(null)
    var tutorial by mutableStateOf<String?>(null)
    var tutorialStep by mutableStateOf(0)
    /** Counts real actions while a tutorial is open. Action steps wait for this to move. */
    var tutorialActionMark by mutableStateOf(0)
        private set
    var searchOpen by mutableStateOf(false)
    var selecting by mutableStateOf(false)
    var selection by mutableStateOf<Set<String>>(emptySet())
        private set
    var backup by mutableStateOf("idle")
    var backupProgress by mutableStateOf(0)
    var camPerm by mutableStateOf("unknown")
    var camError by mutableStateOf(false)
    var qrVisible by mutableStateOf(false)
    var onboardingStep by mutableStateOf(if (state.setupDone) 4 else 0)
    var showSplash by mutableStateOf(true)
    var importProgress by mutableStateOf(-1)
    var pendingImport by mutableStateOf(false)
    var editorSearchResults by mutableStateOf<List<String>>(emptyList())
    var editorSearchState by mutableStateOf("ok")
    var shareState by mutableStateOf("idle")
    var shareProgress by mutableStateOf(0)
    var taxEditing by mutableStateOf(false)
    var draft by mutableStateOf<Product?>(null)
    var draftIsNew by mutableStateOf(false)
    var pendingBarcode by mutableStateOf<String?>(null)
    var barcodeAssignMode by mutableStateOf(false)

    /*
     * Signature draft. Kept here instead of inside the screen so the strokes, the undo history and
     * the redo history survive a trip to another page and back. It is not persisted to disk: only a
     * saved signature is, which is why an unsaved drawing is still lost when the app closes.
     */
    var signatureStrokes by mutableStateOf<List<List<Offset>>>(emptyList())
    var signatureRedo by mutableStateOf<List<List<Offset>>>(emptyList())



    var announcements by mutableStateOf<List<Announcement>>(emptyList())
        private set
    var announcementRefreshing by mutableStateOf(false)
        private set

    init { reload() }

    fun reload() {
        loading = true
        storageError = null
        stack = emptyList()
        sheet = null
        dialog = null
        snack = null
        tutorial = null
        viewModelScope.launch {
            writes.withLock {
                try {
                    state = repository.load()
                    announcements = com.snsr.urbill.data.AnnouncementStore.cached(getApplication())
                    onboardingStep = if (state.setupDone) 4 else 0
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    storageError = "Could not open shop data. " + repository.diagnostic(e)
                } finally {
                    loading = false
                }
            }
            if (com.snsr.urbill.data.AnnouncementStore.shouldRefresh(getApplication())) {
                refreshAnnouncements(false)
            }
        }
    }

    /**
     * Best-effort download of the live announcement list. A failure keeps the cached list.
     * A manual refresh always runs; the quiet check is throttled to about once an hour.
     */
    fun refreshAnnouncements(force: Boolean = false) {
        val context = getApplication<Application>()
        if (announcementRefreshing) return
        if (!force && !AnnouncementStore.shouldRefresh(context)) return
        announcementRefreshing = true
        viewModelScope.launch {
            val before = announcements.mapTo(hashSetOf()) { it.id }
            val result = AnnouncementStore.refresh(context)
            result.onSuccess { fresh ->
                announcements = fresh
                AnnouncementNotifier.notifyNew(context, fresh.filter { it.id !in before }, state)
                if (force) toast("Announcements updated")
            }.onFailure { failure ->
                if (force) toast(failure.message ?: "Announcements could not be refreshed")
            }
            announcementRefreshing = false
        }
    }

    // UI edits are immediate. The FIFO mutex also puts checkout behind every earlier edit.
    private fun enqueue(financial: Boolean = false, action: suspend () -> Unit) {
        if (financial) saving = true
        viewModelScope.launch {
            writes.withLock {
                try {
                    if (storageError == null && !loading) action()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    snack = null
                    storageError = "Save interrupted. Reload and check History before retrying. " + repository.diagnostic(e)
                } finally {
                    if (financial) saving = false
                }
            }
        }
    }

    fun set(block: (AppState) -> AppState) {
        if (saving || loading || storageError != null) return
        val old = state
        val next = block(old)
        if (next == old) return
        check(next.bills === old.bills)
        try {
            next.totals
            require(next.cart.all { it.qtyMilli in 1..Qty.MAX_MILLI })
            require(next.cart.map { it.productId in next.demoProducts }.distinct().size <= 1) {
                "Keep demo and real items in separate bills"
            }
        } catch (e: IllegalArgumentException) {
            toast(e.message ?: "Invalid amount")
            return
        } catch (_: ArithmeticException) {
            toast("Amount too large")
            return
        }
        val updated = next.copy(revision = old.revision + 1)
        state = updated
        enqueue { repository.save(old, updated) }
    }

    private fun commit(action: suspend (AppState) -> Unit, success: () -> Unit) {
        if (saving || loading || storageError != null) return
        val before = state
        enqueue(financial = true) {
            action(before)
            state = repository.load()
            success()
        }
    }

    /* ---------------- navigation ---------------- */

    fun push(route: Route) {
        stack = stack + route
        sheet = null
        dialog = null
        searchOpen = false
    }

    fun replace(route: Route) {
        stack = stack.dropLast(1) + route
        sheet = null
        dialog = null
    }

    fun pop() {
        if (stack.isNotEmpty()) stack = stack.dropLast(1)
        sheet = null
        dialog = null
    }

    fun tab(tab: String) {
        stack = emptyList()
        sheet = null
        dialog = null
        searchOpen = false
        clearSelection()
        activeTab = tab
    }

    var activeTab by mutableStateOf("billing")

    fun openSettings(page: String = "home") {
        stack = stack + Route.Settings(page)
        sheet = null
        dialog = null
        searchOpen = false
    }

    fun openScanner(mode: String = "bill") {
        stack = stack + Route.Scanner(mode)
        sheet = null
        dialog = null
    }

    fun openSheet(route: SheetRoute) {
        sheet = route
        dialog = null
    }

    fun closeSheet() {
        sheet = null
    }

    fun openDialog(route: DialogRoute) {
        dialog = route
    }

    fun closeDialog() {
        dialog = null
    }

    fun toast(msg: String, action: String? = null, undo: (() -> Unit)? = null) {
        snack = Snack(msg, action, undo)
    }

    /** Android back: selection, dialog, sheet, search, stack, then Billing. */
    fun back(): Boolean {
        if (selecting) {
            clearSelection()
            return true
        }
        if (dialog != null) {
            dialog = null
            return true
        }
        if (sheet != null) {
            sheet = null
            return true
        }
        if (searchOpen) {
            searchOpen = false
            set { it.copy(histFilter = it.histFilter, activeCat = it.activeCat) }
            return true
        }
        if (tutorial != null) {
            tutorial = null
            return true
        }
        val top = stack.lastOrNull()
        if (top is Route.Settings && top.page != "home") {
            stack = stack.dropLast(1) + Route.Settings("home")
            return true
        }
        if (stack.isNotEmpty()) {
            stack = stack.dropLast(1)
            return true
        }
        if (activeTab != "billing") {
            activeTab = "billing"
            return true
        }
        return false
    }

    /* ---------------- cart ---------------- */

    fun noteTutorialAction() {
        if (tutorial != null) tutorialActionMark++
    }

    fun openCart() {
        noteTutorialAction()
        push(Route.Cart)
    }

    fun addToCart(p: Product, qty: Long = 1000L, custom: Long? = null, rate: Long = p.pricePaise): Boolean {
        val before = state.revision
        set { s ->
            val existing = s.cart.firstOrNull {
                it.productId == p.id && it.overridePaise == null && custom == null &&
                    it.ratePaise == rate && it.unit == p.unit && !p.unit.isFractional
            }
            if (existing == null) s.copy(cart = s.cart + lineFrom(p, qty, rate, custom))
            else s.copy(cart = s.cart.map {
                if (it.id == existing.id) it.copy(qtyMilli = it.qtyMilli + qty) else it
            })
        }
        if (state.revision != before) noteTutorialAction()
        return state.revision != before
    }

    fun updateLine(id: String, patch: (CartLine) -> CartLine) {
        set { s -> s.copy(cart = s.cart.map { if (it.id == id) patch(it) else it }) }
    }

    fun removeLine(id: String) {
        set { s -> s.copy(cart = s.cart.filter { it.id != id }) }
    }

    fun stepLine(id: String, delta: Long) {
        val line = state.cart.firstOrNull { it.id == id } ?: return
        val q = line.qtyMilli + delta
        if (q <= 0) {
            set { s -> s.copy(cart = s.cart.filter { it.id != id }) }
            toast("${line.name} removed from the bill", "Undo") {
                set { s -> s.copy(cart = listOf(line) + s.cart) }
                snack = null
            }
        } else {
            updateLine(id) { it.copy(qtyMilli = q) }
        }
    }

    fun clearCart() {
        set { it.resetDraft() }
        stack = emptyList()
        snack = null
        toast("Bill cleared")
    }

    /* ---------------- checkout ---------------- */

    fun complete(method: PayMethod, manualConfirm: Boolean = false) {
        val s = state
        if (s.cart.isEmpty()) return
        if (s.cart.any { line -> s.products.none { it.id == line.productId && it.unit == line.unit } })
            return toast("Remove or re-add changed items before billing")
        if (s.discount?.kind == "fixed" && s.discount.value > s.totals.subtotalPaise)
            return toast("Reduce the discount to the subtotal")
        if (method == PayMethod.CASH && s.cashReceived.isNotBlank() &&
            (Money.parse(s.cashReceived) ?: -1L) < s.total) return toast("Check cash received")
        if (method == PayMethod.CREDIT && s.creditPaid.isNotBlank() &&
            Money.parse(s.creditPaid, s.total) == null) return toast("Check amount paid")
        commit({ repository.recordSale(it, method, manualConfirm) }) {
            noteTutorialAction()
            qrVisible = false
            snack = null
            stack = listOf(Route.Complete(requireNotNull(state.lastBill)))
            sheet = null
            dialog = null
        }
    }

    fun newBill() {
        set { it.resetDraft() }
        tab("billing")
    }

    private fun changeBill(no: String, action: suspend (AppState, Bill) -> Unit, success: () -> Unit) {
        val bill = state.bills.firstOrNull { it.no == no } ?: return
        commit({ action(it, bill) }, success)
    }

    fun confirmLive(no: String) = changeBill(no, { s, b -> repository.confirmLive(s, b) }) {
        closeSheet()
        toast("$no counted as a real bill")
    }

    fun archiveBill(no: String) = changeBill(no, { s, b -> repository.archive(s, b, true) }) {
        toast("$no archived", "Undo") { unarchiveBill(no) }
    }

    fun unarchiveBill(no: String) = changeBill(no, { s, b -> repository.archive(s, b, false) }) {
        toast("$no restored")
    }

    /* ---------------- history selection ---------------- */

    fun startSelecting() {
        selecting = true
        selection = emptySet()
    }

    fun clearSelection() {
        selecting = false
        selection = emptySet()
    }

    fun toggleBill(no: String) {
        if (!selecting) startSelecting()
        selection = if (no in selection) selection - no else selection + no
    }

    fun archiveSelected() {
        val bills = state.bills.filter { it.no in selection && !it.archived }
        if (bills.isEmpty()) return clearSelection()
        commit({ repository.archiveAll(it, bills, true) }) {
            clearSelection()
            toast("${bills.size} bills archived", "Undo") {
                snack = null
                unarchiveBills(bills.map { it.no })
            }
        }
    }

    fun unarchiveBills(nos: List<String>) {
        val bills = state.bills.filter { it.no in nos && it.archived }
        if (bills.isEmpty()) return
        commit({ repository.archiveAll(it, bills, false) }) { toast("${bills.size} bills restored") }
    }

    fun deleteBill(no: String? = null) {
        val bills = state.bills.filter { it.archived && (no == null || it.no == no) }
        if (bills.any { it.outstanding > 0 }) return toast("Settle outstanding bills first")
        commit({ repository.deleteArchived(it, bills) }) { toast("Archived bills deleted") }
    }

    fun voidBill(no: String, returnStock: Boolean = true) =
        changeBill(no, { s, b -> repository.cancelBill(s, b, returnStock) }) {
            toast("$no cancelled")
        }

    fun settleBill(no: String, amount: Long, method: PayMethod = PayMethod.CASH) {
        val due = state.bills.firstOrNull { it.no == no }?.outstanding ?: return
        if (amount !in 1..due) return toast("Check payment amount")
        changeBill(no, { s, b -> repository.addPayment(s, b, amount, method) }) {
            toast("${inr(amount)} recorded for $no")
        }
    }

    fun markPaid(no: String, method: PayMethod = PayMethod.CASH) {
        state.bills.firstOrNull { it.no == no }?.let { settleBill(no, it.outstanding, method) }
    }

    /** Records money returned to the customer. Never more than the net amount collected. */
    fun refundBill(no: String, amount: Long, method: PayMethod): Boolean {
        val bill = state.bills.firstOrNull { it.no == no } ?: return false
        if (bill.status == BillStatus.CANCELLED) {
            toast("$no is cancelled")
            return false
        }
        if (amount !in 1..bill.paid) {
            toast("Enter up to ${inr(bill.paid)}")
            return false
        }
        changeBill(no, { s, b -> repository.addLedger(s, b, LedgerKind.REFUND, amount, method) }) {
            toast("Refund of ${inr(amount)} recorded for $no")
        }
        return true
    }

    /** Changes which method an earlier payment is credited to. No money moves. */
    fun correctPayment(no: String, entryId: String, method: PayMethod): Boolean {
        val bill = state.bills.firstOrNull { it.no == no } ?: return false
        if (bill.status == BillStatus.CANCELLED || bill.status == BillStatus.REFUNDED) {
            toast("A closed bill cannot be corrected")
            return false
        }
        val target = bill.payments.firstOrNull { it.id == entryId && it.kind == LedgerKind.PAYMENT }
        if (target == null) {
            toast("Choose a recorded payment")
            return false
        }
        if (effectiveMethod(target, bill.payments) == method) {
            toast("This payment already uses ${method.label}")
            return false
        }
        changeBill(no, { s, b -> repository.correctPayment(s, b, entryId, method) }) {
            toast("Payment method corrected for $no")
        }
        return true
    }

    /* ---------------- taxes and charges ---------------- */

    fun addCharge(charge: Charge) {
        set { it.copy(charges = it.charges + charge) }
        toast(charge.name + " added")
    }

    fun updateCharge(charge: Charge) {
        set { s -> s.copy(charges = s.charges.map { if (it.id == charge.id) charge else it }) }
    }

    fun deleteCharge(id: String) {
        set { s -> s.copy(charges = s.charges.filter { it.id != id }) }
        toast("Charge removed from new bills")
    }

    fun setManualCharge(id: String, value: String) {
        set { s -> s.copy(manualCharges = s.manualCharges + (id to value)) }
    }

    /**
     * The v1.2 app kept one shop-wide registration. It is now explicit: the owner picks the tax
     * it belongs to, and the old global fields are cleared so the note cannot reappear.
     */
    fun assignLegacyRegistration(chargeId: String) {
        val s = state
        val name = s.taxRegName.trim()
        val number = s.taxRegNumber.trim().ifBlank { s.store.taxId.trim() }
        if (name.isBlank() && number.isBlank()) return
        set { st ->
            st.copy(
                charges = st.charges.map {
                    if (it.id == chargeId && it.kind == "tax") it.copy(
                        regName = name.ifBlank { "GSTIN" }.take(30),
                        regNumber = number.take(50),
                        showRegOnReceipt = true
                    ) else it
                },
                taxRegName = "", taxRegNumber = "", showTaxId = false,
                store = st.store.copy(taxId = "")
            )
        }
        toast("Previous registration assigned")
    }

    /* ---------------- demo data ---------------- */

    fun clearDemoData() {
        commit({ repository.clearDemo(it) }) {
            tab("billing")
            toast("Demo data cleared")
        }
    }

    /* ---------------- products ---------------- */

    fun saveProduct(p: Product): Boolean {
        if (state.products.any { other -> other.id != p.id && other.barcodes.any { it in p.barcodes } }) {
            toast("Barcode already assigned")
            return false
        }
        set { s ->
            s.copy(products = if (s.products.any { it.id == p.id }) s.products.map { if (it.id == p.id) p else it } else listOf(p) + s.products)
        }
        return state.products.any { it == p }
    }

    fun deleteProduct(id: String) {
        if (state.cart.any { it.productId == id }) return toast("Remove this item from the bill first")
        val photo = state.products.firstOrNull { it.id == id }?.visual?.takeIf { it.kind == "image" }?.value
        set { s -> s.copy(products = s.products.filter { it.id != id }) }
        // The picture is only removed once nothing else points at it.
        if (photo != null && state.products.none { it.visual.kind == "image" && it.visual.value == photo }) {
            com.snsr.urbill.data.deleteStoredImage(getApplication(), photo)
        }
        toast("Product deleted")
    }

    fun duplicateProduct(p: Product) {
        val copy = p.copy(barcodes = emptyList(), id = "${p.id}-copy-${System.currentTimeMillis().toString(36).takeLast(4)}", name = "${p.name} copy")
        set { s -> s.copy(products = listOf(copy) + s.products) }
        toast("${p.name} duplicated")
    }

    fun archiveProduct(id: String, archived: Boolean) {
        set { s -> s.copy(products = s.products.map { if (it.id == id) it.copy(archived = archived) else it }) }
        toast(if (archived) "Product archived" else "Product restored")
    }

    /* ---------------- categories ---------------- */

    fun createCategory(name: String, makeDefault: Boolean): String {
        val id = "cat-${System.currentTimeMillis().toString(36)}"
        set { s ->
            if (s.categories.any { it.name.equals(name, true) }) s
            else s.copy(categories = s.categories + Category(id, name), activeCat = id, defaultCat = if (makeDefault) id else s.defaultCat)
        }
        return id
    }

    fun renameCategory(id: String, name: String) {
        set { s -> s.copy(categories = s.categories.map { if (it.id == id) it.copy(name = name) else it }) }
        toast("Category renamed")
    }

    fun deleteCategory(id: String) {
        val name = state.categories.firstOrNull { it.id == id }?.name ?: "Category"
        set { s ->
            s.copy(
                categories = s.categories.filter { it.id != id },
                products = s.products.map { p -> p.copy(cats = p.cats.filter { it != id }) },
                activeCat = if (s.activeCat == id) "all" else s.activeCat,
                defaultCat = if (s.defaultCat == id) "all" else s.defaultCat
            )
        }
        toast("$name deleted · products kept")
    }

    fun removeFromCategory(catId: String, productId: String) {
        set { s ->
            s.copy(products = s.products.map { if (it.id == productId) it.copy(cats = it.cats.filter { c -> c != catId }) else it })
        }
        toast("Removed from category")
    }

    fun addProductsToCategory(catId: String, ids: List<String>) {
        set { s ->
            s.copy(products = s.products.map { p -> if (p.id in ids) p.copy(cats = (p.cats + catId).distinct()) else p })
        }
    }

    fun removeProductsFromCategory(catId: String, ids: List<String>) {
        set { s ->
            s.copy(products = s.products.map { p -> if (p.id in ids) p.copy(cats = p.cats.filter { it != catId }) else p })
        }
    }

    fun reorderCategories(list: List<Category>) {
        val all = state.categories.firstOrNull { it.id == "all" } ?: return
        set { it.copy(categories = listOf(all) + list) }
    }

    /* ---------------- announcements and tutorials ---------------- */

    fun unreadAnnouncements(): List<Announcement> =
        announcements.filter { it.id !in state.announcementsCleared && it.id !in state.announcementsRead }

    fun clearAnnouncement(id: String) {
        val wasRead = id in state.announcementsRead
        set { s -> s.copy(announcementsCleared = s.announcementsCleared + id) }
        toast("Announcement cleared", "Undo") {
            set { s ->
                s.copy(
                    announcementsCleared = s.announcementsCleared - id,
                    announcementsRead = if (wasRead) s.announcementsRead else s.announcementsRead
                )
            }
            snack = null
        }
    }

    fun markAnnouncementRead(id: String) {
        set { s -> if (id in s.announcementsRead) s else s.copy(announcementsRead = s.announcementsRead + id) }
    }

    fun markAllAnnouncementsRead() {
        set { s -> s.copy(announcementsRead = (s.announcementsRead + announcements.map { it.id }).distinct()) }
    }

    fun startTutorial(id: String) {
        tutorial = id
        tutorialStep = 0
    }

    fun finishTutorial() {
        val id = tutorial ?: return
        set { s -> if (id in s.tutorialsSeen) s else s.copy(tutorialsSeen = s.tutorialsSeen + id) }
        tutorial = null
    }

    /* ---------------- onboarding ---------------- */

    fun finishSetup(name: String, address: String, phone: String, gstin: String, logoEmoji: String?) {
        set { s ->
            s.copy(
                store = s.store.copy(
                    name = name.ifBlank { "My Store" },
                    address = address,
                    phone = phone,
                    taxId = gstin,
                    hasLogo = logoEmoji != null,
                    logoEmoji = logoEmoji ?: "🛍️"
                )
            )
        }
        onboardingStep = 3
    }

    fun startRealBilling(keepSamples: Boolean, demo: Boolean) {
        commit({ repository.finishSetup(it, keepSamples, demo) }) {
            onboardingStep = 4
        }
    }

    fun resetTutorials() {
        set { it.copy(tutorialsSeen = emptyList()) }
    }

    fun setStore(block: (Store) -> Store) {
        set { it.copy(store = block(it.store)) }
    }

    /* ---------------- branding images ----------------
     *
     * A saved picture has its own file name, so pointing the shop at a new name is enough for
     * every screen to show the new logo at once. A replaced picture is deleted only when no saved
     * bill still carries it, so historical receipts keep the logo they were printed with.
     */

    /** Shows a newly saved logo picture everywhere, without a restart. */
    fun useLogo(name: String) {
        val before = state.store
        setStore { it.copy(hasLogo = true, logoPath = name) }
        if (state.store != before) releaseBrandImage(before.logoPath?.takeIf { it != name })
    }

    /** Falls back to an emoji mark and drops the old picture when nothing else uses it. */
    fun useEmojiLogo(emoji: String) {
        val before = state.store
        setStore { it.copy(hasLogo = true, logoEmoji = emoji, logoPath = null) }
        if (state.store != before) releaseBrandImage(before.logoPath)
    }

    fun removeLogo() {
        val before = state.store
        setStore { it.copy(hasLogo = false, logoPath = null) }
        if (state.store != before) releaseBrandImage(before.logoPath)
    }

    /** Deletes a logo file only when the shop and no bill snapshot still point at it. */
    private fun releaseBrandImage(name: String?) {
        if (name.isNullOrBlank()) return
        val stillUsed = state.store.logoPath == name ||
            state.bills.any { bill -> bill.details?.store?.logoPath == name }
        if (!stillUsed) com.snsr.urbill.data.deleteStoredImage(getApplication(), name)
    }

    fun resetChargesToDefaults() {
        set { it.copy(charges = emptyList()) }
        toast("All taxes and charges removed")
    }

    /* ---------------- backup, restore and imports ---------------- */

    /** Reads the committed records for a full backup. */
    suspend fun exportPayload(): BackupPayload = repository.backupPayload(state)

    /** Applies a verified backup and reloads the shop from committed records. */
    suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreResult {
        val result = repository.restore(state, payload, mode)
        reload()
        return result
    }

    /** Adds missing bills after a real file import. Repeated imports are ignored by id and number. */
    suspend fun importBills(bills: List<Bill>): MergeResult {
        val result = repository.mergeBills(state, bills)
        reload()
        return result
    }

    /** Adds missing products and categories after a real file import. */
    suspend fun importProducts(products: List<Product>, categories: List<Category>): MergeResult {
        val result = repository.mergeProducts(state, products, categories)
        reload()
        return result
    }

    /** Records a real, completed backup on the settings page. */
    fun markBackupCreated(name: String) {
        set { it.copy(lastBackup = "$name · ${stampLabel(nowMs())}") }
    }

    fun toggleTheme() {
        set { it.copy(theme = if (it.theme == ThemeMode.DARK || it.theme == ThemeMode.AMOLED) ThemeMode.LIGHT else ThemeMode.DARK) }
    }
}

fun AppState.resetDraft() = copy(
    cart = emptyList(), discount = null, customer = Customer(), payMethod = PayMethod.CASH,
    cashReceived = "", creditPaid = "", customPayName = "", manualCharges = emptyMap(), excludedCharges = emptySet(), lastScan = null
)
