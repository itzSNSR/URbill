package com.snsr.urbill.model

import java.text.BreakIterator

/*
 * Offline emoji library for product marks.
 *
 * Everything here is bundled with the app: no network, no AI service and no image download. The
 * library is deliberately a shop library first (food, animals, objects) and a general emoji picker
 * second, because a product mark is chosen while naming a product, not while chatting.
 *
 * Every entry carries free-text keywords. A keyword list includes English words, the shop words
 * that owners actually type in the supported languages, and a few spelling variants, so "kozhi",
 * "meen" and "paal" find the same marks as "chicken", "fish" and "milk".
 */

/** One emoji and the words that should find it. */
data class EmojiEntry(val emoji: String, val keywords: String)

/** A named group in the picker. */
data class EmojiGroup(val name: String, val entries: List<EmojiEntry>)

private fun e(emoji: String, keywords: String) = EmojiEntry(emoji, keywords)

/**
 * The bundled library. Order inside a group matters: the first entry is the most obvious mark for
 * that word, so suggestions read left to right from the clearest choice.
 */
val EMOJI_GROUPS: List<EmojiGroup> = listOf(
    EmojiGroup(
        "Shop",
        listOf(
            e("🛒", "cart trolley shopping grocery basket"),
            e("🛍️", "bag shopping shop store purchase"),
            e("🏪", "store shop shopfront market convenience"),
            e("🏬", "department store mall shop building"),
            e("🧺", "basket laundry hamper grocery"),
            e("📦", "box package parcel carton delivery stock"),
            e("🏷️", "label tag price sticker sale"),
            e("🧾", "receipt bill invoice paper"),
            e("💰", "money bag cash profit savings"),
            e("💵", "cash note money dollar currency"),
            e("💳", "card payment credit debit swipe"),
            e("🧮", "abacus calculate accounts tally"),
            e("⚖️", "scale weight balance justice"),
            e("📈", "chart growth sales profit up"),
            e("📉", "chart drop loss down"),
            e("🗃️", "file box archive records"),
            e("🔖", "bookmark tag saved"),
            e("📋", "clipboard list order stock"),
            e("📱", "phone mobile app device"),
            e("🖨️", "printer print paper receipt")
        )
    ),
    EmojiGroup(
        "Food",
        listOf(
            e("🐔", "chicken hen poultry kozhi koli murga kozhi"),
            e("🍗", "chicken leg meat drumstick poultry kozhi"),
            e("🍖", "meat bone mutton rib beef"),
            e("🐟", "fish meen machli machha"),
            e("🐠", "fish tropical aquarium meen"),
            e("🦐", "prawn shrimp seafood chemmeen"),
            e("🦀", "crab seafood njandu"),
            e("🥩", "steak meat beef cut"),
            e("🥚", "egg anda muttai guddu"),
            e("🍳", "egg fry omelette cooking"),
            e("🥛", "milk paal doodh pal glass dairy"),
            e("🧀", "cheese dairy paneer"),
            e("🧈", "butter ghee dairy vennai"),
            e("🍞", "bread loaf bakery pao roti"),
            e("🥖", "baguette bread bakery"),
            e("🥐", "croissant bakery pastry"),
            e("🍚", "rice cooked bowl chawal choru"),
            e("🍛", "curry rice meal biryani"),
            e("🌾", "grain wheat paddy rice harvest"),
            e("🍜", "noodles soup ramen"),
            e("🍲", "stew pot curry food"),
            e("🍅", "tomato thakkali tamatar vegetable"),
            e("🥔", "potato aloo urulaikizhangu vegetable"),
            e("🧅", "onion pyaz savala vegetable"),
            e("🧄", "garlic lasan vellulli"),
            e("🥕", "carrot gajar vegetable"),
            e("🥬", "leafy greens cabbage spinach keerai"),
            e("🥦", "broccoli vegetable green"),
            e("🌶️", "chilli pepper spicy mirchi"),
            e("🥒", "cucumber vegetable salad"),
            e("🍆", "brinjal eggplant aubergine vazhuthananga"),
            e("🌽", "corn maize sweetcorn"),
            e("🍎", "apple fruit seb"),
            e("🍌", "banana fruit kela pazham"),
            e("🥭", "mango fruit aam manga"),
            e("🍇", "grapes fruit angoor"),
            e("🍊", "orange fruit santra"),
            e("🍋", "lemon lime nimbu"),
            e("🍉", "watermelon fruit"),
            e("🍍", "pineapple fruit"),
            e("🥥", "coconut nariyal thenga"),
            e("🥜", "peanut groundnut nut"),
            e("🌰", "chestnut nut dry fruit"),
            e("☕", "coffee tea cafe hot drink chai"),
            e("🍵", "tea green cup chai"),
            e("🥤", "cold drink soda juice cup"),
            e("🧃", "juice box drink"),
            e("🍯", "honey sweet jar"),
            e("🧂", "salt shaker spice"),
            e("🍫", "chocolate candy sweet"),
            e("🍬", "candy sweet toffee"),
            e("🍪", "biscuit cookie snack"),
            e("🧁", "cupcake cake bakery sweet"),
            e("🎂", "cake birthday bakery"),
            e("🍨", "ice cream dessert"),
            e("🥗", "salad vegetables healthy"),
            e("🍱", "lunch box meal tiffin"),
            e("🫓", "roti naan flatbread chapati"),
            e("🥘", "pan food curry masala")
        )
    ),
    EmojiGroup(
        "Animals",
        listOf(
            e("🐄", "cow cattle dairy"),
            e("🐐", "goat bakri aadu"),
            e("🐑", "sheep mutton"),
            e("🐖", "pig pork"),
            e("🐓", "rooster chicken cock"),
            e("🦃", "turkey bird"),
            e("🦆", "duck bird"),
            e("🐕", "dog puppy"),
            e("🐈", "cat kitten"),
            e("🐇", "rabbit bunny"),
            e("🐝", "bee honey insect"),
            e("🦋", "butterfly insect"),
            e("🐌", "snail slow"),
            e("🦗", "cricket insect"),
            e("🐀", "rat mouse rodent"),
            e("🐍", "snake reptile"),
            e("🐢", "tortoise turtle"),
            e("🐦", "bird small"),
            e("🕊️", "dove pigeon peace bird")
        )
    ),
    EmojiGroup(
        "Nature",
        listOf(
            e("🌙", "moon night crescent chand"),
            e("🌕", "full moon night"),
            e("🌑", "new moon dark"),
            e("⭐", "star favourite rating"),
            e("🌟", "star glow sparkle"),
            e("☀️", "sun sunny day"),
            e("⛅", "cloud sun weather"),
            e("🌧️", "rain weather monsoon"),
            e("🌈", "rainbow colours"),
            e("🔥", "fire hot flame"),
            e("💧", "water drop"),
            e("🌊", "wave water sea"),
            e("🌱", "seedling plant sprout"),
            e("🌿", "leaf herb plant"),
            e("🌳", "tree plant"),
            e("🌺", "flower hibiscus"),
            e("🌹", "rose flower"),
            e("💐", "bouquet flowers gift"),
            e("🍀", "clover luck")
        )
    ),
    EmojiGroup(
        "Faces",
        listOf(
            e("😊", "smile smiling face happy grin"),
            e("🙂", "slight smile face"),
            e("😀", "grin happy face"),
            e("😄", "happy laugh face"),
            e("😍", "love heart eyes face"),
            e("😎", "cool sunglasses face"),
            e("🤝", "handshake deal agreement"),
            e("👍", "thumbs up good ok"),
            e("🙏", "thanks namaste please"),
            e("👋", "wave hello bye hand"),
            e("💪", "strong arm muscle"),
            e("🧑‍🍳", "chef cook kitchen"),
            e("🧑‍🌾", "farmer grower"),
            e("🕺", "dancer man dancing"),
            e("💃", "dancer woman dancing"),
            e("😈", "devil smiling imp"),
            e("👿", "devil angry imp"),
            e("🎅", "santa christmas"),
            e("👶", "baby child"),
            e("🧕", "woman headscarf")
        )
    ),
    EmojiGroup(
        "Objects",
        listOf(
            e("📚", "book books study library"),
            e("📖", "open book read"),
            e("📕", "red book closed"),
            e("📗", "green book"),
            e("📘", "blue book"),
            e("📓", "notebook diary"),
            e("✏️", "pencil write"),
            e("🖊️", "pen write"),
            e("📝", "note memo write"),
            e("📄", "page document paper"),
            e("📰", "newspaper news"),
            e("🗞️", "newspaper rolled"),
            e("🔗", "link chain url"),
            e("🔑", "key lock"),
            e("🔒", "lock secure"),
            e("🧰", "toolbox tools repair"),
            e("🔧", "wrench spanner repair"),
            e("🔨", "hammer tool"),
            e("🪛", "screwdriver tool"),
            e("🧹", "broom clean"),
            e("🧴", "lotion bottle shampoo"),
            e("🧼", "soap wash"),
            e("🧻", "toilet paper roll"),
            e("🪣", "bucket clean water"),
            e("🛏️", "bed sleep furniture"),
            e("🪑", "chair furniture"),
            e("🚪", "door"),
            e("💡", "idea bulb light"),
            e("🔋", "battery power"),
            e("📷", "camera photo"),
            e("🎁", "gift present"),
            e("🎈", "balloon party"),
            e("🕯️", "candle light"),
            e("⌚", "watch time"),
            e("📅", "calendar date"),
            e("⏰", "alarm clock time"),
            e("🧸", "teddy toy"),
            e("🎮", "game controller play"),
            e("🎵", "music note song"),
            e("🎨", "art paint palette")
        )
    ),
    EmojiGroup(
        "Marks",
        listOf(
            e("🅿️", "parking park car p"),
            e("🚫", "no parking forbidden stop"),
            e("⛔", "no entry stop forbidden"),
            e("✅", "yes check done ok"),
            e("❌", "no cross wrong"),
            e("⚠️", "warning careful"),
            e("🔴", "red dot circle"),
            e("🟢", "green dot circle"),
            e("🔵", "blue dot circle"),
            e("🟡", "yellow dot circle"),
            e("⚫", "black dot circle"),
            e("⚪", "white dot circle"),
            e("❤️", "heart love red"),
            e("💚", "green heart"),
            e("🆕", "new mark"),
            e("🔝", "top best"),
            e("🈯", "reserved mark"),
            e("♻️", "recycle reuse"),
            e("💯", "hundred perfect score"),
            e("🔢", "numbers digits")
        )
    ),
    EmojiGroup(
        "Travel",
        listOf(
            e("🚗", "car vehicle drive"),
            e("🏍️", "motorcycle bike"),
            e("🚲", "bicycle cycle"),
            e("🚚", "truck lorry delivery"),
            e("🚛", "lorry truck heavy"),
            e("✈️", "aeroplane flight travel"),
            e("🚢", "ship boat sea"),
            e("⛽", "fuel petrol diesel"),
            e("🛞", "wheel tyre"),
            e("🗺️", "map directions")
        )
    )
)

