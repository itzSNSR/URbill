package com.snsr.urbill.state

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.snsr.urbill.model.*
import com.snsr.urbill.ui.Accent
import com.snsr.urbill.ui.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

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
    data object HistExport : Route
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
    data class ImageSearch(val productId: String) : SheetRoute
    data object ProductIO : SheetRoute
    data object LogoPick : SheetRoute
    data object TutorialList : SheetRoute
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
    data class MarkPaid(val no: String) : DialogRoute
    data object ArchivedDelete : DialogRoute
    data object ImportConfirm : DialogRoute
    data object RestoreConfirm : DialogRoute
    data object UpdateDownload : DialogRoute
    data object UpdateInstall : DialogRoute
    data object KeepCustomTotal : DialogRoute
    data object ResetBarcode : DialogRoute
}

data class Snack(val msg: String, val action: String? = null, val undo: (() -> Unit)? = null)

/* ------------------------------------------------------------------ */
/* Persisted state                                                    */
/* ------------------------------------------------------------------ */

@Serializable
data class Stroke(val points: List<Float> = emptyList())

@Serializable
data class AppState(
    val theme: ThemeMode = ThemeMode.DARK,
    val accent: Accent = Accent.GREEN,
    val layout: String = "list",
    val tutorialsSeen: List<String> = emptyList(),
    val announcementsRead: List<String> = emptyList(),
    val announcementsCleared: List<String> = emptyList(),
    val setupDone: Boolean = false,
    val sampleMode: Boolean = true,
    val keepSamples: Boolean = true,
    val store: Store = Store(),
    val products: List<Product> = SAMPLE_PRODUCTS,
    val categories: List<Category> = SAMPLE_CATEGORIES,
    val defaultCat: String = "all",
    val activeCat: String = "all",
    val cart: List<CartLine> = emptyList(),
    val discount: Discount? = null,
    val customer: Customer = Customer(),
    val payMethod: PayMethod = PayMethod.CASH,
    val cashReceived: String = "",
    val creditPaid: String = "",
    val customPayMethods: List<String> = emptyList(),
    val customPayName: String = "",
    val bills: List<Bill> = SAMPLE_BILLS,
    val lastBill: String? = null,
    val histFilter: String = "all",
    val histSort: String = "new",
    val salesRange: String = "month",
    val language: String = "en",
    val receiptTemplate: ReceiptTemplate = ReceiptTemplate.MODERN,
    val paper: PaperSize = PaperSize.A4,
    val showLogo: Boolean = true,
    val showSignature: Boolean = false,
    val signaturePaidOnly: Boolean = true,
    val signature: List<Stroke> = emptyList(),
    val showReceiptFooter: Boolean = true,
    val billPrefix: String = "MS-",
    val thanks: String = "Thank you! Visit again.",
    val taxOn: Boolean = false,
    val taxName: String = "GST",
    val taxRate: Double = 5.0,
    val tax2On: Boolean = false,
    val tax2Name: String = "Sales Tax",
    val tax2Rate: Double = 2.0,
    val showTaxId: Boolean = false,
    val taxIdLabel: String = "GSTIN",
    val methods: List<PayMethod> = PayMethod.entries.toList(),
    val barcode: BarcodePrefs = BarcodePrefs(),
    val printer: Printer = Printer(),
    val online: Boolean = true,
    val imagesState: String = "ok",
    val lastBackup: String = "Today, 9:02 AM · Local storage",
    val lastScan: LastScan? = null
) {
    val flatAmount: Double
        get() = discount?.let {
            val sub = cartSubtotal(cart)
            if (it.kind == "flat") minOf(it.value, sub) else round2(sub * it.value / 100)
        } ?: 0.0

    val taxParts: List<TaxPart>
        get() {
            val base = cartSubtotal(cart) - flatAmount
            val safe = maxOf(0.0, base)
            val out = mutableListOf<TaxPart>()
            if (taxOn) out += TaxPart("tax1", taxName.ifBlank { "Tax" }, taxRate, round2(safe * taxRate / 100))
            if (tax2On) out += TaxPart("tax2", tax2Name.ifBlank { "Second tax" }, tax2Rate, round2(safe * tax2Rate / 100))
            return out
        }

    val taxTotal: Double get() = round2(taxParts.sumOf { it.amount })
    val total: Double get() = round2(cartSubtotal(cart) - flatAmount + taxTotal)
    val taxIdText: String
        get() = if (showTaxId && store.gstin.isNotBlank()) "${taxIdLabel.ifBlank { "Tax No." }} ${store.gstin}" else ""

    fun qtyOf(productId: String): Double = cart.filter { it.productId == productId }.sumOf { it.qty }
    fun linesOf(productId: String): List<CartLine> = cart.filter { it.productId == productId }
}

