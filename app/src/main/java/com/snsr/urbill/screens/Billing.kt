package com.snsr.urbill.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlin.math.roundToInt

@Composable
fun BillingTab(store: AppStore) {
    val c = U
    val s = store.state
    val q = s.activeCat
    val cat = s.categories.firstOrNull { it.id == q } ?: s.categories.first()
    var search by rememberSaveable { mutableStateOf("") }
    var tempInfo by remember { mutableStateOf(false) }
    val searching = store.searchOpen || search.isNotBlank()

    val active = s.products.filter { !it.archived && it.currency == s.currency }
    val list = if (search.isNotBlank()) active.filter { it.name.contains(search, true) || it.barcodes.any { b -> b.contains(search) } }
    else if (cat.id == "all") active else active.filter { it.cats.contains(cat.id) }

    fun stepFor(p: Product) = if (p.unit == SellUnit.KG || p.unit == SellUnit.L) 250L else 1000L
    fun openQty(p: Product) {
        store.noteTutorialAction("billing.grid")
        val line = s.linesOf(p.id).firstOrNull()
        store.openSheet(SheetRoute.Qty(p.id, line?.id, if (cat.id != "all") cat.id else null))
    }

    fun plus(p: Product) {
        val line = s.linesOf(p.id).firstOrNull()
        if (line == null) {
            if (isWeighted(p.unit)) openQty(p) else store.addToCart(p)
        } else {
            if (line.overridePaise != null) openQty(p) else store.stepLine(line.id, stepFor(p))
        }
    }

    fun minus(p: Product) {
        val line = s.linesOf(p.id).firstOrNull() ?: return
        store.stepLine(line.id, -stepFor(p))
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(6.dp))
            TopBar(
                title = s.store.name,
                sub = "New bill · ${s.billPrefix}${s.billSeq}",
                lead = { StoreLogo(s.store, 42.dp) },
                actions = {
                    Box {
                        IconBtn(Icons.Filled.Settings, "Settings", { store.openSettings() }, size = 44.dp)
                        if (store.unreadAnnouncements().isNotEmpty()) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(c.danger)
                            )
                        }
                    }
                    IconBtn(Icons.Filled.MoreVert, "More options", { store.openSheet(SheetRoute.Overflow) }, size = 44.dp)
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    SearchField(
                        search,
                        { search = it; store.searchOpen = true },
                        placeholder = "Search ${s.products.size} products"
                    )
                }
                Spacer(Modifier.width(8.dp))
                // The switch itself shows the selected layout, so a snackbar for every tap was
                // noise. The choice is still saved and still survives a restart.
                LayoutSwitch(s.layout) { v -> store.set { it.copy(layout = v) } }
            }
            if (searching) {
                Row(Modifier.fillMaxWidth().padding(end = 16.dp, top = 4.dp), horizontalArrangement = Arrangement.End) {
                    Text(tr("Cancel search"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.primary,
                        modifier = Modifier.clickable { search = ""; store.searchOpen = false }.padding(8.dp)
                    )
                }
            } else {
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(s.categories) { category ->
                        CategoryPill(
                            label = category.name,
                            active = category.id == cat.id,
                            isDefault = category.id == s.defaultCat && s.defaultCat != "all",
                            onTap = { store.set { it.copy(activeCat = category.id) } },
                            onLong = { store.openSheet(SheetRoute.CatMenu(category.id)) }
                        )
                    }
                    item {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, c.ink3, CircleShape)
                                .clickable { store.openSheet(SheetRoute.CatCreate) },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.Add, "Add category", tint = c.ink2, modifier = Modifier.size(18.dp)) }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Text("${list.size} items", fontSize = 11.5.sp, color = c.ink3)
                    }
                    Text(tr("Manage categories"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.primary,
                        modifier = Modifier.clickable { store.openSheet(SheetRoute.CatMenu(cat.id)) }.padding(4.dp)
                    )
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .tutorialAnchor("billing.grid")
                    .padding(horizontal = 12.dp)
                    .padding(bottom = if (s.cart.isNotEmpty()) 84.dp else 20.dp)
            ) {
                // Sits above the products in Grid and List and in every category, including an
                // empty one, so a one-off bill-only line is always one tap away.
                TemporaryItemBar(
                    onOpen = { store.openSheet(SheetRoute.TempItem()) },
                    onInfo = { tempInfo = true }
                )
                Spacer(Modifier.height(10.dp))
                if (searching && search.isBlank()) {
                    SectionLabel("Recent")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("chicken", "milk", "tomato", "egg").forEach {
                            ChoiceChip(it) { search = it }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    SectionLabel("Frequently billed")
                }
                if (search.isNotBlank()) {
                    Text("${list.size} result${if (list.size == 1) "" else "s"} for “$search”",
                        fontSize = 13.sp,
                        color = c.ink3,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                    )
                }
                when {
                    active.isEmpty() -> EmptyState(
                        icon = Icons.Outlined.Inventory2,
                        title = "Add your first product",
                        body = "Products you add in Items appear here in All, ready to tap and bill.",
                        action = {
                            Btn("Add item", { store.tab("items"); store.push(Route.Editor()) }, icon = Icons.Filled.Add)
                        }
                    )
                    search.isNotBlank() && list.isEmpty() -> EmptyState(
                        icon = Icons.Outlined.Search,
                        title = "No matching products",
                        body = "Nothing called “$search” yet.",
                        compact = true,
                        action = {
                            Btn("Add “$search” as item", { store.push(Route.Editor(name = search)) }, variant = BtnVariant.TONAL, icon = Icons.Filled.Add)
                        }
                    )
                    !searching && cat.id != "all" && list.isEmpty() -> EmptyState(
                        icon = Icons.Filled.Star,
                        title = "${cat.name} is empty",
                        body = "Add products you already created. They stay in All too.",
                        compact = true,
                        action = {
                            Btn("Add existing items", { store.openSheet(SheetRoute.CatAddProducts(cat.id)) }, icon = Icons.Filled.Add)
                        }
                    )
                    else -> {
                        if (s.layout == "list") {
                            list.forEach { p ->
                                Box(Modifier.padding(bottom = 8.dp)) {
                                    ProductTile(
                                        p, s.qtyOf(p.id), "list",
                                        onTap = { openQty(p) },
                                        onPlus = { plus(p) },
                                        onMinus = { minus(p) },
                                        demo = p.id in s.demoProducts
                                    )
                                }
                            }
                        } else {
                            list.chunked(2).forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { p ->
                                        Box(Modifier.weight(1f)) {
                                            ProductTile(
                                                p, s.qtyOf(p.id), "grid",
                                                onTap = { openQty(p) },
                                                onPlus = { plus(p) },
                                                onMinus = { minus(p) },
                                                demo = p.id in s.demoProducts
                                            )
                                        }
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                        if (!searching && cat.id != "all") {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(if (s.layout == "list") 62.dp else 120.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(2.dp, c.ink3.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                                    .clickable { store.openSheet(SheetRoute.CatAddProducts(cat.id)) },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Add, null, tint = c.ink2, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Add Existing Item"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (s.cart.isNotEmpty()) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(c.primary)
                    .tutorialAnchor("billing.cartbar")
                    .clickable { store.openCart() }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(c.onPrimary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) { Text("${s.cart.size}", fontFamily = Inter, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onPrimary) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${s.cart.size} item${if (s.cart.size == 1) "" else "s"} · Current bill",
                        fontFamily = Inter,
                        fontSize = 11.sp,
                        color = c.onPrimary.copy(alpha = 0.82f)
                    )
                    Text(
                        inr(s.total),
                        fontFamily = Inter,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.onPrimary
                    )
                }
                Row(
                    Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.onPrimary)
                        .clickable { store.openCart() }
                        .padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("View Bill"), fontFamily = Inter, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.primary)
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Filled.ArrowForward, null, tint = c.primary, modifier = Modifier.size(15.dp))
                }
            }
        }
    }

    if (tempInfo) {
        UrbDialog(
            title = "Temporary Item",
            body = "This bill only. Stock stays unchanged. Profit is unknown without a cost price.",
            icon = Icons.Filled.Info,
            tone = "primary",
            onDismiss = { tempInfo = false },
            actions = { Btn("Got it", { tempInfo = false }) }
        )
    }
}

/**
 * The compact full-width action that opens the Temporary Item sheet.
 *
 * It is the same in Grid and List and in every category, including an empty one, so the owner
 * always finds it in the same place, right under the category selector.
 */
@Composable
private fun TemporaryItemBar(onOpen: () -> Unit, onInfo: () -> Unit) {
    val c = U
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(c.surface2)
            .border(1.dp, c.line, RoundedCornerShape(13.dp))
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Add, null, tint = c.primary, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            tr("Temporary Item"),
            fontFamily = Inter,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Text("Bill only", fontFamily = Inter, fontSize = 11.sp, color = c.ink3, maxLines = 1)
        IconBtn(Icons.Filled.Info, "What a Temporary Item is", onInfo, size = 32.dp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryPill(
    label: String,
    active: Boolean,
    isDefault: Boolean,
    onTap: () -> Unit,
    onLong: () -> Unit
) {
    val c = U
    Row(
        Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (active) c.ink else c.surface)
            .combinedClickable(onClick = onTap, onLongClick = onLong)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (active) c.bg else c.ink2,
            maxLines = 1
        )
        if (isDefault) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.Star, "Default", tint = c.warn, modifier = Modifier.size(12.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/* Quantity sheet                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun QtySheet(store: AppStore, route: SheetRoute.Qty) {
    val c = U
    val s = store.state
    val product = s.products.firstOrNull { it.id == route.productId && it.currency == s.currency } ?: return
    val line = route.lineId?.let { id -> s.cart.firstOrNull { it.id == id } }
    val weighted = isWeighted(product.unit)
    val massUnit = product.unit == SellUnit.KG || product.unit == SellUnit.L
    val smallUnit = if (product.unit == SellUnit.L) "ml" else "g"

    var qtyStr by remember(product.id, line?.id) { mutableStateOf(line?.qtyMilli?.let(Qty::text) ?: "1") }
    var sub by remember { mutableStateOf("base") }
    var customOn by remember(product.id, line?.id) { mutableStateOf(line?.overridePaise != null) }
    var customStr by remember(product.id, line?.id) { mutableStateOf(line?.overridePaise?.let(Money::text) ?: "") }
    var editRate by remember { mutableStateOf(false) }
    var rateStr by remember { mutableStateOf(Money.text(line?.ratePaise ?: product.pricePaise)) }
    var saveDefault by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var askKeep by remember { mutableStateOf(false) }

    val qty = if (sub == "small") qtyStr.toLongOrNull()?.takeIf { it in 1..Qty.MAX_MILLI } ?: 0L
        else Qty.parse(qtyStr) ?: 0L
    fun displayQty(milli: Long) = if (sub == "small") milli.toString() else Qty.text(milli)
    val step = if (sub == "small") 50L else if (weighted) 250L else 1000L
    val rate = Money.parse(rateStr) ?: 0L
    val qtyError = when {
        qtyStr.isBlank() || qty <= 0 -> "Enter a quantity above 0"
        !weighted && qty % 1000L != 0L -> "Use whole numbers for this item"
        else -> null
    }
    val rateError = if (rate <= 0) "Enter a valid rate" else null
    val rules = if (rate == product.pricePaise && product.specialPricing) product.rules else emptyList()
    val auto = if (qtyError == null && rateError == null) autoAmount(qty, rate, rules) else 0L
    val hit = rules.firstOrNull { it.qtyMilli == qty }
    val customVal = Money.parse(customStr) ?: 0L
    val customError = if (customOn && (customStr.isBlank() || customVal <= 0)) "Enter the final price the customer pays" else null
    val final = if (customOn && customError == null) customVal else auto
    val invalid = qtyError != null || rateError != null || customError != null
    val rateChanged = rate != product.pricePaise && rateError == null

    fun submit(keepCustom: Boolean = false) {
        if (invalid) return
        if (!keepCustom && line?.overridePaise != null && (qty != line.qtyMilli || rate != line.ratePaise)) {
            askKeep = true
            return
        }
        val custom = if (customOn) customVal else null
        if (line != null) {
            store.updateLine(line.id) { it.copy(qtyMilli = qty, ratePaise = rate, rules = rules, overridePaise = custom) }
        } else {
            if (!store.addToCart(product, qty, custom, rate)) return
        }
        if (saveDefault && rateChanged) {
            store.saveProduct(product.copy(pricePaise = rate))
            store.toast("Default rate saved: ${inr(rate)}${unitSuffix(product.unit, product.customUnit)}")
        }
        if (route.fromScan != null) {
            store.set { it.copy(lastScan = LastScan(product.id, route.fromScan, qty, System.currentTimeMillis())) }
            store.closeSheet()
            if (!s.barcode.continuous) store.toast("${product.name} added · ${inr(final, true)}")
            return
        }
        store.closeSheet()
    }

    UrbSheet(
        inTour = store.tutorial == "quantity",
        title = product.name,
        sub = "Default rate ${inr(product.pricePaise)}${unitSuffix(product.unit, product.customUnit)}${if (product.rules.isNotEmpty()) " · Offers available" else ""}",
        onClose = store::closeSheet,
        lead = {
            Box(
                Modifier.size(54.dp).clip(CircleShape).background(c.pastel(product.color)),
                contentAlignment = Alignment.Center
            ) { ProductVisual(product.visual, 40.dp, product.name, ring = false) }
        },
        footer = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (line != null) {
                    IconBtn(Icons.Filled.Delete, "Remove from bill", {
                        store.removeLine(line.id)
                        store.closeSheet()
                    }, tone = "danger", size = 56.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Btn(
                    "${if (line != null) "Update item" else "Add to Bill"} · ${inr(final)}",
                    { submit() },
                    full = true,
                    size = BtnSize.LG,
                    enabled = !invalid
                )
            }
        }
    ) {
        // Rate
        CardBox(pad = 12.dp, radius = 20.dp, modifier = Modifier.tutorialAnchor("qty.price")) {
            if (!editRate) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Selling rate ${inr(rate)}${unitSuffix(product.unit, product.customUnit).ifEmpty { " each" }}",
                        fontSize = 14.sp,
                        color = c.ink2,
                        modifier = Modifier.weight(1f)
                    )
                    Btn("Edit rate", { editRate = true }, size = BtnSize.SM, variant = BtnVariant.TONAL, icon = Icons.Filled.Edit)
                }
            } else {
                Field(
                    "Rate for this sale", rateStr,
                    { v -> rateStr = filterNumber(v) },
                    prefix = currencyPrefix(s.currency),
                    keyboardType = KeyboardType.Decimal,
                    error = rateError
                )
                if (rateChanged) {
                    CheckRow(saveDefault, { saveDefault = it }, "Save ${inr(rate)}${unitSuffix(product.unit)} as default rate")
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth().tutorialAnchor("qty.value"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr("Quantity"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2, modifier = Modifier.weight(1f))
            if (massUnit) {
                Row(Modifier.clip(CircleShape).background(c.surface2).padding(2.dp)) {
                    listOf("base" to product.unit.short, "small" to smallUnit).forEach { (key, label) ->
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sub == key) c.ink else c.ink3,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (sub == key) c.surface else Color.Transparent)
                                .clickable {
                                    if (sub != key) {
                                        sub = key
                                        qtyStr = if (key == "small") qty.toString() else Qty.text(qty)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(c.surface)
                    .clickable { qtyStr = displayQty(maxOf(0L, qty - step)) },
                contentAlignment = Alignment.Center
            ) { Text(tr("−"), fontSize = 24.sp, color = c.ink) }
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(1.dp, if (qtyError != null) c.danger else c.line, CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value = qtyStr,
                    onValueChange = { qtyStr = filterNumber(it) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = c.ink, fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(if (sub == "small") smallUnit else unitShort(product.unit, product.customUnit), fontSize = 14.sp, color = c.ink3)
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(c.primary)
                    .clickable { qtyStr = displayQty(qty + step) },
                contentAlignment = Alignment.Center
            ) { Text(tr("+"), fontSize = 24.sp, color = c.onPrimary) }
        }
        if (qtyError != null) {
            Text(qtyError, fontSize = 12.sp, color = c.danger, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(if (massUnit) listOf(250L, 500L, 1000L, 1500L, 2000L, 3000L) else listOf(1000L, 2000L, 3000L, 5000L, 6000L, 12000L)) { v ->
                ChoiceChip(
                    if (massUnit) (if (v < 1000) "${v}$smallUnit" else "${Qty.text(v)}${product.unit.short}") else Qty.text(v),
                    active = qty == v
                ) { qtyStr = displayQty(v) }
            }
        }
        Spacer(Modifier.height(16.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(if (customOn) c.primarySoft else c.surface)
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(if (customOn) c.primary else c.surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Star,
                        null,
                        tint = if (customOn) c.onPrimary else c.ink,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Custom Price"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        IconBtn(Icons.Filled.Info, "How custom price works", { showInfo = !showInfo }, size = 26.dp)
                    }
                    Text(
                        if (customOn) "Customer pays the price you enter" else "Set a negotiated final price",
                        fontSize = 12.sp,
                        color = if (customOn) c.onPrimarySoft.copy(alpha = 0.85f) else c.ink3
                    )
                }
                UrbSwitch(customOn, { customOn = it }, "Custom Price")
            }
            if (showInfo) {
                Spacer(Modifier.height(8.dp))
                NoteBox(
                    "2 kg × " + inr(160 * s.currency.scale) + "/kg = " + inr(320 * s.currency.scale),
                    tone = "green"
                )
            }
            if (customOn) {
                Spacer(Modifier.height(8.dp))
                Field(
                    "Final selling price", customStr,
                    { customStr = filterNumber(it) },
                    prefix = currencyPrefix(s.currency), big = true, keyboardType = KeyboardType.Decimal,
                    placeholder = Money.text(auto), error = customError
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, c.line, RoundedCornerShape(22.dp))
                .padding(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (qtyError != null) "—" else "${fmtQty(qty, product.unit, product.customUnit).replace("× ", "")} × ${inr(rate)}${unitSuffix(product.unit, product.customUnit)}",
                    fontSize = 14.sp,
                    color = c.ink2
                )
                Text(
                    inr(auto),
                    fontSize = 14.sp,
                    color = if (customOn && customError == null) c.ink3 else c.ink,
                    textDecoration = if (customOn && customError == null) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
            }
            if (hit != null && !customOn) {
                Spacer(Modifier.height(6.dp))
                TagChip("Offer applied: ${fmtQty(hit.qtyMilli, product.unit)} for ${inr(hit.pricePaise)}", "amber")
            }
            if (customOn && customError == null && auto > 0 && customVal != auto) {
                Spacer(Modifier.height(6.dp))
                Text(
                    if (customVal < auto) "${inr(auto - customVal)} off (${((auto - customVal) / auto.toDouble() * 100).roundToInt()}%)"
                    else "${inr(customVal - auto)} above calculated",
                    fontSize = 12.sp,
                    color = c.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(if (customOn) "Customer pays" else "Total", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Text(inr(final), fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            }
        }
        if (route.fromCat != null) {
            val catName = s.categories.firstOrNull { it.id == route.fromCat }?.name ?: "category"
            Text("Remove from $catName",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.ink2,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { store.openDialog(DialogRoute.CatRemove(route.fromCat, product.id)) }
                    .padding(vertical = 12.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (askKeep) {
        UrbDialog(
            title = "Keep the custom total?",
            body = "The quantity changed after you set a custom total.\n\nKeep Custom Total charges the same final amount. Recalculate Price uses the normal rate and any quantity offer.",
            icon = Icons.Filled.Warning,
            tone = "warn",
            onDismiss = { askKeep = false },
            actions = {
                Btn("Cancel", { askKeep = false }, variant = BtnVariant.TEXT)
                Btn("Recalculate", {
                    askKeep = false
                    customOn = false
                    line?.let { l -> store.updateLine(l.id) { it.copy(qtyMilli = qty, ratePaise = rate, rules = rules, overridePaise = null) } }
                    store.closeSheet()
                }, variant = BtnVariant.OUTLINE)
                Btn("Keep Custom Total", { askKeep = false; submit(true) })
            }
        )
    }
}

/* ------------------------------------------------------------------ */
/* Temporary Item                                                     */
/* ------------------------------------------------------------------ */

/** Unit choices a Temporary Item offers, in the same groups the product editor uses. */
private val TEMP_UNIT_GROUPS = listOf(
    "Item" to listOf(SellUnit.PC, SellUnit.PACKET, SellUnit.BOX, SellUnit.DOZEN, SellUnit.PAIR),
    "Weight" to listOf(SellUnit.KG, SellUnit.G, SellUnit.MG),
    "Volume" to listOf(SellUnit.L, SellUnit.ML),
    "Length" to listOf(SellUnit.M, SellUnit.CM, SellUnit.FT),
    "Time" to listOf(SellUnit.MINUTE, SellUnit.HOUR, SellUnit.DAY),
    "Custom" to listOf(SellUnit.CUSTOM, SellUnit.OPEN)
)

private fun tempGroupOf(unit: SellUnit): String =
    TEMP_UNIT_GROUPS.firstOrNull { it.second.contains(unit) }?.first ?: "Item"

/**
 * Adds a bill-only item with no catalogue product behind it.
 *
 * Nothing is created in Items, stock never moves, and there is no cost, so profit stays unknown
 * instead of being guessed. The line snapshots its own name, quantity, unit, rate and optional
 * final total, which is what receipts, History, the ledger, refunds, backups and exports read.
 */
@Composable
fun TemporaryItemSheet(store: AppStore, route: SheetRoute.TempItem? = null) {
    val c = U
    val s = store.state
    val editing = route?.lineId?.let { id -> store.state.cart.firstOrNull { it.id == id && it.isTemporary } }
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var group by remember { mutableStateOf(if (editing != null) tempGroupOf(editing.unit) else "Item") }
    var unit by remember { mutableStateOf(editing?.unit ?: SellUnit.PC) }
    var unitName by remember { mutableStateOf(editing?.customUnit ?: "") }
    var qtyStr by remember { mutableStateOf(editing?.qtyMilli?.let { Qty.text(it) } ?: "1") }
    var rateStr by remember { mutableStateOf(editing?.ratePaise?.let { Money.text(it) } ?: "") }
    var totalOn by remember { mutableStateOf(editing?.overridePaise != null) }
    var totalStr by remember {
        mutableStateOf(editing?.overridePaise?.let { Money.text(it) } ?: "")
    }
    var showInfo by remember { mutableStateOf(false) }
    // Errors stay hidden on a fresh sheet. They appear after the owner edits a field or taps the
    // main action, so the sheet never opens with red text under an untouched name field.
    var submitted by remember { mutableStateOf(false) }
    var nameTouched by remember { mutableStateOf(false) }
    var unitTouched by remember { mutableStateOf(false) }
    var qtyTouched by remember { mutableStateOf(false) }
    var rateTouched by remember { mutableStateOf(false) }
    var totalTouched by remember { mutableStateOf(false) }

    val weighted = isWeighted(unit)
    val qty = Qty.parse(qtyStr) ?: 0L
    val rate = Money.parse(rateStr) ?: 0L
    val auto = if (qty > 0 && rate > 0) autoAmount(qty, rate, emptyList()) else 0L
    val total = Money.parse(totalStr) ?: 0L
    val label = if (unit == SellUnit.CUSTOM) unitName.trim() else null

    val nameProblem = if (name.isBlank()) "Enter the item name" else null
    val unitProblem = if (unit == SellUnit.CUSTOM && label.isNullOrBlank()) "Enter the unit name" else null
    val qtyProblem = when {
        qtyStr.isBlank() || qty <= 0 -> "Enter a quantity above 0"
        !weighted && qty % 1000L != 0L -> "Use whole numbers for this unit"
        qty > Qty.MAX_MILLI -> "Quantity is too large"
        else -> null
    }
    val rateProblem = when {
        rateStr.isBlank() && totalOn && totalStr.isNotBlank() -> null
        rateStr.isBlank() -> "Enter a rate"
        !Money.isValid(rate) || rate <= 0 -> "Enter a valid rate above 0"
        else -> null
    }
    val totalProblem = when {
        !totalOn || totalStr.isBlank() -> null
        total <= 0 || !Money.isValid(total) -> "Enter the final amount the customer pays"
        else -> null
    }
    val needsRate = !totalOn || total <= 0
    val savedRate = if (rateStr.isBlank() && totalOn && qty > 0)
        (total * 1000L + qty / 2) / qty else rate
    val invalid = nameProblem != null || unitProblem != null || qtyProblem != null || rateProblem != null || totalProblem != null ||
        (needsRate && rate <= 0) || !Money.isValid(savedRate) ||
        (!totalOn && !Money.isValid(auto))
    val nameError = TempItemRules.error(nameProblem, nameTouched, submitted)
    val unitError = TempItemRules.error(unitProblem, unitTouched, submitted)
    val qtyError = TempItemRules.error(qtyProblem, qtyTouched, submitted)
    val rateError = TempItemRules.error(rateProblem, rateTouched, submitted)
    val totalError = TempItemRules.error(totalProblem, totalTouched, submitted)
    val payable = if (totalOn && totalProblem == null && total > 0) total else auto

    UrbSheet(
        title = if (editing != null) "Edit Temporary Item" else "Temporary Item",
        sub = "This bill only. Stock remains unchanged.",
        onClose = store::closeSheet,
        footer = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editing != null) {
                    IconBtn(Icons.Filled.Delete, "Remove from bill", {
                        store.removeLine(editing.id)
                        store.closeSheet()
                    }, tone = "danger", size = 56.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Btn(
                    "${if (editing != null) "Update item" else "Add to Bill"} · ${inr(payable)}",
                    {
                        if (invalid) {
                            submitted = true
                            return@Btn
                        }
                        store.addTemporaryItem(
                            name = name,
                            qtyMilli = qty,
                            unit = unit,
                            customUnit = label,
                            ratePaise = savedRate,
                            overridePaise = if (totalOn && total > 0) total else null,
                            lineId = editing?.id
                        )
                        store.closeSheet()
                    },
                    full = editing == null,
                    size = BtnSize.LG,
                    modifier = if (editing != null) Modifier.weight(1f) else Modifier
                )
            }
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Item name"), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
            IconBtn(Icons.Filled.Info, "What a Temporary Item is", { showInfo = !showInfo }, size = 26.dp)
        }
        Spacer(Modifier.height(4.dp))
        Field(
            value = name,
            onChange = { name = it.take(60); nameTouched = true },
            placeholder = "e.g. Gift wrapping",
            error = nameError
        )
        if (showInfo) {
            Spacer(Modifier.height(8.dp))
            NoteBox(
                "This bill only. Stock remains unchanged. Profit is unknown without a cost price.",
                tone = "blue"
            )
        }
        Spacer(Modifier.height(12.dp))

        Text(tr("Sell by"), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
        Spacer(Modifier.height(6.dp))
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // Six Sell By choices sit in a balanced 3 x 2 grid when the sheet is wide enough for
            // the text. Narrow screens and large font sizes fall back to a wrapping chip flow.
            val balancedGrid = TempItemRules.balancedGrid(maxWidth.value, LocalDensity.current.fontScale)
            if (balancedGrid) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TEMP_UNIT_GROUPS.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { pair ->
                                ChoiceChip(
                                    pair.first, group == pair.first,
                                    modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                                ) {
                                    group = pair.first
                                    unit = pair.second.first()
                                }
                            }
                        }
                    }
                }
            } else {
                ChipFlow {
                    TEMP_UNIT_GROUPS.forEach { pair ->
                        ChoiceChip(pair.first, group == pair.first) {
                            group = pair.first
                            unit = pair.second.first()
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        ChipFlow {
            TEMP_UNIT_GROUPS.first { it.first == group }.second.forEach { u ->
                ChoiceChip(
                    if (u == SellUnit.OPEN) "Open price" else u.label.replaceFirstChar { it.uppercase() },
                    unit == u
                ) { unit = u }
            }
        }
        if (unit == SellUnit.CUSTOM) {
            Spacer(Modifier.height(8.dp))
            Field(
                "Unit name", unitName, { unitName = it.take(12); unitTouched = true },
                placeholder = "e.g. bundle", error = unitError
            )
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f)) {
                Field(
                    "Quantity", qtyStr, { qtyStr = filterNumber(it); qtyTouched = true },
                    keyboardType = KeyboardType.Decimal,
                    suffix = if (weighted || unit == SellUnit.CUSTOM) unitShort(unit, label) else null,
                    error = qtyError
                )
            }
            Box(Modifier.weight(1f)) {
                Field(
                    "Rate", rateStr, { rateStr = filterNumber(it); rateTouched = true },
                    prefix = currencyPrefix(s.currency), keyboardType = KeyboardType.Decimal,
                    suffix = unitSuffix(unit, label).ifBlank { null },
                    error = rateError
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(if (totalOn) c.primarySoft else c.surface)
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Custom total"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Text(
                        if (totalOn) "Customer pays the amount you enter"
                        else "Leave off to use quantity × rate",
                        fontSize = 12.sp,
                        color = if (totalOn) c.onPrimarySoft.copy(alpha = 0.85f) else c.ink3
                    )
                }
                UrbSwitch(totalOn, {
                    totalOn = it
                    if (it && totalStr.isBlank()) totalStr = Money.text(auto)
                    totalTouched = false
                }, "Custom total")
            }
            if (totalOn) {
                Spacer(Modifier.height(8.dp))
                Field(
                    "Final amount", totalStr, { totalStr = filterNumber(it); totalTouched = true },
                    prefix = currencyPrefix(s.currency), big = true, keyboardType = KeyboardType.Decimal,
                    placeholder = Money.text(auto), error = totalError
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, c.line, RoundedCornerShape(18.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                Text(tr("Bill line"), fontSize = 12.5.sp, color = c.ink3)
                Text(
                    name.trim().ifBlank { "Temporary Item" },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(inr(payable), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        }
        Spacer(Modifier.height(8.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Category sheets                                                    */
/* ------------------------------------------------------------------ */

@Composable
fun CatCreateSheet(store: AppStore) {
    val c = U
    var name by remember { mutableStateOf("") }
    var makeDefault by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    UrbSheet(
        title = "New category",
        sub = "Group products for faster billing",
        onClose = store::closeSheet,
        footer = {
            Btn("Create and add items", {
                if (name.isBlank()) error = "Give the category a name"
                else {
                    val id = store.createCategory(name.trim(), makeDefault)
                    store.openSheet(SheetRoute.CatAddProducts(id, fresh = true))
                }
            }, full = true, size = BtnSize.LG, trailing = Icons.Filled.ArrowForward)
        }
    ) {
        Field("Category name", name, { name = it; error = null }, placeholder = "e.g. Fruits", error = error)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Fruits", "Dairy", "Snacks", "Fish").forEach { ChoiceChip(it, name == it) { name = it } }
        }
        Spacer(Modifier.height(14.dp))
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, tint = c.warn, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Open this category on start"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Text(tr("Makes it the default instead of All"), fontSize = 12.sp, color = c.ink3)
                }
                UrbSwitch(makeDefault, { makeDefault = it })
            }
        }
    }
}

@Composable
fun CatMenuSheet(store: AppStore, catId: String) {
    val s = store.state
    val cat = s.categories.firstOrNull { it.id == catId } ?: return
    val isAll = cat.id == "all"
    val isDefault = s.defaultCat == cat.id
    val count = if (isAll) s.products.size else s.products.count { it.cats.contains(cat.id) }
    UrbSheet(title = cat.name, sub = "$count products${if (isDefault) " · Default category" else ""}", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            if (!isAll) RowItem("Rename category", icon = Icons.Filled.Edit, onClick = {
                store.openSheet(SheetRoute.CatRename(cat.id))
            }, showDivider = true)
            RowItem(
                if (isDefault) "Default category" else "Set as default",
                sub = if (isDefault) "Opens automatically on start" else "Open when the app starts",
                icon = Icons.Filled.Star,
                iconBg = U.pastel("yellow"),
                trailing = if (isDefault) ({ Icon(Icons.Filled.Check, null, tint = U.primary) }) else null,
                onClick = if (isDefault) null else {
                    {
                        store.set { it.copy(defaultCat = cat.id) }
                        store.closeSheet()
                        store.toast("${cat.name} will open when the app starts")
                    }
                },
                showDivider = true
            )
            RowItem("Reorder categories", icon = Icons.Filled.MoreVert, onClick = {
                store.openSheet(SheetRoute.CatReorder)
            }, showDivider = !isAll)
            if (!isAll) RowItem("Add existing items", icon = Icons.Filled.Add, onClick = {
                store.openSheet(SheetRoute.CatAddProducts(cat.id))
            })
        }
        Spacer(Modifier.height(10.dp))
        if (isAll) {
            NoteBox("All always shows every product. It cannot be renamed or deleted.", icon = Icons.Filled.Lock)
        } else {
            CardBox(pad = 0.dp) {
                RowItem("Delete category", sub = "Products are kept", icon = Icons.Filled.Delete, danger = true, onClick = {
                    store.openDialog(DialogRoute.CatDelete(cat.id))
                })
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun CatRenameSheet(store: AppStore, catId: String) {
    val cat = store.state.categories.firstOrNull { it.id == catId } ?: return
    var name by remember { mutableStateOf(cat.name) }
    UrbSheet(
        title = "Rename category",
        onClose = store::closeSheet,
        footer = {
            Btn("Save name", {
                store.renameCategory(cat.id, name.trim())
                store.closeSheet()
            }, icon = Icons.Filled.Check, full = true, size = BtnSize.LG, enabled = name.isNotBlank())
        }
    ) {
        Field("Category name", name, { name = it }, hint = "Products inside stay the same.")
    }
}

@Composable
fun CatReorderSheet(store: AppStore) {
    val c = U
    var order by remember { mutableStateOf(store.state.categories.filter { it.id != "all" }) }
    UrbSheet(
        title = "Reorder categories",
        sub = "Use the arrows to move",
        onClose = store::closeSheet,
        footer = { Btn("Done", { store.reorderCategories(order); store.closeSheet() }, full = true, size = BtnSize.LG) }
    ) {
        CardBox(pad = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, tint = c.ink3, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(tr("All"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink3, modifier = Modifier.weight(1f))
                Text(tr("Always first"), fontSize = 12.sp, color = c.ink3)
            }
        }
        Spacer(Modifier.height(8.dp))
        order.forEachIndexed { index, cat ->
            CardBox(pad = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(cat.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink, modifier = Modifier.weight(1f))
                    Text(tr("↑"),
                        fontSize = 18.sp,
                        color = if (index > 0) c.primary else c.ink3,
                        modifier = Modifier
                            .clickable(enabled = index > 0) {
                                val next = order.toMutableList()
                                val item = next.removeAt(index)
                                next.add(index - 1, item)
                                order = next
                            }
                            .padding(8.dp)
                    )
                    Text(tr("↓"),
                        fontSize = 18.sp,
                        color = if (index < order.size - 1) c.primary else c.ink3,
                        modifier = Modifier
                            .clickable(enabled = index < order.size - 1) {
                                val next = order.toMutableList()
                                val item = next.removeAt(index)
                                next.add(index + 1, item)
                                order = next
                            }
                            .padding(8.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
fun CatAddProductsSheet(store: AppStore, route: SheetRoute.CatAddProducts) {
    val c = U
    val s = store.state
    val cat = s.categories.firstOrNull { it.id == route.catId } ?: return
    var search by remember { mutableStateOf("") }
    val all = s.products
    val list = all.filter { it.name.contains(search, true) }
    var selected by remember { mutableStateOf(all.filter { it.cats.contains(cat.id) }.map { it.id }.toSet()) }
    UrbSheet(
        title = "Add items to ${cat.name}",
        sub = "${selected.size} selected",
        onClose = store::closeSheet,
        tall = true,
        footer = {
            Btn("Done", {
                val before = all.filter { it.cats.contains(cat.id) }.map { it.id }.toSet()
                val add = selected - before
                val remove = before - selected
                setCategoryMembership(store, cat.id, add, remove)
                store.closeSheet()
                if (add.isNotEmpty() || remove.isNotEmpty()) store.toast("${add.size} added · ${remove.size} removed")
            }, full = true, size = BtnSize.LG, icon = Icons.Filled.Check)
        }
    ) {
        SearchField(search, { search = it }, "Search your products")
        Spacer(Modifier.height(8.dp))
        NoteBox("Unticking only removes from ${cat.name}. Products are never deleted here.", icon = Icons.Filled.Info)
        Spacer(Modifier.height(8.dp))
        list.forEach { p ->
            val on = p.id in selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (on) c.primarySoft else c.surface)
                    .clickable { selected = if (on) selected - p.id else selected + p.id }
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(c.pastel(p.color)),
                    contentAlignment = Alignment.Center
                ) { ProductVisual(p.visual, 32.dp, p.name, ring = false) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1)
                    Text("${inr(p.pricePaise, currency = p.currency)}${unitSuffix(p.unit, p.customUnit)}", fontSize = 12.sp, color = c.ink3)
                }
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (on) c.primary else Color.Transparent)
                        .border(2.dp, if (on) c.primary else c.ink3, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (on) Icon(Icons.Filled.Check, null, tint = c.onPrimary, modifier = Modifier.size(15.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private fun setCategoryMembership(store: AppStore, catId: String, add: Set<String>, remove: Set<String>) {
    store.set { s ->
        s.copy(products = s.products.map { p ->
            when {
                p.id in add -> p.copy(cats = (p.cats + catId).distinct())
                p.id in remove -> p.copy(cats = p.cats.filter { it != catId })
                else -> p
            }
        }, activeCat = catId)
    }
}

@Composable
fun OverflowSheet(store: AppStore) {
    val s = store.state
    UrbSheet(title = s.store.name, sub = "Quick actions", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            if (s.barcode.enabled) RowItem("Scan barcode", icon = Icons.Filled.QrCodeScanner, onClick = {
                store.closeSheet(); store.openScanner("bill")
            }, showDivider = true)
            RowItem("Store details", icon = Icons.Filled.Storefront, onClick = {
                store.closeSheet(); store.openSettings("set-store")
            }, showDivider = true)
            RowItem("Theme & branding", icon = Icons.Filled.Palette, onClick = {
                store.closeSheet(); store.openSettings("set-appearance")
            }, showDivider = true)
            RowItem("Back up now", sub = s.lastBackup, icon = Icons.Filled.CloudUpload, onClick = {
                store.closeSheet(); store.openSettings("set-backup")
            }, showDivider = true)
            RowItem(
                if (s.theme == com.snsr.urbill.ui.ThemeMode.LIGHT) "Switch to dark theme" else "Switch to light theme",
                icon = Icons.Filled.Palette,
                onClick = { store.toggleTheme(); store.closeSheet() }
            )
        }
        Spacer(Modifier.height(10.dp))
        CardBox(pad = 0.dp) {
            RowItem(
                "Clear current bill",
                sub = if (s.cart.isEmpty()) "Bill is empty" else "${s.cart.size} items",
                icon = Icons.Outlined.DeleteSweep,
                danger = true,
                onClick = if (s.cart.isEmpty()) null else ({ store.openDialog(DialogRoute.ClearCart) })
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Dialogs                                                            */
/* ------------------------------------------------------------------ */

@Composable
fun ClearCartDialog(store: AppStore) {
    UrbDialog(
        title = "Clear current bill?",
        body = "All items in the current bill will be removed. Saved bills in History are not affected.",
        icon = Icons.Filled.Warning,
        tone = "danger",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Cancel", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Clear bill", {
                store.closeDialog()
                store.clearCart()
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun CatDeleteDialog(store: AppStore, catId: String) {
    val s = store.state
    val cat = s.categories.firstOrNull { it.id == catId } ?: return
    val count = s.products.count { it.cats.contains(cat.id) }
    UrbDialog(
        title = "Delete “${cat.name}”?",
        body = "Only the category is removed. Its $count products stay in All and any other categories.",
        icon = Icons.Filled.Delete,
        tone = "danger",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Cancel", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Delete category", {
                store.closeDialog(); store.closeSheet(); store.deleteCategory(cat.id)
            }, icon = Icons.Filled.Delete, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun CatRemoveDialog(store: AppStore, catId: String, productId: String) {
    val s = store.state
    val cat = s.categories.firstOrNull { it.id == catId } ?: return
    val product = s.products.firstOrNull { it.id == productId } ?: return
    UrbDialog(
        title = "Remove from ${cat.name}?",
        body = "${product.name} stays in your store and in All. It is only removed from this category.",
        icon = Icons.Filled.FolderOff,
        onDismiss = store::closeDialog,
        actions = {
            Btn("Keep", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Remove", {
                store.closeDialog(); store.closeSheet()
                store.removeFromCategory(cat.id, product.id)
            }, variant = BtnVariant.TONAL)
        }
    )
}