/** Every bundled entry, flattened. */
val ALL_EMOJIS: List<EmojiEntry> = EMOJI_GROUPS.flatMap { it.entries }

/**
 * Marks for a name that matches nothing in the library.
 *
 * These are never mixed into a real match: a name that finds nothing gets the product's own
 * initials instead, which is a text mark and always relevant.
 */
private val GENERIC_MARKS = listOf("🛍️", "📦", "🏷️", "🧾", "🛒", "⭐", "🔖", "🧮")

/**
 * Shop words in the supported languages, and the marks they mean.
 *
 * These are the words an owner actually types: "kozhi" in Malayalam, "meen" for fish, "kitab" for
 * a book. They map straight to a short mark list instead of relying on an English keyword, which is
 * what makes the suggestion work for a shop that names its products in its own language.
 */
private val ALIAS_MARKS: List<Pair<List<String>, List<String>>> = listOf(
    listOf("chicken", "hen", "poultry", "kozhi", "koli", "murga", "kukkad", "kozi") to
        listOf("\uD83D\uDC14", "\uD83C\uDF57", "\uD83D\uDC13"),
    listOf("fish", "meen", "machli", "machha", "seafood", "njandu") to
        listOf("\uD83D\uDC1F", "\uD83D\uDC20", "\uD83E\uDD90"),
    listOf("milk", "paal", "doodh", "dudh", "dairy") to
        listOf("\uD83E\uDD5B", "\uD83E\uDDC0", "\uD83E\uDDC8"),
    listOf("bread", "bakery", "loaf", "pao", "bun", "roti") to
        listOf("\uD83C\uDF5E", "\uD83E\uDD56", "\uD83E\uDD50"),
    listOf("rice", "chawal", "choru", "arisi", "basmati", "paddy") to
        listOf("\uD83C\uDF5A", "\uD83C\uDF5B", "\uD83C\uDF3E"),
    listOf("egg", "anda", "muttai", "guddu") to listOf("\uD83E\uDD5A", "\uD83C\uDF73"),
    listOf("book", "notebook", "library", "kitab", "pustak", "pothi", "pustakam", "stationery") to
        listOf("\uD83D\uDCDA", "\uD83D\uDCD6", "\uD83D\uDCD5", "\uD83D\uDCD3"),
    listOf("moon", "chand", "chandra", "nilavu", "night") to
        listOf("\uD83C\uDF19", "\uD83C\uDF15"),
    listOf("dancer", "dance", "dancing", "nartaki", "aattam") to
        listOf("\uD83D\uDC83", "\uD83D\uDD7A"),
    listOf("devil", "demon", "imp", "pisasu", "shaitan") to
        listOf("\uD83D\uDE08", "\uD83D\uDC7F"),
    listOf("parking", "park", "no parking") to listOf("\uD83C\uDD7F\uFE0F", "\uD83D\uDEAB"),
    listOf("car", "auto", "vehicle", "gaadi", "vandi", "motor car") to
        listOf("\uD83D\uDE97", "\uD83D\uDE99", "\uD83D\uDE98", "\uD83C\uDFCE\uFE0F"),
    listOf("smile", "smiling", "happy", "face", "khush", "santhosham") to
        listOf("\uD83D\uDE0A", "\uD83D\uDE42", "\uD83D\uDE00"),
    listOf("tea", "chai", "coffee", "cafe", "kapee") to listOf("\u2615", "\uD83C\uDF75"),
    listOf("soap", "sabun", "saboon", "wash") to listOf("\uD83E\uDDFC", "\uD83E\uDDF4"),
    listOf("spice", "masala", "chilli", "mirchi", "mulaku") to listOf("\uD83C\uDF36", "\uD83E\uDDC2"),
    listOf("oil", "enna", "tel") to listOf("\uD83E\uDED2", "\uD83E\uDD5B"),
    listOf("sweets", "sweet", "mithai", "candy") to listOf("\uD83C\uDF6C", "\uD83C\uDF6B", "\uD83C\uDF69")
)

