package com.snsr.urbill.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        (info.versionName ?: "1.0") to code
    } catch (_: Exception) {
        "1.0" to 1
    }
}

private const val REMOTE_VERSION_CODE = 2
private const val REMOTE_VERSION_NAME = "1.1"

/* ------------------------------------------------------------------ */
/* Entry                                                              */
/* ------------------------------------------------------------------ */

@Composable
fun SettingsScreen(store: AppStore, page: String) {
    when (page) {
        "set-store" -> StoreInfoPage(store)
        "set-appearance" -> AppearancePage(store)
        "set-billing" -> BillingPrefsPage(store)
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
        "update" -> UpdatePage(store)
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
                StoreAvatar(s.store.logoEmoji.takeIf { s.store.hasLogo }, 56.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.store.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1)
                    Text("URbill by SNSR", fontSize = 12.5.sp, color = c.ink2, maxLines = 1)
                    Text("v1.0 · ${languageName(s.language)}", fontSize = 12.sp, color = c.ink3, maxLines = 1)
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
                    Text("Samples and demo bills are on. Start real billing in Data & storage.", fontSize = 12.sp, color = c.warn, modifier = Modifier.weight(1f))
                }
            }

            Group("Store & branding") {
                RowItem("Store & branding", "Name, address, logo and receipt footer", Icons.Filled.Storefront, c.pastel("mint"), onClick = { store.push(Route.Settings("set-store")) }, showDivider = true)
                RowItem("Store logo", if (s.store.hasLogo) "Saved" else "Not added", Icons.Filled.Upload, c.pastel("lavender"), onClick = { store.openSheet(SheetRoute.LogoPick) }, showDivider = true)
                RowItem("Signature", if (s.signature.isEmpty()) "Draw a signature · optional" else "Saved", Icons.Filled.Settings, c.pastel("peach"), onClick = { store.push(Route.Signature) })
            }

            Group("Appearance") {
                RowItem("Theme", themeName(s.theme), Icons.Filled.Palette, c.pastel("lavender"), onClick = { store.push(Route.Settings("set-appearance")) }, showDivider = true)
                RowItem("Billing layout", if (s.layout == "list") "List · default" else "Grid", Icons.Filled.Settings, c.pastel("blue"), trailing = {
                    UrbSwitch(on = s.layout == "grid", onChange = { v -> store.set { it.copy(layout = if (v) "grid" else "list") } }, label = "Grid layout")
                })
            }

            Group("Billing") {
                RowItem("Billing preferences", "Prefix ${s.billPrefix} · ${taxSummary(s)}", Icons.Filled.ReceiptLong, c.pastel("yellow"), onClick = { store.push(Route.Settings("set-billing")) }, showDivider = true)
                RowItem("Payments", s.store.upiId.ifBlank { "UPI ID not set" }, Icons.Filled.Settings, c.pastel("peach"), onClick = { store.push(Route.Settings("set-payments")) }, showDivider = true)
                RowItem("Barcode & scanner", if (s.barcode.enabled) "On · centre scanner shown" else "Off · four equal tabs", Icons.Filled.QrCodeScanner, c.pastel("mint"), onClick = { store.push(Route.Settings("set-barcode")) })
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

            Group("Data & storage") {
                RowItem("Archived bills", "${s.bills.count { it.archived }} archived · counted in statistics", Icons.Filled.Archive, c.pastel("lavender"), onClick = { store.push(Route.Archived) }, showDivider = true)
                RowItem("Import & export", "Bills, products and reports", Icons.Filled.Download, c.pastel("yellow"), onClick = { store.push(Route.Settings("set-data")) }, showDivider = true)
                RowItem("Backup & restore", "Last: ${s.lastBackup}", Icons.Filled.Upload, c.pastel("blue"), onClick = { store.push(Route.Settings("set-backup")) })
            }

            Group("Help") {
                RowItem("Tutorials", "${s.tutorialsSeen.size}/${TUTORIALS.size} completed · replay anytime", Icons.Filled.Settings, c.pastel("coral"), onClick = { store.push(Route.Settings("set-tutorials")) }, showDivider = true)
                RowItem("Developer announcements", if (unread > 0) "$unread unread" else "All read", Icons.Filled.Notifications, c.pastel("pink"), onClick = { store.push(Route.Settings("announcements")) })
            }

            Group("App") {
                RowItem("About URbill", "URbill by SNSR · Developer SNSR · v1.0", Icons.Filled.Info, c.pastel("mint"), onClick = { store.push(Route.Settings("about")) }, showDivider = true)
                RowItem("Check for update", "Optional · GitHub releases", Icons.Filled.Refresh, c.pastel("blue"), onClick = { store.push(Route.Settings("update")) })
            }

            Text(
                "URbill by SNSR · Offline-first billing",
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
    else -> "English"
}

private fun templateName(t: ReceiptTemplate): String = when (t) {
    ReceiptTemplate.MODERN -> "Modern"
    ReceiptTemplate.MINIMAL -> "Minimal"
    ReceiptTemplate.THERMAL -> "Thermal"
}

private fun taxSummary(s: AppState): String {
    val parts = mutableListOf<String>()
    if (s.taxOn) parts += "${s.taxName.ifBlank { "Tax" }} ${trimNum(s.taxRate)}%"
    if (s.tax2On) parts += "${s.tax2Name.ifBlank { "Second tax" }} ${trimNum(s.tax2Rate)}%"
    return if (parts.isEmpty()) "No tax" else parts.joinToString(" + ")
}

/* ------------------------------------------------------------------ */
/* Store information                                                  */
/* ------------------------------------------------------------------ */

@Composable
private fun StoreInfoPage(store: AppStore) {
    val s = store.state
    var name by remember { mutableStateOf(s.store.name) }
    var address by remember { mutableStateOf(s.store.address) }
    var phone by remember { mutableStateOf(s.store.phone) }
    var gstin by remember { mutableStateOf(s.store.gstin) }
    var thanks by remember { mutableStateOf(s.thanks) }

    Page("Store information", "Shown on the app and on receipts", { store.pop() }, footer = {
        Btn("Save store details", {
            store.set { st -> st.copy(store = st.store.copy(name = name.trim(), address = address.trim(), phone = phone.trim(), gstin = gstin.trim()), thanks = thanks) }
            store.toast("Store details saved")
            store.pop()
        }, full = true, size = BtnSize.LG, enabled = name.isNotBlank())
    }) {
        Spacer(Modifier.height(10.dp))
        StoreAvatar(s.store.logoEmoji.takeIf { s.store.hasLogo }, 64.dp)
        Spacer(Modifier.height(14.dp))
        Field("Store name", name, { name = it }, placeholder = "My Store")
        Spacer(Modifier.height(12.dp))
        Field("Address", address, { address = it }, multiline = true, placeholder = "Street, city, PIN")
        Spacer(Modifier.height(12.dp))
        Field("Phone", phone, { phone = it }, keyboardType = KeyboardType.Phone, placeholder = "+91")
        Spacer(Modifier.height(12.dp))
        Field("Tax number", gstin, { gstin = it }, optional = true, hint = "Shown on the receipt when enabled in Billing preferences.")
        Spacer(Modifier.height(12.dp))
        Field("Receipt footer", thanks, { thanks = it }, optional = true, multiline = true, maxChars = 120)
        Group("Extras") {
            ToggleRow("Show logo on receipts", "Uses the saved store logo", on = s.showLogo, onChange = { v -> store.set { it.copy(showLogo = v) } }, showDivider = true)
            RowItem("Signature", if (s.signature.isEmpty()) "Not drawn" else "Saved", onClick = { store.push(Route.Signature) })
        }
    }
}

/* ------------------------------------------------------------------ */
/* Appearance                                                         */
/* ------------------------------------------------------------------ */

@Composable
private fun AppearancePage(store: AppStore) {
    val s = store.state
    val c = U
    Page("Appearance", "Theme, accent colour and billing layout", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                StoreAvatar(s.store.logoEmoji.takeIf { s.store.hasLogo }, 44.dp)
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
                    ThemeMode.DARK -> "Default for URbill"
                    ThemeMode.AMOLED -> "True black panels"
                    ThemeMode.SYSTEM -> "Follow the phone setting"
                    ThemeMode.LIGHT -> "Bright paper look"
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
        SectionLabel("Billing layout")
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            LayoutSwitch(s.layout) { v -> store.set { it.copy(layout = v) } }
            Spacer(Modifier.width(10.dp))
            Text(if (s.layout == "list") "List is the default" else "Grid shows larger cards", fontSize = 12.sp, color = c.ink3)
        }
        Spacer(Modifier.height(20.dp))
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
        Group("First tax") {
            ToggleRow("Add a tax", "Off by default", on = s.taxOn, onChange = { v -> store.set { it.copy(taxOn = v) } }, showDivider = true)
            if (s.taxOn) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Field("Tax name", s.taxName, { v -> store.set { it.copy(taxName = v) } }, maxChars = 12, placeholder = "GST")
                    Spacer(Modifier.height(10.dp))
                    Field("Rate", trimNum(s.taxRate), { v -> store.set { it.copy(taxRate = v.toDoubleOrNull() ?: it.taxRate) } }, suffix = "%", keyboardType = KeyboardType.Number)
                }
            }
        }
        Group("Second tax") {
            ToggleRow("Add a second tax", "Optional", on = s.tax2On, onChange = { v -> store.set { it.copy(tax2On = v) } }, showDivider = true)
            if (s.tax2On) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Field("Tax name", s.tax2Name, { v -> store.set { it.copy(tax2Name = v) } }, maxChars = 12, placeholder = "Sales Tax")
                    Spacer(Modifier.height(10.dp))
                    Field("Rate", trimNum(s.tax2Rate), { v -> store.set { it.copy(tax2Rate = v.toDoubleOrNull() ?: it.tax2Rate) } }, suffix = "%", keyboardType = KeyboardType.Number)
                }
            }
        }
        Group("Tax number on receipt") {
            ToggleRow("Show tax number", "Uses the number from Store information", on = s.showTaxId, onChange = { v -> store.set { it.copy(showTaxId = v) } }, showDivider = true)
            if (s.showTaxId) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Field("Label", s.taxIdLabel, { v -> store.set { it.copy(taxIdLabel = v) } }, maxChars = 12, placeholder = "GSTIN")
                }
            }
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
    Page("Barcode & scanner", "Camera scanning is simulated in this build", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Barcode billing", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text("Scan barcodes to add items to the bill.", fontSize = 12.5.sp, color = U.ink3)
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
        NoteBox("Simulated feature. The camera scanner is a design preview only. Real camera scanning is planned for the production build.", "amber", Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Payments                                                           */
/* ------------------------------------------------------------------ */

@Composable
private fun PaymentsPage(store: AppStore) {
    val s = store.state
    var add by remember { mutableStateOf("") }
    Page("Payments", "UPI and custom payment names", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        Field("UPI ID", s.store.upiId, { v -> store.setStore { it.copy(upiId = v) } }, placeholder = "shop@bank", leadingIcon = Icons.Filled.Settings)
        Spacer(Modifier.height(10.dp))
        NoteBox("The UPI QR on checkout is a demo image. No money moves in this build.", "amber", Icons.Filled.Info)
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
            ToggleRow("Store logo", "Printed at the top", on = s.showLogo, onChange = { v -> store.set { it.copy(showLogo = v) } }, showDivider = true)
            ToggleRow("Signature", "Printed above the footer", on = s.showSignature, onChange = { v -> store.set { it.copy(showSignature = v) } }, showDivider = true)
            ToggleRow("Thank-you footer", s.thanks.ifBlank { "No text" }, on = s.showReceiptFooter, onChange = { v -> store.set { it.copy(showReceiptFooter = v) } })
        }
        Spacer(Modifier.height(16.dp))
        NoteBox("PDF, image and share sheets are simulated in this build. The receipt on screen is real and always white.")
    }
}

/* ------------------------------------------------------------------ */
/* Printer                                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun PrinterPage(store: AppStore) {
    val s = store.state
    Page("Printer", "Bluetooth thermal printers", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.printer.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text(if (s.printer.connected) "Connected" else "Not connected", fontSize = 12.5.sp, color = U.ink3)
                }
                TagChip(if (s.printer.connected) "Ready" else "Offline", if (s.printer.connected) "green" else "amber")
            }
        }
        Group("Connection") {
            ToggleRow("Use this printer", "Saved printer", on = s.printer.connected, onChange = { v -> store.set { it.copy(printer = it.printer.copy(connected = v)) } }, showDivider = true)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Field("Printer name", s.printer.name, { v -> store.set { it.copy(printer = it.printer.copy(name = v)) } }, maxChars = 40)
            }
        }
        SectionLabel("Paper width")
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("58" to "58 mm", "80" to "80 mm").forEach { (key, label) ->
                ChoiceChip(label, s.printer.paper == key) { store.set { it.copy(printer = it.printer.copy(paper = key)) } }
            }
        }
        Spacer(Modifier.height(16.dp))
        Btn("Send test page", { store.toast("Test page sent to ${s.printer.name} (simulated)") }, variant = BtnVariant.OUTLINE, icon = Icons.Filled.Print, full = true)
        Spacer(Modifier.height(12.dp))
        NoteBox("Simulated feature. Bluetooth printing is not connected in this build. No paper will print.", "amber", Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Language                                                           */
/* ------------------------------------------------------------------ */

@Composable
private fun LanguagePage(store: AppStore) {
    val s = store.state
    Page("App language", "Billing labels and tabs", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        listOf("en" to ("English" to "Default"), "ml" to ("മലയാളം" to "Malayalam"), "hi" to ("हिन्दी" to "Hindi")).forEach { (code, pair) ->
            RadioRow(on = s.language == code, onClick = { store.set { it.copy(language = code) } }, label = pair.first, sub = pair.second)
        }
        Spacer(Modifier.height(14.dp))
        NoteBox("Only the bottom tabs and a few labels change in this build. Full translation comes later.")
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
                    Text("Local storage", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                    Text("${s.products.size} products · ${s.bills.size} bills", fontSize = 12.5.sp, color = U.ink3)
                    Text("Saved on this phone only", fontSize = 12.sp, color = U.ink3)
                }
                Icon(Icons.Filled.Archive, contentDescription = null, tint = U.ink3, modifier = Modifier.size(22.dp))
            }
        }
        Group("Bills") {
            RowItem("Export bills", "CSV and reports", Icons.Filled.Download, onClick = { store.push(Route.HistExport) }, showDivider = true)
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
                store.set { it.copy(sampleMode = v, keepSamples = v) }
                store.toast(if (v) "Sample data on" else "Sample data off")
            })
        }
        Spacer(Modifier.height(16.dp))
        NoteBox("Import and export are simulated. No file is written or read in this build.", "amber", Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Backup                                                             */
/* ------------------------------------------------------------------ */

@Composable
private fun BackupPage(store: AppStore) {
    val s = store.state
    val running = store.backup == "running"
    LaunchedEffect(store.backup) {
        if (store.backup == "running") {
            store.backupProgress = 0
            while (store.backupProgress < 100) {
                delay(120)
                store.backupProgress += 10
            }
            store.backup = "idle"
            store.set { it.copy(lastBackup = "Today, ${nowTime()} · Local storage") }
            store.toast("Local backup saved (simulated)")
        }
    }
    Page("Backup & restore", "Local backup of app data", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Text("Last backup", fontSize = 12.5.sp, color = U.ink3)
            Text(s.lastBackup, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
        }
        if (running) {
            Spacer(Modifier.height(14.dp))
            ProgressBar(store.backupProgress)
            Spacer(Modifier.height(6.dp))
            Text("Backing up… ${store.backupProgress}%", fontSize = 12.sp, color = U.ink3)
        }
        Spacer(Modifier.height(16.dp))
        Btn("Back up now", { store.backup = "running" }, full = true, size = BtnSize.LG, icon = Icons.Filled.Upload, enabled = !running)
        Spacer(Modifier.height(10.dp))
        Btn("Restore from backup", { store.openDialog(DialogRoute.RestoreConfirm) }, full = true, variant = BtnVariant.OUTLINE, enabled = !running)
        Spacer(Modifier.height(16.dp))
        NoteBox("Simulated feature. The backup stays in local app storage and cannot be copied to another phone in this build.", "amber", Icons.Filled.Info)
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
            Text("Tap a tutorial to replay it. Steps show over the app.", fontSize = 12.5.sp, color = U.ink3)
        }
        Column(Modifier.padding(top = 12.dp)) {
            TUTORIALS.forEach { t ->
                val seen = t.id in s.tutorialsSeen
                CardBox(modifier = Modifier.padding(bottom = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                            Text(t.summary, fontSize = 12.5.sp, color = U.ink3)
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
            RowItem(t.name, t.summary, icon = Icons.Filled.Info, onClick = {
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
    val list = ANNOUNCEMENTS.filter { it.id !in s.announcementsCleared }
    Page("Announcements", "From the developer · local data in this build", { store.pop() }, footer = {
        Btn("Mark all as read", { store.markAllAnnouncementsRead(); store.toast("All announcements marked as read") }, full = true, variant = BtnVariant.OUTLINE)
    }) {
        Spacer(Modifier.height(10.dp))
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.Notifications, "No announcements", "New notes from the developer appear here.")
        }
        list.forEach { a ->
            val read = a.id in s.announcementsRead
            CardBox(modifier = Modifier.padding(bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagChip(a.type, if (a.priority == "High") "red" else "blue")
                    Spacer(Modifier.width(6.dp))
                    TagChip(if (read) "Read" else "New", if (read) "neutral" else "green")
                    Spacer(Modifier.weight(1f))
                    Text(a.date, fontSize = 11.5.sp, color = U.ink3)
                }
                Spacer(Modifier.height(8.dp))
                Text(a.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                Spacer(Modifier.height(4.dp))
                Text(a.message, fontSize = 13.sp, lineHeight = 18.sp, color = U.ink2)
                Spacer(Modifier.height(8.dp))
                Row {
                    if (!read) Btn("Mark read", { store.markAnnouncementRead(a.id) }, size = BtnSize.SM, variant = BtnVariant.TONAL)
                    Spacer(Modifier.width(8.dp))
                    Btn("Clear", { store.clearAnnouncement(a.id) }, size = BtnSize.SM, variant = BtnVariant.TEXT)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        NoteBox("Announcements are stored inside the app for this UI testing build. GitHub announcements come later.")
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
            Box(Modifier.size(84.dp).clip(RoundedCornerShape(26.dp)).background(U.primary), contentAlignment = Alignment.Center) {
                Text("₹", fontSize = 40.sp, color = U.onPrimary)
            }
            Spacer(Modifier.height(12.dp))
            Text("URbill", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
            Text("Offline-first billing for small shops", fontSize = 13.sp, color = U.ink3)
            Spacer(Modifier.height(6.dp))
            TagChip("v$name · versionCode $code", "green")
        }
        Spacer(Modifier.height(18.dp))
        Group("Developer") {
            RowItem("Developer", "SNSR", Icons.Filled.Settings, showDivider = true)
            RowItem("App version", "1.0 (build $code)", Icons.Filled.Info, showDivider = true)
            RowItem("Package", "com.snsr.urbill", Icons.Filled.Info)
        }
        Group("Links") {
            RowItem("GitHub profile", "github.com/itzSNSR", onClick = { open("https://github.com/itzSNSR") }, showDivider = true)
            RowItem("URbill on GitHub", "github.com/itzSNSR/URbill", onClick = { open("https://github.com/itzSNSR/URbill") }, showDivider = true)
            RowItem("Check for update", "GitHub releases", Icons.Filled.Refresh, onClick = { store.push(Route.Settings("update")) })
        }
        Group("This build") {
            RowItem("UI testing build", "Not for real business billing", Icons.Filled.Warning)
        }
        Spacer(Modifier.height(16.dp))
        Text("URbill by SNSR", fontSize = 11.sp, color = U.ink3, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(16.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Update                                                             */
/* ------------------------------------------------------------------ */

@Composable
private fun UpdatePage(store: AppStore) {
    val context = LocalContext.current
    val (name, code) = appVersion(context)
    LaunchedEffect(store.update) {
        if (store.update == "checking") {
            delay(1200)
            store.update = if (REMOTE_VERSION_CODE > code) "available" else "latest"
        }
    }
    Page("Check for update", "Optional · GitHub releases", { store.pop() }) {
        Spacer(Modifier.height(10.dp))
        CardBox {
            Text("Installed version", fontSize = 12.5.sp, color = U.ink3)
            Text("$name · versionCode $code", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
            Spacer(Modifier.height(8.dp))
            Text(
                "Updates compare versionCode. A newer code can install over this build without uninstalling it, when both builds use the same signing key.",
                fontSize = 12.5.sp, lineHeight = 18.sp, color = U.ink3
            )
        }
        Spacer(Modifier.height(14.dp))
        when (store.update) {
            "checking" -> {
                Text("Checking GitHub releases…", fontSize = 13.sp, color = U.ink3)
                Spacer(Modifier.height(8.dp))
                ProgressBar(75)
            }
            "available" -> CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagChip("Update found", "green")
                    Spacer(Modifier.weight(1f))
                    Text("v$REMOTE_VERSION_NAME", fontSize = 12.5.sp, color = U.ink3)
                }
                Spacer(Modifier.height(8.dp))
                Text("URbill $REMOTE_VERSION_NAME is available", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                Text("versionCode $REMOTE_VERSION_CODE · newer than $code", fontSize = 12.5.sp, color = U.ink3)
                Spacer(Modifier.height(10.dp))
                Btn("Download update", { store.openDialog(DialogRoute.UpdateDownload) }, full = true, icon = Icons.Filled.Download)
                Spacer(Modifier.height(8.dp))
                Btn("Open release page", {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/itzSNSR/URbill/releases")))
                    } catch (_: Exception) {
                        store.toast("No app can open this link")
                    }
                }, full = true, variant = BtnVariant.OUTLINE)
            }
            "latest" -> CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagChip("Up to date", "green")
                }
                Spacer(Modifier.height(6.dp))
                Text("No newer version was found.", fontSize = 13.sp, color = U.ink2)
            }
            else -> Unit
        }
        Spacer(Modifier.height(14.dp))
        Btn(
            if (store.update == "checking") "Checking…" else "Check for update",
            { store.update = "checking" },
            full = true, size = BtnSize.LG, icon = Icons.Filled.Refresh, enabled = store.update != "checking"
        )
        Spacer(Modifier.height(16.dp))
        NoteBox("Simulated feature. This build does not contact GitHub. The check uses a fixed demo version code to show the update flow.", "amber", Icons.Filled.Info)
    }
}

/* ------------------------------------------------------------------ */
/* Settings sheets                                                    */
/* ------------------------------------------------------------------ */

private val LOGO_EMOJIS = listOf("🛍️", "🏪", "🥬", "🍗", "🐟", "☕", "🍞", "🧺", "💊", "📱")

@Composable
fun LogoPickSheet(store: AppStore) {
    UrbSheet(title = "Store logo", sub = "Pick a simple mark for receipts", onClose = { store.closeSheet() }) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LOGO_EMOJIS.take(5).forEach { e ->
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(U.surface2).clickable {
                            store.setStore { it.copy(hasLogo = true, logoEmoji = e) }
                            store.closeSheet()
                            store.toast("Store logo updated")
                        },
                        contentAlignment = Alignment.Center
                    ) { Text(e, fontSize = 26.sp) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LOGO_EMOJIS.drop(5).forEach { e ->
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(U.surface2).clickable {
                            store.setStore { it.copy(hasLogo = true, logoEmoji = e) }
                            store.closeSheet()
                            store.toast("Store logo updated")
                        },
                        contentAlignment = Alignment.Center
                    ) { Text(e, fontSize = 26.sp) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Btn("Remove logo", {
                store.setStore { it.copy(hasLogo = false) }
                store.closeSheet()
                store.toast("Store logo removed")
            }, full = true, variant = BtnVariant.OUTLINE, enabled = store.state.store.hasLogo)
            Spacer(Modifier.height(14.dp))
            NoteBox("Image upload is simulated in this build. A simple emoji keeps receipts clean.")
        }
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
        body = "$count archived bills will be removed for ever. This cannot be undone.",
        icon = Icons.Filled.Delete,
        tone = "danger",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Cancel", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Delete", {
                store.set { st -> st.copy(bills = st.bills.filter { !it.archived }) }
                store.closeDialog()
                store.toast("Archived bills deleted")
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun RestoreConfirmDialog(store: AppStore) {
    UrbDialog(
        title = "Restore from backup?",
        body = "Your current bills and products will be replaced by the last local backup. Nothing leaves this phone.",
        icon = Icons.Filled.Upload,
        tone = "primary",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Cancel", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Restore", {
                store.closeDialog()
                store.toast("Backup restored (simulated)")
            })
        }
    )
}

@Composable
fun UpdateDownloadDialog(store: AppStore) {
    val running = store.update == "downloading"
    LaunchedEffect(store.update) {
        if (store.update == "downloading") {
            store.updateProgress = 0
            while (store.updateProgress < 100) {
                delay(120)
                store.updateProgress += 10
            }
            store.update = "downloaded"
            store.closeDialog()
            store.openDialog(DialogRoute.UpdateInstall)
        }
    }
    UrbDialog(
        title = if (running) "Downloading update…" else "Download update?",
        body = if (running) "${store.updateProgress}% complete. This is a demo download." else "URbill $REMOTE_VERSION_NAME (versionCode $REMOTE_VERSION_CODE) will download from GitHub releases.",
        icon = Icons.Filled.Download,
        tone = "primary",
        onDismiss = { if (!running) store.closeDialog() },
        content = { if (running) ProgressBar(store.updateProgress) },
        actions = {
            if (!running) {
                Btn("Later", { store.closeDialog() }, variant = BtnVariant.TEXT)
                Btn("Download", { store.update = "downloading" })
            }
        }
    )
}

@Composable
fun UpdateInstallDialog(store: AppStore) {
    UrbDialog(
        title = "Install update",
        body = "The APK installer opens next. Your data stays. This step is simulated in the UI testing build.",
        icon = Icons.Filled.Check,
        tone = "primary",
        onDismiss = { store.closeDialog() },
        actions = {
            Btn("Later", { store.closeDialog() }, variant = BtnVariant.TEXT)
            Btn("Install (simulated)", { store.closeDialog(); store.toast("Installer would open here") })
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
