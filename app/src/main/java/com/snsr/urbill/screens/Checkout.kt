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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*
import kotlin.math.ceil

/* ------------------------------------------------------------------ */
/* Shared line card                                                   */
/* ------------------------------------------------------------------ */

@Composable
fun LineCard(
    store: AppStore,
    line: CartLine,
    compact: Boolean = false,
    onEdit: (() -> Unit)? = null
) {
    val c = U
    val auto = autoTotal(line.qty, line.rate, line.rules)
    val weighted = isWeighted(line.unit)
    val step = if (weighted) (if (line.unit == SellUnit.KG || line.unit == SellUnit.L) 0.25 else 1.0) else 1.0
    CardBox(pad = 8.dp, radius = 22.dp) {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = onEdit != null) { onEdit?.invoke() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(c.pastel(line.color)),
                contentAlignment = Alignment.Center
            ) { ProductVisual(line.visual, 34.dp, line.name, ring = false) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(line.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    fmtQty(line.qty, line.unit, line.customUnit).replace("× ", "") +
                        if (weighted || line.qty != 1.0) " × ${inr(line.rate)}${unitSuffix(line.unit, line.customUnit)}" else "",
                    fontSize = 12.5.sp,
                    color = c.ink3
                )
            }
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 6.dp)) {
                Text(inr(lineTotal(line)), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                if (line.custom != null) {
                    Text(inr(auto), fontSize = 11.5.sp, color = c.ink3, textDecoration = TextDecoration.LineThrough)
                }
            }
        }
        if (!compact) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                QtyStepper(
                    fmtQty(line.qty, line.unit, line.customUnit).replace("× ", ""),
                    onDec = {
                        if (line.custom != null) onEdit?.invoke() else store.stepLine(line.id, -step)
                    },
                    onInc = {
                        if (line.custom != null) onEdit?.invoke()
                        else store.updateLine(line.id) { it.copy(qty = round3(it.qty + step)) }
                    },
                    small = true
                )
                if (line.custom != null) {
                    Spacer(Modifier.width(6.dp))
                    TagChip("Custom", "green")
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(c.surface2)
                        .clickable { onEdit?.invoke() }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Edit, null, tint = c.ink2, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit Price", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                }
                IconBtn(Icons.Filled.Delete, "Remove item", { store.removeLine(line.id) }, size = 34.dp, tone = "danger")
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Totals                                                             */
/* ------------------------------------------------------------------ */

@Composable
fun TotalsBlock(store: AppStore, big: Boolean = false, showDiscountToggle: Boolean = true) {
    val c = U
    val s = store.state
    val sub = cartSubtotal(s.cart)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtotal · ${s.cart.size} items", fontSize = 14.sp, color = c.ink2)
            Text(inr(sub, true), fontSize = 14.sp, color = c.ink2)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text("Discount", fontSize = 14.sp, color = c.ink2)
                if (s.discount?.kind == "pct") {
                    Spacer(Modifier.width(4.dp))
                    Text("(${trimNum(s.discount!!.value)}%)", fontSize = 12.sp, color = c.ink3)
                }
            }
            Text(
                if (s.flatAmount > 0) "− ${inr(s.flatAmount, true)}" else "Off",
                fontSize = 14.sp,
                fontWeight = if (s.flatAmount > 0) FontWeight.SemiBold else FontWeight.Normal,
                color = if (s.flatAmount > 0) c.primary else c.ink3
            )
            if (showDiscountToggle) {
                Spacer(Modifier.width(8.dp))
                UrbSwitch(s.discount != null, { on ->
                    store.set { it.copy(discount = if (on) (it.discount ?: Discount("pct", 5.0)) else null) }
                })
            }
        }
        if (s.discount != null) {
            Text(
                "Change discount",
                fontSize = 12.sp,
                color = c.primary,
                modifier = Modifier.clickable { store.openSheet(SheetRoute.Discount) }.padding(vertical = 2.dp)
            )
        }
        s.taxParts.forEach { tax ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${tax.name} ${trimNum(tax.rate)}%", fontSize = 14.sp, color = c.ink2)
                Text(inr(tax.amount, true), fontSize = 14.sp, color = c.ink2)
            }
        }
        Spacer(Modifier.height(2.dp))
        HorizontalDivider(color = if (c.dark) c.line else c.line)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text("Grand total", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Text(inr(s.total, true), fontSize = if (big) 28.sp else 20.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
        }
    }
}