/** Lowercase, trimmed and with runs of spaces collapsed, so "No  Parking" reads as one phrase. */
private fun normalizedName(name: String): String =
    name.trim().lowercase().replace(Regex("\\s+"), " ")

/**
 * Up to [limit] suggested marks for a product name.
 *
 * Only a real word match counts. The old version used `contains`, so "Car" also found card,
 * carrot, cart and parking, and a long name collected unrelated marks. The order is now:
 *
 *  1. the whole name is a known shop word or phrase ("no parking", "kozhi"),
 *  2. one word of the name is a known shop word ("Chicken 65", "Car wash"),
 *  3. a whole word equals a library keyword,
 *  4. a word of three or more letters starts a library keyword ("chick" -> chicken).
 *
 * A name that matches nothing returns an empty list: the editor then offers the product's own
 * initials, which is always relevant and needs no network.
 */
fun suggestEmojis(name: String, limit: Int = 6): List<String> {
    val n = normalizedName(name)
    if (n.isEmpty()) return emptyList()
    val words = n.split(' ', '-', '_', ',', '.', '/', '&').filter { it.isNotBlank() }

    ALIAS_MARKS.forEach { (aliases, marks) ->
        if (aliases.any { it == n }) return marks.take(limit)
    }

    val aliasHits = LinkedHashSet<String>()
    ALIAS_MARKS.forEach { (aliases, marks) ->
        if (words.any { word -> aliases.any { it == word } }) aliasHits.addAll(marks)
    }
    if (aliasHits.isNotEmpty()) return aliasHits.take(limit)

    val exact = LinkedHashSet<String>()
    ALL_EMOJIS.forEach { entry ->
        val keys = entry.keywords.split(' ')
        if (words.any { word -> word.length >= 2 && keys.any { it == word } }) exact.add(entry.emoji)
    }
    if (exact.isNotEmpty()) return exact.take(limit)

    val prefix = LinkedHashSet<String>()
    ALL_EMOJIS.forEach { entry ->
        if (prefix.size >= limit) return@forEach
        val keys = entry.keywords.split(' ')
        if (words.any { word -> word.length >= 3 && keys.any { it.startsWith(word) } }) {
            prefix.add(entry.emoji)
        }
    }
    return prefix.take(limit)
}

