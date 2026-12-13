package com.snsr.urbill.model

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * A currency the shop can bill in.
 *
 * [decimals] is the ISO 4217 minor-unit count: 2 for rupees and dollars, 0 for yen and won,
 * 3 for dinar. All amounts are stored as whole **minor units** (`Long`), so a 3-decimal
 * currency keeps exact fils without ever using floating point.
 *
 * A bill stores its own currency code, symbol and decimals. That snapshot is what the receipt,
 * History, statistics and exports read, so an old rupee bill keeps printing in rupees even after
 * the shop switches currency. URbill never converts: there are no exchange rates anywhere.
 */
@kotlinx.serialization.Serializable
data class Currency(
    val code: String,
    val symbol: String,
    val decimals: Int,
    val name: String
) {
    /** 10^decimals — the number of minor units in one major unit. */
    val scale: Long get() = POW10[decimals]

    val isZeroDecimal: Boolean get() = decimals == 0

    /** True for the rupee, which keeps lakh/crore digit grouping. */
    val isRupee: Boolean get() = code == "INR"

    override fun toString(): String = "$code $symbol"
}

private val POW10 = longArrayOf(1L, 10L, 100L, 1000L)

/**
 * Offline currency catalogue. No network call is ever made to look a currency up.
 *
 * Format: `code|symbol|decimals|name`.
 */
object Currencies {

