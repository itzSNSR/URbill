package com.snsr.urbill.model

/* ------------------------------------------------------------------ */
/* Sample catalogue                                                   */
/* ------------------------------------------------------------------ */

val SAMPLE_CATEGORIES = listOf(
    Category("all", "All"),
    Category("grocery", "Grocery"),
    Category("meat", "Meat"),
    Category("veg", "Vegetables"),
    Category("drinks", "Drinks"),
    Category("bakery", "Bakery")
)

private fun emoji(name: String, price: Double, unit: SellUnit = SellUnit.PC, cat: String, color: String) =
    Product(
        id = name.lowercase().replace(Regex("[^a-z0-9]+"), "-"),
        name = name,
        price = price,
        unit = unit,
        visual = Visual("emoji", "🛒"),
        color = color,
        cats = listOf(cat)
    )

val SAMPLE_PRODUCTS: List<Product> = listOf(
    Product(
        id = "chicken", name = "Chicken", price = 160.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🍗"), color = "peach", cats = listOf("meat"),
        cost = 128.0, barcodes = listOf("2100160000004"), specialPricing = false,
        rules = listOf(PriceRule(1.0, 160.0), PriceRule(2.0, 300.0), PriceRule(5.0, 720.0))
    ),
    Product(
        id = "fish", name = "Pomfret Fish", price = 180.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🐟"), color = "blue", cats = listOf("meat"), cost = 140.0
    ),
    Product(
        id = "milk", name = "Milk", price = 28.0, unit = SellUnit.PC,
        visual = Visual("emoji", "🥛"), color = "lavender", cats = listOf("grocery", "drinks"),
        mrp = 30.0, cost = 25.0, barcodes = listOf("8901262010016")
    ),
    Product(
        id = "tomato", name = "Tomato", price = 40.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🍅"), color = "coral", cats = listOf("veg"), cost = 28.0
    ),
    Product(
        id = "carrot", name = "Carrot", price = 60.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🥕"), color = "yellow", cats = listOf("veg"), cost = 44.0
    ),
    Product(
        id = "rice", name = "Rice", price = 55.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🍚"), color = "neutral", cats = listOf("grocery"), cost = 46.0
    ),
    Product(
        id = "egg", name = "Egg", price = 7.0, unit = SellUnit.PC,
        visual = Visual("emoji", "🥚"), color = "yellow", cats = listOf("grocery"),
        cost = 5.5, barcodes = listOf("8906001200017")
    ),
    Product(
        id = "bread", name = "Bread", price = 40.0, unit = SellUnit.PC,
        visual = Visual("emoji", "🍞"), color = "peach", cats = listOf("bakery", "grocery"),
        mrp = 45.0, cost = 32.0, barcodes = listOf("8904004400113")
    ),
    Product(
        id = "legpiece", name = "Chicken Leg Piece", price = 220.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🍖"), color = "pink", cats = listOf("meat"), cost = 180.0
    ),
    Product(
        id = "sardine", name = "മത്തി Sardine", price = 140.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🐠"), color = "blue", cats = listOf("meat"), cost = 110.0
    ),
    Product(
        id = "onion", name = "Onion", price = 35.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🧅"), color = "lavender", cats = listOf("veg"), cost = 26.0
    ),
    Product(
        id = "atta", name = "आटा Atta", price = 48.0, unit = SellUnit.KG,
        visual = Visual("emoji", "🌾"), color = "mint", cats = listOf("grocery"),
        cost = 40.0, barcodes = listOf("8901030700187")
    ),
    Product(
        id = "oil", name = "Coconut Oil 1 L", price = 210.0, unit = SellUnit.PC,
        visual = Visual("none", ""), color = "#BFE3D0", cats = listOf("grocery"),
        mrp = 230.0, cost = 185.0, barcodes = listOf("0890123456782")
    ),
    Product(
        id = "banana", name = "Banana", price = 60.0, unit = SellUnit.DOZEN,
        visual = Visual("emoji", "🍌"), color = "yellow", cats = listOf("veg"), cost = 45.0
    ),
    Product(
        id = "cola", name = "Cola 750 ml", price = 40.0, unit = SellUnit.PC,
        visual = Visual("emoji", "🥤"), color = "pink", cats = listOf("drinks"),
        mrp = 40.0, cost = 32.0, barcodes = listOf("8901764012273")
    ),
    Product(
        id = "tea", name = "Tea Powder 250 g", price = 120.0, unit = SellUnit.PACKET,
        visual = Visual("emoji", "☕"), color = "peach", cats = listOf("grocery", "drinks"),
        mrp = 130.0, cost = 98.0, barcodes = listOf("8901725181222")
    ),
    Product(
        id = "potato", name = "Potato", price = 30.0, unit = SellUnit.KG,
        visual = Visual("none", ""), color = "neutral", cats = listOf("veg"), cost = 22.0
    ),
    Product(
        id = "choco", name = "Dark Chocolate", price = 99.0, unit = SellUnit.PC,
        visual = Visual("emoji", "🍫"), color = "#5B3A29", cats = listOf("bakery"),
        mrp = 110.0, cost = 75.0, barcodes = listOf("8901233021232")
    ),
    Product(
        id = "rusk", name = "Milk Rusk", price = 35.0, unit = SellUnit.PACKET,
        visual = Visual("emoji", "🥖"), color = "peach", cats = listOf("bakery"),
        cost = 27.0, barcodes = listOf("8901063019485")
    ),
    Product(
        id = "water", name = "Water 1 L", price = 20.0, unit = SellUnit.PC,
        visual = Visual("emoji", "💧"), color = "blue", cats = listOf("drinks"),
        mrp = 20.0, cost = 12.0, barcodes = listOf("8906017290019")
    )
)