/* ------------------------------------------------------------------ */
/* Cart                                                               */
/* ------------------------------------------------------------------ */

@Composable
fun CartScreen(store: AppStore) {
    val c = U
    val s = store.state
    if (s.cart.isEmpty()) {
        ScreenScaffold(title = "Current bill", onBack = store::pop) {
            Spacer(Modifier.height(40.dp))
            EmptyState(
                icon = Icons.Filled.ShoppingBasket,
                title = "Your bill is empty",
                body = "Tap products on the billing screen to add them. Weighted items ask for the quantity.",
                tone = 1,
                action = { Btn("Back to billing", store::pop, icon = Icons.Filled.ArrowForward) }
            )
        }
        return
    }
    ScreenScaffold(
        title = "Current bill",
        sub = "${nextBillNo(s.billPrefix, s.bills)} · ${s.cart.size} items",
        onBack = store::pop,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Add items", { store.pop() }, variant = BtnVariant.OUTLINE, size = BtnSize.LG, icon = Icons.Filled.Add)
                Btn(
                    "Checkout · ${inr(s.total)}",
                    { store.push(Route.Checkout) },
                    size = BtnSize.LG,
                    modifier = Modifier.weight(1f),
                    trailing = Icons.Filled.ArrowForward
                )
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            s.cart.forEach { line ->
                LineCard(store, line, onEdit = {
                    store.openSheet(SheetRoute.Qty(line.productId, line.id))
                })
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth().padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tap an item to change quantity or price.", fontSize = 12.sp, color = c.ink3, modifier = Modifier.weight(1f))
                Row(
                    Modifier.clip(CircleShape).clickable { store.openDialog(DialogRoute.ClearCart) }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.DeleteSweep, null, tint = c.danger, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Remove All", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.danger)
                }
            }
            Spacer(Modifier.height(10.dp))
            CardBox { TotalsBlock(store) }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/* Discount sheet                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun DiscountSheet(store: AppStore) {
    val c = U
    val s = store.state
    var kind by remember { mutableStateOf(s.discount?.kind ?: "pct") }
    var value by remember { mutableStateOf(s.discount?.value?.let { trimNum(it) } ?: "5") }
    val sub = cartSubtotal(s.cart)
    var error by remember { mutableStateOf<String?>(null) }
    val preview = when {
        kind == "pct" -> round2(sub * (value.toDoubleOrNull() ?: 0.0) / 100)
        else -> minOf(sub, value.toDoubleOrNull() ?: 0.0)
    }
    UrbSheet(
        title = "Discount",
        sub = "Subtotal ${inr(sub)}",
        onClose = store::closeSheet,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Remove", {
                    store.set { it.copy(discount = null) }
                    store.closeSheet()
                }, variant = BtnVariant.OUTLINE, size = BtnSize.LG)
                Btn("Apply ${inr(preview)}", {
                    val v = value.toDoubleOrNull() ?: 0.0
                    error = when {
                        v <= 0 -> "Enter a discount above 0"
                        kind == "pct" && v > 100 -> "Percentage cannot be more than 100"
                        kind == "flat" && v > sub -> "Discount cannot be more than the subtotal"
                        else -> null
                    }
                    if (error == null) {
                        store.set { it.copy(discount = Discount(kind, v)) }
                        store.closeSheet()
                    }
                }, size = BtnSize.LG, modifier = Modifier.weight(1f))
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("Percentage %", kind == "pct") { kind = "pct" }
            ChoiceChip("Manual ₹", kind == "flat") { kind = "flat" }
        }
        Spacer(Modifier.height(12.dp))
        Field(
            if (kind == "pct") "Discount percentage" else "Discount amount",
            value, { value = filterNumber(it); error = null },
            prefix = if (kind == "pct") null else "₹",
            suffix = if (kind == "pct") "%" else null,
            keyboardType = KeyboardType.Decimal,
            error = error
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20).forEach { p ->
                ChoiceChip("$p%", kind == "pct" && value == p.toString()) { kind = "pct"; value = p.toString() }
            }
        }
        Spacer(Modifier.height(14.dp))
        NoteBox("You save ${inr(preview, true)}. Discount is applied before tax.", tone = "green")
        Spacer(Modifier.height(8.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Customer sheet                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun CustomerSheet(store: AppStore) {
    val s = store.state
    var name by remember { mutableStateOf(s.customer.name) }
    var phone by remember { mutableStateOf(s.customer.phone) }
    UrbSheet(
        title = "Customer",
        sub = "Both fields are optional",
        onClose = store::closeSheet,
        footer = {
            Btn("Save customer", {
                store.set { it.copy(customer = Customer(name.trim(), phone.trim())) }
                store.closeSheet()
            }, full = true, size = BtnSize.LG)
        }
    ) {
        Field("Name", name, { name = it }, placeholder = "Customer name", optional = true, leadingIcon = Icons.Filled.Person)
        Spacer(Modifier.height(10.dp))
        Field("WhatsApp number", phone, { phone = it }, placeholder = "98470 12345", prefix = "+91", optional = true, keyboardType = KeyboardType.Phone)
        Spacer(Modifier.height(12.dp))
        NoteBox("The customer block is hidden on the receipt when both fields are empty. There is no Walk-in placeholder.", icon = Icons.Filled.Info)
        Spacer(Modifier.height(8.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Checkout                                                           */
/* ------------------------------------------------------------------ */

private data class MethodUi(val id: PayMethod, val sub: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val color: String)

private val METHODS = listOf(
    MethodUi(PayMethod.CASH, "Paid now", Icons.Filled.Payments, "mint"),
    MethodUi(PayMethod.UPI, "Any UPI app", Icons.Filled.Smartphone, "blue"),
    MethodUi(PayMethod.CREDIT, "Pay later", Icons.Filled.Schedule, "peach"),
    MethodUi(PayMethod.CUSTOM, "Card / other", Icons.Filled.CreditCard, "lavender")
)

@Composable
fun CheckoutScreen(store: AppStore) {
    val c = U
    val s = store.state
    val total = s.total
    val received = s.cashReceived.toDoubleOrNull() ?: 0.0
    val change = received - total
    val roundUps = listOf(ceil(total / 10) * 10, ceil(total / 100) * 100, ceil(total / 500) * 500, 2000.0)
        .filter { it >= total }.distinct().take(3)

    ScreenScaffold(
        title = "Checkout",
        sub = "Bill ${nextBillNo(s.billPrefix, s.bills)}",
        onBack = store::pop,
        footer = {
            when (s.payMethod) {
                PayMethod.CASH -> Btn(
                    "Confirm cash · ${inr(total)}",
                    { store.complete(PayMethod.CASH, BillStatus.PAID) },
                    full = true, size = BtnSize.LG, icon = Icons.Filled.CheckCircle,
                    enabled = s.cashReceived.isBlank() || change >= 0
                )
                PayMethod.UPI -> Btn(
                    "Continue to UPI · ${inr(total)}",
                    { store.qrVisible = false; store.push(Route.Upi) },
                    full = true, size = BtnSize.LG, trailing = Icons.Filled.ArrowForward
                )
                PayMethod.CUSTOM -> Btn(
                    "Record ${s.customPayName.trim().ifBlank { "payment" }} · ${inr(total)}",
                    { store.complete(PayMethod.CUSTOM, BillStatus.PAID) },
                    full = true, size = BtnSize.LG, icon = Icons.Filled.CreditCard,
                    enabled = s.customPayName.isNotBlank()
                )
                PayMethod.CREDIT -> Btn(
                    "Record Credit Bill · ${inr(maxOf(0.0, total - (s.creditPaid.toDoubleOrNull() ?: 0.0)))} due",
                    { store.complete(PayMethod.CREDIT, BillStatus.UNPAID) },
                    full = true, size = BtnSize.LG, icon = Icons.Filled.Schedule,
                    enabled = (s.creditPaid.toDoubleOrNull() ?: 0.0) <= total
                )
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CardBox(pad = 12.dp) {
                Row(Modifier.clickable { store.openSheet(SheetRoute.Customer) }, verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(c.pastel("lavender")), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Person, null, tint = c.ink, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        val has = s.customer.name.isNotBlank() || s.customer.phone.isNotBlank()
                        Text(
                            if (has) s.customer.name.ifBlank { "Customer" } else "Add customer",
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink
                        )
                        Text(
                            if (has) s.customer.phone.ifBlank { "WhatsApp added" } else "Optional · name and WhatsApp number",
                            fontSize = 12.5.sp, color = c.ink3
                        )
                    }
                    Text(if (s.customer.name.isNotBlank() || s.customer.phone.isNotBlank()) "Edit" else "Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.primary)
                }
            }

            CardBox {
                Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    s.cart.forEach { l ->
                        Row(Modifier.fillMaxWidth()) {
                            Text(l.name, fontSize = 13.5.sp, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(fmtQty(l.qty, l.unit, l.customUnit).replace("× ", "×"), fontSize = 13.sp, color = c.ink3)
                            Spacer(Modifier.width(14.dp))
                            Text(inr(lineTotal(l)), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.ink, modifier = Modifier.width(68.dp), textAlign = TextAlign.End)
                        }
                    }
                }
                HorizontalDivider(c.line.copy(alpha = 0.7f))
                Spacer(Modifier.height(10.dp))
                TotalsBlock(store, big = true)
            }

            SectionLabel("Payment method")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                METHODS.filter { it.id in s.methods }.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { method ->
                            val on = s.payMethod == method.id
                            CardBox(
                                pad = 12.dp,
                                radius = 22.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        store.set { st ->
                                            st.copy(
                                                payMethod = method.id,
                                                customPayName = if (method.id == PayMethod.CUSTOM && st.customPayName.isBlank())
                                                    st.customPayMethods.firstOrNull() ?: "" else st.customPayName
                                            )
                                        }
                                    }
                            ) {
                                Box(
                                    Modifier.size(38.dp).clip(CircleShape).background(c.pastel(method.color)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(method.icon, null, tint = c.ink, modifier = Modifier.size(18.dp)) }
                                Spacer(Modifier.height(6.dp))
                                Text(method.id.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                                Text(method.sub, fontSize = 11.5.sp, color = c.ink3)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            when (s.payMethod) {
                PayMethod.CASH -> CardBox {
                    Field(
                        "Amount received", s.cashReceived,
                        { v -> store.set { it.copy(cashReceived = filterNumber(v)) } },
                        prefix = "₹", optional = true, placeholder = trimNum(total), keyboardType = KeyboardType.Decimal,
                        error = if (s.cashReceived.isNotBlank() && change < 0) "${inr(-change)} short of the bill amount" else null
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChoiceChip("Exact", received == total) { store.set { it.copy(cashReceived = trimNum(total)) } }
                        roundUps.forEach { v ->
                            ChoiceChip(inr(v), received == v) { store.set { it.copy(cashReceived = trimNum(v)) } }
                        }
                    }
                    if (s.cashReceived.isNotBlank() && change >= 0) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.primarySoft).padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Change to return", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.onPrimarySoft)
                            Text(inr(change), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = c.onPrimarySoft)
                        }
                    }
                }
                PayMethod.UPI -> NoteBox("The customer can pay with your printed shop QR. You can show a QR with the amount on the next screen.", icon = Icons.Filled.QrCode)
                PayMethod.CUSTOM -> CardBox {
                    Field(
                        "Payment name", s.customPayName,
                        { v -> store.set { it.copy(customPayName = v.take(30)) } },
                        placeholder = "Credit Card",
                        hint = "Example: Credit Card, Bank transfer or Wallet. It is saved for next time."
                    )
                    if (s.customPayMethods.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("SAVED PAYMENTS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = c.ink3, letterSpacing = 0.6.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            s.customPayMethods.take(3).forEach { m ->
                                ChoiceChip(m, s.customPayName == m) { store.set { it.copy(customPayName = m) } }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    NoteBox("This records the bill as paid with your own method. The app does not check the card or bank.", icon = Icons.Filled.Info)
                }
                PayMethod.CREDIT -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardBox {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surface2).padding(10.dp)) {
                                Text("Total amount", fontSize = 11.5.sp, color = c.ink3)
                                Text(inr(total), fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            }
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.surface2).padding(10.dp)) {
                                Text("Outstanding", fontSize = 11.5.sp, color = c.ink3)
                                Text(
                                    inr(maxOf(0.0, total - (s.creditPaid.toDoubleOrNull() ?: 0.0))),
                                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Field(
                            "Amount paid now", s.creditPaid,
                            { v -> store.set { it.copy(creditPaid = filterNumber(v)) } },
                            prefix = "₹", optional = true, placeholder = "0", keyboardType = KeyboardType.Decimal,
                            error = if ((s.creditPaid.toDoubleOrNull() ?: 0.0) > total) "Amount paid cannot be more than the bill" else null
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChoiceChip("Pay later", s.creditPaid == "0") { store.set { it.copy(creditPaid = "0") } }
                            ChoiceChip("Half now", (s.creditPaid.toDoubleOrNull() ?: 0.0) > 0 && (s.creditPaid.toDoubleOrNull() ?: 0.0) < total) {
                                store.set { it.copy(creditPaid = trimNum(Math.round(total / 2).toDouble())) }
                            }
                            ChoiceChip("Full now", (s.creditPaid.toDoubleOrNull() ?: 0.0) == total) { store.set { it.copy(creditPaid = trimNum(total)) } }
                        }
                    }
                    NoteBox(
                        "Credit is not a confirmed payment. Outstanding credit increases by ${inr(maxOf(0.0, total - (s.creditPaid.toDoubleOrNull() ?: 0.0)))}. Settle it later from History.",
                        tone = "amber"
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "UI testing build · payment confirmation changes local data only.",
                fontSize = 11.sp,
                color = c.ink3,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* UPI                                                                */
/* ------------------------------------------------------------------ */

private fun demoQr(): List<List<Boolean>> {
    val size = 21
    val grid = MutableList(size) { MutableList(size) { false } }
    fun finder(x: Int, y: Int) {
        for (dy in 0 until 7) for (dx in 0 until 7) {
            val edge = dx == 0 || dy == 0 || dx == 6 || dy == 6
            val core = dx in 2..4 && dy in 2..4
            grid[y + dy][x + dx] = edge || core
        }
    }
    finder(0, 0); finder(size - 7, 0); finder(0, size - 7)
    var seed = 7
    for (y in 0 until size) for (x in 0 until size) {
        if ((x < 8 && y < 8) || (x > size - 9 && y < 8) || (x < 8 && y > size - 9)) continue
        seed = (seed * 1103515245 + 12345) and 0x7fffffff
        grid[y][x] = seed % 3 == 0
    }
    return grid
}

@Composable
fun UpiScreen(store: AppStore) {
    val c = U
    val s = store.state
    ScreenScaffold(
        title = "UPI payment",
        sub = "Shopkeeper confirmation only",
        onBack = store::pop,
        footer = {
            Column {
                Btn(
                    "I received this payment · ${inr(s.total)}",
                    {
                        store.complete(PayMethod.UPI, BillStatus.PAID, ref = (100000000000L..999999999999L).random().toString(), manualConfirm = true)
                    },
                    full = true, size = BtnSize.LG, icon = Icons.Filled.CheckCircle
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "This does not check your bank. Confirmation is recorded as made by the shopkeeper.",
                    fontSize = 11.5.sp,
                    color = c.ink3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(c.pastel("blue"))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Amount to collect", fontSize = 13.sp, color = c.inkOn("blue").copy(alpha = 0.7f))
                Text(inr(s.total, true), fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = c.inkOn("blue"))
                Spacer(Modifier.height(4.dp))
                Text(s.store.upiId, fontSize = 13.sp, color = c.inkOn("blue").copy(alpha = 0.75f))
            }
            Spacer(Modifier.height(12.dp))
            if (!store.qrVisible) {
                CardBox {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.QrCode, null, tint = c.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Show a payment QR", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            Text("The QR includes this bill amount.", fontSize = 12.5.sp, color = c.ink3)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Btn("Show Payment QR", { store.qrVisible = true }, full = true, icon = Icons.Filled.QrCode)
                }
            } else {
                CardBox {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Scan with any UPI app", fontSize = 13.sp, color = c.ink2)
                        Spacer(Modifier.height(12.dp))
                        Column(Modifier.background(Color.White).padding(10.dp)) {
                            demoQr().forEach { row ->
                                Row {
                                    row.forEach { on ->
                                        Box(Modifier.size(6.dp).background(if (on) Color.Black else Color.White))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Demo QR · not connected to a bank", fontSize = 11.sp, color = c.ink3)
                        Spacer(Modifier.height(10.dp))
                        Btn("Hide QR", { store.qrVisible = false }, variant = BtnVariant.TEXT, size = BtnSize.SM)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            NoteBox("UPI payments are never verified automatically. Confirm only after the money reaches your account.", tone = "amber", icon = Icons.Filled.Info)
        }
    }
}

/* ------------------------------------------------------------------ */
/* Complete                                                           */
/* ------------------------------------------------------------------ */

@Composable
fun CompleteScreen(store: AppStore, no: String) {
    val c = U
    val bill = store.state.bills.firstOrNull { it.no == no }
    ScreenScaffold(title = "Bill complete", onBack = { store.newBill() }) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(c.primarySoft),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.CheckCircle, null, tint = c.primary, modifier = Modifier.size(44.dp)) }
            Spacer(Modifier.height(14.dp))
            Text("Bill saved", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Text(no, fontSize = 13.sp, color = c.ink3)
            Spacer(Modifier.height(18.dp))
            Text(inr(bill?.total ?: 0.0, true), fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TagChip(bill?.methodName ?: bill?.method?.label ?: "Paid", "green")
                Spacer(Modifier.width(6.dp))
                if (bill != null) StatusStamp(bill.status)
            }
            Spacer(Modifier.height(22.dp))
            CardBox {
                bill?.items?.take(4)?.forEach { l ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(l.name, fontSize = 13.5.sp, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(inr(lineTotal(l)), fontSize = 13.5.sp, color = c.ink2)
                    }
                }
                if ((bill?.items?.size ?: 0) > 4) {
                    Text("+ ${bill!!.items.size - 4} more items", fontSize = 12.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (bill?.status == BillStatus.UNPAID || bill?.status == BillStatus.PARTIAL) {
                NoteBox(
                    "Credit bill recorded. Outstanding ${inr(maxOf(0.0, (bill.total) - (bill.paid ?: 0.0)))}. Settle it from History.",
                    tone = "amber"
                )
            }
            Spacer(Modifier.height(20.dp))
            Btn("View receipt", { store.push(Route.Receipt(no)) }, full = true, size = BtnSize.LG, icon = Icons.Filled.ReceiptLong)
            Spacer(Modifier.height(8.dp))
            Btn("New bill", { store.newBill() }, full = true, size = BtnSize.LG, variant = BtnVariant.OUTLINE, icon = Icons.Filled.Add)
            Spacer(Modifier.height(8.dp))
            Text(
                "PDF, print and WhatsApp actions are simulated in this UI testing build.",
                fontSize = 11.sp, color = c.ink3, textAlign = TextAlign.Center
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* Payment dialogs                                                    */
/* ------------------------------------------------------------------ */

@Composable
fun PaymentConfirmDialog(store: AppStore) {
    val c = U
    UrbDialog(
        title = "Confirm payment?",
        body = "Check your bank or UPI app first. URbill does not verify the payment.",
        icon = Icons.Filled.AccountBalanceWallet,
        onDismiss = store::closeDialog,
        actions = {
            Btn("Not yet", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("I received it", {
                store.closeDialog()
                store.complete(PayMethod.UPI, BillStatus.PAID, store.state.bills.firstOrNull()?.ref, true)
            })
        }
    )
}

@Composable
fun PrinterOffDialog(store: AppStore) {
    UrbDialog(
        title = "Printer not connected",
        body = "Printing is simulated in this build. Connect a printer in Settings before you print in the production app.",
        icon = Icons.Filled.Warning,
        tone = "warn",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Close", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Printer settings", {
                store.closeDialog()
                store.openSettings("set-printer")
            }, variant = BtnVariant.TONAL)
        }
    )
}
