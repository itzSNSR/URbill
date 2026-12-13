package com.snsr.urbill.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.BrandMark
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlinx.coroutines.delay

/* ------------------------------------------------------------------ */
/* Shared pieces                                                      */
/* ------------------------------------------------------------------ */

@Composable
private fun Group(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = 18.dp)) {
        SectionLabel(title)
        CardBox(pad = 0.dp) { content() }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    sub: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    on: Boolean,
    onChange: (Boolean) -> Unit,
    showDivider: Boolean = true
) {
    RowItem(title = title, sub = sub, icon = icon, trailing = {
        UrbSwitch(on = on, onChange = onChange, label = title)
    }, showDivider = showDivider)
}

@Composable
private fun Page(title: String, sub: String? = null, back: () -> Unit, footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    ScreenScaffold(title = title, sub = sub, onBack = back, footer = footer) {
        Column(Modifier.padding(horizontal = 14.dp)) { content() }
    }
}

private fun appVersion(context: android.content.Context): Pair<String, Int> {
    return try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
        (info.versionName ?: com.snsr.urbill.BuildConfig.VERSION_NAME) to code
    } catch (_: Exception) {
        com.snsr.urbill.BuildConfig.VERSION_NAME to com.snsr.urbill.BuildConfig.VERSION_CODE
    }
}

/* ------------------------------------------------------------------ */
/* Entry                                                              */
/* ------------------------------------------------------------------ */

@Composable
fun SettingsScreen(store: AppStore, page: String) {
    when (page) {
        "set-store" -> StoreInfoPage(store)
        "set-region" -> RegionPage(store)
        "set-appearance" -> AppearancePage(store)
        "set-billing" -> BillingPrefsPage(store)
        "set-charges" -> ChargesPage(store)
        "set-notifications" -> NotificationsPage(store)
        "set-barcode" -> BarcodePage(store)
        "set-payments" -> PaymentsPage(store)
        "set-receipt" -> ReceiptPage(store)
        "set-printer" -> PrinterPage(store)
        "set-language" -> LanguagePage(store)
        "set-data" -> DataPage(store)
        "set-backup" -> BackupPage(store)
        "set-tutorials" -> TutorialsPage(store)
        "announcements" -> AnnouncementsPage(store)
        "about" -> AboutPage(store)
        "update" -> UpdateSettingsPage(store)
        else -> SettingsHome(store)
    }
}

/* ------------------------------------------------------------------ */
/* Home                                                               */
/* ------------------------------------------------------------------ */

