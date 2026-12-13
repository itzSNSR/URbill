package com.snsr.urbill.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.R
import com.snsr.urbill.data.RemoteImage
import com.snsr.urbill.data.cropStoredImage
import com.snsr.urbill.data.deleteStoredImage
import com.snsr.urbill.data.fetchImageToStorage
import com.snsr.urbill.data.imageUrlProblem
import com.snsr.urbill.data.importProductImage
import com.snsr.urbill.data.loadStoredImage
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* ------------------------------------------------------------------ */
/* Items tab                                                          */
/* ------------------------------------------------------------------ */

@Composable
fun ItemsTab(store: AppStore) {
    val c = U
    val s = store.state
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    val all = s.products
    val archivedCount = all.count { it.archived }
    val list = all
        .filter { if (filter == "archived") it.archived else !it.archived }
        .filter { filter == "all" || filter == "archived" || it.cats.contains(filter) }
        .filter { search.isBlank() || it.name.contains(search, true) || it.barcodes.any { b -> b.contains(search) } }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(6.dp))
            TopBar(
                title = "Items",
                sub = "${all.size} products · ${s.categories.size - 1} categories",
                actions = {
                    Box {
                        IconBtn(Icons.Filled.Settings, "Settings", { store.openSettings() }, size = 44.dp)
                        if (store.unreadAnnouncements().isNotEmpty()) {
                            Box(
                                Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).size(10.dp)
                                    .clip(CircleShape).background(c.danger)
                            )
                        }
                    }
                }
            )
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { SearchField(search, { search = it }, "Search products or barcode") }
                        Spacer(Modifier.width(8.dp))
                        Btn("Add Item", { store.push(Route.Editor()) },
                            modifier = Modifier.tutorialAnchor("items.add"),
                            icon = Icons.Filled.Add, size = BtnSize.MD)
                    }
                    Spacer(Modifier.height(8.dp))
                    ChipFlow {
                        ChoiceChip("All", filter == "all") { filter = "all" }
                        s.categories.filter { it.id != "all" }.forEach { cat ->
                            ChoiceChip(cat.name, filter == cat.id) { filter = cat.id }
                        }
                        if (archivedCount > 0) ChoiceChip("Archived ($archivedCount)", filter == "archived") { filter = "archived" }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (list.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.Inventory2,
                        title = if (search.isBlank()) "No products here" else "No matches",
                        body = if (search.isBlank()) "Add a product to start billing." else "Nothing called “$search”.",
                        action = { Btn("Add Item", { store.push(Route.Editor(name = search)) }, icon = Icons.Filled.Add) }
                    )
                }
                list.forEach { p ->
                    Box(Modifier.padding(horizontal = 12.dp, vertical = 3.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(c.surface)
                                .clickable { store.push(Route.Editor(p.id)) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(46.dp).clip(CircleShape).background(c.pastel(p.color)),
                                contentAlignment = Alignment.Center
                            ) { ProductVisual(p.visual, 38.dp, p.name, ring = false) }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (p.archived) {
                                        Spacer(Modifier.width(5.dp))
                                        TagChip("Archived", "amber")
                                    }
                                }
                                Text(
                                    (if (p.currency != s.currency) "${p.currency.code} · " else "") +
                                        if (p.unit == SellUnit.OPEN) tr("Open price") else "${inr(p.pricePaise, currency = p.currency)}${unitSuffix(p.unit, p.customUnit)}",
                                    fontSize = 12.5.sp, color = c.ink3
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    p.cats.take(1).forEach { id ->
                                        val name = s.categories.firstOrNull { it.id == id }?.name ?: id
                                        TagChip(name)
                                    }
                                    if (p.barcodes.isNotEmpty()) TagChip(
                                        p.barcodes.first(),
                                        "blue",
                                        leading = painterResource(R.drawable.ic_barcode)
                                    )
                                    if (p.trackStock) {
                                        TagChip(
                                            when {
                                                p.stockMilli <= 0 -> "Out of stock"
                                                p.lowStockMilli != null && p.stockMilli <= p.lowStockMilli -> "Low · ${Qty.text(p.stockMilli)} ${unitShort(p.unit, p.customUnit)}"
                                                else -> "${Qty.text(p.stockMilli)} ${unitShort(p.unit, p.customUnit)}"
                                            },
                                            when {
                                                p.stockMilli <= 0 -> "red"
                                                p.lowStockMilli != null && p.stockMilli <= p.lowStockMilli -> "amber"
                                                else -> "green"
                                            }
                                        )
                                    }
                                }
                            }
                            IconBtn(Icons.Filled.MoreVert, "Item actions", { store.openSheet(SheetRoute.ItemMenu(p.id)) }, size = 34.dp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Center) {
                    Text(tr("Tap a product to edit. Long actions are in the three-dot menu."),
                        fontSize = 11.5.sp, color = c.ink3
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Product editor                                                     */
/* ------------------------------------------------------------------ */

private val UNIT_GROUPS = listOf(
    "Item" to listOf(SellUnit.PC, SellUnit.PACKET, SellUnit.BOX, SellUnit.DOZEN, SellUnit.PAIR),
    "Weight" to listOf(SellUnit.KG, SellUnit.G, SellUnit.MG),
    "Volume" to listOf(SellUnit.L, SellUnit.ML),
    "Length" to listOf(SellUnit.M, SellUnit.CM, SellUnit.FT),
    "Time" to listOf(SellUnit.MINUTE, SellUnit.HOUR, SellUnit.DAY),
    "Custom" to listOf(SellUnit.CUSTOM, SellUnit.OPEN)
)

private fun groupOf(unit: SellUnit): String = UNIT_GROUPS.firstOrNull { it.second.contains(unit) }?.first ?: "Item"

@Composable
fun ProductEditorScreen(store: AppStore, productId: String?, nameArg: String) {
    val c = U
    val s = store.state

    LaunchedEffect(productId) {
        val existing = productId?.let { id -> s.products.firstOrNull { it.id == id } }
        store.draft = existing ?: Product(
            id = "p-${System.currentTimeMillis().toString(36)}",
            name = nameArg, currency = s.currency,
            pricePaise = 0L,
            unit = SellUnit.PC,
            visual = Visual("emoji", suggestEmojis(nameArg).first()),
            color = "mint",
            cats = if (s.activeCat != "all") listOf(s.activeCat) else emptyList()
        )
        store.draftIsNew = existing == null
    }
    val draft = store.draft
    if (draft == null) {
        Box(Modifier.fillMaxSize().background(c.bg))
        return
    }

    var name by remember(draft.id) { mutableStateOf(draft.name) }
    var price by remember(draft.id) { mutableStateOf(Moneys.text(draft.pricePaise, draft.currency)) }
    var mrp by remember(draft.id) { mutableStateOf(draft.mrpPaise?.let { Moneys.text(it, draft.currency) } ?: "") }
    var cost by remember(draft.id) { mutableStateOf(draft.costPaise?.let { Moneys.text(it, draft.currency) } ?: "") }
    var customUnit by remember(draft.id) { mutableStateOf(draft.customUnit ?: "") }
    var group by remember(draft.id) { mutableStateOf(groupOf(draft.unit)) }
    var hex by remember(draft.id) { mutableStateOf(if (draft.color.startsWith("#")) draft.color else "") }
    var special by remember(draft.id) { mutableStateOf(draft.specialPricing) }
    var rules by remember(draft.id) { mutableStateOf(draft.rules) }
    var barcodeInput by remember { mutableStateOf("") }
    var dupCode by remember { mutableStateOf<String?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var newRuleQty by remember { mutableStateOf("") }
    var newRulePrice by remember { mutableStateOf("") }
    var trackStock by remember(draft.id) { mutableStateOf(draft.trackStock) }
    var stockStr by remember(draft.id) { mutableStateOf(Qty.text(draft.stockMilli)) }
    var lowStr by remember(draft.id) { mutableStateOf(draft.lowStockMilli?.let(Qty::text) ?: "") }
    var advancedColor by remember { mutableStateOf(false) }

    fun patch(block: (Product) -> Product) {
        store.draft = (store.draft ?: draft).let(block)
    }

    // The system photo picker gives one readable URI and needs no storage permission. The picture is
    // copied into app storage straight away, so the product keeps its own file even if the gallery
    // changes later.
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        picking = true
        scope.launch {
            val saved = withContext(Dispatchers.IO) { importProductImage(context, uri) }
            picking = false
            if (saved != null) {
                val old = (store.draft ?: draft).visual.takeIf { it.kind == "image" }?.value
                patch { it.copy(visual = Visual("image", saved)) }
                if (old != null && old != saved) withContext(Dispatchers.IO) { deleteStoredImage(context, old) }
            } else {
                store.toast("Could not read that picture")
            }
        }
    }

    LaunchedEffect(store.pendingBarcode) {
        val code = store.pendingBarcode ?: return@LaunchedEffect
        if (!(store.draft?.barcodes ?: emptyList()).contains(code)) patch { it.copy(barcodes = it.barcodes + code) }
        store.pendingBarcode = null
    }

    val preview = draft.copy(
        name = name.ifBlank { "New product" },
        pricePaise = Money.parse(price, currency = draft.currency) ?: 0L,
        unit = draft.unit,
        customUnit = customUnit.ifBlank { null },
        color = if (hex.length == 7) hex else draft.color
    )

    ScreenScaffold(
        title = if (store.draftIsNew) "New product" else "Edit product",
        sub = if (store.draftIsNew) "Add an item to your catalogue" else "${draft.name} · ${draft.currency.code}",
        onBack = { store.draft = null; store.pop() },
        actions = {
            if (!store.draftIsNew) IconBtn(Icons.Filled.Delete, "Delete product", { showDelete = true }, tone = "danger", size = 42.dp)
        },
        footer = {
            Btn(
                if (store.draftIsNew) "Save product" else "Save changes",
                {
                    val finalPrice = Money.parse(if (draft.unit == SellUnit.OPEN && price.isBlank()) "0" else price, currency = draft.currency)
                    val stock = Qty.stock(stockStr)
                    val low = Qty.parse(lowStr)
                    if (name.isBlank()) store.toast("Enter a product name")
                    else if (finalPrice == null || (finalPrice == 0L && draft.unit != SellUnit.OPEN) ||
                        listOf(mrp, cost).any { it.isNotBlank() && Money.parse(it, currency = draft.currency) == null }) store.toast("Check prices")
                    else if (stock == null || (lowStr.isNotBlank() && low == null)) store.toast("Check stock")
                    else {
                        if (!store.saveProduct(
                            (store.draft ?: draft).copy(
                                name = name.trim(),
                                pricePaise = finalPrice,
                                unit = draft.unit,
                                customUnit = if (draft.unit == SellUnit.CUSTOM) customUnit.ifBlank { "unit" } else null,
                                mrpPaise = Money.parse(mrp, currency = draft.currency),
                                costPaise = Money.parse(cost, currency = draft.currency),
                                color = if (hex.length == 7) hex else draft.color,
                                specialPricing = special,
                                rules = if (special) rules else emptyList(),
                                trackStock = trackStock,
                                stockMilli = stock,
                                lowStockMilli = low
                            )
                        )) return@Btn
                        store.draft = null
                        store.pop()
                        store.toast("${name.trim()} saved")
                    }
                },
                full = true,
                size = BtnSize.LG
            )
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            SectionLabel("Billing preview")
            Box(Modifier.padding(horizontal = 4.dp)) {
                ProductPill(preview, selected = true, onClick = {})
            }
            Spacer(Modifier.height(12.dp))

            Field("Product name", name, {
                name = it
                if (draft.visual.kind == "emoji" && (draft.visual.value.isEmpty() || suggestEmojis(name).contains(draft.visual.value))) {
                    patch { p -> p.copy(visual = Visual("emoji", suggestEmojis(it).first())) }
                }
            }, placeholder = "e.g. Chicken")
            Spacer(Modifier.height(10.dp))

            CardBox {
                Text(tr("Sell By"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                Spacer(Modifier.height(8.dp))
                // Wrapped, not scrolled: every unit stays readable on a narrow phone.
                ChipFlow {
                    UNIT_GROUPS.forEach { pair ->
                        val label = pair.first
                        ChoiceChip(label, group == label) {
                            group = label
                            val firstUnit = pair.second.first()
                            patch { it.copy(unit = firstUnit) }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ChipFlow {
                    UNIT_GROUPS.first { it.first == group }.second.forEach { unit ->
                        ChoiceChip(
                            if (unit == SellUnit.OPEN) "Open price" else unit.label.replaceFirstChar { it.uppercase() },
                            draft.unit == unit
                        ) { patch { it.copy(unit = unit) } }
                    }
                }
                if (draft.unit == SellUnit.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    Field("Unit name", customUnit, { customUnit = it.take(12); patch { p -> p.copy(customUnit = it.take(12)) } }, placeholder = "e.g. bundle")
                }
            }
            Spacer(Modifier.height(10.dp))

            Field(
                if (draft.unit == SellUnit.OPEN) "Starting price (optional)" else tr("Price") + " / " + unitShort(draft.unit, customUnit),
                price,
                { price = filterNumber(it) },
                prefix = currencyPrefix(draft.currency), keyboardType = KeyboardType.Decimal,
                hint = if (draft.unit == SellUnit.CUSTOM) tr("Price") + " / " + customUnit.ifBlank { "unit" } else null
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    Field("MRP", mrp, { mrp = filterNumber(it) }, prefix = currencyPrefix(draft.currency), optional = true, keyboardType = KeyboardType.Decimal)
                }
                Box(Modifier.weight(1f)) {
                    Field("Cost price", cost, { cost = filterNumber(it) }, prefix = currencyPrefix(draft.currency), optional = true, keyboardType = KeyboardType.Decimal)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(tr("Cost price is only used for a private profit estimate."), fontSize = 11.5.sp, color = c.ink3)
            Spacer(Modifier.height(14.dp))

            SectionLabel("Categories")
            ChipFlow {
                s.categories.filter { it.id != "all" }.forEach { cat ->
                    ChoiceChip(cat.name, draft.cats.contains(cat.id)) {
                        patch { p -> p.copy(cats = if (p.cats.contains(cat.id)) p.cats - cat.id else p.cats + cat.id) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            SectionLabel("Photo or mark")
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProductVisual(draft.visual, 54.dp, name, ring = false)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            draft.visual.kind == "image" -> "Picture saved on this phone"
                            draft.visual.kind == "emoji" -> "Emoji mark"
                            else -> "No picture"
                        },
                        fontFamily = Inter, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = c.ink
                    )
                    Text(
                        if (draft.visual.kind == "image") "Cropped square and kept in app storage"
                        else "Pick a photo from this phone, or keep an emoji mark",
                        fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            // Wrapped so the five actions never get cut off at the screen edge.
            ChipFlow {
                ChoiceChip(if (picking) "Adding…" else "Pick photo", draft.visual.kind == "image") {
                    if (!picking) picker.launchPicturePicker(store)
                }
                ChoiceChip("More pictures", false) { store.push(Route.Gallery) }
                ChoiceChip("Image URL", false) { store.openSheet(SheetRoute.ImageUrl(draft.id)) }
                if (draft.visual.kind == "image") {
                    ChoiceChip("Crop", false) { store.push(Route.Crop) }
                }
                if (draft.visual.kind != "none") {
                    ChoiceChip("Remove", false) { patch { it.copy(visual = Visual("none", "")) } }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Emoji marks wrap onto a second line instead of hiding off-screen.
            ChipFlow(spacing = 8.dp) {
                suggestEmojis(name).forEach { emoji ->
                    Box(
                        Modifier.size(42.dp).clip(CircleShape)
                            .background(if (draft.visual.kind == "emoji" && draft.visual.value == emoji) c.primarySoft else c.surface)
                            .clickable { patch { it.copy(visual = Visual("emoji", emoji)) } },
                        contentAlignment = Alignment.Center
                    ) { Text(emoji, fontSize = 20.sp) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(tr("Colour"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                COLOR_KEYS.forEach { key ->
                    Box(
                        Modifier.size(34.dp).clip(CircleShape)
                            .background(c.pastel(key))
                            .border(if (draft.color == key) 2.dp else 1.dp, if (draft.color == key) c.primary else c.line, CircleShape)
                            .clickable { patch { it.copy(color = key) }; hex = "" }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("More colours"), fontFamily = Inter, fontSize = 12.5.sp, color = c.ink2, modifier = Modifier.weight(1f))
                UrbSwitch(advancedColor, { advancedColor = it })
            }
            if (advancedColor) {
                Spacer(Modifier.height(8.dp))
                Field("Hex colour", hex, { v ->
                    hex = v.take(7)
                    if (v.length == 7 && isHexColor(v)) patch { it.copy(color = v) }
                }, placeholder = "#BFE3D0", hint = "Advanced. For example #BFE3D0")
            }
            Spacer(Modifier.height(14.dp))

            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Track stock"), fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.ink)
                        Text(tr("Information only. Billing is never blocked."), fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3)
                    }
                    UrbSwitch(trackStock, { trackStock = it })
                }
                if (trackStock) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(c.surface2)
                                .clickable {
                                    val v = (Qty.stock(stockStr) ?: 0L) - 1000L
                                    stockStr = Qty.text(v)
                                },
                            contentAlignment = Alignment.Center
                        ) { Text(tr("−"), fontFamily = Inter, fontSize = 20.sp, color = c.ink) }
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f)) {
                            Field(
                                "Available stock",
                                stockStr,
                                { stockStr = (if (it.startsWith("-")) "-" else "") + filterNumber(it) },
                                suffix = unitShort(draft.unit, customUnit),
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(c.primary)
                                .clickable { stockStr = Qty.text((Qty.stock(stockStr) ?: 0L) + 1000L) },
                            contentAlignment = Alignment.Center
                        ) { Text(tr("+"), fontFamily = Inter, fontSize = 20.sp, color = c.onPrimary) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 5, 10, -1).forEach { step ->
                            ChoiceChip(if (step > 0) "+${trimNum(step)}" else "−1") {
                                stockStr = Qty.text((Qty.stock(stockStr) ?: 0L) + step * 1000L)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Field(
                        "Low stock warning at",
                        lowStr,
                        { lowStr = filterNumber(it) },
                        optional = true,
                        suffix = unitShort(draft.unit, customUnit),
                        keyboardType = KeyboardType.Decimal,
                        hint = "Leave empty for no warning"
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(tr("Stock goes down only when a bill is saved. Zero stock still bills normally."),
                        fontFamily = Inter,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = c.ink3
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Star, null, tint = c.ink, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("Special Pricing"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text(tr("Off by default. Rules match an exact quantity."), fontSize = 12.sp, color = c.ink3)
                    }
                    UrbSwitch(special, { special = it })
                }
                if (special) {
                    Spacer(Modifier.height(8.dp))
                    rules.forEachIndexed { index, rule ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${fmtQty(rule.qtyMilli, draft.unit, customUnit)} for ${inr(rule.pricePaise, currency = draft.currency)}",
                                fontSize = 13.sp, color = c.ink, modifier = Modifier.weight(1f)
                            )
                            IconBtn(Icons.Filled.Close, "Remove rule", { rules = rules.filterIndexed { i, _ -> i != index } }, size = 28.dp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Field("Qty", newRuleQty, { newRuleQty = filterNumber(it) }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                        Field("Price", newRulePrice, { newRulePrice = filterNumber(it) }, modifier = Modifier.weight(1f), prefix = currencyPrefix(draft.currency), keyboardType = KeyboardType.Decimal)
                        Btn("Add", {
                            val q = Qty.parse(newRuleQty)
                            val p = Money.parse(newRulePrice, currency = draft.currency)
                            if (q == null || q <= 0 || p == null || p <= 0) store.toast("Enter quantity and price")
                            else {
                                rules = rules.filterNot { it.qtyMilli == q } + PriceRule(q, p)
                                newRuleQty = ""
                                newRulePrice = ""
                            }
                        }, size = BtnSize.SM)
                    }
                    Text("2 kg · ${inr(300 * draft.currency.scale, currency = draft.currency)} (2 × ${inr(160 * draft.currency.scale, currency = draft.currency)})", fontSize = 11.5.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(12.dp))

            CardBox {
                Text(tr("Barcodes"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Spacer(Modifier.height(4.dp))
                draft.barcodes.forEach { code ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(code, fontSize = 13.sp, color = c.ink2, modifier = Modifier.weight(1f))
                        IconBtn(Icons.Filled.Close, "Remove barcode", { patch { p -> p.copy(barcodes = p.barcodes - code) } }, size = 28.dp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Field(null, barcodeInput, { barcodeInput = it.replace(" ", "") }, placeholder = "Enter barcode")
                    }
                    Spacer(Modifier.width(6.dp))
                    Btn("Add", {
                        val code = barcodeInput.trim()
                        if (code.isBlank()) return@Btn
                        val owner = store.state.products.firstOrNull { it.id != draft.id && it.barcodes.contains(code) }
                        if (owner != null) dupCode = code
                        else {
                            patch { p -> p.copy(barcodes = (p.barcodes + code).distinct()) }
                            barcodeInput = ""
                        }
                    }, size = BtnSize.SM)
                }
                Spacer(Modifier.height(4.dp))
                Btn("Scan Barcode", {
                    store.draft = store.draft
                    store.openScanner("assign")
                }, variant = BtnVariant.TONAL, full = true, icon = Icons.Filled.QrCodeScanner)
                Spacer(Modifier.height(4.dp))
                Text(tr("Barcodes are text. Leading zeros are kept."), fontSize = 11.5.sp, color = c.ink3)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDelete) {
        UrbDialog(
            title = "Delete ${draft.name}?",
            body = "The product leaves Items and the billing catalogue. Bills that already contain it keep their lines.",
            icon = Icons.Filled.Delete,
            tone = "danger",
            onDismiss = { showDelete = false },
            actions = {
                Btn("Keep", { showDelete = false }, variant = BtnVariant.TEXT)
                Btn("Delete", {
                    showDelete = false
                    store.deleteProduct(draft.id)
                    store.draft = null
                    store.pop()
                }, variant = BtnVariant.DANGER)
            }
        )
    }
    dupCode?.let { code ->
        val owner = store.state.products.firstOrNull { it.barcodes.contains(code) }
        UrbDialog(
            title = "Barcode already used",
            body = "$code is linked to ${owner?.name ?: "another product"}. One barcode maps to one product.",
            icon = Icons.Filled.Info,
            tone = "warn",
            onDismiss = { dupCode = null },
            actions = {
                Btn("Cancel", { dupCode = null; barcodeInput = "" }, variant = BtnVariant.TEXT)
                Btn("Open ${owner?.name ?: "product"}", {
                    dupCode = null
                    barcodeInput = ""
                    store.draft = null
                    if (owner != null) store.replace(Route.Editor(owner.id))
                }, variant = BtnVariant.TONAL)
            }
        )
    }
}

/* ------------------------------------------------------------------ */
/* Image tools                                                        */
/* ------------------------------------------------------------------ */

/** Private product pictures already on disk, newest first. */
private fun storedProductImages(context: Context): List<String> = try {
    (context.filesDir.listFiles() ?: emptyArray())
        .filter { it.isFile && it.name.startsWith("img-") }
        .sortedByDescending { it.lastModified() }
        .map { it.name }
} catch (_: Exception) {
    emptyList()
}

/** The picture a product currently uses, if it is a stored file. */
private fun pickableVisual(product: Product?): String? =
    product?.visual?.takeIf { it.kind == "image" }?.value?.takeIf { it.isNotBlank() }

/** Writes a freshly picked picture onto the open draft and drops the file it replaced. */
private fun applyPickedPhoto(store: AppStore, context: Context, name: String) {
    val draft = store.draft ?: return
    val old = pickableVisual(draft)
    store.draft = draft.copy(visual = Visual("image", name))
    if (old != null && old != name) deleteStoredImage(context, old)
}

@Composable
fun GalleryScreen(store: AppStore) {
    val c = U
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var names by remember { mutableStateOf(emptyList<String>()) }
    var busy by remember { mutableStateOf(false) }
    val current = pickableVisual(store.draft)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val saved = withContext(Dispatchers.IO) { importProductImage(context, uri) }
            busy = false
            if (saved == null) {
                store.toast("Could not read that picture")
            } else {
                applyPickedPhoto(store, context, saved)
                store.pop()
                store.toast("Picture added")
            }
        }
    }
    LaunchedEffect(Unit) {
        names = withContext(Dispatchers.IO) { storedProductImages(context) }
    }

    ScreenScaffold(title = "Pictures", sub = "Photos kept on this phone", onBack = store::pop) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Btn(
                if (busy) "Adding…" else "Pick from gallery",
                {
                    if (!busy) picker.launchPicturePicker(store)
                },
                full = true,
                icon = Icons.Filled.PhotoLibrary,
                enabled = !busy
            )
            Spacer(Modifier.height(10.dp))
            NoteBox("The phone photo picker opens here. The picture you choose is copied into the app, so changing it later in the gallery does not change this product.")
            Spacer(Modifier.height(6.dp))
            if (names.isEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text(tr("No pictures kept yet. Pick one from the gallery above."),
                    fontFamily = Inter, fontSize = 12.5.sp, color = c.ink3, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                SectionLabel("Pictures on this phone")
                names.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { name ->
                            val picked = name == current
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (picked) c.primarySoft else c.surface)
                                    .border(1.dp, if (picked) c.primary else c.line, RoundedCornerShape(16.dp))
                                    .clickable(enabled = !busy) {
                                        store.draft = store.draft?.copy(visual = Visual("image", name))
                                        store.pop()
                                    }
                                    .padding(8.dp)
                            ) {
                                StoredImage(name, 132.dp, 12.dp, Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    if (picked) "In use" else "Use this picture",
                                    fontFamily = Inter, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    color = if (picked) c.primary else c.ink2
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun CropScreen(store: AppStore) {
    val c = U
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val source = pickableVisual(store.draft)

    var zoom by remember(source) { mutableStateOf(1f) }
    var cx by remember(source) { mutableStateOf(0.5f) }
    var cy by remember(source) { mutableStateOf(0.5f) }
    var busy by remember { mutableStateOf(false) }
    var loaded by remember(source) { mutableStateOf<ImageBitmap?>(null) }
    var shown by remember(source) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(source) {
        loaded = withContext(Dispatchers.IO) { loadStoredImage(context, source, 1400)?.asImageBitmap() }
        shown = loaded
    }

    fun applyAndClose() {
        val name = source ?: return
        if (busy) return
        busy = true
        scope.launch {
            val saved = withContext(Dispatchers.IO) { cropStoredImage(context, name, cx, cy, zoom) }
            busy = false
            if (saved == null) {
                store.toast("Could not crop that picture")
                return@launch
            }
            store.draft = store.draft?.copy(visual = Visual("image", saved))
            deleteStoredImage(context, name)
            store.pop()
            store.toast("Crop saved")
        }
    }

    ScreenScaffold(
        title = "Crop picture",
        sub = "Square picture for this product",
        onBack = store::pop,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(
                    "Reset",
                    { zoom = 1f; cx = 0.5f; cy = 0.5f },
                    variant = BtnVariant.OUTLINE,
                    size = BtnSize.LG,
                    enabled = !busy && source != null
                )
                Btn(
                    if (busy) "Saving…" else "Use this crop",
                    { applyAndClose() },
                    size = BtnSize.LG,
                    modifier = Modifier.weight(1f),
                    enabled = !busy && source != null && loaded != null
                )
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            val bitmap = shown
            if (source == null || bitmap == null) {
                NoteBox("Choose a photo for this product first, then crop it here.", tone = "amber")
                Spacer(Modifier.height(20.dp))
                return@Column
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1E1E1E)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .pointerInput(bitmap) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val spanX = size.width.toFloat().coerceAtLeast(1f)
                                val spanY = size.height.toFloat().coerceAtLeast(1f)
                                cx = (cx + drag.x / (spanX * zoom)).coerceIn(0f, 1f)
                                cy = (cy + drag.y / (spanY * zoom)).coerceIn(0f, 1f)
                                shown = loaded
                            }
                        }
                ) {
                    // The box is square, so the crop window is a square of side `side` whose centre
                    // follows the drag. The picture is drawn larger than the window by `zoom`.
                    val side = minOf(size.width, size.height)
                    val drawSide = side / zoom
                    val left = side / 2f - drawSide / 2f + (0.5f - cx) * drawSide
                    val top = side / 2f - drawSide / 2f + (0.5f - cy) * drawSide
                    val offsetX = (size.width - side) / 2f
                    val offsetY = (size.height - side) / 2f
                    drawImage(
                        image = bitmap,
                        dstOffset = androidx.compose.ui.unit.IntOffset(
                            (offsetX + left).toInt(),
                            (offsetY + top).toInt()
                        ),
                        dstSize = androidx.compose.ui.unit.IntSize(
                            drawSide.toInt().coerceAtLeast(8),
                            drawSide.toInt().coerceAtLeast(8)
                        )
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.9f),
                        topLeft = Offset(offsetX, offsetY),
                        size = androidx.compose.ui.geometry.Size(side, side),
                        style = Stroke(width = 2f)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Zoom ${(zoom * 100).toInt()}% · drag the picture to move the square",
                fontFamily = Inter, fontSize = 12.5.sp, color = c.ink2
            )
            androidx.compose.material3.Slider(
                value = zoom,
                onValueChange = { zoom = it },
                valueRange = 1f..3f
            )
            Spacer(Modifier.height(6.dp))
            NoteBox("Saving makes a square copy for this product. The photo on your phone is not changed.")
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun ImageMoreSheet(store: AppStore, productId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val product = store.draft ?: store.state.products.firstOrNull { it.id == productId }
    val current = pickableVisual(product)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = withContext(Dispatchers.IO) { importProductImage(context, uri) }
            val draft = store.draft
            if (saved == null || draft == null) {
                store.toast("Could not read that picture")
                return@launch
            }
            applyPickedPhoto(store, context, saved)
            store.closeSheet()
        }
    }
    UrbSheet(title = "Product photo", sub = "Kept on this phone", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            RowItem(
                "Pick from gallery",
                sub = "Opens the phone photo picker",
                icon = Icons.Filled.PhotoLibrary,
                onClick = { picker.launchPicturePicker(store) },
                showDivider = true
            )
            RowItem(
                "More pictures",
                sub = "Pictures already kept for products",
                icon = Icons.Filled.Image,
                onClick = { store.closeSheet(); store.push(Route.Gallery) },
                showDivider = true
            )
            RowItem(
                "Crop picture",
                sub = "Square crop for the billing list",
                icon = Icons.Filled.Edit,
                onClick = { store.closeSheet(); store.push(Route.Crop) },
                showDivider = true
            )
            RowItem("Remove image", icon = Icons.Filled.Close, danger = true, onClick = {
                val draft = store.draft
                if (draft != null) {
                    store.draft = draft.copy(visual = Visual("none", ""))
                    if (current != null) scope.launch { withContext(Dispatchers.IO) { deleteStoredImage(context, current) } }
                }
                store.closeSheet()
            })
        }
        Spacer(Modifier.height(10.dp))
        NoteBox("Pictures are copied into the app with the system picker. No storage permission is needed and no picture leaves the phone.")
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun ImageUrlSheet(store: AppStore, productId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun start() {
        val problem = imageUrlProblem(url)
        if (problem != null) {
            error = problem
            return
        }
        error = null
        val draft = store.draft ?: store.state.products.firstOrNull { it.id == productId }
        if (draft == null) {
            store.toast("Open the product first")
            return
        }
        if (store.draft == null) store.draft = draft
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { fetchImageToStorage(context, url) }
            busy = false
            when (result) {
                is RemoteImage.Saved -> {
                    applyPickedPhoto(store, context, result.name)
                    store.closeSheet()
                    store.toast("Picture saved")
                }
                is RemoteImage.Failed -> error = result.reason
            }
        }
    }

    UrbSheet(
        title = "Image URL",
        sub = "Download one picture",
        onClose = store::closeSheet,
        footer = {
            Btn(
                if (busy) "Downloading…" else "Use image",
                { start() },
                full = true,
                size = BtnSize.LG,
                enabled = url.isNotBlank() && !busy
            )
        }
    ) {
        Field("Image URL", url, { url = it; error = null }, placeholder = "https://")
        Spacer(Modifier.height(10.dp))
        error?.let {
            NoteBox(it, tone = "amber")
            Spacer(Modifier.height(10.dp))
        }
        NoteBox("Only an https picture address works. The picture is downloaded once and kept in the app, so the product needs no connection later.")
        Spacer(Modifier.height(10.dp))
    }
}
/* ------------------------------------------------------------------ */
/* Item sheet and dialogs                                             */
/* ------------------------------------------------------------------ */

@Composable
fun ItemMenuSheet(store: AppStore, productId: String) {
    val p = store.state.products.firstOrNull { it.id == productId } ?: return
    UrbSheet(title = p.name, sub = "${inr(p.pricePaise, currency = p.currency)}${unitSuffix(p.unit, p.customUnit)}", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            RowItem("Edit product", icon = Icons.Filled.Edit, onClick = { store.closeSheet(); store.push(Route.Editor(p.id)) }, showDivider = true)
            RowItem("Duplicate", icon = Icons.Filled.ContentCopy, onClick = { store.closeSheet(); store.duplicateProduct(p) }, showDivider = true)
            RowItem("Manage image", icon = Icons.Filled.Image, onClick = { store.openSheet(SheetRoute.ImageMore(p.id)) }, showDivider = true)
            RowItem(
                if (p.archived) "Unarchive product" else "Archive product",
                sub = if (p.archived) "Return to the billing catalogue" else "Hide from billing, keep in old bills",
                icon = if (p.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                onClick = {
                    store.closeSheet()
                    store.archiveProduct(p.id, !p.archived)
                },
                showDivider = true
            )
            RowItem("Delete product", icon = Icons.Filled.Delete, danger = true, onClick = { store.openDialog(DialogRoute.ProductDelete(p.id)) })
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun ProductDeleteDialog(store: AppStore, productId: String) {
    val p = store.state.products.firstOrNull { it.id == productId } ?: return
    UrbDialog(
        title = "Delete ${p.name}?",
        body = "Old bills keep their lines. The product leaves Items and billing.",
        icon = Icons.Filled.Delete,
        tone = "danger",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Keep", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Delete", {
                store.closeDialog(); store.closeSheet(); store.deleteProduct(p.id)
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun DupBarcodeDialog(store: AppStore, productId: String, code: String) {
    UrbDialog(
        title = "Barcode already used",
        body = "$code is linked to another product. One barcode maps to one product.",
        icon = Icons.Filled.Info,
        tone = "warn",
        onDismiss = store::closeDialog,
        actions = { Btn("OK", store::closeDialog) }
    )
}


