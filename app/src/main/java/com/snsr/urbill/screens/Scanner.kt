package com.snsr.urbill.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*

@Composable
fun ScannerScreen(store: AppStore, mode: String) {
    val c = U
    val s = store.state
    var torch by remember { mutableStateOf(false) }
    var manual by remember { mutableStateOf("") }
    var unknown by remember { mutableStateOf<String?>(null) }
    var lastMessage by remember { mutableStateOf<String?>(null) }
    val lineY by rememberInfiniteTransition(label = "scan").animateFloat(
        initialValue = 0.12f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "line"
    )

    fun handleCode(raw: String) {
        val code = normBarcode(raw)
        if (code.isBlank()) return
        if (mode == "assign") {
            store.pendingBarcode = code
            store.toast("Barcode $code added")
            store.pop()
            return
        }
        val product = findByBarcode(s.products, code)
        if (product == null) {
            unknown = code
            return
        }
        if (isWeighted(product.unit)) {
            val line = s.linesOf(product.id).firstOrNull()
            store.openSheet(SheetRoute.Qty(product.id, line?.id, fromScan = code))
        } else {
            store.addToCart(product)
            store.set { it.copy(lastScan = LastScan(product.id, code, 1.0, System.currentTimeMillis())) }
            lastMessage = "${product.name} added · ${inr(product.price)}"
            if (!s.barcode.continuous) store.pop()
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF0B0F0B))) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Filled.Close, "Close scanner", { store.pop() }, size = 44.dp, tone = "soft")
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(if (mode == "assign") "Scan barcode" else "Scan into bill", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    Text("Simulated camera · UI testing build", fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.6f))
                }
                IconBtn(if (torch) Icons.Filled.FlashOn else Icons.Filled.FlashOff, "Torch", { torch = !torch }, size = 44.dp, tone = "soft")
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // Simulated camera preview
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1.5f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1A241C))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                ) {
                    Text(
                        "Simulated camera",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.align(Alignment.Center)
                    )
                    // corner brackets
                    val stroke = Color.White
                    Box(Modifier.fillMaxSize().padding(18.dp)) {
                        listOf(
                            Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd
                        ).forEach { corner ->
                            Box(
                                Modifier
                                    .align(corner)
                                    .size(28.dp)
                                    .border(3.dp, stroke, RoundedCornerShape(6.dp))
                            )
                        }
                        Box(
                            Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .offset(y = (lineY * 130).dp)
                                .height(2.dp)
                                .background(c.primary)
                        )
                    }
                }
                if (s.barcode.continuous && mode != "assign") {
                    TagChip("Continuous scan", "green")
                    Row(Modifier.padding(16.dp)) { TagChip("Continuous scan", "green") }
                }
                if (torch) {
                    Text("Torch on", fontSize = 11.sp, color = c.primary, modifier = Modifier.align(Alignment.TopEnd).padding(20.dp))
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(c.surface)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                Text("Demo scans", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.ink3)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("8901262010016", "8906001200017", "2100160000004").forEach { code ->
                        ChoiceChip(code.takeLast(6)) { handleCode(code) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Field(null, manual, { manual = it.replace(" ", "") }, placeholder = "Enter barcode manually")
                    }
                    Spacer(Modifier.width(6.dp))
                    Btn("Add", { handleCode(manual); manual = "" }, size = BtnSize.SM)
                }
                Spacer(Modifier.height(10.dp))
                lastMessage?.let {
                    NoteBox(it, tone = "green")
                    Spacer(Modifier.height(8.dp))
                }
                s.lastScan?.let { scan ->
                    val product = s.products.firstOrNull { it.id == scan.productId }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface2).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(c.pastel(product?.color ?: "mint")), contentAlignment = Alignment.Center) {
                            ProductVisual(product?.visual ?: Visual(), 28.dp, product?.name ?: "", ring = false)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(product?.name ?: "Last scan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            Text("Recent scan · ${scan.code}", fontSize = 11.sp, color = c.ink3)
                        }
                        Text("${s.cart.size} in bill", fontSize = 11.sp, color = c.ink3)
                    }
                    Spacer(Modifier.height(8.dp))
                }
                NoteBox(
                    "Camera, torch and barcode decoding are simulated. Production uses CameraX and ML Kit offline. ${if (mode == "assign") "The code is added to the product editor." else "Codes are matched to products in your catalogue."}",
                    tone = "amber",
                    icon = Icons.Filled.Info
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Btn("Scan a demo code", { handleCode("8901262010016") }, variant = BtnVariant.TONAL, size = BtnSize.MD, icon = Icons.Filled.QrCodeScanner, modifier = Modifier.weight(1f))
                    Btn(if (mode == "assign") "Cancel" else "Done", { store.pop() }, size = BtnSize.MD, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    unknown?.let { code ->
        val existing = s.products.take(4)
        UrbDialog(
            title = "Unknown barcode",
            body = "$code is not linked to a product.",
            icon = Icons.Filled.CameraAlt,
            onDismiss = { unknown = null },
            actions = {
                Btn("Cancel", { unknown = null }, variant = BtnVariant.TEXT)
                Btn("Create product", {
                    unknown = null
                    store.push(Route.Editor(name = ""))
                }, variant = BtnVariant.OUTLINE)
                Btn("Link existing", {
                    unknown = null
                    store.openSheet(SheetRoute.ItemMenu(existing.firstOrNull()?.id ?: ""))
                })
            }
        )
    }
}