    private val TABLE = """
        INR|₹|2|Indian Rupee
        USD|$|2|US Dollar
        EUR|€|2|Euro
        GBP|£|2|Pound Sterling
        AED|د.إ|2|UAE Dirham
        AFN|؋|2|Afghan Afghani
        ALL|L|2|Albanian Lek
        AMD|֏|2|Armenian Dram
        ANG|ƒ|2|Netherlands Antillean Guilder
        AOA|Kz|2|Angolan Kwanza
        ARS|$|2|Argentine Peso
        AUD|$|2|Australian Dollar
        AWG|ƒ|2|Aruban Florin
        AZN|₼|2|Azerbaijani Manat
        BAM|KM|2|Bosnia-Herzegovina Convertible Mark
        BBD|$|2|Barbadian Dollar
        BDT|৳|2|Bangladeshi Taka
        BGN|лв|2|Bulgarian Lev
        BHD|د.ب|3|Bahraini Dinar
        BIF|FBu|0|Burundian Franc
        BMD|$|2|Bermudan Dollar
        BND|$|2|Brunei Dollar
        BOB|Bs.|2|Bolivian Boliviano
        BRL|R$|2|Brazilian Real
        BSD|$|2|Bahamian Dollar
        BTN|Nu.|2|Bhutanese Ngultrum
        BWP|P|2|Botswana Pula
        BYN|Br|2|Belarusian Ruble
        BZD|$|2|Belize Dollar
        CAD|$|2|Canadian Dollar
        CDF|FC|2|Congolese Franc
        CHF|Fr|2|Swiss Franc
        CLP|$|0|Chilean Peso
        CNY|¥|2|Chinese Yuan
        COP|$|2|Colombian Peso
        CRC|₡|2|Costa Rican Colón
        CUP|$|2|Cuban Peso
        CVE|Esc|2|Cape Verdean Escudo
        CZK|Kč|2|Czech Koruna
        DJF|Fdj|0|Djiboutian Franc
        DKK|kr|2|Danish Krone
        DOP|$|2|Dominican Peso
        DZD|د.ج|2|Algerian Dinar
        EGP|£|2|Egyptian Pound
        ERN|Nfk|2|Eritrean Nakfa
        ETB|Br|2|Ethiopian Birr
        FJD|$|2|Fijian Dollar
        FKP|£|2|Falkland Islands Pound
        FOK|kr|2|Faroese Króna
        GEL|₾|2|Georgian Lari
        GGP|£|2|Guernsey Pound
        GHS|₵|2|Ghanaian Cedi
        GIP|£|2|Gibraltar Pound
        GMD|D|2|Gambian Dalasi
        GNF|FG|0|Guinean Franc
        GTQ|Q|2|Guatemalan Quetzal
        GYD|$|2|Guyanese Dollar
        HKD|$|2|Hong Kong Dollar
        HNL|L|2|Honduran Lempira
        HRK|kn|2|Croatian Kuna
        HTG|G|2|Haitian Gourde
        HUF|Ft|2|Hungarian Forint
        IDR|Rp|2|Indonesian Rupiah
        ILS|₪|2|Israeli New Shekel
        IMP|£|2|Manx Pound
        IQD|ع.د|3|Iraqi Dinar
        IRR|﷼|2|Iranian Rial
        ISK|kr|0|Icelandic Króna
        JEP|£|2|Jersey Pound
        JMD|$|2|Jamaican Dollar
        JOD|د.ا|3|Jordanian Dinar
        JPY|¥|0|Japanese Yen
        KES|KSh|2|Kenyan Shilling
        KGS|с|2|Kyrgyzstani Som
        KHR|៛|2|Cambodian Riel
        KID|$|2|Kiribati Dollar
        KMF|CF|0|Comorian Franc
        KRW|₩|0|South Korean Won
        KWD|د.ك|3|Kuwaiti Dinar
        KYD|$|2|Cayman Islands Dollar
        KZT|₸|2|Kazakhstani Tenge
        LAK|₭|2|Lao Kip
        LBP|ل.ل|2|Lebanese Pound
        LKR|Rs|2|Sri Lankan Rupee
        LRD|$|2|Liberian Dollar
        LSL|L|2|Lesotho Loti
        LYD|ل.د|3|Libyan Dinar
        MAD|د.م.|2|Moroccan Dirham
        MDL|L|2|Moldovan Leu
        MGA|Ar|2|Malagasy Ariary
        MKD|ден|2|Macedonian Denar
        MMK|K|2|Myanmar Kyat
        MNT|₮|2|Mongolian Tögrög
        MOP|P|2|Macanese Pataca
        MRU|UM|2|Mauritanian Ouguiya
        MUR|₨|2|Mauritian Rupee
        MVR|Rf|2|Maldivian Rufiyaa
        MWK|MK|2|Malawian Kwacha
        MXN|$|2|Mexican Peso
        MYR|RM|2|Malaysian Ringgit
        MZN|MT|2|Mozambican Metical
        NAD|$|2|Namibian Dollar
        NGN|₦|2|Nigerian Naira
        NIO|C$|2|Nicaraguan Córdoba
        NOK|kr|2|Norwegian Krone
        NPR|₨|2|Nepalese Rupee
        NZD|$|2|New Zealand Dollar
        OMR|ر.ع.|3|Omani Rial
        PAB|B/.|2|Panamanian Balboa
        PEN|S/|2|Peruvian Sol
        PGK|K|2|Papua New Guinean Kina
        PHP|₱|2|Philippine Peso
        PKR|₨|2|Pakistani Rupee
        PLN|zł|2|Polish Złoty
        PYG|₲|0|Paraguayan Guaraní
        QAR|ر.ق|2|Qatari Riyal
        RON|lei|2|Romanian Leu
        RSD|дин.|2|Serbian Dinar
        RUB|₽|2|Russian Ruble
        RWF|FRw|0|Rwandan Franc
        SAR|ر.س|2|Saudi Riyal
        SBD|$|2|Solomon Islands Dollar
        SCR|₨|2|Seychellois Rupee
        SDG|ج.س.|2|Sudanese Pound
        SEK|kr|2|Swedish Krona
        SGD|$|2|Singapore Dollar
        SHP|£|2|Saint Helena Pound
        SLE|Le|2|Sierra Leonean Leone
        SOS|Sh|2|Somali Shilling
        SRD|$|2|Surinamese Dollar
        SSP|£|2|South Sudanese Pound
        STN|Db|2|São Tomé and Príncipe Dobra
        SYP|£|2|Syrian Pound
        SZL|E|2|Eswatini Lilangeni
        THB|฿|2|Thai Baht
        TJS|ЅМ|2|Tajikistani Somoni
        TMT|m|2|Turkmenistani Manat
        TND|د.ت|3|Tunisian Dinar
        TOP|T$|2|Tongan Paʻanga
        TRY|₺|2|Turkish Lira
        TTD|$|2|Trinidad and Tobago Dollar
        TVD|$|2|Tuvaluan Dollar
        TWD|$|2|New Taiwan Dollar
        TZS|Sh|2|Tanzanian Shilling
        UAH|₴|2|Ukrainian Hryvnia
        UGX|USh|0|Ugandan Shilling
        UYU|$|2|Uruguayan Peso
        UZS|so'm|2|Uzbekistani Som
        VES|Bs.|2|Venezuelan Bolívar
        VND|₫|0|Vietnamese Đồng
        VUV|VT|0|Vanuatu Vatu
        WST|T|2|Samoan Tālā
        XAF|FCFA|0|Central African CFA Franc
        XCD|$|2|East Caribbean Dollar
        XOF|CFA|0|West African CFA Franc
        XPF|₣|0|CFP Franc
        YER|﷼|2|Yemeni Rial
        ZAR|R|2|South African Rand
        ZMW|ZK|2|Zambian Kwacha
        ZWL|$|2|Zimbabwean Dollar
    """.trimIndent()

