package com.snsr.urbill.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlinx.coroutines.delay

/* ------------------------------------------------------------------ */
/* Items tab                                                          */
/* ------------------------------------------------------------------ */

@Composable
fun ItemsTab(store: AppStore) {
    val c = U
    val s = store.state
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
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
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 100.dp)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { SearchField(search, { search = it }, "Search products or barcode") }
                        Spacer(Modifier.width(8.dp))
                        Btn("Add Item", { store.push(Route.Editor()) }, icon = Icons.Filled.Add, size = BtnSize.MD)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    if (p.unit == SellUnit.OPEN) "Open price" else "${inr(p.price)}${unitSuffix(p.unit, p.customUnit)}",
                                    fontSize = 12.5.sp, color = c.ink3
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    p.cats.take(2).forEach { id ->
                                        val name = s.categories.firstOrNull { it.id == id }?.name ?: id
                                        TagChip(name)
                                    }
                                    if (p.barcodes.isNotEmpty()) TagChip("⌁ ${p.barcodes.first()}", "blue")
                                }
                            }
                            IconBtn(Icons.Filled.MoreVert, "Item actions", { store.openSheet(SheetRoute.ItemMenu(p.id)) }, size = 34.dp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Center) {
                    Text(
                        "Tap a product to edit. Long actions are in the three-dot menu.",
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
            name = nameArg,
            price = 0.0,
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
    var price by remember(draft.id) { mutableStateOf(trimNum(draft.price)) }
    var mrp by remember(draft.id) { mutableStateOf(draft.mrp?.let { trimNum(it) } ?: "") }
    var cost by remember(draft.id) { mutableStateOf(draft.cost?.let { trimNum(it) } ?: "") }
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

    fun patch(block: (Product) -> Product) {
        store.draft = (store.draft ?: draft).let(block)
    }

    LaunchedEffect(store.pendingBarcode) {
        val code = store.pendingBarcode ?: return@LaunchedEffect
        if (!(store.draft?.barcodes ?: emptyList()).contains(code)) patch { it.copy(barcodes = it.barcodes + code) }
        store.pendingBarcode = null
    }

    val preview = draft.copy(
        name = name.ifBlank { "New product" },
        price = price.toDoubleOrNull() ?: 0.0,
        unit = draft.unit,
        customUnit = customUnit.ifBlank { null },
        color = if (hex.length == 7) hex else draft.color
    )

    ScreenScaffold(
        title = if (store.draftIsNew) "New product" else "Edit product",
        sub = if (store.draftIsNew) "Add an item to your catalogue" else draft.name,
        onBack = { store.draft = null; store.pop() },
        actions = {
            if (!store.draftIsNew) IconBtn(Icons.Filled.Delete, "Delete product", { showDelete = true }, tone = "danger", size = 42.dp)
        },
        footer = {
            Btn(
                if (store.draftIsNew) "Save product" else "Save changes",
                {
                    val finalPrice = price.toDoubleOrNull() ?: 0.0
                    if (name.isBlank()) store.toast("Enter a product name")
                    else {
                        store.saveProduct(
                            (store.draft ?: draft).copy(
                                name = name.trim(),
                                price = finalPrice,
                                unit = draft.unit,
                                customUnit = if (draft.unit == SellUnit.CUSTOM) customUnit.ifBlank { "unit" } else null,
                                mrp = mrp.toDoubleOrNull(),
                                cost = cost.toDoubleOrNull(),
                                color = if (hex.length == 7) hex else draft.color,
                                specialPricing = special,
                                rules = if (special) rules else emptyList()
                            )
                        )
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
                Text("Sell By", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                if (draft.unit == SellUnit.OPEN) "Starting price (optional)" else "Price per ${unitShort(draft.unit, customUnit)}",
                price,
                { price = filterNumber(it) },
                prefix = "₹", keyboardType = KeyboardType.Decimal,
                hint = if (draft.unit == SellUnit.CUSTOM) "Price per ${customUnit.ifBlank { "unit" }}" else null
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) {
                    Field("MRP", mrp, { mrp = filterNumber(it) }, prefix = "₹", optional = true, keyboardType = KeyboardType.Decimal)
                }
                Box(Modifier.weight(1f)) {
                    Field("Cost price", cost, { cost = filterNumber(it) }, prefix = "₹", optional = true, keyboardType = KeyboardType.Decimal)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Cost price is only used for a private profit estimate.", fontSize = 11.5.sp, color = c.ink3)
            Spacer(Modifier.height(14.dp))

            SectionLabel("Categories")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                s.categories.filter { it.id != "all" }.forEach { cat ->
                    ChoiceChip(cat.name, draft.cats.contains(cat.id)) {
                        patch { p -> p.copy(cats = if (p.cats.contains(cat.id)) p.cats - cat.id else p.cats + cat.id) }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            SectionLabel("Visual")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestEmojis(name).forEach { emoji ->
                    Box(
                        Modifier.size(42.dp).clip(CircleShape)
                            .background(if (draft.visual.kind == "emoji" && draft.visual.value == emoji) c.primarySoft else c.surface)
                            .clickable { patch { it.copy(visual = Visual("emoji", emoji)) } },
                        contentAlignment = Alignment.Center
                    ) { Text(emoji, fontSize = 20.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChoiceChip("Search online", false) { store.openSheet(SheetRoute.ImageSearch(draft.id)) }
                ChoiceChip("Image URL", false) { store.openSheet(SheetRoute.ImageUrl(draft.id)) }
                ChoiceChip("Gallery", false) { store.push(Route.Gallery) }
                ChoiceChip("Remove image", draft.visual.kind == "none") { patch { it.copy(visual = Visual("none", "")) } }
            }
            Spacer(Modifier.height(10.dp))
            Text("Colour", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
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
            Spacer(Modifier.height(8.dp))
            Field("Custom colour", hex, { v ->
                hex = v.take(7)
                if (v.length == 7 && isHexColor(v)) patch { it.copy(color = v) }
            }, placeholder = "#BFE3D0", hint = "Hex colour, for example #BFE3D0")
            Spacer(Modifier.height(14.dp))

            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(36.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Star, null, tint = c.ink, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Special Pricing", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text("Off by default. Rules match an exact quantity.", fontSize = 12.sp, color = c.ink3)
                    }
                    UrbSwitch(special, { special = it })
                }
                if (special) {
                    Spacer(Modifier.height(8.dp))
                    rules.forEachIndexed { index, rule ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${fmtQty(rule.qty, draft.unit, customUnit)} for ${inr(rule.price)}",
                                fontSize = 13.sp, color = c.ink, modifier = Modifier.weight(1f)
                            )
                            IconBtn(Icons.Filled.Close, "Remove rule", { rules = rules.filterIndexed { i, _ -> i != index } }, size = 28.dp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Field("Qty", newRuleQty, { newRuleQty = filterNumber(it) }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                        Field("Price", newRulePrice, { newRulePrice = filterNumber(it) }, modifier = Modifier.weight(1f), prefix = "₹", keyboardType = KeyboardType.Decimal)
                        Btn("Add", {
                            val q = newRuleQty.toDoubleOrNull()
                            val p = newRulePrice.toDoubleOrNull()
                            if (q == null || q <= 0 || p == null || p <= 0) store.toast("Enter quantity and price")
                            else {
                                rules = rules + PriceRule(q, p)
                                newRuleQty = ""
                                newRulePrice = ""
                            }
                        }, size = BtnSize.SM)
                    }
                    Text("Example: 2 kg for ₹300 instead of 2 × ₹160.", fontSize = 11.5.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(12.dp))

            CardBox {
                Text("Barcodes", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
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
                Text("Barcodes are text. Leading zeros are kept.", fontSize = 11.5.sp, color = c.ink3)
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
                Btn("Cancel", { dupCode = null }, variant = BtnVariant.TEXT)
                Btn("Add anyway", {
                    patch { p -> p.copy(barcodes = (p.barcodes + code).distinct()) }
                    barcodeInput = ""
                    dupCode = null
                }, variant = BtnVariant.TONAL)
            }
        )
    }
}

/* ------------------------------------------------------------------ */
/* Image tools                                                        */
/* ------------------------------------------------------------------ */

private fun demoImages() = listOf(
    "Fish" to "🐟", "Meat" to "🍗", "Vegetables" to "🥬", "Bread" to "🍞",
    "Fruit" to "🍎", "Milk" to "🥛", "Coffee" to "☕", "Snacks" to "🍫"
)

@Composable
fun GalleryScreen(store: AppStore) {
    val c = U
    ScreenScaffold(title = "Gallery", sub = "Simulated in this UI testing build", onBack = store::pop) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            NoteBox("Gallery access is simulated. Choose a demo picture to see the image treatment.", tone = "blue")
            Spacer(Modifier.height(10.dp))
            demoImages().chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (label, emoji) ->
                        CardBox(
                            modifier = Modifier.weight(1f).clickable {
                                store.draft = store.draft?.copy(visual = Visual("image", emoji))
                                store.pop()
                            },
                            pad = 12.dp
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(16.dp)).background(c.pastel("mint")),
                                contentAlignment = Alignment.Center
                            ) { Text(emoji, fontSize = 34.sp) }
                            Spacer(Modifier.height(6.dp))
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun CropScreen(store: AppStore) {
    val c = U
    var zoom by remember { mutableStateOf(1f) }
    var rotate by remember { mutableStateOf(0) }
    ScreenScaffold(
        title = "Crop image",
        onBack = store::pop,
        footer = {
            Btn("Use this crop", {
                store.pop()
                store.toast("Crop applied (preview only)")
            }, full = true, size = BtnSize.LG)
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Box(
                Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF232323)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size((150 * zoom).dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.pastel(store.draft?.color ?: "mint"))
                        .border(2.dp, Color.White, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(store.draft?.visual?.value ?: "🛒", fontSize = (44 * zoom).sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Zoom ${(zoom * 100).toInt()}%", fontSize = 13.sp, color = c.ink2)
            androidx.compose.material3.Slider(
                value = zoom,
                onValueChange = { zoom = it },
                valueRange = 0.6f..2f
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Rotate", false) { rotate = (rotate + 90) % 360 }
                ChoiceChip("Reset", zoom == 1f && rotate == 0) { zoom = 1f; rotate = 0 }
            }
            Spacer(Modifier.height(10.dp))
            NoteBox("Crop and zoom are visual previews only in this build.", tone = "amber")
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun ImageMoreSheet(store: AppStore, productId: String) {
    UrbSheet(title = "Product image", sub = "Choose how to add a picture", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            RowItem("Search online", sub = "Mock image search", icon = Icons.Outlined.Search, onClick = {
                store.openSheet(SheetRoute.ImageSearch(productId))
            }, showDivider = true)
            RowItem("Image URL", icon = Icons.Filled.Image, onClick = { store.openSheet(SheetRoute.ImageUrl(productId)) }, showDivider = true)
            RowItem("Gallery", icon = Icons.Filled.PhotoLibrary, onClick = { store.closeSheet(); store.push(Route.Gallery) }, showDivider = true)
            RowItem("Remove image", icon = Icons.Filled.Close, danger = true, onClick = {
                store.draft = store.draft?.copy(visual = Visual("none", ""))
                store.closeSheet()
            })
        }
        Spacer(Modifier.height(10.dp))
        NoteBox("Online search, gallery and URL loading are simulated. No network request is made.", tone = "amber")
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun ImageUrlSheet(store: AppStore, productId: String) {
    var url by remember { mutableStateOf("") }
    UrbSheet(
        title = "Image URL",
        onClose = store::closeSheet,
        footer = {
            Btn("Use image", {
                if (url.isBlank()) store.toast("Enter an image URL")
                else {
                    store.draft = store.draft?.copy(visual = Visual("image", url))
                    store.closeSheet()
                    store.toast("Image URL saved (preview only)")
                }
            }, full = true, size = BtnSize.LG, enabled = url.isNotBlank())
        }
    ) {
        Field("Image URL", url, { url = it }, placeholder = "https://")
        Spacer(Modifier.height(10.dp))
        NoteBox("The image is not downloaded in this build. The product card shows an image placeholder.", tone = "amber")
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun ImageSearchSheet(store: AppStore, productId: String) {
    val c = U
    var query by remember { mutableStateOf(store.draft?.name ?: "") }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var offline by remember { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (loading) {
            delay(900)
            loading = false
            searched = true
        }
    }
    UrbSheet(
        title = "Search images",
        sub = "Mock results · no external service",
        onClose = store::closeSheet
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Field(null, query, { query = it }, placeholder = "Search images") }
            Spacer(Modifier.width(6.dp))
            Btn("Search", { if (query.isNotBlank()) { loading = true; offline = false } }, size = BtnSize.SM)
        }
        Spacer(Modifier.height(10.dp))
        if (loading) {
            Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = c.primary, modifier = Modifier.size(28.dp))
            }
            Text("Searching…", fontSize = 12.sp, color = c.ink3, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        } else if (!searched) {
            NoteBox("Search returns demo results only. Production needs a licensed image provider.", tone = "blue")
        } else if (offline) {
            EmptyState(icon = Icons.Filled.Info, title = "Network unavailable", body = "The demo search could not load images.", compact = true, action = {
                Btn("Retry", { loading = true }, variant = BtnVariant.TONAL)
            })
        } else {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("4 demo results", fontSize = 12.sp, color = c.ink3)
                Text("Simulate offline", fontSize = 12.sp, color = c.primary, modifier = Modifier.clickable { offline = true })
            }
            demoImages().take(4).forEach { (label, emoji) ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(18.dp)).background(c.surface).clickable {
                        store.draft = store.draft?.copy(visual = Visual("image", emoji))
                        store.closeSheet()
                        store.toast("Demo image selected")
                    }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(c.pastel("blue")), contentAlignment = Alignment.Center) {
                        Text(emoji, fontSize = 22.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text("Demo source · free to use", fontSize = 11.sp, color = c.ink3)
                    }
                    Text("Select Image", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.primary)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Item sheet and dialogs                                             */
/* ------------------------------------------------------------------ */

@Composable
fun ItemMenuSheet(store: AppStore, productId: String) {
    val p = store.state.products.firstOrNull { it.id == productId } ?: return
    UrbSheet(title = p.name, sub = "${inr(p.price)}${unitSuffix(p.unit, p.customUnit)}", onClose = store::closeSheet) {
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

/* ------------------------------------------------------------------ */
/* Product import and export                                          */
/* ------------------------------------------------------------------ */

@Composable
fun ProductIOScreen(store: AppStore) {
    val c = U
    var mode by remember { mutableStateOf("export") }
    var includeArchived by remember { mutableStateOf(false) }
    ScreenScaffold(title = "Products", sub = "Import and export · simulated", onBack = store::pop) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Export", mode == "export") { mode = "export" }
                ChoiceChip("Import", mode == "import") { mode = "import" }
            }
            Spacer(Modifier.height(10.dp))
            if (mode == "export") {
                CardBox {
                    Text("${store.state.products.count { !it.archived }} products", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Text("CSV or JSON with names, prices, units, categories and barcodes.", fontSize = 12.5.sp, color = c.ink3)
                    Spacer(Modifier.height(10.dp))
                    CheckRow(includeArchived, { includeArchived = it }, "Include archived products")
                    Spacer(Modifier.height(8.dp))
                    Btn("Create export", { store.toast("Export simulated · no file created") }, full = true, icon = Icons.Filled.Download)
                }
            } else {
                CardBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Upload, null, tint = c.primary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Choose demo file", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            Text("products_sample.csv", fontSize = 12.sp, color = c.ink3)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Btn("Preview import", { store.toast("Import simulated · catalogue unchanged") }, full = true, icon = Icons.Filled.Upload)
                }
            }
            Spacer(Modifier.height(10.dp))
            NoteBox("Product import and export are interfaces only in this UI testing build.", tone = "amber", icon = Icons.Filled.Info)
            Spacer(Modifier.height(20.dp))
        }
    }
}