/**
 * The product's own initials, used when no emoji matches the name.
 *
 * This is a text mark, not an emoji, so it is always relevant and never a guess.
 */
fun initialsMark(name: String, max: Int = 2): String =
    fitGraphemes(name.filter { it.isLetterOrDigit() }.uppercase(), max).ifBlank { "A" }

/** Total number of bundled marks, used by the picker copy and the tests. */
fun allEmojiCount(): Int = ALL_EMOJIS.size

/** Neutral shop marks, only for a product that has no name yet. */
fun genericMarks(limit: Int = 6): List<String> = GENERIC_MARKS.take(limit)

/** Search inside the bundled library, by emoji, keyword or group name. */
fun searchEmojis(query: String, group: String? = null, limit: Int = 60): List<String> {
    val q = query.trim().lowercase()
    val pool = if (group == null || group == "All") ALL_EMOJIS
    else EMOJI_GROUPS.firstOrNull { it.name == group }?.entries.orEmpty()
    if (q.isEmpty()) return pool.take(limit).map { it.emoji }
    return pool.filter { it.emoji == q || it.keywords.split(' ').any { k -> k.startsWith(q) || k.contains(q) } }
        .take(limit).map { it.emoji }
}

/**
 * True when [text] is emoji content, not a word.
 *
 * The range check covers the emoji blocks that exist from Android 8 upwards, plus the joiners,
 * variation selectors and keycap marks that make one visible emoji out of several code points.
 * `Character.isEmoji` is deliberately not used: it is missing on older Android runtimes.
 */