/* ------------------------------------------------------------------ */
/* Sample bills                                                       */
/* ------------------------------------------------------------------ */

private val SAMPLE_DATES = listOf("Today", "Yesterday", "7 Dec 2025", "6 Dec 2025", "5 Dec 2025", "2 Dec 2025", "28 Nov 2025")

private fun sampleProduct(id: String) = SAMPLE_PRODUCTS.first { it.id == id }

private fun sampleBill(
    no: Int,
    dayOffset: Int,
    time: String,
    lines: List<Triple<String, Double, Double?>>,
    method: PayMethod,
    status: BillStatus,
    customer: String? = null,
    phone: String? = null,
    ref: String? = null,
    received: Double? = null,
    paid: Double? = null,
    discount: Double = 0.0,
    archived: Boolean = false
): Bill {
    val items = lines.map { (id, qty, custom) ->
        lineFrom(sampleProduct(id), qty, custom).copy(id = "b$no-${id}")
    }
    return Bill(
        no = "MS-$no",
        date = SAMPLE_DATES.getOrElse(dayOffset) { "$dayOffset days ago" },
        time = time,
        dayOffset = dayOffset,
        customer = customer,
        phone = phone,
        items = items,
        discount = discount,
        total = round2(cartSubtotal(items) - discount),
        method = method,
        status = status,
        ref = ref,
        received = received,
        paid = paid,
        archived = archived,
        demo = true
    )
}

val SAMPLE_BILLS: List<Bill> = listOf(
    sampleBill(1048, 0, "11:42 AM", listOf(Triple("chicken", 1.5, null), Triple("onion", 1.0, null), Triple("tomato", 0.5, null)), PayMethod.UPI, BillStatus.PAID, "Anil Kumar", "98470 12345", ref = "534812907766"),
    sampleBill(1047, 0, "11:05 AM", listOf(Triple("milk", 2.0, null), Triple("bread", 1.0, null), Triple("egg", 12.0, null)), PayMethod.CASH, BillStatus.PAID, received = 200.0),
    sampleBill(1046, 0, "10:31 AM", listOf(Triple("rice", 5.0, null), Triple("atta", 5.0, null), Triple("oil", 1.0, null), Triple("tea", 1.0, null)), PayMethod.CREDIT, BillStatus.UNPAID, "Fathima Stores", "94461 77881"),
    sampleBill(1045, 0, "9:58 AM", listOf(Triple("fish", 1.0, null), Triple("sardine", 0.5, null)), PayMethod.UPI, BillStatus.PAID, "Priya Menon"),
    sampleBill(1044, 1, "7:12 PM", listOf(Triple("chicken", 2.0, 300.0), Triple("legpiece", 0.5, null)), PayMethod.CASH, BillStatus.PAID, discount = 10.0),
    sampleBill(1043, 1, "5:40 PM", listOf(Triple("cola", 3.0, null), Triple("water", 2.0, null), Triple("choco", 1.0, null)), PayMethod.UPI, BillStatus.REFUNDED, "Rahul Nair"),
    sampleBill(1042, 2, "1:15 PM", listOf(Triple("banana", 1.0, null), Triple("carrot", 1.0, null), Triple("potato", 2.0, null)), PayMethod.CASH, BillStatus.PAID),
    sampleBill(1041, 3, "6:22 PM", listOf(Triple("rice", 10.0, null), Triple("oil", 2.0, null)), PayMethod.CREDIT, BillStatus.UNPAID, "Suresh Hotel", "90370 44210"),
    sampleBill(1040, 4, "8:05 AM", listOf(Triple("milk", 4.0, null), Triple("rusk", 2.0, null)), PayMethod.CASH, BillStatus.CANCELLED),
    sampleBill(1039, 5, "12:48 PM", listOf(Triple("chicken", 3.0, null), Triple("egg", 30.0, null)), PayMethod.UPI, BillStatus.PAID, "Hotel Malabar"),
    sampleBill(1038, 6, "4:10 PM", listOf(Triple("tea", 1.0, null), Triple("rusk", 1.0, null)), PayMethod.CREDIT, BillStatus.PARTIAL, "Maya Bhavan", "98950 66112", paid = 100.0),
    sampleBill(1037, 8, "10:20 AM", listOf(Triple("chicken", 1.0, null), Triple("onion", 2.0, null)), PayMethod.CASH, BillStatus.PAID, archived = true),
    sampleBill(1036, 12, "6:45 PM", listOf(Triple("milk", 3.0, null), Triple("bread", 2.0, null)), PayMethod.UPI, BillStatus.PAID, "Anu Joseph", "98460 33120", archived = true)
)