@Composable
fun SettingsHome(store: AppStore) {
    val s = store.state
    val c = U
    val unread = store.unreadAnnouncements().size
    ScreenScaffold(
        title = "Settings",
        // The root Settings page keeps a visible back arrow beside its title; the bell stays right.
        // Back returns to the tab it was opened from, which still holds its cart, search, filter,
        // category and scroll position.
        onBack = { store.pop() },
        actions = {
            Box {
                IconBtn(Icons.Filled.Notifications, "Announcements", { store.push(Route.Settings("announcements")) }, size = 44.dp)
                if (unread > 0) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 3.dp, end = 3.dp)
                            .size(17.dp)
                            .clip(CircleShape)
                            .background(c.danger),
                        contentAlignment = Alignment.Center
                    ) { Text("$unread", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                }
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 14.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(c.pastel("mint"))
                    .clickable { store.push(Route.Settings("set-store")) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StoreLogo(s.store, 56.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.store.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1)
                    Text(tr("URbill by SNSR"), fontFamily = Inter, fontSize = 12.5.sp, color = c.ink2, maxLines = 1)
                    Text("v${com.snsr.urbill.BuildConfig.VERSION_NAME} · ${languageName(s.language)}", fontFamily = Inter, fontSize = 12.sp, color = c.ink3, maxLines = 1)
                }
                Icon(Icons.Filled.Storefront, contentDescription = null, tint = c.ink3, modifier = Modifier.size(20.dp))
            }

            if (s.sampleMode) {
                Row(
                    Modifier
                        .padding(top = 12.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.warnSoft)
                        .clickable { store.push(Route.Settings("set-data")) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = c.warn, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(9.dp))
                    Text(tr("Samples and demo bills are on. Start real billing in Data & storage."), fontSize = 12.sp, color = c.warn, modifier = Modifier.weight(1f))
                }
            }

            /*
             * One page for the store's whole identity. The logo and the signature used to sit in
             * three separate places (a row, a bottom sheet and its own screen), which is what made
             * the two crashes hard to find and the settings hard to use. They are now sections of
             * the single Store & branding page.
             */
            Group("Store & branding") {
                RowItem("Store & branding", "Name, address, logo and signature", Icons.Filled.Storefront, c.pastel("mint"), onClick = { store.push(Route.Settings("set-store")) }, showDivider = true)
                RowItem(
                    "Country & currency",
                    "${s.country.name} · +${s.country.dial} · ${s.currency.code}",
                    Icons.Filled.Public,
                    c.pastel("blue"),
                    onClick = { store.push(Route.Settings("set-region")) }
                )
            }

            Group("Appearance") {
                RowItem("Theme", themeName(s.theme), Icons.Filled.Palette, c.pastel("lavender"), onClick = { store.push(Route.Settings("set-appearance")) })
            }

            Group("Billing") {
                RowItem("Billing preferences", "Bill number prefix and receipt footer", Icons.Filled.ReceiptLong, c.pastel("yellow"), onClick = { store.push(Route.Settings("set-billing")) }, showDivider = true)
                RowItem("Taxes & additional charges", taxSummary(s), Icons.Filled.Add, c.pastel("mint"), onClick = { store.push(Route.Settings("set-charges")) }, showDivider = true, modifier = Modifier.tutorialAnchor("settings.charges"))
                RowItem("Payments", if (s.currency.isRupee) s.store.upiId.ifBlank { "UPI ID not set" } else s.currency.code, Icons.Filled.Settings, c.pastel("peach"), onClick = { store.push(Route.Settings("set-payments")) }, showDivider = true)
                RowItem("Barcode & scanner", if (s.barcode.enabled) "On · centre scanner shown" else "Off · four equal tabs", Icons.Filled.QrCodeScanner, c.pastel("blue"), onClick = { store.push(Route.Settings("set-barcode")) })
            }

            Group("Receipt & printing") {
                RowItem("Receipt templates", "${templateName(s.receiptTemplate)} · ${s.paper.label}", Icons.Filled.ReceiptLong, c.pastel("yellow"), onClick = { store.push(Route.Settings("set-receipt")) }, showDivider = true)
                RowItem("Printer", if (s.printer.connected) s.printer.name else "Not connected", Icons.Filled.Print, c.pastel("pink"), onClick = { store.push(Route.Settings("set-printer")) }, trailing = {
                    TagChip(if (s.printer.connected) "Ready" else "Offline", if (s.printer.connected) "green" else "amber")
                })
            }

            Group("Language") {
                RowItem("App language", languageName(s.language), Icons.Filled.Language, c.pastel("blue"), onClick = { store.push(Route.Settings("set-language")) })
            }

            Group("Notifications") {
                RowItem("Developer announcements", if (unread > 0) "$unread unread" else "All read", Icons.Filled.Notifications, c.pastel("pink"), onClick = { store.push(Route.Settings("announcements")) }, showDivider = true)
                RowItem("Notification settings", if (s.notifAnnouncements) "On" else "Off", Icons.Filled.Settings, c.pastel("coral"), onClick = { store.push(Route.Settings("set-notifications")) })
            }

            Group("Data & storage") {
                RowItem("Archived bills", "${s.bills.count { it.archived }} archived · counted in statistics", Icons.Filled.Archive, c.pastel("lavender"), onClick = { store.push(Route.Archived) }, showDivider = true)
                RowItem("Import & export", "Bills, products and reports", Icons.Filled.Download, c.pastel("yellow"), onClick = { store.push(Route.Settings("set-data")) }, showDivider = true)
                RowItem("Backup & restore", "Last: ${s.lastBackup}", Icons.Filled.Upload, c.pastel("blue"), onClick = { store.push(Route.Settings("set-backup")) })
            }

            Group("Help") {
                RowItem("Tutorials", "${s.tutorialsSeen.size}/${TUTORIALS.size} completed · replay anytime", Icons.Filled.Settings, c.pastel("mint"), onClick = { store.push(Route.Settings("set-tutorials")) }, showDivider = true)
                RowItem("Quick guide", "A short tour of URbill", Icons.Filled.Info, c.pastel("peach"), onClick = { store.push(Route.QuickGuide) })
            }

            Group("App") {
                RowItem("About URbill", "URbill by SNSR · v${com.snsr.urbill.BuildConfig.VERSION_NAME}", Icons.Filled.Info, c.pastel("blue"), onClick = { store.push(Route.Settings("about")) }, showDivider = true)
                RowItem("Check for update", "Real check · GitHub releases", Icons.Filled.Refresh, c.pastel("yellow"), onClick = { store.push(Route.Settings("update")) })
            }

            Text(tr("URbill by SNSR · Offline-first billing"),
                fontSize = 11.sp,
                color = c.ink3,
                modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

private fun themeName(mode: ThemeMode): String = when (mode) {
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
    ThemeMode.SYSTEM -> "Follow system"
    ThemeMode.AMOLED -> "AMOLED black"
}

private fun languageName(code: String): String = when (code) {
    "ml" -> "മലയാളം"
    "hi" -> "हिन्दी"
    "ta" -> "தமிழ்"
    "te" -> "తెలుగు"
    "ar" -> "العربية"
    "es" -> "Español"
    "fr" -> "Français"
    else -> "English"
}

private fun templateName(t: ReceiptTemplate): String = when (t) {
    ReceiptTemplate.MODERN -> "Modern"
    ReceiptTemplate.MINIMAL -> "Minimal"
    ReceiptTemplate.THERMAL -> "Thermal"
}

private fun taxSummary(s: AppState): String {
    val active = s.billingCharges.filter { it.enabled }
    if (active.isEmpty()) return "No taxes or charges"
    return active.joinToString(" · ") { it.name }
}

@Composable
private fun chargeMethodText(ch: Charge): String = when (ch.method) {
    "fixed" -> tr("Fixed") + " ${ch.currency.code} ${inr(ch.value, currency = ch.currency)}"
    "manual" -> tr("Manual")
    else -> "${Money.bpText(ch.value.toInt())}%"
}

/* ------------------------------------------------------------------ */
/* Store information                                                  */
/* ------------------------------------------------------------------ */

@Composable
private fun StoreInfoPage(store: AppStore) {
    val s = store.state
    val c = U
    var name by remember { mutableStateOf(s.store.name) }
    var address by remember { mutableStateOf(s.store.address) }
    var phone by remember { mutableStateOf(s.store.phone) }
    var thanks by remember { mutableStateOf(s.thanks) }
    val pickLogo = rememberBrandImagePicker(store, logo = true, savedMessage = "Logo added · centre crop applied") { saved ->
        store.useLogo(saved)
    }

    Page("Store & branding", "Name, address, logo and signature", { store.pop() }, footer = {
        Btn("Save store details", {
            store.set { st -> st.copy(store = st.store.copy(name = name.trim(), address = address.trim(), phone = phone.trim()), thanks = thanks) }
            store.toast("Store details saved")
            store.pop()
        }, full = true, size = BtnSize.LG, enabled = name.isNotBlank())
    }) {
        Spacer(Modifier.height(10.dp))

        // The saved logo, not the emoji placeholder. This is the picture that goes on the receipt.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (s.store.logoPath != null) {
                StoredImage(s.store.logoPath, 72.dp, 18.dp)
            } else {
                StoreAvatar(s.store.logoEmoji.takeIf { s.store.hasLogo }, 72.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (s.store.logoPath != null) "Store logo" else "No logo yet",
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink
                )
                Text(
                    if (s.store.logoPath != null) "Cropped to a square and kept on this phone"
                    else "Add a picture, or pick an emoji below",
                    fontSize = 12.sp, color = c.ink3
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Btn(
            if (s.store.logoPath != null) "Replace logo" else "Upload from gallery",
            { pickLogo() },
            full = true,
            icon = Icons.Filled.Upload,
            variant = BtnVariant.PRIMARY
        )
        Spacer(Modifier.height(8.dp))
        RowItem(
            "Logo emoji",
            s.store.logoEmoji.ifBlank { "Not chosen" },
            Icons.Filled.Edit,
            c.pastel("lavender"),
            onClick = { store.openSheet(SheetRoute.LogoPick) }
        )
        ToggleRow(
            "Show logo on receipts",
            "Independent of the signature",
            on = s.showLogo,
            onChange = { v -> store.set { it.copy(showLogo = v) } }
        )
        if (s.store.logoPath != null) {
            Spacer(Modifier.height(6.dp))
            Text(tr("Remove logo"),
                fontSize = 12.sp,
                color = c.danger,
                modifier = Modifier.clickable {
                    store.removeLogo()
                    store.set { it.copy(showLogo = false) }
                    store.toast("Logo removed")
                }.padding(vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(16.dp))

        Field("Store name", name, { name = it }, placeholder = "My Store")
        Spacer(Modifier.height(12.dp))
        Field("Address", address, { address = it }, multiline = true, placeholder = "Street, city, PIN")
        Spacer(Modifier.height(12.dp))
        Field(
            "Phone",
            phone,
            { phone = it },
            keyboardType = KeyboardType.Phone,
            placeholder = "+91 98470 12345",
            hint = "Printed exactly as typed. Include the country code if your shop has one."
        )
        Spacer(Modifier.height(12.dp))
        Field("Receipt footer", thanks, { thanks = it }, optional = true, multiline = true, maxChars = 120)
        Spacer(Modifier.height(16.dp))

        // Signature lives here too, and keeps its own two switches.
        Group("Signature") {
            RowItem(
                "Upload a signature",
                if (s.signature.isEmpty() && s.signatureImage == null) "Not added" else "Added",
                Icons.Filled.Edit,
                c.pastel("peach"),
                onClick = { store.push(Route.Signature) }
            )
            ToggleRow(
                "Show signature on receipts",
                "Prints below the paid stamp",
                on = s.showSignature,
                onChange = { v -> store.set { it.copy(showSignature = v) } }
            )
            ToggleRow(
                "Paid receipts only",
                "Hidden on unpaid bills",
                on = s.signaturePaidOnly,
                onChange = { v -> store.set { it.copy(signaturePaidOnly = v) } }
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Country and currency                                               */
/* ------------------------------------------------------------------ */

/**
 * Country, calling code and billing currency.
 *
 * Both lists are bundled and manual, so no location permission and no network are used. Changing
 * the currency is refused while the cart holds money: those amounts are stored in the old
 * currency's minor units, and reinterpreting them would silently rewrite prices.
 */
@Composable
private fun RegionPage(store: AppStore) {
    Page("Country & currency", tr("Billing currency"), { store.pop() }) {
        RegionFields(store, "Save") { store.pop() }
    }
}

/* ------------------------------------------------------------------ */
/* Appearance                                                         */
/* ------------------------------------------------------------------ */

@Composable
private fun AppearancePage(store: AppStore) {
    val s = store.state
    val c = U
    Page("Appearance", "Theme and accent colour", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                StoreLogo(s.store, 44.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.store.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1)
                    Text("Preview · ${themeName(s.theme)}", fontSize = 12.sp, color = c.ink3)
                }
                TagChip(inr(250.0), "green")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TagChip("Milk", "blue")
                TagChip("Chicken", "amber")
                TagChip("Rice", "neutral")
            }
        }
        SectionLabel("Theme")
        Column(Modifier.padding(top = 4.dp)) {
            ThemeMode.entries.forEach { mode ->
                RadioRow(on = s.theme == mode, onClick = { store.set { it.copy(theme = mode) } }, label = themeName(mode), sub = when (mode) {
                    ThemeMode.LIGHT -> "Default for URbill"
                    ThemeMode.DARK -> "Soft dark surfaces"
                    ThemeMode.AMOLED -> "True black panels"
                    ThemeMode.SYSTEM -> "Follow the phone setting"
                })
            }
        }
        SectionLabel("Accent colour")
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Accent.entries.forEach { a ->
                val on = s.accent == a
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { store.set { it.copy(accent = a) } }) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(Color(a.dark)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (on) Icon(Icons.Filled.Check, contentDescription = a.label, tint = c.bg, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(a.label.split(" ").last(), fontSize = 10.sp, color = if (on) c.ink else c.ink3)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        NoteBox("The receipt is always printed on a white background, in every theme.")
    }
}

/* ------------------------------------------------------------------ */
/* Billing preferences                                                */
/* ------------------------------------------------------------------ */

@Composable
private fun BillingPrefsPage(store: AppStore) {
    val s = store.state
    Page("Billing preferences", "Bill numbers, taxes and defaults", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        Field("Bill number prefix", s.billPrefix, { v -> store.set { it.copy(billPrefix = v) } }, maxChars = 8, hint = "The next bill continues from the last number.")
        Spacer(Modifier.height(12.dp))
        Field("Receipt footer", s.thanks, { v -> store.set { it.copy(thanks = v) } }, multiline = true, maxChars = 120)
        Group("Taxes & additional charges") {
            RowItem(
                "Manage taxes and charges",
                taxSummary(s),
                Icons.Filled.Add,
                onClick = { store.push(Route.Settings("set-charges")) },
                showDivider = true
            )
        }
        Group("Signature") {
            ToggleRow("Show signature", "On the receipt", on = s.showSignature, onChange = { v -> store.set { it.copy(showSignature = v) } }, showDivider = true)
            ToggleRow("Paid receipts only", "Hide it on unpaid bills", on = s.signaturePaidOnly, onChange = { v -> store.set { it.copy(signaturePaidOnly = v) } }, showDivider = false)
        }
        Spacer(Modifier.height(16.dp))
        NoteBox("Discount is off by default. Each bill can add a discount when you need one.")
    }
}

/* ------------------------------------------------------------------ */
/* Barcode                                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun BarcodePage(store: AppStore) {
    val s = store.state
    Page("Barcode & scanner", "Real camera scanning, fully offline", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Barcode billing"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text(tr("Scan barcodes to add items to the bill."), fontSize = 12.5.sp, color = U.ink3)
                }
                UrbSwitch(on = s.barcode.enabled, onChange = { v ->
                    store.set { it.copy(barcode = it.barcode.copy(enabled = v)) }
                    store.toast(if (v) "Barcode billing on · scanner added" else "Barcode billing off · scanner hidden")
                }, label = "Barcode billing")
            }
        }
        FadeBox(s.barcode.enabled) {
            Column {
                Group("Scan behaviour") {
                    ToggleRow("Continuous scanning", "Keep the camera open after each item", on = s.barcode.continuous, onChange = { v -> store.set { it.copy(barcode = it.barcode.copy(continuous = v)) } }, showDivider = true)
                    ToggleRow("Sound after a scan", null, on = s.barcode.sound, onChange = { v -> store.set { it.copy(barcode = it.barcode.copy(sound = v)) } }, showDivider = true)
                    ToggleRow("Vibration after a scan", null, on = s.barcode.vibrate, onChange = { v -> store.set { it.copy(barcode = it.barcode.copy(vibrate = v)) } })
                }
            }
        }
        Group("Saved barcodes") {
            RowItem("Reset saved barcodes", "${s.products.sumOf { it.barcodes.size }} codes on ${s.products.count { it.barcodes.isNotEmpty() }} items", Icons.Filled.Warning, onClick = { store.openDialog(DialogRoute.ResetBarcode) })
        }
        Spacer(Modifier.height(16.dp))
        NoteBox("The camera opens only while the scanner is on screen and closes when you leave it. Decoding uses the decoder bundled inside the app, so scanning works in airplane mode. No photo or video is saved.", "green", Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Payments                                                           */
/* ------------------------------------------------------------------ */

@Composable
private fun PaymentsPage(store: AppStore) {
    val s = store.state
    var add by remember { mutableStateOf("") }
    Page("Payments", if (s.currency.isRupee) "UPI and custom payment names" else s.currency.code, { store.pop() }) {
        if (s.currency.isRupee) {
        Spacer(Modifier.height(10.dp))
        Field(
            "UPI ID",
            s.store.upiId,
            { v -> store.setStore { it.copy(upiId = v.trim()) } },
            placeholder = "shop@bank",
            leadingIcon = Icons.Filled.Settings,
            error = if (s.store.upiId.isNotBlank() && !isValidUpiId(s.store.upiId)) "Use the form name@bank, for example shop@okhdfcbank" else null,
            hint = "Used only to build the payment QR on checkout. It is stored on this phone."
        )
        Spacer(Modifier.height(10.dp))
        NoteBox("The UPI QR on checkout is built on this phone from this ID and the bill amount. The app never contacts a bank and never confirms a payment by itself.", "green", Icons.Filled.Info)
        }
        Group("Custom payment names") {
            if (s.customPayMethods.isEmpty()) {
                RowItem("No custom names yet", "Add Card, Bank transfer or any method you use")
            } else {
                s.customPayMethods.forEachIndexed { i, name ->
                    RowItem(name, "Recorded as paid", trailing = {
                        IconBtn(Icons.Filled.Delete, "Remove $name", { store.set { it.copy(customPayMethods = it.customPayMethods - name) } }, tone = "danger", size = 36.dp)
                    }, showDivider = i != s.customPayMethods.lastIndex)
                }
            }
            Column(Modifier.padding(16.dp)) {
                Field("New method", add, { add = it }, placeholder = "Card", maxChars = 30)
                Spacer(Modifier.height(8.dp))
                Btn("Add payment name", {
                    val clean = add.trim().take(30)
                    if (clean.isNotEmpty()) {
                        store.set { it.copy(customPayMethods = (it.customPayMethods + clean).distinct()) }
                        add = ""
                        store.toast("$clean added")
                    }
                }, variant = BtnVariant.TONAL, icon = Icons.Filled.Add, enabled = add.isNotBlank())
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Receipt                                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun ReceiptPage(store: AppStore) {
    val s = store.state
    Page("Receipt & printing", "Template, paper and receipt blocks", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        SectionLabel("Template")
        Column {
            ReceiptTemplate.entries.forEach { t ->
                RadioRow(
                    on = s.receiptTemplate == t,
                    onClick = { store.set { it.copy(receiptTemplate = t) } },
                    label = templateName(t),
                    sub = when (t) {
                        ReceiptTemplate.MODERN -> "Branded header with soft blocks"
                        ReceiptTemplate.MINIMAL -> "Plain lines, no decoration"
                        ReceiptTemplate.THERMAL -> "Narrow layout for thermal rolls"
                    }
                )
            }
        }
        SectionLabel("Paper size")
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperSize.entries.forEach { p ->
                ChoiceChip(p.label, s.paper == p) { store.set { it.copy(paper = p) } }
            }
        }
        Group("Receipt blocks") {
            ToggleRow("Show logo on bill", "Off by default. The saved logo is kept.", on = s.showLogo, onChange = { v -> store.set { it.copy(showLogo = v) } }, showDivider = true)
            ToggleRow("Signature", "Printed above the footer", on = s.showSignature, onChange = { v -> store.set { it.copy(showSignature = v) } }, showDivider = true)
            ToggleRow("Thank-you footer", s.thanks.ifBlank { "No text" }, on = s.showReceiptFooter, onChange = { v -> store.set { it.copy(showReceiptFooter = v) } })
        }
        Spacer(Modifier.height(16.dp))
        NoteBox("PDF, image, share and print use Android's real document services. The receipt on screen is real and always white.")
    }
}

/* ------------------------------------------------------------------ */
/* Printer                                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun PrinterPage(store: AppStore) {
    Page("Printing", "Receipt PDFs through Android print services", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        NoteBox("URbill does not keep a separate printer connection. Open a finished bill, choose Print, and Android shows the print services installed on this phone. A PDF can also be saved from that dialog.", "green", Icons.Filled.Print)
        Spacer(Modifier.height(12.dp))
        Group("Choose a receipt") {
            RowItem("Open History", "Pick any finished bill", Icons.Filled.ReceiptLong, U.pastel("blue"), onClick = {
                store.pop()
                store.tab("history")
            })
        }
        Spacer(Modifier.height(12.dp))
        NoteBox("Thermal printer apps can appear as Android print services when installed. URbill does not claim a connection that it has not made.", "blue", Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Language                                                           */
/* ------------------------------------------------------------------ */

@Composable
private fun LanguagePage(store: AppStore) {
    val s = store.state
    var query by remember { mutableStateOf("") }
    val languages = listOf(
        Triple("en", "English", "Default · fallback"),
        Triple("ml", "മലയാളം", "Malayalam"),
        Triple("hi", "हिन्दी", "Hindi"),
        Triple("ta", "தமிழ்", "Tamil"),
        Triple("te", "తెలుగు", "Telugu"),
        Triple("ar", "العربية", "Arabic · right to left"),
        Triple("es", "Español", "Spanish"),
        Triple("fr", "Français", "French")
    ).filter { query.isBlank() || it.second.contains(query, true) || it.third.contains(query, true) }

    Page("App language", "Works offline · no internet needed", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        SearchField(query, { query = it }, "Search languages")
        Spacer(Modifier.height(6.dp))
        languages.forEach { (code, native, english) ->
            RadioRow(
                on = s.language == code,
                onClick = { store.set { it.copy(language = code) } },
                label = native,
                sub = english
            )
        }
        Spacer(Modifier.height(14.dp))
        NoteBox("Language changes apply at once and are saved. Product names, bills and shop data stay as you typed them.")
        Spacer(Modifier.height(8.dp))
        NoteBox("The translated navigation and common actions are ready. Some longer help text still shows in English.", "amber", Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Taxes and charges                                                  */
/* ------------------------------------------------------------------ */

@Composable
private fun ChargesPage(store: AppStore) {
    val s = store.state
    val c = U
    var assignLegacy by remember { mutableStateOf(false) }
    Page("Taxes & additional charges", "Any number of taxes and fees", { store.pop() }, footer = {
        Btn("Add tax or charge", { store.openSheet(SheetRoute.ChargeEdit()) },
            modifier = Modifier.tutorialAnchor("charges.add"),
            full = true, size = BtnSize.LG, icon = Icons.Filled.Add)
    }) {
        Spacer(Modifier.height(8.dp))
        if (s.charges.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Add,
                title = "No taxes or charges",
                body = "Add GST, VAT, a packing fee or a service charge. Nothing is added by default.",
                compact = true
            )
        } else {
            CardBox(pad = 0.dp, modifier = Modifier.tutorialAnchor("charges.row")) {
                s.charges.forEachIndexed { index, ch ->
                    Row(
                        Modifier.fillMaxWidth().clickable { store.openSheet(SheetRoute.ChargeEdit(ch.id)) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                                .background(if (ch.kind == "tax") c.primarySoft else c.infoSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                if (ch.kind == "tax") "%" else "+",
                                fontFamily = Inter,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ch.kind == "tax") c.onPrimarySoft else c.info
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ch.name, fontFamily = Inter, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = c.ink, maxLines = 1)
                            Text("${if (ch.kind == "tax") tr("Tax") else tr("Additional charge")} · ${chargeMethodText(ch)}",
                                fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3
                            )
                        }
                        UrbSwitch(on = ch.enabled, onChange = { v -> store.updateCharge(ch.copy(enabled = v)) })
                    }
                    if (index != s.charges.lastIndex) HorizontalDivider(c.line.copy(alpha = 0.7f), startInset = 14.dp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        val legacyName = s.taxRegName.trim()
        val legacyNumber = s.taxRegNumber.trim().ifBlank { s.store.taxId.trim() }
        if (legacyName.isNotBlank() || legacyNumber.isNotBlank()) {
            NoteBox(
                "Previous app registration · " + listOf(legacyName, legacyNumber)
                    .filter(String::isNotBlank).joinToString(" ") +
                    ". It is no longer printed until you assign it to one tax."
            )
            Spacer(Modifier.height(6.dp))
            Btn("Assign to a tax", { assignLegacy = true }, full = true, variant = BtnVariant.OUTLINE, icon = Icons.Filled.Info)
        }
        NoteBox("Percentage charges use the bill subtotal after discount. Charges do not compound. Each bill keeps its own saved amounts.")
    }
    if (assignLegacy) {
        val taxes = s.charges.filter { it.kind == "tax" }
        val candidates = taxes.filter { it.regName.isBlank() && it.regNumber.isBlank() }
        UrbDialog(
            title = "Assign previous registration",
            body = when {
                taxes.isEmpty() -> "Add a tax first, then assign the old registration to it."
                candidates.isEmpty() -> "Every tax already has its own registration. Edit that tax instead."
                else -> "Choose the tax this old registration belongs to. It is printed once on the receipt."
            },
            icon = Icons.Filled.Info,
            onDismiss = { assignLegacy = false },
            content = {
                if (candidates.isNotEmpty()) {
                    CardBox(pad = 0.dp) {
                        candidates.forEachIndexed { index, tax ->
                            RowItem(
                                title = tax.name,
                                sub = "No registration yet",
                                onClick = { store.assignLegacyRegistration(tax.id); assignLegacy = false },
                                showDivider = index < candidates.lastIndex
                            )
                        }
                    }
                }
            },
            actions = {
                Btn("Cancel", { assignLegacy = false }, variant = BtnVariant.TEXT)
            }
        )
    }
}

@Composable
fun ChargeEditorSheet(store: AppStore, id: String?) {
    val c = U
    val existing = id?.let { cid -> store.state.charges.firstOrNull { it.id == cid } }
    var name by remember(id) { mutableStateOf(existing?.name ?: "") }
    var kind by remember(id) { mutableStateOf(existing?.kind ?: "tax") }
    var regName by remember(id) { mutableStateOf(existing?.regName.orEmpty()) }
    var regNumber by remember(id) { mutableStateOf(existing?.regNumber.orEmpty()) }
    var showReg by remember(id) { mutableStateOf(existing?.showRegOnReceipt ?: false) }
    var method by remember(id) { mutableStateOf(existing?.method ?: "pct") }
    val money = existing?.takeIf { it.method == "fixed" }?.currency ?: store.state.currency
    var value by remember(id) { mutableStateOf(existing?.let {
        if (it.method == "pct") Money.bpText(it.value.toInt()) else Moneys.text(it.value, money)
    } ?: "") }

    UrbSheet(
        title = if (existing == null) "New tax or charge" else existing.name,
        sub = "Name it, then choose how it is calculated",
        onClose = store::closeSheet,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing != null) {
                    IconBtn(Icons.Filled.Delete, "Remove charge", { store.openDialog(DialogRoute.ChargeDelete(existing.id)) }, tone = "danger", size = 50.dp)
                }
                Btn("Save", {
                    val v = when (method) { "pct" -> Money.parseBp(value)?.toLong(); "manual" -> 0L; else -> Money.parse(value, currency = money) } ?: 0L
                    val hasRegistration = regName.isNotBlank() || regNumber.isNotBlank()
                    if (name.isBlank()) store.toast("Enter a name")
                    else if (method != "manual" && v <= 0) store.toast("Enter an amount above zero")
                    else if (kind == "tax" && showReg && !hasRegistration) store.toast("Add registration details first")
                    else {
                        val charge = Charge(
                            existing?.id ?: newId("ch"), name.trim().take(24), kind, method, v,
                            existing?.enabled ?: true,
                            if (kind == "tax") regName.trim().take(30) else "",
                            if (kind == "tax") regNumber.trim().take(50) else "",
                            kind == "tax" && showReg && hasRegistration, currency = money
                        )
                        if (existing == null) store.addCharge(charge) else store.updateCharge(charge)
                        store.closeSheet()
                    }
                }, full = true, size = BtnSize.LG)
            }
        }
    ) {
        Field("Name", name, { name = it }, placeholder = if (kind == "tax") tr("Tax") else tr("Additional charge"), maxChars = 24)
        Spacer(Modifier.height(14.dp))
        Text(tr("Type"), fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
        Spacer(Modifier.height(6.dp))
        Segmented(listOf("Tax", "Additional charge"), if (kind == "tax") 0 else 1, { kind = if (it == 0) "tax" else "fee" })
        Spacer(Modifier.height(14.dp))
        if (kind == "tax") {
            Field("Registration name", regName, { regName = it }, optional = true, maxChars = 30)
            Field("Registration number", regNumber, { regNumber = it }, optional = true, maxChars = 50)
            CheckRow(showReg, { showReg = it }, "Show registration on receipt")
        }
        Text(tr("Calculation"), fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink2)
        Spacer(Modifier.height(6.dp))
        Segmented(
            listOf("Percentage", "Fixed", "Manual"),
            when (method) { "fixed" -> 1; "manual" -> 2; else -> 0 },
            { method = listOf("pct", "fixed", "manual")[it] }
        )
        if (method == "manual") {
            Spacer(Modifier.height(10.dp))
            NoteBox("You type the amount on each bill. It resets for a new bill and is not saved in Settings.")
        } else {
            Spacer(Modifier.height(12.dp))
            Field(
                if (method == "fixed") "Amount" else "Percentage",
                value,
                { v -> value = filterNumber(v) },
                prefix = if (method == "fixed") currencyPrefix(money) else null,
                suffix = if (method == "pct") "%" else null,
                keyboardType = KeyboardType.Decimal
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            when (method) {
                "fixed" -> "This amount is added to every bill while the charge is enabled."
                "manual" -> "The name and type are fixed. The amount is entered for each bill."
                else -> "Calculated on the subtotal after discount. Charges do not stack on each other."
            },
            fontFamily = Inter, fontSize = 12.sp, lineHeight = 17.sp, color = c.ink3
        )
    }
}

@Composable
fun ChargeDeleteDialog(store: AppStore, id: String) {
    val ch = store.state.charges.firstOrNull { it.id == id }
    UrbDialog(
        title = "Remove ${ch?.name ?: "this charge"}?",
        body = "New bills stop using it. Bills already saved keep their own amount and name.",
        icon = Icons.Filled.Delete,
        tone = "danger",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Keep", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Remove", {
                store.deleteCharge(id)
                store.closeDialog()
                store.closeSheet()
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun ClearDemoDialog(store: AppStore) {
    UrbDialog(
        title = "Clear demo and start fresh?",
        body = "Remove verified samples, demo bills and the demo draft? Real records, unreviewed imports and settings stay.",
        icon = Icons.Filled.DeleteSweep,
        tone = "danger",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Keep demo", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Clear demo", {
                store.closeDialog()
                store.clearDemoData()
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
private fun NotificationsPage(store: AppStore) {
    val s = store.state
    Page("Notifications", "Announcements from SNSR", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        NotificationPermissionCard()
        Spacer(Modifier.height(12.dp))
        Group("Announcements") {
            ToggleRow("Developer announcements", "News about URbill", on = s.notifAnnouncements, onChange = { v -> store.set { it.copy(notifAnnouncements = v) } }, showDivider = true)
            ToggleRow("Android system notifications", "Show a new announcement outside the app", on = s.notifSystem, onChange = { v -> store.set { it.copy(notifSystem = v) } }, showDivider = true)
            ToggleRow("Hourly background refresh", "Best effort · Android may delay it", on = s.notifBackground, onChange = { v -> store.set { it.copy(notifBackground = v) } }, showDivider = true)
            ToggleRow("Notification sound", null, on = s.notifSound, onChange = { v -> store.set { it.copy(notifSound = v) } })
        }
        Spacer(Modifier.height(12.dp))
        Btn(
            if (store.announcementRefreshing) "Refreshing…" else "Refresh announcements",
            { store.refreshAnnouncements(true) },
            full = true, variant = BtnVariant.OUTLINE, icon = Icons.Filled.Refresh,
            enabled = !store.announcementRefreshing
        )
        Spacer(Modifier.height(12.dp))
        NoteBox("The list is cached for offline use. One Android notification can appear per new announcement; a repeated check cannot show the same message twice.", icon = Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Data                                                               */
/* ------------------------------------------------------------------ */

@Composable
private fun DataPage(store: AppStore) {
    val s = store.state
    Page("Data & storage", "Bills, products and reports", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Row {
                Column(Modifier.weight(1f)) {
                    Text(tr("Local storage"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text("${s.products.size} products · ${s.bills.size} bills", fontSize = 12.5.sp, color = U.ink3)
                    Text(tr("Saved on this phone only"), fontSize = 12.sp, color = U.ink3)
                }
                Icon(Icons.Filled.Archive, contentDescription = null, tint = U.ink3, modifier = Modifier.size(22.dp))
            }
        }
        Group("Bills") {
            RowItem("Export bills", "CSV, XLSX, PDF and receipts", Icons.Filled.Download, onClick = { store.push(Route.HistExport()) }, showDivider = true)
            RowItem("Import bills", "From a backup file", Icons.Filled.Upload, onClick = { store.push(Route.HistImport) }, showDivider = true)
            RowItem("Archived bills", "${s.bills.count { it.archived }} archived", Icons.Filled.Archive, onClick = { store.push(Route.Archived) })
        }
        Group("Products") {
            RowItem("Import & export products", "CSV file", Icons.Filled.Download, onClick = { store.push(Route.ProductIO) })
        }
        Group("Help") {
            RowItem("Quick guide", "A short tour of the app", Icons.Filled.Info, onClick = { store.push(Route.QuickGuide) })
        }
        Group("Sample data") {
            ToggleRow("Samples and demo bills", "Off means your own data only", on = s.sampleMode, onChange = { v ->
                if (v) store.startRealBilling(true, true) else store.openDialog(DialogRoute.ClearDemo)
            })
        }
        Spacer(Modifier.height(16.dp))
        NoteBox("Import and export use real files. Nothing is uploaded.", icon = Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Backup                                                             */
/* ------------------------------------------------------------------ */

@Composable
private fun BackupPage(store: AppStore) {
    Page("Backup & restore", "Full backup to a folder you choose", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        Column(Modifier.tutorialAnchor("settings.backup")) {
            BackupRestoreBlock(store, allowBackup = true)
        }
    }
}

/* ------------------------------------------------------------------ */
/* Tutorials                                                          */
/* ------------------------------------------------------------------ */

@Composable
private fun TutorialsPage(store: AppStore) {
    val s = store.state
    Page("Tutorials", "${s.tutorialsSeen.size} of ${TUTORIALS.size} completed", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            ProgressBar((s.tutorialsSeen.size * 100) / TUTORIALS.size.coerceAtLeast(1))
            Spacer(Modifier.height(8.dp))
            Text(tr("Tap a tutorial to replay it. Steps show over the app."), fontSize = 12.5.sp, color = U.ink3)
        }
        Column(Modifier.padding(top = 12.dp)) {
            TUTORIALS.forEach { t ->
                val seen = t.id in s.tutorialsSeen
                CardBox(modifier = Modifier.padding(bottom = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                            Text(t.subtitle, fontSize = 12.5.sp, color = U.ink3)
                            Text("${t.steps.size} steps" + if (seen) " · completed" else "", fontSize = 11.5.sp, color = U.ink3)
                        }
                        Spacer(Modifier.width(8.dp))
                        Btn(if (seen) "Replay" else "Start", { store.startTutorial(t.id) }, size = BtnSize.SM, variant = if (seen) BtnVariant.OUTLINE else BtnVariant.PRIMARY)
                    }
                }
            }
        }
        Btn("Reset tutorial progress", { store.resetTutorials(); store.toast("Tutorial progress reset") }, full = true, variant = BtnVariant.TEXT)
    }
}

@Composable
fun TutorialListSheet(store: AppStore) {
    val s = store.state
    UrbSheet(title = "Tutorials", sub = "${s.tutorialsSeen.size} of ${TUTORIALS.size} completed", onClose = { store.closeSheet() }) {
        TUTORIALS.forEach { t ->
            RowItem(t.title, t.subtitle, icon = Icons.Filled.Info, onClick = {
                store.closeSheet()
                store.startTutorial(t.id)
            }, showDivider = true)
        }
        Spacer(Modifier.height(12.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Announcements                                                      */
/* ------------------------------------------------------------------ */

@Composable
private fun AnnouncementsPage(store: AppStore) {
    val s = store.state
    val list = store.announcements.filter { it.id !in s.announcementsCleared }
    Page("Announcements", "From the developer · live from GitHub", { store.pop() }, footer = {
        Column {
            Btn(
                if (store.announcementRefreshing) "Refreshing…" else "Refresh announcements",
                { store.refreshAnnouncements(true) },
                full = true, variant = BtnVariant.TONAL, icon = Icons.Filled.Refresh,
                enabled = !store.announcementRefreshing
            )
            Spacer(Modifier.height(8.dp))
            Btn("Mark all as read", { store.markAllAnnouncementsRead(); store.toast("All announcements marked as read") }, full = true, variant = BtnVariant.OUTLINE)
        }
    }) {
        Spacer(Modifier.height(10.dp))
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.Notifications, "No announcements", "New notes from the developer appear here.")
        }
        list.forEach { a ->
            val read = a.id in s.announcementsRead
            CardBox(modifier = Modifier.padding(bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagChip(a.level, if (a.level == "high") "red" else "blue")
                    Spacer(Modifier.width(6.dp))
                    TagChip(if (read) "Read" else "New", if (read) "neutral" else "green")
                    Spacer(Modifier.weight(1f))
                    Text(if (a.publishedAt > 0L) dateLabel(a.publishedAt) else "", fontSize = 11.5.sp, color = U.ink3)
                }
                Spacer(Modifier.height(8.dp))
                Text(a.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                Spacer(Modifier.height(4.dp))
                Text(a.body, fontSize = 13.sp, lineHeight = 18.sp, color = U.ink2)
                Spacer(Modifier.height(8.dp))
                Row {
                    if (!read) Btn("Mark read", { store.markAnnouncementRead(a.id) }, size = BtnSize.SM, variant = BtnVariant.TONAL)
                    Spacer(Modifier.width(8.dp))
                    Btn("Clear", { store.clearAnnouncement(a.id) }, size = BtnSize.SM, variant = BtnVariant.TEXT)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        NoteBox("Announcements are downloaded from GitHub and cached on this phone. A failed check keeps the last copy and never blocks billing.")
    }
}

/* ------------------------------------------------------------------ */
/* About                                                              */
/* ------------------------------------------------------------------ */

@Composable
private fun AboutPage(store: AppStore) {
    val context = LocalContext.current
    val (name, code) = appVersion(context)
    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            store.toast("No app can open this link")
        }
    }
    Page("About URbill", "URbill by SNSR", { store.pop() }) {
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(Modifier.size(76.dp))
            Spacer(Modifier.height(10.dp))
            Text(tr("URbill"), fontFamily = Inter, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
            Text(tr("Offline-first billing for small shops"), fontFamily = Inter, fontSize = 13.sp, color = U.ink3)
            Spacer(Modifier.height(6.dp))
            TagChip("v$name · versionCode $code", "green")
            Spacer(Modifier.height(4.dp))
            Text(tr("by SNSR"), fontFamily = Inter, fontSize = 11.5.sp, color = U.ink3)
        }
        Spacer(Modifier.height(18.dp))
        Group("Developer") {
            RowItem("Developer", "SNSR", Icons.Filled.Settings, showDivider = true)
            RowItem("App version", "$name (build $code)", Icons.Filled.Info, showDivider = true)
            RowItem("Package", "com.snsr.urbill", Icons.Filled.Info)
        }
        Group("Links") {
            RowItem("GitHub profile", "github.com/itzSNSR", onClick = { open("https://github.com/itzSNSR") }, showDivider = true)
            RowItem("URbill on GitHub", "github.com/itzSNSR/URbill", onClick = { open("https://github.com/itzSNSR/URbill") }, showDivider = true)
            RowItem("Check for update", "Real check · GitHub releases", Icons.Filled.Refresh, onClick = { store.push(Route.Settings("update")) })
        }
        Group("This build") {
            RowItem("UI testing build", "Not for real business billing", Icons.Filled.Warning)
        }
        Spacer(Modifier.height(16.dp))
        Text(tr("URbill by SNSR"), fontSize = 11.sp, color = U.ink3, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(16.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Settings sheets                                                    */
/* ------------------------------------------------------------------ */

private val LOGO_EMOJIS = listOf("🛍️", "🏪", "🥬", "🍗", "🐟", "☕", "🍞", "🧺", "💊", "📱")

@Composable
fun LogoPickSheet(store: AppStore) {
    val c = U
    val s = store.state
    val pickLogo = rememberBrandImagePicker(store, logo = true, savedMessage = "Logo added · centre crop applied") { name ->
        store.useLogo(name)
    }

    UrbSheet(title = "Store logo", sub = "Shown on receipts only when you turn it on", onClose = { store.closeSheet() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (s.store.logoPath != null) {
                StoredImage(s.store.logoPath, 72.dp, 16.dp)
            } else {
                Box(
                    Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(c.primarySoft),
                    contentAlignment = Alignment.Center
                ) { Text(if (s.store.hasLogo) s.store.logoEmoji else "🛍️", fontSize = 32.sp) }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (s.store.hasLogo) "Logo saved" else "No logo yet",
                    fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.ink
                )
                Text(
                    if (s.showLogo) "Shown on receipts" else "Hidden on receipts",
                    fontFamily = Inter, fontSize = 12.sp, color = c.ink3
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Btn(
            if (s.store.logoPath != null) "Replace logo" else "Upload from gallery",
            { pickLogo() },
            full = true,
            icon = Icons.Filled.Upload,
            variant = BtnVariant.PRIMARY
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface2)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(tr("Show logo on bill"), fontFamily = Inter, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.ink)
                Text(tr("Off by default"), fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3)
            }
            UrbSwitch(s.showLogo, { v -> store.set { it.copy(showLogo = v) } })
        }
        Spacer(Modifier.height(16.dp))
        SectionLabel("Or use an emoji mark")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LOGO_EMOJIS.take(5).forEach { e ->
                Box(
                    Modifier.size(50.dp).clip(RoundedCornerShape(13.dp)).background(c.surface2).clickable {
                        store.useEmojiLogo(e)
                        store.toast("Emoji logo set")
                    },
                    contentAlignment = Alignment.Center
                ) { Text(e, fontSize = 23.sp) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LOGO_EMOJIS.drop(5).forEach { e ->
                Box(
                    Modifier.size(50.dp).clip(RoundedCornerShape(13.dp)).background(c.surface2).clickable {
                        store.useEmojiLogo(e)
                        store.toast("Emoji logo set")
                    },
                    contentAlignment = Alignment.Center
                ) { Text(e, fontSize = 23.sp) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Btn("Remove logo", {
            store.removeLogo()
            store.toast("Store logo removed")
        }, full = true, variant = BtnVariant.OUTLINE, enabled = s.store.hasLogo)
        Spacer(Modifier.height(12.dp))
        NoteBox("The picture is copied into the app and cropped to a square. It stays on this phone. The receipt keeps white paper in every theme.")
    }
}

/* ------------------------------------------------------------------ */
/* Settings dialogs                                                   */
/* ------------------------------------------------------------------ */

@Composable
fun ResetBarcodeDialog(store: AppStore) {
    val count = store.state.products.sumOf { it.barcodes.size }
    UrbDialog(
        title = "Reset saved barcodes?",
        body = "$count barcodes will be removed from your items. The products stay. Barcode billing stays on or off as set.",
        icon = Icons.Filled.Warning,
        tone = "danger",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Cancel", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Reset", {
                store.set { st -> st.copy(products = st.products.map { it.copy(barcodes = emptyList()) }) }
                store.closeDialog()
                store.toast("Saved barcodes removed")
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun ArchivedDeleteDialog(store: AppStore) {
    val count = store.state.bills.count { it.archived }
    UrbDialog(
        title = "Delete archived bills?",
        body = "$count archived bills will be hidden. Audit records and sales totals are retained.",
        icon = Icons.Filled.Delete,
        tone = "danger",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Cancel", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Delete", {
                store.deleteBill()
                store.closeDialog()

            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun KeepCustomTotalDialog(store: AppStore) {
    UrbDialog(
        title = "Keep the custom total?",
        body = "This line has a shop-defined total. If you change the quantity, the custom total can no longer match it.",
        icon = Icons.Filled.Info,
        tone = "warn",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Remove total", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Keep total", { store.closeDialog() })
        }
    )
}
