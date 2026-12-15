package com.snsr.urbill.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.data.sampleFor
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.*

@Composable
fun OnboardingHost(store: AppStore) {
    when (store.onboardingStep) {
        1 -> WelcomeScreen(store)
        2 -> SetupScreen(store)
        6 -> RegionScreen(store)
        3 -> SamplesScreen(store)
        5 -> RestoreScreen(store)
        else -> WelcomeScreen(store)
    }
}

@Composable
private fun OnboardingBack(store: AppStore, to: Int) {
    IconBtn(Icons.Filled.KeyboardArrowLeft, "Back", { store.onboardingStep = to }, size = 44.dp)
}

@Composable
fun WelcomeScreen(store: AppStore) {
    val c = U
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StoreAvatar(null, 44.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(tr("URbill"), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Text(tr("by SNSR"), fontSize = 12.sp, color = c.ink3)
            }
        }
        Spacer(Modifier.height(36.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(c.pastel("mint")),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(c.primary),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Storefront, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(40.dp)) }
                Spacer(Modifier.height(12.dp))
                Text(tr("Your shop. Your bills."), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            }
        }
        Spacer(Modifier.height(26.dp))
        Text(tr("Bill faster. Stay offline."), fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        Spacer(Modifier.height(8.dp))
        Text(tr("URbill is a small billing app for shops. It works with no internet, no login and no monthly fee. All data stays on your device."),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            color = c.ink2
        )
        Spacer(Modifier.height(24.dp))
        Btn("Create store", { store.onboardingStep = 2 }, full = true, size = BtnSize.LG, icon = Icons.Filled.Storefront)
        Spacer(Modifier.height(10.dp))
        Btn(
            "Restore backup",
            { store.onboardingStep = 5 },
            full = true,
            size = BtnSize.LG,
            variant = BtnVariant.OUTLINE,
            icon = Icons.Filled.CloudDownload
        )
        Spacer(Modifier.height(20.dp))
        NoteBox(
            "No login, subscription or advertisement. Every bill stays on this phone unless you export it.",
            icon = Icons.Outlined.Info
        )
        Spacer(Modifier.height(22.dp))
        Text(tr("URbill by SNSR · Developer SNSR"), fontSize = 12.sp, color = c.ink3)
    }
}

