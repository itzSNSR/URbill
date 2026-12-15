package com.snsr.urbill.model

import kotlinx.serialization.Serializable

/**
 * Announcements are plain data published by the owner in
 * `assets/notifications/announcements.json`. They are read from the bundled file, so the
 * app never needs a server: a new build can carry new announcements.
 *
 * [minVersionCode] hides an announcement from builds newer than the one that shipped it.
 */
@Serializable
data class Announcement(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val publishedAt: Long = 0L,
    val level: String = "info",
    val link: String? = null,
    val minVersionCode: Int = 0
)

/**
 * One coach-mark step. [anchor] is a stable key registered by a screen through
 * `Modifier.tutorialAnchor("billing.search")`; the overlay spotlights that rectangle and
 * moves on only after the matching action is verified.
 */
data class TutorialStep(
    val anchor: String = "",
    val title: String = "",
    val body: String = "",
    val tab: String? = null,
    /** `next` waits for the Continue button, `action` waits for the highlighted control. */
    val advance: String = "next"
)

data class Tutorial(
    val id: String,
    val title: String,
    val subtitle: String,
    val steps: List<TutorialStep>
)

/**
 * Built-in interactive tours. Archive is taught through the three-dot menu, never a swipe.
 */
val TUTORIALS: List<Tutorial> = listOf(
    Tutorial(
        id = "billing",
        title = "Bill an item",
        subtitle = "Tap a product, adjust the quantity, then go to checkout.",
        steps = listOf(
            TutorialStep(
                anchor = "billing.grid",
                title = "Pick a product",
                body = "Tap any tile to add one. Tap again to add another.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "billing.cartbar",
                title = "Your bill",
                body = "The bar at the bottom shows the item count and the running total.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "billing.cartbar",
                title = "Open the cart",
                body = "Tap the bar to review the bill, add a discount and take payment.",
                tab = "billing",
                advance = "action"
            )
        )
    ),
    Tutorial(
        id = "quantity",
        title = "Quantity and price",
        subtitle = "Weighted items, price edits and custom amounts.",
        steps = listOf(
            TutorialStep(
                anchor = "billing.grid",
                title = "Long press a tile",
                body = "Long press to open the quantity sheet for that product.",
                tab = "billing",
                advance = "action"
            ),
            TutorialStep(
                anchor = "qty.value",
                title = "Exact quantity",
                body = "Type the weight for kg or litre items. The line amount updates as you type.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "qty.price",
                title = "Change the rate",
                body = "Edit the rate for this bill only. The saved product price stays unchanged.",
                tab = "billing"
            )
        )
    ),
    Tutorial(
        id = "checkout",
        title = "Checkout and payment",
        subtitle = "Discounts, charges and how a bill is marked paid.",
        steps = listOf(
            TutorialStep(
                anchor = "cart.discount",
                title = "Discount",
                body = "A percentage or a fixed amount. Discount is off for every new bill.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "cart.total",
                title = "Total",
                body = "Taxes and additional charges are added here, each on the discounted subtotal.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "checkout.methods",
                title = "Payment method",
                body = "Choose cash, UPI, card or credit. Credit keeps the balance outstanding.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "checkout.complete",
                title = "Complete the bill",
                body = "The bill is saved with a number that never repeats. Practice bills stay separate.",
                tab = "billing",
                advance = "action"
            )
        )
    ),
    Tutorial(
        id = "receipt",
        title = "Receipt and printing",
        subtitle = "Review, print and share a finished bill.",
        steps = listOf(
            TutorialStep(
                anchor = "complete.receipt",
                title = "Open the receipt",
                body = "Every finished bill has a receipt. The paper stays white in every theme.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "receipt.actions",
                title = "Print or share",
                body = "Print through the Android print service, or share a PDF copy.",
                tab = "billing"
            )
        )
    ),
    Tutorial(
        id = "history",
        title = "History and archive",
        subtitle = "Find a bill, fix a payment and archive safely.",
        steps = listOf(
            TutorialStep(
                anchor = "nav.history",
                title = "Open History",
                body = "Today, older bills and every payment live here.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "history.row",
                title = "Open a bill",
                body = "Tap a row to see the items, the payments and the balance.",
                tab = "history"
            ),
            TutorialStep(
                anchor = "history.rowmenu",
                title = "The three-dot menu",
                body = "Archive lives in the three-dot menu on each row. There is no swipe gesture.",
                tab = "history"
            ),
            TutorialStep(
                anchor = "history.tabs",
                title = "Archived bills",
                body = "Archived bills keep their number, stock and money. Unarchive or delete them from Archived.",
                tab = "history"
            )
        )
    ),
    Tutorial(
        id = "items",
        title = "Products and stock",
        subtitle = "Add products, categories and see stock information.",
        steps = listOf(
            TutorialStep(
                anchor = "nav.items",
                title = "Open Items",
                body = "Products, categories and stock levels are managed here.",
                tab = "billing"
            ),
            TutorialStep(
                anchor = "items.add",
                title = "Add a product",
                body = "Name and price are enough. Stock tracking is optional and never blocks a bill.",
                tab = "items"
            )
        )
    ),
    Tutorial(
        id = "hide",
        title = "Hide and unhide products",
        subtitle = "Keep a product out of Billing without deleting it.",
        steps = listOf(
            TutorialStep(
                anchor = "items.first",
                title = "Open the product menu",
                body = "Tap ⋮ on a product to see its actions.",
                tab = "items",
                advance = "action"
            ),
            TutorialStep(
                anchor = "items.menu.hide",
                title = "Hide from Billing",
                body = "Tap Hide. The product leaves Billing but stays in Items and in old bills.",
                tab = "items"
            ),
            TutorialStep(
                anchor = "items.hidden",
                title = "Hidden products",
                body = "Open Hidden to see it again. Tap ⋮ then Unhide to bring it back.",
                tab = "items"
            )
        )
    ),
    Tutorial(
        id = "charges",
        title = "Taxes and charges",
        subtitle = "Create your own taxes and additional charges.",
        steps = listOf(
            TutorialStep(
                anchor = "settings.charges",
                title = "Charges page",
                body = "Every charge is user-defined. Nothing is on by default.",
                tab = "settings"
            ),
            TutorialStep(
                anchor = "charges.add",
                title = "Add a charge",
                body = "Choose Tax or Additional, then percentage, fixed or manual. Charges never compound.",
                tab = "settings"
            ),
            TutorialStep(
                anchor = "charges.row",
                title = "Registration details",
                body = "Each tax can carry its own registration name and number for the receipt.",
                tab = "settings"
            )
        )
    ),
    Tutorial(
        id = "backup",
        title = "Backup and restore",
        subtitle = "Keep your own copy of the shop data.",
        steps = listOf(
            TutorialStep(
                anchor = "settings.backup",
                title = "Backup",
                body = "Saves every product, bill and payment to a file you choose.",
                tab = "settings"
            ),
            TutorialStep(
                anchor = "settings.backup",
                title = "Restore",
                body = "Reads a backup file back. The app checks the file before replacing anything.",
                tab = "settings"
            )
        )
    )
)

fun tutorialById(id: String?): Tutorial? = TUTORIALS.firstOrNull { it.id == id }