fun isEmojiMark(text: String): Boolean {
    val clean = text.trim()
    if (clean.isEmpty()) return false
    return clean.codePoints().allMatch { cp ->
        cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF ||
            cp in 0x1F1E6..0x1F1FF || cp in 0xE0020..0xE007F ||
            cp == 0x200D || cp == 0xFE0F || cp == 0x20E3 || cp == 0x00A9 || cp == 0x00AE ||
            cp == 0x203C || cp == 0x2049 || cp == 0x2122 || cp == 0x2139 || cp == 0x3030 ||
            cp == 0x303D || cp == 0x3297 || cp == 0x3299 || cp in 0x2190..0x21FF ||
            cp in 0x2300..0x23FF || cp in 0x25A0..0x25FF || cp in 0x2900..0x297F
    }
}

/** Number of user-perceived characters (graphemes), so an emoji sequence counts as one. */
fun graphemeCount(text: String): Int {
    if (text.isEmpty()) return 0
    val it = BreakIterator.getCharacterInstance()
    it.setText(text)
    var count = 0
    var at = it.first()
    while (at != BreakIterator.DONE) {
        val next = it.next()
        if (next == BreakIterator.DONE) break
        count++
        at = next
    }
    return count
}

/** Cuts [text] to at most [max] graphemes without splitting an emoji sequence or a letter pair. */
fun fitGraphemes(text: String, max: Int): String {
    if (text.isEmpty() || max <= 0) return ""
    val it = BreakIterator.getCharacterInstance()
    it.setText(text)
    var end = it.first()
    var count = 0
    while (end != BreakIterator.DONE && count < max) {
        val next = it.next()
        if (next == BreakIterator.DONE) break
        end = next
        count++
    }
    return text.substring(0, end.coerceIn(0, text.length))
}