    val all: List<Currency> = TABLE.lines().map { line ->
        val parts = line.trim().split('|')
        Currency(parts[0], parts[1], parts[2].toInt(), parts[3])
    }

    val INR: Currency = all.first { it.code == "INR" }

    private val byCode: Map<String, Currency> = all.associateBy { it.code }

    // Only omitted legacy fields mean INR. An explicit, unknown code needs a definition.
    fun resolve(code: String?, snapshot: Currency?): Currency {
        val key = code ?: "INR"
        val currency = snapshot ?: requireNotNull(byCode[key]) { "Missing currency definition" }
        require(currency.code == key && currency == entry(key, currency.symbol, currency.decimals)) {
            "Invalid currency definition"
        }
        return currency
    }

    fun entry(raw: String, symbol: String, places: Int): Currency? {
        val code = raw.trim().uppercase(java.util.Locale.ROOT)
        byCode[code]?.let { return it }
        if (!code.matches(Regex("[A-Z]{3}")) || places !in 0..3 ||
            !symbol.matches(Regex("""[\p{L}\p{Sc}\p{M}.]{1,8}""")) ||
            symbol.none { it.isLetter() || it.category == CharCategory.CURRENCY_SYMBOL }) return null
        return Currency(code, symbol, places, code)
    }

    /** Lookup that never throws: an unknown code falls back to the rupee. */
    fun of(code: String?): Currency = byCode[code?.trim()?.uppercase()] ?: INR
}

/**
 * A country with its international calling code and the currency it usually bills in.
 *
 * [dial] has no plus sign: India is "91". The setup screen shows it with a plus.
 */
data class Country(
    val name: String,
    val iso: String,
    val dial: String,
    val currencyCode: String
) {
    val currency: Currency get() = Currencies.of(currencyCode)
    val dialDisplay: String get() = "+$dial"
}

/**
 * Offline country catalogue, sorted by name.
 *
 * Format: `name|ISO2|dial|currency`.
 */
object Countries {