/* ------------------------------------------------------------------ */
/* Store                                                              */
/* ------------------------------------------------------------------ */

class AppStore(app: Application) : AndroidViewModel(app) {

    private val file = File(app.filesDir, "urbill_state.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }

    var state by mutableStateOf(load())
        private set

    var stack by mutableStateOf<List<Route>>(emptyList())
    var sheet by mutableStateOf<SheetRoute?>(null)
    var dialog by mutableStateOf<DialogRoute?>(null)
    var snack by mutableStateOf<Snack?>(null)
    var tutorial by mutableStateOf<String?>(null)
    var tutorialStep by mutableStateOf(0)
    var searchOpen by mutableStateOf(false)
    var update by mutableStateOf("idle")
    var updateProgress by mutableStateOf(0)
    var backup by mutableStateOf("idle")
    var backupProgress by mutableStateOf(0)
    var camPerm by mutableStateOf("unknown")
    var camError by mutableStateOf(false)
    var qrVisible by mutableStateOf(false)
    var onboardingStep by mutableStateOf(if (state.setupDone) 0 else 0)
    var showSplash by mutableStateOf(true)
    var exportProgress by mutableStateOf(-1)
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

    init {
        if (!state.setupDone) {
            // Fresh installation: show splash, then the welcome screen.
            onboardingStep = 0
        }
    }

    /* ---------------- persistence ---------------- */

    private fun load(): AppState {
        return try {
            if (file.exists()) json.decodeFromString(AppState.serializer(), file.readText()) else AppState()
        } catch (e: Exception) {
            AppState()
        }
    }

    private fun persist() {
        viewModelScope.launch {
            delay(300)
            try {
                file.writeText(json.encodeToString(AppState.serializer(), state))
            } catch (_: Exception) {
            }
        }
    }

    fun set(block: (AppState) -> AppState) {
        state = block(state)
        persist()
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
        state = state.copy(salesRange = if (tab == "sales") state.salesRange else state.salesRange)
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

    /** Android back: dialog, sheet, search, stack, then Billing. */
    fun back(): Boolean {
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

    fun addToCart(p: Product, qty: Double = 1.0, custom: Double? = null, rate: Double = p.price) {
        set { s ->
            val existing = s.cart.firstOrNull {
                it.productId == p.id && it.custom == null && custom == null && it.rate == rate
            }
            if (existing != null && p.unit != SellUnit.KG && p.unit != SellUnit.L) {
                s.copy(cart = s.cart.map { if (it.id == existing.id) it.copy(qty = round3(it.qty + qty)) else it })
            } else {
                s.copy(cart = s.cart + lineFrom(p, qty, custom, rate))
            }
        }
    }

    fun updateLine(id: String, patch: (CartLine) -> CartLine) {
        set { s -> s.copy(cart = s.cart.map { if (it.id == id) patch(it) else it }) }
    }

    fun removeLine(id: String) {
        set { s -> s.copy(cart = s.cart.filter { it.id != id }) }
    }

    fun stepLine(id: String, delta: Double) {
        val line = state.cart.firstOrNull { it.id == id } ?: return
        val q = round3(line.qty + delta)
        if (q <= 0) {
            set { s -> s.copy(cart = s.cart.filter { it.id != id }) }
            toast("${line.name} removed from the bill", "Undo") {
                set { s -> s.copy(cart = listOf(line) + s.cart) }
                snack = null
            }
        } else {
            updateLine(id) { it.copy(qty = q) }
        }
    }

    fun clearCart() {
        set { it.copy(cart = emptyList(), discount = null) }
        stack = emptyList()
        snack = null
        toast("Bill cleared")
    }

    /* ---------------- checkout ---------------- */

    fun complete(method: PayMethod, status: BillStatus, ref: String? = null, manualConfirm: Boolean = false) {
        val s = state
        val total = s.total
        val customName = if (method == PayMethod.CUSTOM) s.customPayName.trim().take(30).ifBlank { "Other payment" } else null
        val creditPaid = if (method == PayMethod.CREDIT) maxOf(0.0, s.creditPaid.toDoubleOrNull() ?: 0.0) else 0.0
        val effective = when {
            method == PayMethod.CREDIT && creditPaid > 0 && creditPaid >= total -> BillStatus.PAID
            method == PayMethod.CREDIT && creditPaid > 0 -> BillStatus.PARTIAL
            else -> status
        }
        val bill = Bill(
            no = nextBillNo(s.billPrefix, s.bills),
            date = "Today",
            time = nowTime(),
            dayOffset = 0,
            customer = s.customer.name.ifBlank { null },
            phone = s.customer.phone.ifBlank { null },
            items = s.cart,
            discount = s.flatAmount,
            total = total,
            method = method,
            methodName = customName,
            status = effective,
            ref = ref,
            received = when (method) {
                PayMethod.CASH -> s.cashReceived.toDoubleOrNull()
                PayMethod.CREDIT -> creditPaid.takeIf { it > 0 }
                else -> total
            },
            paid = if (method == PayMethod.CREDIT) creditPaid.takeIf { it > 0 } else null,
            manualConfirm = manualConfirm,
            demo = s.sampleMode
        )
        set { st ->
            st.copy(
                bills = listOf(bill) + st.bills,
                customPayMethods = if (customName != null && st.customPayMethods.none { it.equals(customName, true) })
                    st.customPayMethods + customName else st.customPayMethods,
                lastBill = bill.no,
                customPayName = "",
                cashReceived = "",
                creditPaid = ""
            )
        }
        qrVisible = false
        stack = listOf(Route.Complete(bill.no))
        sheet = null
        dialog = null
    }

    fun newBill() {
        set {
            it.copy(
                cart = emptyList(),
                discount = null,
                customer = Customer(),
                cashReceived = "",
                creditPaid = "",
                customPayName = "",
                payMethod = PayMethod.CASH
            )
        }
        stack = emptyList()
        activeTab = "billing"
        sheet = null
        dialog = null
    }

    /* ---------------- bills ---------------- */

    fun archiveBill(no: String) {
        set { s -> s.copy(bills = s.bills.map { if (it.no == no) it.copy(archived = true) else it }) }
        toast("$no archived", "Undo") {
            set { s -> s.copy(bills = s.bills.map { if (it.no == no) it.copy(archived = false) else it }) }
            snack = null
        }
    }

    fun unarchiveBill(no: String) {
        set { s -> s.copy(bills = s.bills.map { if (it.no == no) it.copy(archived = false) else it }) }
        toast("$no restored")
    }

    fun deleteBill(no: String) {
        set { s -> s.copy(bills = s.bills.filter { it.no != no }) }
        toast("$no deleted")
    }

    fun voidBill(no: String) {
        set { s -> s.copy(bills = s.bills.map { if (it.no == no) it.copy(status = BillStatus.CANCELLED) else it }) }
        toast("$no cancelled")
    }

    fun settleBill(no: String, amount: Double) {
        set { s ->
            s.copy(bills = s.bills.map { b ->
                if (b.no != no) b else {
                    val paid = round2((b.paid ?: 0.0) + amount)
                    val status = if (paid >= b.total) BillStatus.PAID else BillStatus.PARTIAL
                    b.copy(paid = paid, status = status)
                }
            })
        }
        toast("Payment recorded for $no")
    }

    fun markPaid(no: String) {
        set { s -> s.copy(bills = s.bills.map { if (it.no == no) it.copy(status = BillStatus.PAID, paid = it.total) else it }) }
        toast("$no marked as paid")
    }

    /* ---------------- products ---------------- */

    fun saveProduct(p: Product) {
        set { s ->
            s.copy(products = if (s.products.any { it.id == p.id }) s.products.map { if (it.id == p.id) p else it } else listOf(p) + s.products)
        }
    }

    fun deleteProduct(id: String) {
        set { s -> s.copy(products = s.products.filter { it.id != id }) }
        toast("Product deleted")
    }

    fun duplicateProduct(p: Product) {
        val copy = p.copy(id = "${p.id}-copy-${System.currentTimeMillis().toString(36).takeLast(4)}", name = "${p.name} copy")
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
        ANNOUNCEMENTS.filter { it.id !in state.announcementsCleared && it.id !in state.announcementsRead }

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
        set { s -> s.copy(announcementsRead = (s.announcementsRead + ANNOUNCEMENTS.map { it.id }).distinct()) }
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
                setupDone = true,
                store = s.store.copy(
                    name = name.ifBlank { "My Store" },
                    address = address,
                    phone = phone,
                    gstin = gstin,
                    hasLogo = logoEmoji != null,
                    logoEmoji = logoEmoji ?: "🛍️"
                )
            )
        }
        onboardingStep = 3
    }

    fun startRealBilling(keepSamples: Boolean, demo: Boolean) {
        set { s ->
            s.copy(
                sampleMode = demo,
                keepSamples = keepSamples,
                products = if (keepSamples || demo) s.products else emptyList(),
                bills = if (demo) s.bills else emptyList(),
                setupDone = true
            )
        }
        onboardingStep = 4
    }

    fun resetTutorials() {
        set { it.copy(tutorialsSeen = emptyList()) }
    }

    fun setStore(block: (Store) -> Store) {
        set { it.copy(store = block(it.store)) }
    }

    fun toggleTheme() {
        set { it.copy(theme = if (it.theme == ThemeMode.DARK || it.theme == ThemeMode.AMOLED) ThemeMode.LIGHT else ThemeMode.DARK) }
    }
}
