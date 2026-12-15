package com.snsr.urbill.state

import android.app.Application
import android.net.Uri
import com.snsr.urbill.data.RemoteImage
import com.snsr.urbill.data.importProductImage
import com.snsr.urbill.data.fetchImageToStorage
import com.snsr.urbill.data.deleteStoredImage
import com.snsr.urbill.data.loadStoredImage
import com.snsr.urbill.data.saveSquareCrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    data class Editor(val productId: String? = null, val name: String = "", val barcode: String? = null) : Route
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
    data class TempItem(val lineId: String? = null) : SheetRoute
    data object Customer : SheetRoute
    /**
     * A receipt action, captured when the owner taps it. [options] and [bill] are the immutable
     * snapshot the preview was showing, so later navigation or recomposition can never make the
     * sheet fall back to stale bill details or the Settings defaults. [requestId] gives this one
     * action its own output file without changing the others.
     */
    data class Share(
        val mode: String,
        val no: String,
        val options: ReceiptOptions,
        val bill: Bill,
        val requestId: Long = System.nanoTime()
    ) : SheetRoute

    /** Share URbill itself: the promotional poster and caption. No business data is included. */
    data object ShareUrbill : SheetRoute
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
    data object SampleCheckout : DialogRoute
    data class ProductsDelete(val ids: List<String>) : DialogRoute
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
    /** True once the one-time Hide and unhide tour has been offered on the Items tab. */
    val hideTourOffered: Boolean = false,
    val announcementsRead: List<String> = emptyList(),
    val announcementsCleared: List<String> = emptyList(),
    val setupDone: Boolean = false,
    val sampleMode: Boolean = false,
    val keepSamples: Boolean = false,
    /** ISO country chosen at setup. Existing installs migrate to India. */
    val countryIso: String = "IN",
    /** ISO 4217 code the shop bills in now. Never changes the currency of an existing bill. */
    val currencyCode: String = "INR",
    val customCountry: String? = null,
    val callingCode: String? = null,
    val currencySnapshot: Currency? = null,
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
    /** Date filter for History: all, today, yesterday, week, month or custom. */
    val histDate: String = "all",
    /** Inclusive custom range, as local business dates (yyyy-MM-dd). Empty means unset. */
    val histFrom: String = "",
    val histTo: String = "",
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
    /**
     * The optional "Made with URbill" mark at the bottom of a receipt. It is on by default for a
     * new install and for existing installs that never saved the field, and the owner can turn it
     * off without paying or signing in. It is not a bill snapshot: like the theme and the paper
     * size it is a display preference, and changing it never rewrites a saved bill.
     */
    val showWatermark: Boolean = true,
    /** Recently used product emoji marks, newest first. Bundled only, never downloaded. */
    val recentEmojis: List<String> = emptyList(),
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
    /** True while a guided tour runs on its own practice catalogue and practice bill. */
    @Transient val tutorialPractice: Boolean = false,
    /**
     * The practice bill this tour completed. It lives outside [bills] so it can never show up in
     * History, Statistics, exports or the ledger, and it disappears with the tour.
     */
    @Transient val practiceBill: Bill? = null,
    @Transient val revision: Long = 0,
    @Transient val lastScan: LastScan? = null
) {
    /** The currency new bills are priced in. */
    val currency: Currency get() = Currencies.resolve(currencyCode, currencySnapshot)

    /** The country chosen at setup, with its calling code and usual currency. */
    val country: Country get() = requireNotNull(Countries.region(countryIso, customCountry.orEmpty(),
        callingCode ?: Countries.of(countryIso)?.dial ?: "91", currency))
    val hasPricedDraft get() = cart.isNotEmpty() || discount != null || manualCharges.values.any { it.isNotBlank() } ||
        cashReceived.isNotBlank() || creditPaid.isNotBlank()
    val billingCharges get() = charges.filter { it.appliesTo(currency) }

    val sales get() = (bills + deletedSales).filter { it.liveSale }
    val totals get() = computeTotals(cart, billingCharges.filterNot { it.id in excludedCharges }, manualCharges.mapValues {
        if (it.value.isBlank()) 0L else requireNotNull(Money.parse(it.value, currency = currency)) { "Invalid charge" }
    }, discount?.kind, discount?.value ?: 0L)
    val flatAmount get() = totals.discountPaise
    val chargeLines get() = totals.charges
    val chargeTotal get() = totals.chargesPaise
    val total get() = totals.totalPaise

    fun qtyOf(productId: String) = linesOf(productId).sumOf { it.qtyMilli }
    fun linesOf(productId: String): List<CartLine> = cart.filter { it.productId == productId }

    /**
     * Finds a bill by number. A practice bill lives outside [bills], so only the bill lookup used
     * by the complete and receipt screens reaches it; every list, total and export still sees the
     * real records alone.
     */
    fun billByNo(no: String?): Bill? =
        no?.let { n -> bills.firstOrNull { it.no == n } ?: practiceBill?.takeIf { it.no == n } }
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
    private val stateHolder = mutableStateOf(AppState())

    /**
     * The whole app state. Every write goes through here so cross-cutting derived settings, such as
     * the active display currency, can never drift from what is persisted.
     */
    var state: AppState
        get() = stateHolder.value
        private set(value) {
            stateHolder.value = value
            Money.setActive(value.currency, value.language)
        }

    var editor by mutableStateOf<ProductEditorSession?>(null)
        private set
    private var routes by mutableStateOf<List<Route>>(emptyList(), androidx.compose.runtime.referentialEqualityPolicy())
    var stack: List<Route>
        get() = routes
        private set(value) {
            val next = value.filterIsInstance<Route.Editor>().lastOrNull()
            val session = editor
            if (routes.lastOrNull() !== value.lastOrNull()) session?.imageRequest = null
            if (session?.route !== next) {
                session?.let { discardFiles(it) }
                editor = next?.let { ProductEditorSession(it, state) }
            } else if (routes.lastOrNull() == Route.Crop && Route.Crop !in value && session != null) {
                val crop = session.crop
                session.crop = null
                if (crop != null && !crop.busy) discardSource(session, crop.source)
            }
            routes = value
        }
    private var activeSheet by mutableStateOf<SheetRoute?>(null)
    var sheet: SheetRoute?
        get() = activeSheet
        set(value) {
            if (activeSheet !== value) editor?.imageRequest = null
            activeSheet = value
        }
    var dialog by mutableStateOf<DialogRoute?>(null)
    var snack by mutableStateOf<Snack?>(null)
    var tutorial by mutableStateOf<String?>(null)
    var tutorialStep by mutableStateOf(0)
    /** True while a tour is open. Screens use it to suppress outside side effects. */
    val tutorialActive get() = tutorial != null
    /** Counts real actions while a tutorial is open. Action steps wait for this to move. */
    var tutorialActionMark by mutableStateOf(0)
        private set
    /**
     * Where the tour was launched from. The tour navigates to real screens, so leaving it must put
     * the owner back exactly where they started instead of stranding them on a practice screen.
     */
    private var tutorialBaseTab by mutableStateOf("billing")
    private var tutorialBaseStack by mutableStateOf<List<Route>>(emptyList())
    private var tutorialBaseSheet by mutableStateOf<SheetRoute?>(null)
    private var tutorialBaseDialog by mutableStateOf<DialogRoute?>(null)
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
    var barcodeAssignMode by mutableStateOf(false)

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
                // No routine "Announcements updated" toast: a successful background refresh is
                // not news, and the old message appeared over the cart bar. Real errors still
                // reach the owner through the announcement screen.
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
            require(old.currency == next.currency || (!old.hasPricedDraft && !next.hasPricedDraft))
            next.totals
            require(next.cart.all { it.qtyMilli in 1..Qty.MAX_MILLI })
        } catch (e: IllegalArgumentException) {
            toast(e.message ?: "Invalid amount")
            return
        } catch (_: ArithmeticException) {
            toast("Amount too large")
            return
        }
        // A guided tour edits its practice catalogue only. Writing it would put practice products
        // in the real catalogue, so the tour keeps everything in memory.
        if (practiceBase != null) {
            state = next
            return
        }
        val updated = next.copy(revision = old.revision + 1)
        state = updated
        enqueue { repository.save(old, updated) }
    }

    private fun commit(action: suspend (AppState) -> Unit, success: () -> Unit) {
        if (saving || loading || storageError != null) return
        // A tour must never write to the real records, so money, archive and restore actions wait
        // until the tour is closed. Completing a bill is handled in [complete] without writing.
        if (practiceBase != null) return toast("Finish the tour to change saved bills")
        val before = state
        enqueue(financial = true) {
            action(before)
            state = repository.load()
            success()
        }
    }

    /* ---------------- navigation ---------------- */

    fun push(route: Route) {
        if (tutorialActive && (route == Route.Upi || route is Route.HistExport || route == Route.HistImport ||
            route == Route.ProductIO || route is Route.Scanner || route == Route.Signature || route == Route.Gallery ||
            route is Route.Settings && route.page !in setOf("home", "set-backup", "set-charges"))) return
        if (route is Route.Editor && editor != null) return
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
        if (saving && editor != null) return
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
        if (tutorialActive) return
        stack = stack + Route.Scanner(mode)
        sheet = null
        dialog = null
    }

    fun openSheet(route: SheetRoute) {
        if (tutorialActive && (route is SheetRoute.Share || route == SheetRoute.ProductIO)) return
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
        if (saving && editor != null) return true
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
            endTutorial()
            return true
        }
        val top = stack.lastOrNull()
        if (top is Route.Settings && top.page != "home" && stack.getOrNull(stack.lastIndex - 1) !is Route.Settings) {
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

    fun noteTutorialAction(anchor: String) {
        val step = TUTORIALS.firstOrNull { it.id == tutorial }?.steps?.getOrNull(tutorialStep)
        if (step?.advance == "action" && step.anchor == anchor) tutorialActionMark++
    }

    /** Opens the screen a tutorial step points at, replacing anything the tour itself opened. */
    fun openTourRoute(route: Route) {
        if (stack.lastOrNull() == route) return
        // Tour navigation is temporary: keep one tour route so Back inside the tour is predictable.
        stack = listOf(route)
        sheet = null
        dialog = null
        searchOpen = false
    }

    fun goTourTab(tab: String) {
        if (stack.isEmpty() && activeTab == tab && !searchOpen) return
        tab(tab)
    }

    fun openCart() {
        if (state.cart.isNotEmpty()) noteTutorialAction("billing.cartbar")
        push(Route.Cart)
    }

    fun addToCart(p: Product, qty: Long = 1000L, custom: Long? = null, rate: Long = p.pricePaise): Boolean {
        if (p.currency != state.currency) return false
        val before = state.cart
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
        return state.cart != before
    }

    fun updateLine(id: String, patch: (CartLine) -> CartLine) {
        set { s -> s.copy(cart = s.cart.map { if (it.id == id) patch(it) else it }) }
    }

    /**
     * Adds a bill-only Temporary Item. Nothing is written to the catalogue: [temporaryLine] builds
     * a line with a synthetic product id and no cost, so stock never moves and profit stays unknown.
     */
    fun addTemporaryItem(
        name: String,
        qtyMilli: Long,
        unit: SellUnit,
        customUnit: String?,
        ratePaise: Long,
        overridePaise: Long? = null,
        lineId: String? = null
    ): Boolean {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) return false
        if (qtyMilli !in 1..Qty.MAX_MILLI) return false
        if (!Money.isValid(ratePaise) || (overridePaise != null && !Money.isValid(overridePaise))) return false
        if (!unit.isFractional && qtyMilli % 1000L != 0L) return false
        if (unit == SellUnit.CUSTOM && customUnit.isNullOrBlank()) return false
        if (lineId != null && state.cart.none { it.id == lineId && it.isTemporary }) return false
        val before = state.cart
        set { s ->
            val existing = lineId?.let { id -> s.cart.firstOrNull { it.id == id && it.isTemporary } }
            if (existing != null) {
                s.copy(cart = s.cart.map {
                    if (it.id != existing.id) it
                    else it.copy(
                        name = clean,
                        qtyMilli = qtyMilli,
                        unit = unit,
                        customUnit = customUnit?.trim()?.takeIf { v -> v.isNotEmpty() },
                        ratePaise = ratePaise,
                        overridePaise = overridePaise
                    )
                })
            } else {
                s.copy(cart = s.cart + temporaryLine(clean, qtyMilli, unit, customUnit, ratePaise, overridePaise))
            }
        }
        return state.cart != before
    }

    fun removeLine(id: String) {
        set { s -> s.copy(cart = s.cart.filter { it.id != id }) }
    }

    fun stepLine(id: String, delta: Long) {
        val line = state.cart.firstOrNull { it.id == id } ?: return
        val q = line.qtyMilli + delta
        if (q <= 0) {
            set { s -> s.copy(cart = s.cart.filter { it.id != id }) }
            val original = state.currency
            val practice = tutorialActive
            toast("${line.name} removed from the bill", "Undo") {
                if (state.currency == original && practice == tutorialActive &&
                    (line.isTemporary || state.products.any { it.id == line.productId && it.currency == original })) {
                    set { s -> s.copy(cart = listOf(line) + s.cart) }
                }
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

    /** A checkout waiting for the owner to confirm that sample products become real products. */
    private var pendingSampleCheckout: Pair<PayMethod, Boolean>? = null

    fun complete(method: PayMethod, manualConfirm: Boolean = false) {
        val s = state
        if (s.cart.isEmpty() || (method == PayMethod.UPI && (!s.currency.isRupee || tutorialActive))) return
        if (s.cart.any { line ->
                !line.isTemporary && s.products.none { it.id == line.productId && it.unit == line.unit && it.currency == s.currency }
            }
        ) return toast("Remove or re-add changed items before billing")
        if (s.discount?.kind == "fixed" && s.discount.value > s.totals.subtotalPaise)
            return toast("Reduce the discount to the subtotal")
        if (method == PayMethod.CASH && s.cashReceived.isNotBlank() &&
            (Money.parse(s.cashReceived) ?: -1L) < s.total) return toast("Check cash received")
        if (method == PayMethod.CREDIT && s.creditPaid.isNotBlank() &&
            Money.parse(s.creditPaid, s.total) == null) return toast("Check amount paid")
        // During a tour the bill is a practice bill: it is built in memory by the repository, never
        // recorded, so no real bill number is consumed and nothing reaches History, the ledger,
        // stock or Statistics.
        if (practiceBase != null) {
            val bill = repository.practiceSale(s, method, manualConfirm, ++practiceSeq)
            state = s.resetDraft().copy(lastBill = bill.no, practiceBill = bill)
            noteTutorialAction("checkout.complete")
            qrVisible = false
            snack = null
            stack = listOf(Route.Complete(bill.no))
            sheet = null
            dialog = null
            return
        }
        // A sample product is never silently billed as a real sale. Ask first; the dialog either
        // cancels without touching anything or converts the samples and records the bill.
        val samples = s.cart.filter { !it.isTemporary && it.productId in s.demoProducts }
            .mapTo(hashSetOf()) { it.productId }
        if (samples.isNotEmpty()) {
            pendingSampleCheckout = method to manualConfirm
            openDialog(DialogRoute.SampleCheckout)
            return
        }
        commit({ repository.recordSale(it, method, manualConfirm) }) { afterSale() }
    }

    private fun afterSale() {
        noteTutorialAction("checkout.complete")
        qrVisible = false
        snack = null
        stack = listOf(Route.Complete(requireNotNull(state.lastBill)))
        sheet = null
        dialog = null
    }

    /** Closes the sample confirmation without converting or billing anything. */
    fun cancelSampleCheckout() {
        pendingSampleCheckout = null
        dialog = null
    }

    /**
     * Confirms that the sample products in the cart become the owner's own products. The Demo
     * badge is removed in the same transaction that records the sale, so the bill is a real bill
     * and a failure leaves both the products and the bill untouched.
     */
    fun confirmSampleCheckout() {
        val pending = pendingSampleCheckout ?: return
        pendingSampleCheckout = null
        dialog = null
        val s = state
        val samples = s.cart.filter { !it.isTemporary && it.productId in s.demoProducts }
            .mapTo(hashSetOf()) { it.productId }
        if (samples.isEmpty()) {
            complete(pending.first, pending.second)
            return
        }
        commit({
            repository.recordSale(it, pending.first, pending.second, convertSampleIds = samples)
        }) { afterSale() }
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

    /* ---------------- products ---------------- */

    fun acceptBarcode(session: ProductEditorSession, scanner: Route.Scanner, code: String): Boolean {
        if (editor !== session || stack.lastOrNull() !== scanner || scanner.mode != "assign") return false
        pop()
        if (state.products.any { it.id != session.draft.id && code in it.barcodes }) {
            session.dupCode = code
            return false
        }
        session.patch { it.copy(barcodes = (it.barcodes + code).distinct()) }
        return true
    }

    private fun canPick(session: ProductEditorSession) =
        session === editor && !saving && !session.picking &&
            (stack.lastOrNull() === session.route || stack.lastOrNull() == Route.Gallery)

    fun pickProductPhoto(session: ProductEditorSession, uri: Uri) {
        requestImage(session) {
            importProductImage(getApplication(), uri, session.filePrefix)?.let { RemoteImage.Saved(it) }
                ?: RemoteImage.Failed("Could not read that picture")
        }
    }

    fun downloadProductPhoto(session: ProductEditorSession) {
        val address = session.imageUrl
        requestImage(session) { fetchImageToStorage(getApplication(), address, session.filePrefix) }
    }

    /** Only accept a new file from this request, in the same editor and originating route/sheet. */
    internal fun requestImage(session: ProductEditorSession, load: () -> RemoteImage) {
        if (!canPick(session)) return
        val request = Any()
        session.imageRequest = request
        session.imageError = null
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { load() }
            if (editor !== session || session.imageRequest !== request) {
                if (result is RemoteImage.Saved) discardSource(session, result.name)
                return@launch
            }
            session.imageRequest = null
            when (result) {
                is RemoteImage.Saved -> openProductCrop(session, result.name)
                is RemoteImage.Failed -> if (sheet is SheetRoute.ImageUrl) session.imageError = result.reason
                    else toast(result.reason)
            }
        }
    }

    fun openProductCrop(session: ProductEditorSession, source: String) {
        if (!canPick(session)) return
        session.crop = ProductCrop(source)
        if (stack.lastOrNull() == Route.Gallery) replace(Route.Crop) else push(Route.Crop)
    }

    fun finishProductCrop(session: ProductEditorSession, crop: ProductCrop) {
        if (session !== editor || crop !== session.crop || crop.busy || stack.lastOrNull() != Route.Crop) return
        crop.busy = true
        val angle = crop.rotation
        val zoom = crop.zoom
        val x = crop.offX
        val y = crop.offY
        viewModelScope.launch {
            val (name, preview) = withContext(Dispatchers.IO) {
                val saved = saveSquareCrop(getApplication(), crop.source, angle, zoom, x, y, 1f,
                    prefix = session.filePrefix)
                saved to loadStoredImage(getApplication(), saved, 384)
            }
            crop.busy = false
            if (session !== editor || crop !== session.crop || stack.lastOrNull() != Route.Crop) {
                discardSource(session, name)
                discardSource(session, crop.source)
                return@launch
            }
            if (name == null || preview == null || preview.width != preview.height) {
                discardSource(session, name)
                toast("Could not crop that picture")
                return@launch
            }
            val old = session.photo
            session.chooseMark(Visual("image", name), preview)
            discardSource(session, old)
            pop()
        }
    }

    /** The crop may be borrowing a saved gallery picture, or recropping the current draft. */
    private fun discardSource(session: ProductEditorSession, name: String?) {
        if (name == null || !name.startsWith(session.filePrefix) || name == session.photo) return
        deleteStoredImage(getApplication(), name)
    }

    private fun discardFiles(session: ProductEditorSession) {
        val prefix = session.filePrefix
        val writing = session.crop?.takeIf { it.busy }?.source
        val app = getApplication<Application>()
        val kept = session.committingPhoto
        viewModelScope.launch(Dispatchers.IO) {
            app.filesDir.listFiles()?.filter { it.name.startsWith(prefix) && it.name != kept && it.name != writing }
                ?.forEach { deleteStoredImage(app, it.name) }
        }
    }

    private fun AppState.withProduct(p: Product): AppState {
        val existing = products.firstOrNull { it.id == p.id }
        val editedSample = existing != null && existing != p && p.id in demoProducts
        return copy(
            products = if (existing == null) listOf(p) + products else products.map { if (it.id == p.id) p else it },
            demoProducts = if (editedSample) demoProducts - p.id else demoProducts
        )
    }

    private fun barcodeConflict(p: Product): Boolean {
        val duplicate = state.products.any { other -> other.id != p.id && other.barcodes.any { it in p.barcodes } }
        if (duplicate) toast("Barcode already assigned")
        return duplicate
    }

    fun saveProduct(p: Product): Boolean {
        if (barcodeConflict(p)) return false
        set { it.withProduct(p) }
        return state.products.any { it == p }
    }

    /** Do not close the form or acknowledge a save until its database write has completed. */
    fun saveEditor(session: ProductEditorSession) {
        if (session !== editor || stack.lastOrNull() !== session.route || session.picking ||
            loading || saving || storageError != null) return
        val product = session.product { toast(it) } ?: return
        if (barcodeConflict(product)) return
        if (practiceBase != null) {
            if (saveProduct(product)) pop()
            return
        }
        val before = state
        val after = before.withProduct(product).copy(revision = before.revision + 1)
        enqueue(financial = true) {
            val photo = session.photo
            if (photo != null && photo.startsWith(session.filePrefix)) {
                val readable = withContext(Dispatchers.IO) {
                    loadStoredImage(getApplication(), photo, 128)?.also { it.recycle() } != null
                }
                if (!readable) {
                    toast("Could not read that picture")
                    return@enqueue
                }
                // Room may have committed even if the subsequent DataStore write fails.
                // Leave uncertain files for reference-checked recovery on the next process start.
                session.committingPhoto = photo
            }
            repository.save(before, after)
            state = after
            if (editor === session) {
                stack = stack.dropLast(1)
                toast("${product.name} saved")
            }
        }
    }

    fun deleteProduct(id: String) {
        deleteProducts(setOf(id))
    }

    /**
     * Deletes products in one save. Old bills keep their line snapshots, the ledger and stock
     * history are untouched, and a picture is removed only when nothing points at it any more.
     * Returns how many products were deleted, or 0 when the action was refused.
     */
    fun deleteProducts(ids: Set<String>): Int {
        if (ids.isEmpty()) return 0
        val targets = state.products.filter { it.id in ids }
        if (targets.isEmpty()) return 0
        val inCart = targets.filter { p -> state.cart.any { it.productId == p.id } }
        if (inCart.isNotEmpty()) {
            toast(if (inCart.size == 1) "Remove ${inCart.first().name} from the bill first" else "Remove the selected items from the bill first")
            return 0
        }
        // Removed samples leave the provenance set with the product, so no stale demo id remains.
        set { s -> s.copy(products = s.products.filter { it.id !in ids }, demoProducts = s.demoProducts - ids) }
        if (state.products.any { it.id in ids }) {
            toast("Could not delete products. Try again.")
            return 0
        }
        toast(if (targets.size == 1) "Product deleted" else "${targets.size} products deleted")
        return targets.size
    }

    fun duplicateProduct(p: Product) {
        val copy = p.copy(barcodes = emptyList(), id = "${p.id}-copy-${System.currentTimeMillis().toString(36).takeLast(4)}", name = "${p.name} copy")
        set { s -> s.copy(products = listOf(copy) + s.products) }
        toast("${p.name} duplicated")
    }

    /**
     * Hides or unhides products (the existing archived flag) in one save. Hidden products stay in
     * Items and in every old bill; they only leave the Billing catalogue. Returns how many rows
     * actually changed, or 0 when nothing changed.
     */
    fun setProductsHidden(ids: Set<String>, hidden: Boolean): Int {
        if (ids.isEmpty()) return 0
        val targets = state.products.filter { it.id in ids && it.archived != hidden }
        if (targets.isEmpty()) return 0
        val targetIds = targets.mapTo(hashSetOf()) { it.id }
        set { s -> s.copy(products = s.products.map { if (it.id in ids) it.copy(archived = hidden) else it }) }
        val changed = state.products.count { it.id in targetIds && it.archived == hidden }
        if (changed == 0) {
            toast("Could not update products. Try again.")
            return 0
        }
        toast(
            when {
                changed == 1 && hidden -> "Product hidden"
                changed == 1 -> "Product unhidden"
                hidden -> "$changed products hidden"
                else -> "$changed products unhidden"
            }
        )
        return changed
    }

    fun setProductHidden(id: String, hidden: Boolean) {
        setProductsHidden(setOf(id), hidden)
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

    /**
     * Starts a tour from wherever the owner is. The launch point is remembered so Back, Skip and
     * Done return there instead of leaving the tour on a screen it navigated to.
     *
     * The tour also opens a practice session: its own products, its own bill counter and the
     * checkout of a practice bill no longer writes a real sale. Nothing practice-related reaches
     * stored bills, the ledger, the catalogue or the statistics, and closing the tour throws all of
     * it away.
     */
    fun startTutorial(id: String) {
        if (loading || saving || storageError != null) return
        launchTutorial(id)
    }

    /**
     * Opens a tour from a state that is already loaded. Used by [startTutorial] and by the
     * first-launch flow, whose commit callback runs before the saving flag is cleared.
     */
    private fun launchTutorial(id: String) {
        if (TUTORIALS.none { it.id == id }) return
        if (tutorial == null) {
            tutorialBaseTab = activeTab
            tutorialBaseStack = stack
            tutorialBaseSheet = sheet
            tutorialBaseDialog = dialog
            beginPractice()
        }
        tutorial = id
        tutorialStep = 0
        tutorialActionMark = 0
        sheet = null
        dialog = null
    }

    /**
     * Offers the short Hide and unhide tour once, the first time the owner opens Items with a
     * product. It runs on the isolated practice catalogue and returns to the Items tab.
     */
    fun offerHideTutorial() {
        val s = state
        if (s.hideTourOffered || tutorialActive || loading || saving || storageError != null) return
        if (s.products.isEmpty() || s.tutorialPractice) return
        set { it.copy(hideTourOffered = true) }
        startTutorial("hide")
    }

    /** Moves the tour to a step, keeping the launch point for the eventual exit. */
    fun tutorialGoTo(index: Int) {
        tutorialStep = index.coerceAtLeast(0)
    }

    /** Puts the app back where the tour was launched from. */
    private fun restoreTutorialBase() {
        val back = tutorialBaseStack
        val fromSettings = back.lastOrNull() is Route.Settings
        // A tour launched from Settings goes back to Settings; one launched during billing returns
        // to the tab the owner was already using.
        activeTab = tutorialBaseTab
        stack = back
        sheet = tutorialBaseSheet.takeIf { !fromSettings }
        dialog = null
    }

    /** Skip, Back out of a tour, or finishing it. Never records a completion. */
    fun endTutorial() {
        if (tutorial == null) return
        tutorial = null
        tutorialStep = 0
        endPractice()
        restoreTutorialBase()
    }

    fun finishTutorial() {
        val id = tutorial ?: return
        tutorial = null
        tutorialStep = 0
        endPractice()
        set { s -> if (id in s.tutorialsSeen) s else s.copy(tutorialsSeen = s.tutorialsSeen + id) }
        restoreTutorialBase()
    }

    /* ---------------- tutorial practice session ----------------
     *
     * A tour walks through billing, a quantity sheet, checkout and a receipt. All of it runs on
     * practice data: the catalogue is a copy with practice ids, and the bill is built in memory by
     * [Repository.practiceSale] instead of [Repository.recordSale]. Nothing practice-related is
     * written to Room, so the real products, stock, bill counter, ledger and statistics are
     * untouched, and closing the tour restores the exact state the owner left.
     */

    /** The live shop, captured when the tour opens its practice session. */
    private var practiceBase: AppState? = null
    private var practiceSeq = 0

    private fun beginPractice() {
        if (practiceBase != null || loading || storageError != null) return
        practiceSeq = 0
        val base = state
        practiceBase = base
        val (products, categories) = repository.practiceCatalogue(base.currency)
        val catIds = categories.mapTo(hashSetOf()) { it.id }
        state = base.resetDraft().copy(
            products = products,
            categories = listOf(Category("all", "All")) + categories,
            charges = listOf(Charge("practice-tax", "Practice tax", value = 500)),
            histFilter = "all",
            bills = emptyList(), deletedSales = emptyList(), lastBill = null,
            demoProducts = products.mapTo(hashSetOf()) { it.id },
            demoCategories = catIds,
            // The tour always opens on the full catalogue so every practice product is reachable.
            activeCat = "all",
            tutorialPractice = true,
            practiceBill = null
        )
    }

    private fun endPractice() {
        val base = practiceBase ?: return
        practiceBase = null
        state = base.copy(tutorialPractice = false, practiceBill = null)
    }

    /**
     * Fills the practice bill with practice products when a tour needs a non-empty bill to show a
     * cart or checkout control. Only the in-memory cart changes, so the owner's real draft cart is
     * exactly as it was when the tour closes.
     */
    fun seedPracticeCart() {
        if (practiceBase == null || state.cart.isNotEmpty()) return
        val picks = state.products.filter { it.id in state.demoProducts }.take(2)
        if (picks.isEmpty()) return
        set { s -> s.copy(cart = picks.map { lineFrom(it, if (it.unit.isFractional) 1500L else 2000L) }) }
    }

    /**
     * Guarantees the tour has a receipt to point at. A bill completed inside the tour already
     * provides one; otherwise a practice bill is built here so History and Receipt steps never
     * point at nothing.
     */
    fun ensurePracticeBill() {
        if (practiceBase == null || state.practiceBill != null) return
        seedPracticeCart()
        if (state.cart.isEmpty()) return
        val bill = repository.practiceSale(state, PayMethod.CASH, false, ++practiceSeq)
        state = state.resetDraft().copy(lastBill = bill.no, practiceBill = bill)
    }

    /** Makes one practice product hidden so the Hidden filter is reachable in the hide tour. */
    fun ensurePracticeHidden() {
        if (practiceBase == null || state.products.any { it.archived }) return
        val first = state.products.firstOrNull() ?: return
        set { s -> s.copy(products = s.products.map { if (it.id == first.id) it.copy(archived = true) else it }) }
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
        // Region comes next: country, calling code and the currency new bills are priced in.
        onboardingStep = 6
    }

    /** Called from the region screen once a country and currency are confirmed. */
    fun finishRegion() {
        onboardingStep = 3
    }

    /**
     * Ends a fresh setup. Get started opens Billing with the four sample products; Start tutorial
     * does the same and immediately plays the first guided tour. The samples are seeded once
     * here, inside the same committed setup, and a later visit never seeds them again.
     */
    fun finishOnboarding(withTutorial: Boolean = false) {
        if (saving || loading || storageError != null) return
        commit({ repository.finishSetup(it) }) {
            onboardingStep = 4
            if (withTutorial) launchTutorial("billing")
        }
    }

    /** Kept for old callers: finishes setup with the four samples and no tutorial. */
    fun finishSetupNow() = finishOnboarding(false)

    fun resetTutorials() {
        set { it.copy(tutorialsSeen = emptyList()) }
    }

    fun setStore(block: (Store) -> Store) {
        set { it.copy(store = block(it.store)) }
    }

    /** Only empty drafts can change currency. Existing catalogue and fixed prices stay separate. */
    fun saveRegion(region: Country, currency: Currency): Boolean {
        if (practiceBase != null || loading || saving || storageError != null) return false
        val chosen = Countries.region(region.iso, region.name, region.dial, currency) ?: return false
        if (Currencies.entry(currency.code, currency.symbol, currency.decimals) != currency) return false
        if (state.currency != currency && state.hasPricedDraft) return false
        if (state.currency != currency) snack = null
        set { old ->
            val base = if (old.currency == currency) old else old.resetDraft().copy(customer = old.customer)
            val customer = old.customer.let {
                if (it.phone.isNotBlank() && it.dial == null) it.copy(dial = old.country.dial) else it
            }
            base.copy(customer = customer, countryIso = chosen.iso, customCountry = chosen.name.takeIf { chosen.iso.isEmpty() },
                callingCode = chosen.dial, currencyCode = currency.code, currencySnapshot = currency)
        }
        return state.country == chosen && state.currency == currency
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
    suspend fun exportPayload(): BackupPayload {
        check(!tutorialActive)
        return repository.backupPayload(state)
    }

    /** Applies a verified backup and reloads the shop from committed records. */
    suspend fun restoreBackup(payload: BackupPayload, mode: RestoreMode): RestoreResult {
        check(!tutorialActive)
        val result = repository.restore(state, payload, mode)
        reload()
        return result
    }

    /** Adds missing bills after a real file import. Repeated imports are ignored by id and number. */
    suspend fun importBills(bills: List<Bill>): MergeResult {
        check(!tutorialActive)
        val result = repository.mergeBills(state, bills)
        reload()
        return result
    }

    /** Adds missing products and categories after a real file import. */
    suspend fun importProducts(products: List<Product>, categories: List<Category>): MergeResult {
        check(!tutorialActive)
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