    private val TABLE = """
        Afghanistan|AF|93|AFN
        Albania|AL|355|ALL
        Algeria|DZ|213|DZD
        Andorra|AD|376|EUR
        Angola|AO|244|AOA
        Antigua and Barbuda|AG|1268|XCD
        Argentina|AR|54|ARS
        Armenia|AM|374|AMD
        Aruba|AW|297|AWG
        Australia|AU|61|AUD
        Austria|AT|43|EUR
        Azerbaijan|AZ|994|AZN
        Bahamas|BS|1242|BSD
        Bahrain|BH|973|BHD
        Bangladesh|BD|880|BDT
        Barbados|BB|1246|BBD
        Belarus|BY|375|BYN
        Belgium|BE|32|EUR
        Belize|BZ|501|BZD
        Benin|BJ|229|XOF
        Bermuda|BM|1441|BMD
        Bhutan|BT|975|BTN
        Bolivia|BO|591|BOB
        Bosnia and Herzegovina|BA|387|BAM
        Botswana|BW|267|BWP
        Brazil|BR|55|BRL
        Brunei|BN|673|BND
        Bulgaria|BG|359|BGN
        Burkina Faso|BF|226|XOF
        Burundi|BI|257|BIF
        Cambodia|KH|855|KHR
        Cameroon|CM|237|XAF
        Canada|CA|1|CAD
        Cape Verde|CV|238|CVE
        Cayman Islands|KY|1345|KYD
        Central African Republic|CF|236|XAF
        Chad|TD|235|XAF
        Chile|CL|56|CLP
        China|CN|86|CNY
        Colombia|CO|57|COP
        Comoros|KM|269|KMF
        Congo|CG|242|XAF
        Congo (DRC)|CD|243|CDF
        Costa Rica|CR|506|CRC
        Côte d'Ivoire|CI|225|XOF
        Croatia|HR|385|EUR
        Cuba|CU|53|CUP
        Cyprus|CY|357|EUR
        Czechia|CZ|420|CZK
        Denmark|DK|45|DKK
        Djibouti|DJ|253|DJF
        Dominica|DM|1767|XCD
        Dominican Republic|DO|1809|DOP
        Ecuador|EC|593|USD
        Egypt|EG|20|EGP
        El Salvador|SV|503|USD
        Equatorial Guinea|GQ|240|XAF
        Eritrea|ER|291|ERN
        Estonia|EE|372|EUR
        Eswatini|SZ|268|SZL
        Ethiopia|ET|251|ETB
        Fiji|FJ|679|FJD
        Finland|FI|358|EUR
        France|FR|33|EUR
        Gabon|GA|241|XAF
        Gambia|GM|220|GMD
        Georgia|GE|995|GEL
        Germany|DE|49|EUR
        Ghana|GH|233|GHS
        Gibraltar|GI|350|GIP
        Greece|GR|30|EUR
        Greenland|GL|299|DKK
        Grenada|GD|1473|XCD
        Guatemala|GT|502|GTQ
        Guinea|GN|224|GNF
        Guinea-Bissau|GW|245|XOF
        Guyana|GY|592|GYD
        Haiti|HT|509|HTG
        Honduras|HN|504|HNL
        Hong Kong|HK|852|HKD
        Hungary|HU|36|HUF
        Iceland|IS|354|ISK
        India|IN|91|INR
        Indonesia|ID|62|IDR
        Iran|IR|98|IRR
        Iraq|IQ|964|IQD
        Ireland|IE|353|EUR
        Israel|IL|972|ILS
        Italy|IT|39|EUR
        Jamaica|JM|1876|JMD
        Japan|JP|81|JPY
        Jordan|JO|962|JOD
        Kazakhstan|KZ|7|KZT
        Kenya|KE|254|KES
        Kiribati|KI|686|AUD
        Kuwait|KW|965|KWD
        Kyrgyzstan|KG|996|KGS
        Laos|LA|856|LAK
        Latvia|LV|371|EUR
        Lebanon|LB|961|LBP
        Lesotho|LS|266|LSL
        Liberia|LR|231|LRD
        Libya|LY|218|LYD
        Liechtenstein|LI|423|CHF
        Lithuania|LT|370|EUR
        Luxembourg|LU|352|EUR
        Macao|MO|853|MOP
        Madagascar|MG|261|MGA
        Malawi|MW|265|MWK
        Malaysia|MY|60|MYR
        Maldives|MV|960|MVR
        Mali|ML|223|XOF
        Malta|MT|356|EUR
        Marshall Islands|MH|692|USD
        Mauritania|MR|222|MRU
        Mauritius|MU|230|MUR
        Mexico|MX|52|MXN
        Micronesia|FM|691|USD
        Moldova|MD|373|MDL
        Monaco|MC|377|EUR
        Mongolia|MN|976|MNT
        Montenegro|ME|382|EUR
        Morocco|MA|212|MAD
        Mozambique|MZ|258|MZN
        Myanmar|MM|95|MMK
        Namibia|NA|264|NAD
        Nauru|NR|674|AUD
        Nepal|NP|977|NPR
        Netherlands|NL|31|EUR
        New Zealand|NZ|64|NZD
        Nicaragua|NI|505|NIO
        Niger|NE|227|XOF
        Nigeria|NG|234|NGN
        North Macedonia|MK|389|MKD
        Norway|NO|47|NOK
        Oman|OM|968|OMR
        Pakistan|PK|92|PKR
        Palau|PW|680|USD
        Palestine|PS|970|ILS
        Panama|PA|507|PAB
        Papua New Guinea|PG|675|PGK
        Paraguay|PY|595|PYG
        Peru|PE|51|PEN
        Philippines|PH|63|PHP
        Poland|PL|48|PLN
        Portugal|PT|351|EUR
        Puerto Rico|PR|1787|USD
        Qatar|QA|974|QAR
        Romania|RO|40|RON
        Russia|RU|7|RUB
        Rwanda|RW|250|RWF
        Saint Kitts and Nevis|KN|1869|XCD
        Saint Lucia|LC|1758|XCD
        Saint Vincent and the Grenadines|VC|1784|XCD
        Samoa|WS|685|WST
        San Marino|SM|378|EUR
        São Tomé and Príncipe|ST|239|STN
        Saudi Arabia|SA|966|SAR
        Senegal|SN|221|XOF
        Serbia|RS|381|RSD
        Seychelles|SC|248|SCR
        Sierra Leone|SL|232|SLE
        Singapore|SG|65|SGD
        Slovakia|SK|421|EUR
        Slovenia|SI|386|EUR
        Solomon Islands|SB|677|SBD
        Somalia|SO|252|SOS
        South Africa|ZA|27|ZAR
        South Korea|KR|82|KRW
        South Sudan|SS|211|SSP
        Spain|ES|34|EUR
        Sri Lanka|LK|94|LKR
        Sudan|SD|249|SDG
        Suriname|SR|597|SRD
        Sweden|SE|46|SEK
        Switzerland|CH|41|CHF
        Syria|SY|963|SYP
        Taiwan|TW|886|TWD
        Tajikistan|TJ|992|TJS
        Tanzania|TZ|255|TZS
        Thailand|TH|66|THB
        Timor-Leste|TL|670|USD
        Togo|TG|228|XOF
        Tonga|TO|676|TOP
        Trinidad and Tobago|TT|1868|TTD
        Tunisia|TN|216|TND
        Turkey|TR|90|TRY
        Turkmenistan|TM|993|TMT
        Tuvalu|TV|688|AUD
        Uganda|UG|256|UGX
        Ukraine|UA|380|UAH
        United Arab Emirates|AE|971|AED
        United Kingdom|GB|44|GBP
        United States|US|1|USD
        Uruguay|UY|598|UYU
        Uzbekistan|UZ|998|UZS
        Vanuatu|VU|678|VUV
        Vatican City|VA|379|EUR
        Venezuela|VE|58|VES
        Vietnam|VN|84|VND
        Yemen|YE|967|YER
        Zambia|ZM|260|ZMW
        Zimbabwe|ZW|263|ZWL
    """.trimIndent()

