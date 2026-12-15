package com.snsr.urbill.state

import android.graphics.Bitmap
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.snsr.urbill.data.productEditPrefix
import com.snsr.urbill.model.*
import java.util.UUID

internal val UNIT_GROUPS = listOf(
    "Item" to listOf(SellUnit.PC, SellUnit.PACKET, SellUnit.BOX, SellUnit.DOZEN, SellUnit.PAIR),
    "Weight" to listOf(SellUnit.KG, SellUnit.G, SellUnit.MG),
    "Volume" to listOf(SellUnit.L, SellUnit.ML),
    "Length" to listOf(SellUnit.M, SellUnit.CM, SellUnit.FT),
    "Time" to listOf(SellUnit.MINUTE, SellUnit.HOUR, SellUnit.DAY),
    "Custom" to listOf(SellUnit.CUSTOM, SellUnit.OPEN)
)

/** One visit to Add/Edit. Only the final validated Product belongs in the catalogue. */
class ProductEditorSession internal constructor(val route: Route.Editor, state: AppState) {
    val id = UUID.randomUUID().toString()
    val filePrefix = productEditPrefix(id)
    val scroll = ScrollState(0)
    val original = state.products.firstOrNull { it.id == route.productId }
    val isNew = original == null
    var draft by mutableStateOf(original ?: Product(
        id = "p-$id", name = route.name, currency = state.currency, pricePaise = 0L,
        visual = suggestedMark(route.name),
        cats = listOfNotNull(state.activeCat.takeUnless { it == "all" }),
        barcodes = listOfNotNull(route.barcode)
    ))
        private set

    // Keep the text exactly as typed, including partial decimals and leading zeroes.
    var name by mutableStateOf(draft.name)
    var price by mutableStateOf(Moneys.text(draft.pricePaise, draft.currency))
    var mrp by mutableStateOf(draft.mrpPaise?.let { Moneys.text(it, draft.currency) } ?: "")
    var cost by mutableStateOf(draft.costPaise?.let { Moneys.text(it, draft.currency) } ?: "")
    var customUnit by mutableStateOf(draft.customUnit ?: "")
    val group get() = UNIT_GROUPS.first { draft.unit in it.second }.first
    var hex by mutableStateOf(if (draft.color.startsWith("#")) draft.color else "")
    var special by mutableStateOf(draft.specialPricing)
    var rules by mutableStateOf(draft.rules)
    var barcodeInput by mutableStateOf("")
    var dupCode by mutableStateOf<String?>(null)
    var showDelete by mutableStateOf(false)
    var newRuleQty by mutableStateOf("")
    var newRulePrice by mutableStateOf("")
    var trackStock by mutableStateOf(draft.trackStock)
    var stockStr by mutableStateOf(Qty.text(draft.stockMilli))
    var lowStr by mutableStateOf(draft.lowStockMilli?.let(Qty::text) ?: "")
    var advancedColor by mutableStateOf(false)
    var markChosen by mutableStateOf(!isNew)
    var markMode by mutableStateOf(when (draft.visual.kind) {
        "image", "none" -> "photo"
        "text" -> "text"
        else -> "emoji"
    })
    var markText by mutableStateOf(draft.visual.takeIf { it.kind == "text" }?.value.orEmpty())
    var emojiQuery by mutableStateOf("")
    var emojiGroup by mutableStateOf("All")
    var emojiInput by mutableStateOf("")
    var showLibrary by mutableStateOf(false)
    var imageUrl by mutableStateOf("")
    var imageQuery by mutableStateOf("")
    var imageError by mutableStateOf<String?>(null)
    var imageRequest by mutableStateOf<Any?>(null)
    internal var committingPhoto: String? = null
    var crop by mutableStateOf<ProductCrop?>(null)
    var preview by mutableStateOf<Bitmap?>(null)
        private set
    val photo get() = draft.visual.takeIf { it.kind == "image" }?.value
    val picking get() = imageRequest != null

    fun patch(block: (Product) -> Product) { draft = block(draft) }

    fun rename(value: String) {
        name = value
        if (!markChosen) {
            val suggestion = suggestedMark(value)
            if (markMode == draft.visual.kind) markMode = suggestion.kind
            markText = suggestion.value.takeIf { suggestion.kind == "text" }.orEmpty()
            patch { it.copy(visual = suggestion) }
        }
    }

    fun chooseMark(visual: Visual, bitmap: Bitmap? = null) {
        markChosen = true
        preview = bitmap
        when (visual.kind) {
            "image" -> markMode = "photo"
            "emoji" -> markMode = "emoji"
            "text" -> {
                markMode = "text"
                markText = visual.value
            }
        }
        patch { it.copy(visual = visual) }
    }

    fun product(onError: (String) -> Unit): Product? {
        fun invalid(msg: String): Product? { onError(msg); return null }
        val currency = draft.currency
        val finalPrice = Money.parse(if (draft.unit == SellUnit.OPEN && price.isBlank()) "0" else price, currency = currency)
        val stock = Qty.stock(stockStr)
        val low = Qty.parse(lowStr)
        if (name.isBlank()) return invalid("Enter a product name")
        if (finalPrice == null || (finalPrice == 0L && draft.unit != SellUnit.OPEN) ||
            listOf(mrp, cost).any { it.isNotBlank() && Money.parse(it, currency = currency) == null })
            return invalid("Check prices")
        if (stock == null || (lowStr.isNotBlank() && low == null)) return invalid("Check stock")
        return draft.copy(
            name = name.trim(), pricePaise = finalPrice,
            customUnit = if (draft.unit == SellUnit.CUSTOM) customUnit.ifBlank { "unit" } else null,
            mrpPaise = Money.parse(mrp, currency = currency), costPaise = Money.parse(cost, currency = currency),
            color = hex.takeIf(::isHexColor) ?: draft.color, specialPricing = special,
            rules = if (special) rules else emptyList(), trackStock = trackStock,
            stockMilli = stock, lowStockMilli = low
        )
    }
}

private fun suggestedMark(name: String) = suggestEmojis(name).firstOrNull()
    ?.let { Visual("emoji", it) } ?: Visual("text", initialsMark(name))

/** Pan is a fraction of the viewport, so it survives rotation and density changes. */
class ProductCrop(val source: String) {
    var rotation by mutableStateOf(0f)
    var zoom by mutableStateOf(1f)
    var offX by mutableStateOf(0f)
    var offY by mutableStateOf(0f)
    var busy by mutableStateOf(false)
}