@Composable
fun SetupScreen(store: AppStore) {
    val c = U
    var name by remember { mutableStateOf(store.state.store.name) }
    var address by remember { mutableStateOf(store.state.store.address) }
    var phone by remember { mutableStateOf(store.state.store.phone) }
    var logo by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf(false) }
    val logos = listOf("🛍️", "🏪", "🥬", "🍞", "🐟", "☕", "💊", "🧵", "🧁", "🔧")

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OnboardingBack(store, 1)
            Text(tr("Set up your store"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(tr("Only the store name is required. You can change everything later in Settings."), fontSize = 13.sp, color = c.ink2)
            Spacer(Modifier.height(16.dp))
            Field(
                "Store name", name,
                { v -> name = v; nameError = false },
                placeholder = "e.g. Ayisha Stores",
                error = if (nameError) "Enter a store name" else null
            )
            Spacer(Modifier.height(12.dp))
            Field("Address", address, { address = it }, placeholder = "Street, area, city", optional = true, multiline = true)
            Spacer(Modifier.height(12.dp))
            Field(
                "Phone number", phone, { phone = it }, placeholder = "+91 98470 12345",
                optional = true, keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone,
                hint = "Any country's number. Include the country code."
            )
            Spacer(Modifier.height(12.dp))
            Spacer(Modifier.height(20.dp))
            SectionLabel("Store logo")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Add a logo or emoji"), fontSize = 14.sp, color = c.ink, modifier = Modifier.weight(1f))
                if (logo != null) {
                    Text(tr("Clear"), fontSize = 12.sp, color = c.danger, modifier = Modifier.clickable { logo = null }.padding(8.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                logos.take(5).forEach { l ->
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (logo == l) c.primarySoft else c.surface)
                            .border(if (logo == l) 2.dp else 1.dp, if (logo == l) c.primary else c.line, CircleShape)
                            .clickable { logo = l },
                        contentAlignment = Alignment.Center
                    ) { Text(l, fontSize = 21.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                logos.drop(5).forEach { l ->
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (logo == l) c.primarySoft else c.surface)
                            .border(if (logo == l) 2.dp else 1.dp, if (logo == l) c.primary else c.line, CircleShape)
                            .clickable { logo = l },
                        contentAlignment = Alignment.Center
                    ) { Text(l, fontSize = 21.sp) }
                }
            }
            Spacer(Modifier.height(22.dp))
            NoteBox("Your data stays on this device. Backups are created only when you ask.", icon = Icons.Filled.Lock)
            Spacer(Modifier.height(20.dp))
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).navigationBarsPadding()) {
            Btn(
                "Continue",
                {
                    if (name.trim().isEmpty()) nameError = true
                    else store.finishSetup(name.trim(), address, phone, store.state.store.taxId, logo)
                },
                full = true,
                size = BtnSize.LG
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Country and currency                                               */
/* ------------------------------------------------------------------ */

/**
 * First-install country, calling code and billing currency.
 *
 * Everything is bundled and manual, so this step asks for no location permission and makes no
 * network call. The suggestion comes from the chosen country; the owner can override the currency,
 * and both stay editable in Settings afterwards.
 */
@Composable
fun RegionScreen(store: AppStore) {
    Column(Modifier.fillMaxSize().background(U.bg).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OnboardingBack(store, 2)
            Text(tr("Country & currency"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            RegionFields(store, "Continue") { store.finishRegion() }
        }
    }
}

@Composable
internal fun RegionFields(store: AppStore, action: String, done: () -> Unit) {
    val s = store.state
    // The country's own calling code, independent of a saved custom override.
    val catalogDial = RegionForm.defaultDial(s.countryIso, s.country.dial)
    var country by remember { mutableStateOf(s.country) }
    var custom by remember { mutableStateOf(s.customCountry != null) }
    var name by remember { mutableStateOf(s.customCountry.orEmpty()) }
    // A saved override from an older version is kept as an explicit custom code, never dropped.
    var customDial by remember {
        mutableStateOf(RegionForm.customDialSelected(s.countryIso, s.customCountry, s.callingCode))
    }
    var defaultDial by remember { mutableStateOf(catalogDial) }
    var dial by remember { mutableStateOf(s.callingCode?.takeIf { Countries.validDial(it) } ?: catalogDial) }
    var code by remember { mutableStateOf(s.currency.code) }
    var symbol by remember { mutableStateOf(s.currency.symbol) }
    var places by remember { mutableStateOf(s.currency.decimals) }
    // Custom currency fields appear only when the shop already uses one or the owner asks for one.
    var customCurrency by remember { mutableStateOf(RegionForm.customCurrencySelected(s.currency)) }
    var picker by remember { mutableStateOf("") }
    fun choose(c: Currency) {
        code = c.code
        symbol = c.symbol
        places = c.decimals
        if (Currencies.all.any { it.code == c.code && it.symbol == c.symbol && it.decimals == c.decimals }) customCurrency = false
    }
    val known = Currencies.all.firstOrNull { it.code == code }
    val currency = Currencies.entry(code, symbol, places)
    val selected = currency?.let { Countries.region(if (custom) "" else country.iso, name, dial, it) }
    val blocked = s.hasPricedDraft && currency != s.currency
    val otherPrices = (s.products.map { it.currency } + s.charges.filter { it.method == "fixed" }.map { it.currency })
        .distinct().filter { c -> Currencies.all.none { it.code == c.code } }

    Spacer(Modifier.height(12.dp))
    SectionLabel("Country or region")
    CardBox(pad = 0.dp) {
        RowItem(if (custom) tr("Choose country") else country.name, tr("Search country or code"),
            Icons.Filled.Public, U.pastel("mint"), onClick = { picker = "country" })
    }
    CheckRow(custom, { checked ->
        custom = checked
        if (checked) {
            customDial = true
        } else {
            customDial = false
            dial = Countries.of(country.iso)?.dial ?: dial
            defaultDial = dial
        }
    }, "Enter country manually")
    if (custom) Field("Country or region", name, { name = it }, maxChars = 60)
    Spacer(Modifier.height(8.dp))
    // A compact, clearly labelled calling code. It is filled from the chosen country, faded and
    // not editable until the owner ticks "Use custom calling code".
    Row(verticalAlignment = Alignment.Bottom) {
        Box(Modifier.width(170.dp)) {
            Field(
                label = "Country calling code",
                value = if (customDial) dial else defaultDial,
                onChange = { raw -> if (customDial) dial = raw.filter { it.isDigit() }.take(4) },
                prefix = "+",
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                enabled = customDial,
                error = if (customDial && !Countries.validDial(dial)) "Enter a calling code without a leading zero." else null
            )
        }
    }
    CheckRow(customDial, { checked ->
        customDial = checked
        if (checked) {
            if (custom) defaultDial = dial
        } else {
            // Unchecked always returns to the chosen country's own code.
            dial = Countries.of(country.iso)?.dial ?: defaultDial
            defaultDial = dial
        }
    }, "Use custom calling code")
    Spacer(Modifier.height(8.dp))
    SectionLabel("Billing currency")
    CardBox(pad = 0.dp) {
        RowItem(known?.name ?: tr("Custom currency"), tr("Search currency or code"),
            Icons.Filled.Payments, U.pastel("lavender"), onClick = { picker = "currency" })
    }
    if (otherPrices.isNotEmpty()) ChipFlow {
        otherPrices.forEach { c -> ChoiceChip("$c · ${c.decimals}", c == currency) { choose(c) } }
    }
    Spacer(Modifier.height(6.dp))
    CheckRow(customCurrency, { checked ->
        customCurrency = checked
        if (!checked) {
            // Back to a bundled currency: keep a known code, otherwise fall back to INR.
            choose(Currencies.all.firstOrNull { it.code == code } ?: Currencies.INR)
        }
    }, "Use custom currency")
    if (customCurrency) {
        Field("Currency code", code, { raw ->
            code = raw.uppercase(java.util.Locale.ROOT).filter { it.isLetter() }.take(3)
            Currencies.all.firstOrNull { it.code == code }?.let { c ->
                symbol = c.symbol
                places = c.decimals
            }
        }, maxChars = 3, hint = "Use three letters. For a new code, set a symbol and decimals.")
        if (known == null) {
            Field("Currency symbol", symbol, { symbol = it.take(8) }, maxChars = 8, hint = "Use letters or a currency sign.")
            SectionLabel("Decimal places")
            ChipFlow { (0..3).forEach { n -> ChoiceChip(n.toString(), places == n) { places = n } } }
        }
    }
    Spacer(Modifier.height(12.dp))
    if (currency != null) Text("${currency.code} · ${Money.inr(12_345, true, currency)}", color = U.ink)
    Spacer(Modifier.height(12.dp))
    NoteBox("Only matching products and fixed charges apply. Prices and saved bills stay in their original currency.",
        icon = Icons.Filled.Lock)
    if (blocked || selected == null) {
        Spacer(Modifier.height(8.dp))
        NoteBox(when {
            !Countries.validDial(dial) -> "Enter a calling code without a leading zero."
            currency == null -> "Check currency code and symbol."
            selected == null -> "Enter a country name."
            else -> "Finish or clear the open bill first."
        })
    }
    Spacer(Modifier.height(16.dp))
    Btn(action, {
        if (currency != null && selected != null && store.saveRegion(selected, currency)) done()
    }, full = true, size = BtnSize.LG, enabled = selected != null && !blocked)
    Spacer(Modifier.height(20.dp))
    if (picker == "country") {
        CountryPickerSheet(title = "Country or region",
            onPick = {
                country = it
                custom = false
                name = ""
                defaultDial = it.dial
                dial = it.dial
                customDial = false
                choose(it.currency)
                picker = ""
            }, onClose = { picker = "" })
    }
    if (picker == "currency") CurrencyPickerSheet(code, { choose(it); picker = "" }, { picker = "" })
}

@Composable
fun SamplesScreen(store: AppStore) {
    val c = U
    val s = store.state
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(tr("You're ready"), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Spacer(Modifier.height(6.dp))
            Text(tr("Four sample products are ready"), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.ink)
            Spacer(Modifier.height(4.dp))
            Text(
                tr("Edit a sample to make it yours. Its Demo badge goes away after you save changes."),
                fontSize = 13.sp, lineHeight = 19.sp, color = c.ink2
            )
            Spacer(Modifier.height(14.dp))
            FRESH_SAMPLE_PRODUCTS.forEach { sample ->
                val p = sample.sampleFor(s.currency)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.surface)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(c.pastel(p.color)),
                        contentAlignment = Alignment.Center
                    ) { ProductVisual(p.visual, 44.dp, p.name, ring = false) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text("${inr(p.pricePaise)}${unitSuffix(p.unit)}", fontSize = 12.sp, color = c.ink3)
                    }
                    TagChip("Demo", "amber")
                }
            }
            Spacer(Modifier.height(8.dp))
            NoteBox("Barcode scanning uses the camera. PDF, sharing, backup and update checks run on this phone; updates need internet.", tone = "amber", icon = Icons.Outlined.Info)
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).navigationBarsPadding()) {
            Btn("Get started", { store.finishOnboarding(false) }, full = true, size = BtnSize.LG, icon = Icons.Filled.Storefront)
            Spacer(Modifier.height(8.dp))
            Btn(
                "Start tutorial",
                { store.finishOnboarding(true) },
                full = true,
                size = BtnSize.LG,
                variant = BtnVariant.OUTLINE
            )
        }
    }
}

@Composable
fun RestoreScreen(store: AppStore) {
    val c = U
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OnboardingBack(store, 1)
            Column {
                Text(tr("Restore backup"), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Text(tr("Choose a URbill backup file"), fontSize = 12.sp, color = c.ink3)
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            BackupRestoreBlock(store, allowBackup = false)
            Spacer(Modifier.height(20.dp))
        }
    }
}