    val all: List<Country> = TABLE.lines().map { line ->
        val parts = line.trim().split('|')
        Country(parts[0], parts[1], parts[2], parts[3])
    }.sortedBy { it.name }

    val INDIA: Country = all.first { it.iso == "IN" }

    private val byIso: Map<String, Country> = all.associateBy { it.iso }

    fun of(iso: String?): Country? = byIso[iso?.trim()?.uppercase()]

    fun validDial(dial: String): Boolean =
        dial.matches(Regex("[1-9][0-9]{0,2}")) || all.any { it.dial == dial }

    fun region(iso: String, name: String, dial: String, currency: Currency): Country? {
        if (!validDial(dial)) return null
        val known = of(iso)
        if (known != null) return known.copy(dial = dial)
        val label = name.trim()
        if (label.length !in 1..60 || label.none { it.isLetter() } || label.any { it.isISOControl() }) return null
        return Country(label, "", dial, currency.code)
    }

    /** Calling codes, longest first, so "+971" wins over "+9" and "+1". */
    private val dialCodes: List<Pair<String, Country>> =
        all.filter { it.dial.isNotEmpty() }
            .sortedByDescending { it.dial.length }
            .map { it.dial to it }

    /**
     * Split a typed phone number into a country and a national number.
     *
     * Returns null when the number has no recognisable country code. Leading zeros of the
     * national part are kept: they matter in many countries.
     */
    fun splitDial(raw: String): Pair<Country, String>? {
        if (!raw.trimStart().startsWith("+")) return null
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return null
        val match = dialCodes.firstOrNull { digits.startsWith(it.first) } ?: return null
        return match.second to digits.removePrefix(match.first)
    }
}

/**
 * Currency-aware money helpers.
 *
 * The arithmetic here is scale-free: every amount is a whole number of **minor units**, so
 * `qty x rate` and `percentage of base` give the same answer whatever the currency's precision.
 * Only presentation and parsing need to know [Currency.decimals].
 */
object Moneys {

    /** Group digits the Indian way for the rupee, the western way for anything else. */
    fun group(value: Long, currency: Currency): String =
        if (currency.isRupee) groupIndian(value) else groupWestern(value)

    private fun groupIndian(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val head = digits.substring(0, digits.length - 3)
        val tail = digits.substring(digits.length - 3)
        val sb = StringBuilder()
        var count = 0
        for (i in head.length - 1 downTo 0) {
            sb.append(head[i])
            count++
            if (count % 2 == 0 && i != 0) sb.append(',')
        }
        return sb.reverse().toString() + "," + tail
    }

    private fun groupWestern(value: Long): String {
        val digits = value.toString()
        val sb = StringBuilder()
        for ((index, ch) in digits.withIndex()) {
            if (index > 0 && (digits.length - index) % 3 == 0) sb.append(',')
            sb.append(ch)
        }
        return sb.toString()
    }