/* ------------------------------------------------------------------ */
/* Statistics sample series                                           */
/* ------------------------------------------------------------------ */

val DAILY_SERIES = listOf(6120.0, 7480.0, 5930.0, 8210.0, 9640.0, 11820.0, 10350.0, 7240.0, 6880.0, 8920.0, 9310.0, 10870.0, 12460.0, 11200.0, 6950.0, 7710.0, 8450.0, 9980.0, 10120.0, 13240.0, 12580.0, 7360.0, 8040.0, 9120.0, 9870.0, 11430.0, 12960.0, 11780.0, 8240.0, 9415.0)

val HOURLY_SERIES = listOf("7a" to 820.0, "8a" to 1460.0, "9a" to 1980.0, "10a" to 1240.0, "11a" to 1690.0, "12p" to 720.0, "4p" to 540.0, "5p" to 960.0)

val BEST_PRODUCTS = listOf(
    "chicken" to ("186 kg" to 29760.0),
    "fish" to ("74 kg" to 13320.0),
    "milk" to ("412 pcs" to 11536.0),
    "rice" to ("168 kg" to 9240.0),
    "egg" to ("1,140 pcs" to 7980.0)
)

val BEST_CATS = listOf(
    Triple("Meat", 48620.0, "peach"),
    Triple("Grocery", 22410.0, "mint"),
    Triple("Vegetables", 8930.0, "coral"),
    Triple("Drinks", 3470.0, "blue"),
    Triple("Bakery", 1220.0, "pink")
)

/* ------------------------------------------------------------------ */
/* Emoji suggestions                                                  */
/* ------------------------------------------------------------------ */

private val EMOJI_DB = linkedMapOf(
    "chicken" to listOf("🍗", "🐔", "🍖", "🥩", "🐓"),
    "fish" to listOf("🐟", "🐠", "🦈", "🍤", "🦐"),
    "milk" to listOf("🥛", "🍼", "🐄", "🧈"),
    "tomato" to listOf("🍅", "🥫", "🌶️"),
    "egg" to listOf("🥚", "🍳", "🐣"),
    "bread" to listOf("🍞", "🥖", "🥐", "🥪"),
    "rice" to listOf("🍚", "🌾", "🍙", "🍘"),
    "apple" to listOf("🍎", "🍏", "🍐"),
    "mango" to listOf("🥭", "🍑"),
    "tea" to listOf("☕", "🍵", "🫖"),
    "onion" to listOf("🧅", "🧄"),
    "carrot" to listOf("🥕", "🥬"),
    "banana" to listOf("🍌"),
    "default" to listOf("🛒", "📦", "🏷️", "🛍️")
)

fun suggestEmojis(name: String): List<String> {
    val n = name.lowercase()
    val key = EMOJI_DB.keys.firstOrNull { it != "default" && (n.contains(it) || (n.length >= 3 && it.startsWith(n))) }
    return EMOJI_DB[key ?: "default"]!!
}

