package com.snsr.urbill.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.material.icons.outlined.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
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
import com.snsr.urbill.data.imageUrlProblem
import com.snsr.urbill.data.loadStoredImage
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/* ------------------------------------------------------------------ */
/* Items tab                                                          */
/* ------------------------------------------------------------------ */

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ItemsTab(store: AppStore) {
    val c = U
    val s = store.state
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    // Multi-selection is local to this tab. Ids are kept as one saveable string, so a rotation
    // keeps the selection and a deleted product is dropped automatically.
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selectedKey by rememberSaveable { mutableStateOf("") }
    val selectedIds = remember(selectedKey) { selectedKey.split("\n").filter { it.isNotBlank() }.toSet() }
    fun setSelected(ids: Set<String>) {
        selectedKey = ids.joinToString("\n")
        selecting = ids.isNotEmpty()
    }
    val all = s.products
    val hiddenCount = all.count { it.archived }
    val list = ItemsFilter.visible(all, filter, search)

    // The Hidden filter never becomes a dead end: after the last hidden product is unhidden, or
    // after its category is removed, the list returns to All so the owner always sees products.
    val categoryIds = s.categories.mapTo(hashSetOf()) { it.id }
    LaunchedEffect(filter, hiddenCount, s.categories.size) {
        val target = ItemsFilter.nextFilter(filter, hiddenCount, categoryIds)
        if (target != filter) filter = target
    }
    val productIdsKey = all.joinToString("\n") { it.id }
    LaunchedEffect(productIdsKey) {
        val alive = selectedIds.filter { id -> all.any { it.id == id } }.toSet()
        if (alive != selectedIds) setSelected(alive)
    }
    LaunchedEffect(Unit) { store.offerHideTutorial() }
    BackHandler(enabled = selecting) { setSelected(emptySet()) }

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
                if (selecting && selectedIds.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconBtn(Icons.Filled.Close, "Clear selection", { setSelected(emptySet()) }, size = 40.dp)
                        Text(
                            "${selectedIds.size} selected",
                            fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink
                        )
                        Spacer(Modifier.weight(1f))
                        val allVisibleSelected = list.isNotEmpty() && list.all { it.id in selectedIds }
                        Btn(
                            if (allVisibleSelected) "Clear all" else "Select all",
                            { setSelected(if (allVisibleSelected) emptySet() else list.mapTo(hashSetOf()) { it.id }) },
                            variant = BtnVariant.TEXT, size = BtnSize.SM, enabled = list.isNotEmpty()
                        )
                    }
                    val targets = all.filter { it.id in selectedIds }
                    val hidable = targets.count { !it.archived }
                    val unhidable = targets.count { it.archived }
                    ChipFlow(modifier = Modifier.padding(horizontal = 12.dp), spacing = 6.dp) {
                        Btn(
                            "${tr("Hide")} ($hidable)",
                            {
                                val ids = selectedIds
                                if (store.setProductsHidden(ids, true) > 0) setSelected(emptySet())
                            },
                            variant = BtnVariant.TONAL, icon = Icons.Filled.VisibilityOff, enabled = hidable > 0
                        )
                        Btn(
                            "${tr("Unhide")} ($unhidable)",
                            {
                                val ids = selectedIds
                                if (store.setProductsHidden(ids, false) > 0) setSelected(emptySet())
                            },
                            variant = BtnVariant.TONAL, icon = Icons.Filled.Visibility, enabled = unhidable > 0
                        )
                        Btn(
                            "${tr("Delete")} (${targets.size})",
                            { store.openDialog(DialogRoute.ProductsDelete(targets.map { it.id })) },
                            variant = BtnVariant.DANGER, icon = Icons.Filled.Delete
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                } else {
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
                            if (hiddenCount > 0) {
                                ChoiceChip(
                                    "${tr("Hidden")} ($hiddenCount)", filter == "hidden",
                                    modifier = Modifier.tutorialAnchor("items.hidden"),
                                    icon = Icons.Filled.VisibilityOff
                                ) { filter = "hidden" }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
                if (list.isEmpty()) {
                    val searching = search.isNotBlank()
                    when (ItemsFilter.emptyState(filter, searching)) {
                        "search" -> EmptyState(
                            icon = Icons.Outlined.Search,
                            title = "No matches",
                            body = if (filter == "hidden") "No hidden product called “$search”." else "Nothing called “$search”.",
                            action = { Btn("Clear search", { search = "" }, variant = BtnVariant.TONAL) }
                        )
                        "hidden" -> EmptyState(
                            icon = Icons.Filled.VisibilityOff,
                            title = "No hidden products",
                            body = "Tap ⋮ on a product and choose Hide to keep it out of Billing."
                        )
                        "category" -> EmptyState(
                            icon = Icons.Outlined.Inventory2,
                            title = "No products in this category",
                            body = "Add a product or choose another category.",
                            action = { Btn("Add Item", { store.push(Route.Editor(name = search)) }, icon = Icons.Filled.Add) }
                        )
                        else -> EmptyState(
                            icon = Icons.Outlined.Inventory2,
                            title = "No products yet",
                            body = "Add a product to start billing.",
                            action = { Btn("Add Item", { store.push(Route.Editor()) }, icon = Icons.Filled.Add) }
                        )
                    }
                }
                list.forEachIndexed { index, p ->
                    val isSelected = p.id in selectedIds
                    Box(
                        Modifier
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .then(if (index == 0) Modifier.tutorialAnchor("items.first") else Modifier)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (isSelected) c.primarySoft else c.surface)
                                .then(if (isSelected) Modifier.border(1.5.dp, c.primary, RoundedCornerShape(24.dp)) else Modifier)
                                .combinedClickable(
                                    onClick = {
                                        if (selecting) {
                                            setSelected(if (isSelected) selectedIds - p.id else selectedIds + p.id)
                                        } else {
                                            store.push(Route.Editor(p.id))
                                        }
                                    },
                                    onLongClick = {
                                        if (selecting) {
                                            setSelected(if (isSelected) selectedIds - p.id else selectedIds + p.id)
                                        } else {
                                            setSelected(selectedIds + p.id)
                                        }
                                    }
                                )
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(VisualSizing.ITEMS_BOX_DP.dp).clip(CircleShape).background(c.pastel(p.color)),
                                contentAlignment = Alignment.Center
                            ) { ProductVisual(p.visual, VisualSizing.ITEMS_ART_DP.dp, p.name, ring = false) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (p.id in s.demoProducts) {
                                        Spacer(Modifier.width(5.dp))
                                        TagChip("Demo", "amber")
                                    }
                                    if (p.archived) {
                                        Spacer(Modifier.width(5.dp))
                                        TagChip("Hidden", "amber", icon = Icons.Filled.VisibilityOff)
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
                            if (selecting) {
                                Box(
                                    Modifier.size(26.dp).clip(CircleShape)
                                        .background(if (isSelected) c.primary else c.surface2)
                                        .border(1.5.dp, if (isSelected) c.primary else c.line, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = c.onPrimary, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                IconBtn(Icons.Filled.MoreVert, "Item actions", { store.openSheet(SheetRoute.ItemMenu(p.id)) }, size = 34.dp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Center) {
                    Text(tr("Tap a product to edit. Long press to select and hide, unhide or delete."),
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

/**
 * Tappable emoji tiles. It wraps, so a long library never hides options off the right edge.
 */
@Composable
private fun EmojiMarkGrid(emojis: List<String>, selected: String, onPick: (String) -> Unit) {
    val c = U
    ChipFlow(spacing = 6.dp) {
        emojis.forEach { emoji ->
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .background(if (selected == emoji) c.primarySoft else c.surface2)
                    .border(if (selected == emoji) 1.5.dp else 0.dp, if (selected == emoji) c.primary else Color.Transparent, CircleShape)
                    .clickable { onPick(emoji) },
                contentAlignment = Alignment.Center
            ) { Text(emoji, fontSize = 19.sp, maxLines = 1) }
        }
    }
}

@Composable
fun ProductEditorScreen(store: AppStore) {
    store.editor?.EditorForm(store)
}

@Composable
private fun ProductEditorSession.EditorForm(store: AppStore) {
    val session = this
    val c = U
    val s = store.state
    val picker = rememberPicturePicker(store) { store.pickProductPhoto(session, it) }

    fun chooseEmoji(emoji: String) {
        chooseMark(Visual("emoji", emoji))
        store.set { st ->
            st.copy(recentEmojis = (listOf(emoji) + st.recentEmojis.filter { it != emoji }).take(18))
        }
    }

    val billingPreview = draft.copy(
        name = name.ifBlank { "New product" },
        pricePaise = Money.parse(price, currency = draft.currency) ?: 0L,
        unit = draft.unit,
        customUnit = customUnit.ifBlank { null },
        color = hex.takeIf(::isHexColor) ?: draft.color
    )

    ScreenScaffold(
        title = if (isNew) "New product" else "Edit product",
        sub = if (isNew) "Add an item to your catalogue" else "${draft.name} · ${draft.currency.code}",
        onBack = store::pop,
        scrollState = scroll,
        actions = {
            if (!isNew) IconBtn(Icons.Filled.Delete, "Delete product", { showDelete = true }, tone = "danger", size = 48.dp)
        },
        footer = {
            Btn(
                if (isNew) "Save product" else "Save changes",
                { store.saveEditor(session) },
                icon = Icons.Filled.Check,
                enabled = !picking && !store.saving,
                full = true,
                size = BtnSize.LG
            )
        }
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            SectionLabel("Billing preview")
            Box(Modifier.padding(horizontal = 4.dp)) {
                ProductPill(billingPreview, selected = true, onClick = {})
            }
            Spacer(Modifier.height(12.dp))

            Field("Product name", name, { rename(it) }, placeholder = "e.g. Chicken")
            Spacer(Modifier.height(10.dp))

            CardBox {
                Text(tr("Sell By"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                Spacer(Modifier.height(8.dp))
                // Two balanced rows of three, not five chips plus a lone Custom. Equal widths keep
                // the group buttons aligned with the unit chips and the price fields below.
                UNIT_GROUPS.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { pair ->
                            val label = pair.first
                            ChoiceChip(
                                label,
                                group == label,
                                modifier = Modifier.weight(1f)
                            ) {
                                val firstUnit = pair.second.first()
                                patch { it.copy(unit = firstUnit) }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(6.dp))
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
            val knownCats = s.categories.filter { it.id != "all" }
            if (knownCats.isEmpty()) {
                // Compact: no empty chip row and no blank card. A product with no category already
                // belongs to All, so nothing is missing and no workflow is invented here.
                Text(
                    tr("No categories yet. Every product is in All."),
                    fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3
                )
            } else {
                ChipFlow {
                    knownCats.forEach { cat ->
                        ChoiceChip(cat.name, draft.cats.contains(cat.id)) {
                            patch { p -> p.copy(cats = if (p.cats.contains(cat.id)) p.cats - cat.id else p.cats + cat.id) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            SectionLabel("Photo or mark")
            MarkSelector(store, picker)
            Spacer(Modifier.height(10.dp))
            when (markMode) {
                "photo" -> Unit
                "text" -> {
                    Field(
                        "Text mark",
                        markText,
                        { value ->
                            val clean = fitGraphemes(value, 4)
                            markText = clean
                            if (clean.isNotBlank()) {
                                chooseMark(Visual("text", clean))
                            }
                        },
                        placeholder = "AB",
                        maxChars = 12,
                        hint = "Up to 4 letters, numbers or symbols. The preview above updates at once."
                    )
                }

                else -> {
                    val selectedEmoji = draft.visual.value.takeIf { draft.visual.kind == "emoji" } ?: ""
                    val suggestions = suggestEmojis(name)
                    Text(tr("For this name"), fontFamily = Inter, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.ink2)
                    Spacer(Modifier.height(4.dp))
                    if (suggestions.isEmpty()) {
                        // No emoji matches the name. The product's own initials are offered instead
                        // of an unrelated mark, and the full library is one tap away.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChoiceChip(initialsMark(name), draft.visual.kind == "text") {
                                chooseMark(Visual("text", initialsMark(name)))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr("No emoji for that word. Type or paste one below."),
                                fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3
                            )
                        }
                    } else {
                        EmojiMarkGrid(suggestions, selectedEmoji) { chooseEmoji(it) }
                    }
                    if (s.recentEmojis.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Recent"), fontFamily = Inter, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.ink2)
                        Spacer(Modifier.height(4.dp))
                        EmojiMarkGrid(s.recentEmojis, selectedEmoji) { chooseEmoji(it) }
                    }
                    Spacer(Modifier.height(8.dp))
                    ChoiceChip(
                        if (showLibrary) "Hide emoji library" else "Browse all emoji",
                        showLibrary
                    ) { showLibrary = !showLibrary }
                    if (showLibrary) {
                        Spacer(Modifier.height(8.dp))
                        Field(
                            "Search emoji",
                            emojiQuery,
                            { emojiQuery = it },
                            placeholder = "milk, book, moon, parking…"
                        )
                        Spacer(Modifier.height(6.dp))
                        ChipFlow {
                            ChoiceChip("All", emojiGroup == "All") { emojiGroup = "All" }
                            EMOJI_GROUPS.forEach { g ->
                                ChoiceChip(g.name, emojiGroup == g.name) { emojiGroup = g.name }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        val results = searchEmojis(emojiQuery, emojiGroup, 120)
                        if (results.isEmpty()) {
                            Text(
                                tr("No emoji for that word. Type or paste one below."),
                                fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3
                            )
                        } else {
                            EmojiMarkGrid(results, selectedEmoji) { chooseEmoji(it) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Field(
                        "Type or paste an emoji",
                        emojiInput,
                        { value ->
                            val clean = fitGraphemes(value, 4)
                            emojiInput = clean
                            if (clean.isNotBlank() && isEmojiMark(clean)) chooseEmoji(clean)
                        },
                        placeholder = "😊",
                        hint = "Use the phone keyboard or paste. Joined emoji are accepted."
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(tr("Colour"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
            Spacer(Modifier.height(6.dp))
            ChipFlow {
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
                    if (store.deleteProducts(setOf(draft.id)) == 1) store.pop()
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

@Composable
private fun ProductEditorSession.MarkSelector(store: AppStore, pick: () -> Unit) {
    val session = this
    val c = U
    val isPhoto = markMode == "photo"
    val current = photo
    val showingMark = markMode == draft.visual.kind
    val heading = when (markMode) {
        "photo" -> "Product photo"
        "emoji" -> "Emoji mark"
        else -> "Text mark"
    }
    val hint = when (markMode) {
        "photo" -> if (current == null) "Add a picture of your product" else "Cropped square and kept in app storage"
        "emoji" -> "From the library, the keyboard or a paste"
        else -> "Short letters, numbers or symbols"
    }
    CardBox(pad = 12.dp) {
        ChipFlow {
            ChoiceChip("Photo", isPhoto, icon = Icons.Filled.Image) { markMode = "photo" }
            ChoiceChip("Emoji", markMode == "emoji", icon = Icons.Filled.SentimentSatisfiedAlt) { markMode = "emoji" }
            ChoiceChip("Text", markMode == "text", icon = Icons.Filled.Title) { markMode = "text" }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(90.dp).clip(RoundedCornerShape(16.dp)).background(c.surface2),
                contentAlignment = Alignment.Center) {
                val ready = preview
                when {
                    isPhoto && current != null && ready != null ->
                        Image(ready.asImageBitmap(), tr("Product photo"), Modifier.fillMaxSize())
                    isPhoto && current != null -> StoredImageCover(current, Modifier.fillMaxSize())
                    showingMark -> ProductVisual(draft.visual, 80.dp, name, ring = false)
                    else -> Icon(when (markMode) {
                        "photo" -> Icons.Outlined.Image
                        "emoji" -> Icons.Filled.SentimentSatisfiedAlt
                        else -> Icons.Filled.Title
                    }, null, Modifier.size(40.dp), tint = c.primary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tr(heading), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Spacer(Modifier.height(4.dp))
                Text(tr(hint), fontSize = 13.sp, lineHeight = 18.sp, color = c.ink2)
            }
        }
        if (isPhoto) {
            Spacer(Modifier.height(14.dp))
            Btn(if (picking) "Adding…" else if (current == null) "Pick photo" else "Replace photo",
                pick, full = true, icon = Icons.Filled.AddPhotoAlternate, enabled = !picking)
            Spacer(Modifier.height(8.dp))
            ActionPair({
                Btn("More pictures", { store.push(Route.Gallery) }, variant = BtnVariant.OUTLINE,
                    full = true, icon = Icons.Filled.PhotoLibrary, enabled = !picking)
            }, {
                Btn("Image URL", { store.openSheet(SheetRoute.ImageUrl(draft.id)) }, variant = BtnVariant.OUTLINE,
                    full = true, icon = Icons.Filled.Link, enabled = !picking)
            })
            if (current != null) {
                Spacer(Modifier.height(8.dp))
                ActionPair({
                    Btn("Crop", { store.openProductCrop(session, current) }, variant = BtnVariant.TONAL,
                        full = true, icon = Icons.Filled.Crop, enabled = !picking)
                }, {
                    Btn("Remove photo", { chooseMark(Visual("none", "")) }, variant = BtnVariant.DANGER_TONAL,
                        full = true, icon = Icons.Filled.Delete, enabled = !picking)
                })
            }
        } else if (showingMark) {
            Spacer(Modifier.height(8.dp))
            Btn("Remove mark", {
                if (markMode == "text") markText = "" else emojiInput = ""
                chooseMark(Visual("none", ""))
            }, full = true, variant = BtnVariant.TEXT, icon = Icons.Filled.Delete)
        }
    }
}

@Composable
fun GalleryScreen(store: AppStore) {
    val c = U
    val context = LocalContext.current
    val session = store.editor ?: return
    var names by remember(session) { mutableStateOf(emptyList<String>()) }
    val busy = session.picking
    val current = session.photo
    val pick = rememberPicturePicker(store) { store.pickProductPhoto(session, it) }
    LaunchedEffect(session) {
        names = withContext(Dispatchers.IO) {
            storedProductImages(context).filterNot { it.startsWith(session.filePrefix) }
        }
    }

    ScreenScaffold(title = "Pictures", sub = "Photos kept on this phone", onBack = store::pop) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Btn(
                if (busy) "Adding…" else "Pick from gallery",
                {
                    if (!busy) pick()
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
                                        store.openProductCrop(session, name)
                                    }
                                    .padding(8.dp)
                            ) {
                                StoredImage(name, 132.dp, 12.dp, Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    tr(if (picked) "In use" else "Use this picture"),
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
    val session = store.editor ?: return
    val crop = session.crop ?: return
    crop.CropBody(store, session)
}

@Composable
private fun ProductCrop.CropBody(store: AppStore, session: ProductEditorSession) {
    val c = U
    val context = LocalContext.current
    val crop = this
    var bitmap by remember(crop) { mutableStateOf<ImageBitmap?>(null) }
    var loaded by remember(crop) { mutableStateOf(false) }
    LaunchedEffect(crop) {
        bitmap = withContext(Dispatchers.IO) { loadStoredImage(context, source, 1600)?.asImageBitmap() }
        loaded = true
    }

    fun clampFor(rot: Float, z: Float, ox: Float, oy: Float): Pair<Float, Float> {
        val img = bitmap ?: return ox to oy
        val clamped = SquareCrop.clampPan(img.width.toFloat(), img.height.toFloat(), rot, 1f, z, ox, oy)
        return clamped[0] to clamped[1]
    }

    fun rotateTo(value: Float) {
        val next = SquareCrop.normalizeRotation(value)
        rotation = next
        val (cx, cy) = clampFor(next, zoom, offX, offY)
        offX = cx
        offY = cy
    }

    fun reset() {
        rotation = 0f
        zoom = 1f
        offX = 0f
        offY = 0f
    }

    ScreenScaffold(
        title = "Crop picture",
        onBack = store::pop,
        footer = {
            ActionPair({
                Btn("Cancel", store::pop, variant = BtnVariant.OUTLINE, full = true, icon = Icons.Filled.Close)
            }, {
                Btn(if (busy) "Saving…" else "Done", { store.finishProductCrop(session, crop) },
                    full = true, icon = Icons.Filled.Check, enabled = !busy && bitmap != null)
            })
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            val image = bitmap
            if (loaded && image == null) {
                NoteBox("Could not read that picture", tone = "amber")
                return@Column
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color(0xFF1E1E1E)),
                contentAlignment = Alignment.Center
            ) {
                if (image == null) {
                    Text(
                        tr("Loading picture…"),
                        fontFamily = Inter, fontSize = 13.sp, color = Color.White
                    )
                } else {
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .pointerInput(image, busy) {
                                if (busy) return@pointerInput
                                detectTransformGestures { centroid, pan, gestureZoom, gestureRotate ->
                                    val w = image.width.toFloat()
                                    val h = image.height.toFloat()
                                    val viewSize = minOf(size.width, size.height).toFloat().coerceAtLeast(1f)
                                    val centerX = size.width / 2f
                                    val centerY = size.height / 2f
                                    val oldZoom = zoom
                                    val nextRotation = SquareCrop.normalizeRotation(rotation + gestureRotate)
                                    val nextZoom = SquareCrop.zoomOf(zoom * gestureZoom)
                                    val oldScale = SquareCrop.totalScale(w, h, rotation, viewSize, oldZoom)
                                    val newScale = SquareCrop.totalScale(w, h, nextRotation, viewSize, nextZoom)
                                    val factor = if (oldScale > 0f) newScale / oldScale else 1f
                                    // Keep the image point under the pinch centre fixed while zooming,
                                    // then apply pan and clamp so no blank edge enters the square.
                                    val relX = centroid.x - centerX
                                    val relY = centroid.y - centerY
                                    val curX = offX * viewSize
                                    val curY = offY * viewSize
                                    val radians = Math.toRadians(gestureRotate.toDouble())
                                    val cos = kotlin.math.cos(radians).toFloat()
                                    val sin = kotlin.math.sin(radians).toFloat()
                                    val dx = (relX - curX) * factor
                                    val dy = (relY - curY) * factor
                                    val rawX = relX - dx * cos + dy * sin + pan.x
                                    val rawY = relY - dx * sin - dy * cos + pan.y
                                    val clamped = SquareCrop.clampPan(w, h, nextRotation, viewSize, nextZoom, rawX, rawY)
                                    rotation = nextRotation
                                    zoom = nextZoom
                                    offX = clamped[0] / viewSize
                                    offY = clamped[1] / viewSize
                                }
                            }
                    ) {
                        val w = image.width.toFloat()
                        val h = image.height.toFloat()
                        val side = minOf(size.width, size.height)
                        val scale = SquareCrop.totalScale(w, h, rotation, side, zoom)
                        clipRect(0f, 0f, size.width, size.height) {
                            withTransform({
                                translate(size.width / 2f + offX * side, size.height / 2f + offY * side)
                                rotate(rotation, pivot = Offset.Zero)
                                scale(scale, scale, pivot = Offset.Zero)
                            }) {
                                drawImage(image, topLeft = Offset(-w / 2f, -h / 2f))
                            }
                        }
                        drawRect(
                            color = Color.White.copy(alpha = 0.9f),
                            topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f),
                            size = androidx.compose.ui.geometry.Size(side, side),
                            style = Stroke(width = 2f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconBtn(Icons.Filled.RotateLeft, "Rotate left", { if (!busy) rotateTo(rotation - 90f) },
                    size = 48.dp, tone = "soft")
                IconBtn(Icons.Filled.RestartAlt, "Reset", { if (!busy) reset() }, size = 48.dp, tone = "soft")
                IconBtn(Icons.Filled.RotateRight, "Rotate right", { if (!busy) rotateTo(rotation + 90f) },
                    size = 48.dp, tone = "soft")
            }
            Spacer(Modifier.height(8.dp))
            Text("${kotlin.math.round(rotation).toInt()}°  ·  ${kotlin.math.round(zoom * 100).toInt()}%  ·  " +
                tr("Drag to move, pinch to zoom"), fontSize = 13.sp, color = c.ink2)
            androidx.compose.material3.Slider(
                value = rotation,
                onValueChange = { rotateTo(it) },
                valueRange = 0f..360f,
                enabled = image != null && !busy
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
fun ImageMoreSheet(store: AppStore, productId: String) {
    val session = store.editor?.takeIf { it.draft.id == productId } ?: return
    val picker = rememberPicturePicker(store) { store.pickProductPhoto(session, it) }
    UrbSheet(title = "Product photo", onClose = store::closeSheet) { session.MarkSelector(store, picker) }
}

@Composable
fun ImageUrlSheet(store: AppStore, productId: String) {
    val session = store.editor?.takeIf { it.draft.id == productId } ?: return
    val busy = session.picking
    val context = LocalContext.current
    fun start() {
        session.imageError = imageUrlProblem(session.imageUrl)
        if (session.imageError == null) store.downloadProductPhoto(session)
    }

    UrbSheet(
        title = "Image URL",

        onClose = store::closeSheet,
        footer = {
            Btn(
                if (busy) "Downloading…" else "Use image",
                { start() },
                full = true,
                size = BtnSize.LG,
                enabled = session.imageUrl.isNotBlank() && !busy,
                icon = Icons.Filled.Download
            )
        }
    ) {
        Field("Image URL", session.imageUrl, { session.imageUrl = it; session.imageError = null },
            placeholder = "https://", enabled = !busy)
        Spacer(Modifier.height(10.dp))
        session.imageError?.let {
            NoteBox(it, tone = "amber")
            Spacer(Modifier.height(10.dp))
        }
        NoteBox("Paste an HTTPS image link. The photo stays available offline.")
        Spacer(Modifier.height(12.dp))
        Field("Search images", session.imageQuery, { session.imageQuery = it })
        Spacer(Modifier.height(8.dp))
        Btn("Search in browser", {
            val target = android.net.Uri.parse("https://www.google.com/search").buildUpon()
                .appendQueryParameter("tbm", "isch").appendQueryParameter("q", session.imageQuery.trim()).build()
            try {
                context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, target))
            } catch (_: android.content.ActivityNotFoundException) {
                session.imageError = "No browser available"
            } catch (_: SecurityException) {
                session.imageError = "No browser available"
            }
        }, full = true, enabled = !busy && session.imageQuery.isNotBlank(),
            icon = Icons.Outlined.Search, variant = BtnVariant.OUTLINE)
        Spacer(Modifier.height(10.dp))
    }
}
/* ------------------------------------------------------------------ */
/* Item sheet and dialogs                                             */
/* ------------------------------------------------------------------ */

@Composable
fun ItemMenuSheet(store: AppStore, productId: String) {
    val p = store.state.products.firstOrNull { it.id == productId } ?: return
    LaunchedEffect(productId) { store.noteTutorialAction("items.first") }
    UrbSheet(title = p.name, sub = "${inr(p.pricePaise, currency = p.currency)}${unitSuffix(p.unit, p.customUnit)}", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            RowItem("Edit product", icon = Icons.Filled.Edit, onClick = { store.closeSheet(); store.push(Route.Editor(p.id)) }, showDivider = true)
            RowItem("Duplicate", icon = Icons.Filled.ContentCopy, onClick = { store.closeSheet(); store.duplicateProduct(p) }, showDivider = true)
            // "Manage image" is gone: every photo, emoji and text option is in Edit product now.
            RowItem(
                if (p.archived) "Unhide product" else "Hide product",
                sub = if (p.archived) "Return to the billing catalogue" else "Hide from billing, keep in old bills and Items",
                icon = if (p.archived) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                onClick = {
                    store.closeSheet()
                    store.setProductHidden(p.id, !p.archived)
                },
                showDivider = true,
                modifier = Modifier.tutorialAnchor("items.menu.hide")
            )
            RowItem("Delete product", icon = Icons.Filled.Delete, danger = true, onClick = { store.openDialog(DialogRoute.ProductDelete(p.id)) })
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** Confirms a bulk delete of selected products. Old bills keep their line snapshots. */
@Composable
fun ProductsDeleteDialog(store: AppStore, ids: List<String>) {
    val s = store.state
    val names = s.products.filter { it.id in ids }.map { it.name }
    val inCart = s.cart.any { it.productId in ids }
    UrbDialog(
        title = if (names.size == 1) "Delete ${names.first()}?" else "Delete ${names.size} products?",
        body = if (inCart) "Some of these products are on the open bill. Remove them from the bill first, then delete."
        else "Old bills keep their lines. The products leave Items and Billing.",
        icon = Icons.Filled.Delete,
        tone = "danger",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Keep", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Delete", {
                store.deleteProducts(ids.toSet())
                store.closeDialog()
            }, variant = BtnVariant.DANGER, enabled = !inCart)
        }
    )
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