    /** Whole minor units -> plain decimal text with no symbol: 123450 -> "1234.50". */
    fun plain(minor: Long, currency: Currency): String {
        if (currency.isZeroDecimal) return minor.toString()
        val negative = minor < 0
        val abs = if (negative) -minor else minor
        val whole = abs / currency.scale
        val frac = abs % currency.scale
        val body = whole.toString() + "." + frac.toString().padStart(currency.decimals, '0')
        return if (negative) "-$body" else body
    }

    /** Editable text without trailing zeros: 123450 -> "1234.5", 100000 -> "1000". */
    fun text(minor: Long, currency: Currency): String {
        if (currency.isZeroDecimal) return minor.toString()
        val plain = plain(minor, currency)
        return if (plain.contains('.')) plain.trimEnd('0').trimEnd('.') else plain
    }

    /**
     * Amount with its symbol: "₹1,234.50", "$1,234.50", "¥1,234".
     *
     * Whole amounts drop the decimals unless [exact] asks for them, matching the rupee behaviour
     * the owner already knows.
     */
    fun format(minor: Long, currency: Currency, exact: Boolean = false): String {
        val negative = minor < 0
        val abs = if (negative) -minor else minor
        val whole = abs / currency.scale
        val frac = abs % currency.scale
        val showFrac = currency.decimals > 0 && (exact || frac != 0L)
        val body = if (showFrac) {
            group(whole, currency) + "." + frac.toString().padStart(currency.decimals, '0')
        } else {
            group(whole, currency)
        }
        return (if (negative) "-" else "") + currency.symbol + localNumber(body)
    }

    private fun localNumber(body: String): String = when (Money.language) {
        "fr" -> body.replace(',', '\u202f').replace('.', ',')
        "es" -> body.replace(',', '_').replace('.', ',').replace('_', '.')
        "ar" -> body.replace(',', '٬').replace('.', '٫')
        else -> body
    }

    /** Compact form for stat cards: ₹1.2L for rupees, $1.2M / $340k elsewhere. */
    fun short(minor: Long, currency: Currency): String {
        val major = BigDecimal.valueOf(minor, currency.decimals)
        val units = if (currency.isRupee) listOf(7 to "Cr", 5 to "L", 3 to "k")
            else listOf(9 to "B", 6 to "M", 3 to "k")
        val (power, suffix) = units.firstOrNull { major.abs() >= BigDecimal.TEN.pow(it.first) }
            ?: return format(minor, currency)
        val shown = major.movePointLeft(power).setScale(1, RoundingMode.HALF_UP)
        return currency.symbol + localNumber(shown.stripTrailingZeros().toPlainString()) + suffix
    }

    /** Typed amount -> whole minor units. "1,234.5" -> 123450 for a 2-decimal currency. */
    fun parse(raw: String, currency: Currency, max: Long = Money.MAX_PAISE): Long? {
        val cleaned = Money.cleanNumber(raw) ?: return null
        val dec = cleaned.toBigDecimalOrNull() ?: return null
        if (dec.signum() < 0) return null
        val minor = dec.multiply(BigDecimal.valueOf(currency.scale))
            .setScale(0, RoundingMode.HALF_UP)
            .let { try { it.longValueExact() } catch (_: ArithmeticException) { return null } }
        return if (minor in 0..max) minor else null
    }

    // Remove a single national trunk prefix only where applicable. In Italy a leading zero
    // is part of the number. Unknown plans keep the national digits the owner supplied.
    fun phoneParts(dial: String, national: String): String {
        val d = dial.removePrefix("+")
        val digits = national.filter { it in '0'..'9' }
        if (national.trimStart().startsWith("+")) return "+$digits"
        val n = if (d in setOf("91", "44", "33", "49", "61", "81", "971", "27", "64"))
            digits.removePrefix("0") else digits
        return "+$d$n"
    }

    fun validPhone(dial: String, national: String): Boolean {
        if (national.isBlank()) return true
        if (!Countries.validDial(dial) || national.any { it !in '0'..'9' }) return false
        val n = phoneParts(dial, national).removePrefix("+$dial")
        val lengths = when (dial) {
            "1", "91" -> 10..10
            "44" -> 9..10
            "971" -> 8..9
            "33", "34", "61" -> 9..9
            else -> 4..(15 - dial.length)
        }
        return n.length in lengths && n.any { it != '0' }
    }
}
