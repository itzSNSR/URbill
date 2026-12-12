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
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.*

@Composable
fun OnboardingHost(store: AppStore) {
    when (store.onboardingStep) {
        1 -> WelcomeScreen(store)
        2 -> SetupScreen(store)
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
                Text("URbill", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Text("by SNSR", fontSize = 12.sp, color = c.ink3)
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
                Text("Your shop. Your bills.", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            }
        }
        Spacer(Modifier.height(26.dp))
        Text("Bill faster. Stay offline.", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "URbill is a small billing app for shops. It works with no internet, no login and no monthly fee. All data stays on your device.",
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
        Text("URbill by SNSR · Developer SNSR", fontSize = 12.sp, color = c.ink3)
    }
}

@Composable
fun SetupScreen(store: AppStore) {
    val c = U
    var name by remember { mutableStateOf(store.state.store.name) }
    var address by remember { mutableStateOf(store.state.store.address) }
    var phone by remember { mutableStateOf(store.state.store.phone) }
    var gstin by remember { mutableStateOf(store.state.store.gstin) }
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
            Text("Set up your store", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text("Only the store name is required. You can change everything later in Settings.", fontSize = 13.sp, color = c.ink2)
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
            Field("Phone number", phone, { phone = it }, placeholder = "+91", optional = true, keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone)
            Spacer(Modifier.height(12.dp))
            Field("Tax number", gstin, { gstin = it }, placeholder = "GSTIN / VATIN / TIN", optional = true)
            Spacer(Modifier.height(20.dp))
            SectionLabel("Store logo")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Add a logo or emoji", fontSize = 14.sp, color = c.ink, modifier = Modifier.weight(1f))
                if (logo != null) {
                    Text("Clear", fontSize = 12.sp, color = c.danger, modifier = Modifier.clickable { logo = null }.padding(8.dp))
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
                    else store.finishSetup(name.trim(), address, phone, gstin, logo)
                },
                full = true,
                size = BtnSize.LG
            )
        }
    }
}

@Composable
fun SamplesScreen(store: AppStore) {
    val c = U
    var keep by remember { mutableStateOf(true) }
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OnboardingBack(store, 2)
            Column {
                Text("Sample catalogue", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Text("Try the app before you add real items", fontSize = 12.sp, color = c.ink3)
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            NoteBox("Demo bills carry a Demo label. Clear the samples when you start real billing.", tone = "blue")
            Spacer(Modifier.height(14.dp))
            val list = listOf("chicken", "milk", "tomato", "fish", "bread", "egg")
            list.forEach { id ->
                val p = SAMPLE_PRODUCTS.first { it.id == id }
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
                        Modifier.size(44.dp).clip(CircleShape).background(c.pastel(p.color)),
                        contentAlignment = Alignment.Center
                    ) { Text(p.visual.value, fontSize = 22.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text(
                            "${inr(p.price)}${unitSuffix(p.unit)}",
                            fontSize = 12.sp,
                            color = c.ink3
                        )
                    }
                    Text(navLabel("items", "Sample", "en"), fontSize = 10.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(8.dp))
            CheckRow(keep, { keep = it }, "Keep sample products with my own products")
            Spacer(Modifier.height(10.dp))
            NoteBox("Barcode scanning, PDF files and updates are simulated in this UI testing build.", tone = "amber", icon = Icons.Outlined.Info)
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).navigationBarsPadding()) {
            Btn("Explore demo", { store.startRealBilling(true, true) }, full = true, size = BtnSize.LG, icon = Icons.Filled.Star)
            Spacer(Modifier.height(8.dp))
            Btn(
                "Start real billing",
                { store.startRealBilling(keep, false) },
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
    var source by remember { mutableStateOf("local") }
    var password by remember { mutableStateOf("") }
    var showConfirm by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            OnboardingBack(store, 1)
            Column {
                Text("Restore backup", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                Text("Simulated in this UI testing build", fontSize = 12.sp, color = c.ink3)
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            NoteBox("Backup and restore are mock interfaces in this build. No file is read or written.", tone = "amber")
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip("Local file", source == "local") { source = "local" }
                ChoiceChip("Google Drive", source == "drive") { source = "drive" }
            }
            Spacer(Modifier.height(16.dp))
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(c.primarySoft),
                        contentAlignment = Alignment.Center
                    ) { Icon(if (source == "local") Icons.Filled.Folder else Icons.Filled.CloudDownload, null, tint = c.onPrimarySoft, modifier = Modifier.size(21.dp)) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("URbill_backup_11Dec2026.urb", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text("2.4 MB · 11 Dec 2026, 9:02 AM", fontSize = 12.sp, color = c.ink3)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Field("Backup password", password, { password = it }, placeholder = "Enter password", optional = true)
            }
            Spacer(Modifier.height(14.dp))
            NoteBox("Restoring replaces the current store data. You can choose Merge or Replace on the next step.", icon = Icons.Outlined.Info)
            Spacer(Modifier.height(20.dp))
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp).navigationBarsPadding()) {
            Btn("Review restore", { showConfirm = true }, full = true, size = BtnSize.LG)
        }
    }
    if (showConfirm) {
        UrbDialog(
            title = "Restore this backup?",
            body = "Choose how to bring the data in. This is simulated, so the current demo store stays unchanged.",
            icon = Icons.Filled.CloudDownload,
            onDismiss = { showConfirm = false },
            actions = {
                Btn("Cancel", { showConfirm = false }, variant = BtnVariant.TEXT)
                Btn("Merge", {
                    showConfirm = false
                    store.finishSetup(store.state.store.name, store.state.store.address, store.state.store.phone, store.state.store.gstin, null)
                    store.toast("Restore simulated · demo data kept")
                }, variant = BtnVariant.OUTLINE)
                Btn("Replace", {
                    showConfirm = false
                    store.finishSetup(store.state.store.name, store.state.store.address, store.state.store.phone, store.state.store.gstin, null)
                    store.toast("Restore simulated · demo data kept")
                })
            }
        )
    }
}