/* ------------------------------------------------------------------ */
/* Announcements                                                      */
/* ------------------------------------------------------------------ */

data class Announcement(
    val id: String,
    val title: String,
    val message: String,
    val date: String,
    val type: String,
    val priority: String,
    val isUpdate: Boolean = false
)

/** Local data for the UI testing build. GitHub JSON arrives after approval. */
val ANNOUNCEMENTS = listOf(
    Announcement(
        id = "a1",
        title = "Welcome to the URbill UI testing build",
        message = "This build is for design and navigation testing only. Please do not use it for real business billing yet.",
        date = "11 Dec 2026",
        type = "Release",
        priority = "High"
    ),
    Announcement(
        id = "a2",
        title = "Custom payment names are here",
        message = "Add Credit Card, Bank transfer or any method you use. The app records the bill as paid under your own name.",
        date = "10 Dec 2026",
        type = "Feature",
        priority = "Normal"
    ),
    Announcement(
        id = "a3",
        title = "Optional second tax",
        message = "You can now add a second tax with its own name and rate. Both taxes stay optional and appear on the receipt.",
        date = "9 Dec 2026",
        type = "Feature",
        priority = "Normal"
    ),
    Announcement(
        id = "a4",
        title = "Barcode scanning is simulated",
        message = "The scanner screen is a design preview. Camera scanning with CameraX and ML Kit is planned for production.",
        date = "8 Dec 2026",
        type = "Notice",
        priority = "Low"
    )
)

/* ------------------------------------------------------------------ */
/* Tutorials                                                          */
/* ------------------------------------------------------------------ */

data class TutorialStep(val title: String, val body: String)

data class Tutorial(
    val id: String,
    val name: String,
    val summary: String,
    val steps: List<TutorialStep>
)

val TUTORIALS = listOf(
    Tutorial(
        "qty", "Quantity add and reduce", "Change how many of a product the bill has.",
        listOf(
            TutorialStep("Add quantity", "Tap the plus button on a product card. The quantity goes up by one step."),
            TutorialStep("Reduce quantity", "Tap minus. At zero the line leaves the bill. Tap Undo if it was a mistake.")
        )
    ),
    Tutorial(
        "layout", "List and Grid", "Two billing layouts for different shops.",
        listOf(
            TutorialStep("Switch layout", "Use the List / Grid switch beside the search field. List is the default."),
            TutorialStep("Nothing is lost", "The cart and the selected category stay when you switch.")
        )
    ),
    Tutorial(
        "exact", "Exact quantity", "Sell 1.5 kg or 250 g without guesswork.",
        listOf(
            TutorialStep("Open quantity", "Tap the quantity on a product card. Weighted products open the sheet first."),
            TutorialStep("Type the value", "Enter the exact quantity, choose g or kg, and set a rate just for this sale.")
        )
    ),
    Tutorial(
        "custom", "Custom price", "Set a negotiated final price for one line.",
        listOf(
            TutorialStep("Turn it on", "Open the quantity sheet and enable Custom Price."),
            TutorialStep("Enter the final total", "The catalog price does not change. The bill uses your final amount.")
        )
    ),
    Tutorial(
        "categories", "Categories", "Group products for faster billing.",
        listOf(
            TutorialStep("Open a category", "Tap a category pill on Billing to filter products."),
            TutorialStep("Manage", "Tap Manage categories to create, rename, reorder, delete or add existing items.")
        )
    ),
    Tutorial(
        "barcode", "Barcode billing", "Scan products into the bill.",
        listOf(
            TutorialStep("Turn it on", "Go to Settings, Barcode & Scanner, and enable Barcode billing."),
            TutorialStep("Scan", "A raised scanner appears in the middle of the bottom bar. The camera is simulated in this build.")
        )
    ),
    Tutorial(
        "archive", "Archive a bill", "Hide a bill from the daily list without deleting it.",
        listOf(
            TutorialStep("Swipe left", "Swipe a bill in History to reveal Archive."),
            TutorialStep("Tap Archive", "A swipe alone does nothing. Tap the button. Undo is offered.")
        )
    ),
    Tutorial(
        "unarchive", "Unarchive a bill", "Bring an archived bill back.",
        listOf(
            TutorialStep("Open Archived Bills", "Go to Settings, Data & Storage, Archived Bills."),
            TutorialStep("Unarchive", "Swipe left and tap Unarchive. Archived bills still count in statistics.")
        )
    )
)
