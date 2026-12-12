package com.snsr.urbill.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*

private fun methodColor(m: PayMethod, name: String?): String = when (m) {
    PayMethod.CASH -> "mint"
    PayMethod.UPI -> "blue"
    PayMethod.CREDIT -> "peach"
    PayMethod.CUSTOM -> "lavender"
}

private fun methodLabel(bill: Bill) = bill.methodName ?: bill.method.label

private fun outstanding(bill: Bill): Double {
    if (bill.status != BillStatus.UNPAID && bill.status != BillStatus.PARTIAL) return 0.0
    return maxOf(0.0, bill.total - (bill.paid ?: 0.0))
}

@Composable
fun HistoryTab(store: AppStore) {
    val c = U
    val s = store.state
    var search by remember { mutableStateOf("") }
    val filters = listOf("all" to "All", "paid" to "Paid", "unpaid" to "Unpaid", "partial" to "Part paid", "credit" to "Credit", "cash" to "Cash", "upi" to "UPI", "custom" to "Custom")
    val bills = s.bills.filter { !it.archived }
        .filter { b ->
            when (s.histFilter) {
                "paid" -> b.status == BillStatus.PAID
                "unpaid" -> b.status == BillStatus.UNPAID
                "partial" -> b.status == BillStatus.PARTIAL
                "credit" -> b.method == PayMethod.CREDIT
                "cash" -> b.method == PayMethod.CASH
                "upi" -> b.method == PayMethod.UPI
                "custom" -> b.method == PayMethod.CUSTOM
                else -> true
            }
        }
        .filter { b ->
            search.isBlank() || b.no.contains(search, true) || (b.customer?.contains(search, true) == true)
        }
        .let { list ->
            when (s.histSort) {
                "old" -> list.sortedBy { it.no.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
                "high" -> list.sortedByDescending { it.total }
                "low" -> list.sortedBy { it.total }
                else -> list.sortedByDescending { it.no.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
            }
        }
    val today = s.bills.filter { it.date == "Today" && it.status != BillStatus.CANCELLED }
    val todayTotal = today.sumOf { it.total }
    val creditTotal = s.bills.filter { !it.archived }.sumOf { outstanding(it) }
    val groups = bills.groupBy { it.date }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(6.dp))
            TopBar(
                title = "History",
                sub = "${s.bills.count { !it.archived }} bills",
                actions = {
                    IconBtn(Icons.Filled.FilterList, "Filter", { store.openSheet(SheetRoute.HistFilter) }, size = 44.dp)
                    IconBtn(Icons.Filled.MoreVert, "History menu", { store.openSheet(SheetRoute.HistMenu) }, size = 44.dp)
                }
            )
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 100.dp)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    SearchField(search, { search = it }, "Search bill number or customer")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filters.forEach { (key, label) ->
                            ChoiceChip(label, s.histFilter == key) { store.set { it.copy(histFilter = key) } }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardBox(modifier = Modifier.weight(1f), pad = 12.dp) {
                            Text("Today", fontSize = 11.5.sp, color = c.ink3)
                            Text(inr(todayTotal), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            Text("${today.size} bills", fontSize = 11.sp, color = c.ink3)
                        }
                        CardBox(modifier = Modifier.weight(1f), pad = 12.dp, bg = c.pastel("peach")) {
                            Text("Outstanding credit", fontSize = 11.5.sp, color = c.inkOn("peach").copy(alpha = 0.7f))
                            Text(inr(creditTotal), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.inkOn("peach"))
                            Text("${s.bills.count { outstanding(it) > 0 }} bills", fontSize = 11.sp, color = c.inkOn("peach").copy(alpha = 0.7f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (bills.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.History,
                        title = "No bills here",
                        body = "Bills you save appear here. Change the filter or start a new bill.",
                        action = { Btn("Go to Billing", { store.tab("billing") }) }
                    )
                }

                groups.forEach { (date, list) ->
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(date, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.ink3)
                        Text("${inr(list.sumOf { it.total })} · ${list.size} bills", fontSize = 11.sp, color = c.ink3)
                    }
                    list.forEach { bill ->
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 3.dp)) {
                            SwipeRow(
                                listOf(
                                    SwipeAction("Archive", Icons.Filled.Archive, "primary") { store.archiveBill(bill.no) }
                                )
                            ) {
                                BillRow(store, bill)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun BillRow(store: AppStore, bill: Bill) {
    val c = U
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(c.surface)
            .clickable { store.push(Route.BillDetail(bill.no)) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(c.pastel(methodColor(bill.method, bill.methodName))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                when (bill.method) {
                    PayMethod.CASH -> Icons.Filled.Payments
                    PayMethod.UPI -> Icons.Filled.Receipt
                    PayMethod.CREDIT -> Icons.Filled.Info
                    PayMethod.CUSTOM -> Icons.Filled.Description
                },
                contentDescription = null,
                tint = c.ink,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(bill.customer ?: bill.no, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (bill.demo) {
                    Spacer(Modifier.width(5.dp))
                    TagChip("Demo", "amber")
                }
            }
            Text(
                "${bill.no} · ${bill.time} · ${methodLabel(bill)}",
                fontSize = 11.5.sp,
                color = c.ink3,
                maxLines = 1
            )
            if (outstanding(bill) > 0) {
                Text("Due ${inr(outstanding(bill))}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.warn)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(inr(bill.total), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Spacer(Modifier.height(3.dp))
            TagChip(bill.status.short, if (bill.status == BillStatus.PAID) "green" else if (bill.status == BillStatus.PARTIAL) "blue" else "amber")
        }
        IconBtn(Icons.Filled.MoreVert, "Bill actions", { store.openSheet(SheetRoute.BillRow(bill.no)) }, size = 30.dp)
    }
}

/* ------------------------------------------------------------------ */
/* Bill detail                                                        */
/* ------------------------------------------------------------------ */

@Composable
fun BillDetailScreen(store: AppStore, no: String) {
    val c = U
    val s = store.state
    val bill = s.bills.firstOrNull { it.no == no }
    if (bill == null) {
        ScreenScaffold(title = "Bill", onBack = store::pop) {
            EmptyState(icon = Icons.Filled.Description, title = "Bill not found", body = "It may have been deleted.")
        }
        return
    }
    val due = outstanding(bill)
    ScreenScaffold(
        title = bill.customer ?: bill.no,
        sub = "${bill.date} · ${bill.time} · ${methodLabel(bill)}",
        onBack = store::pop,
        footer = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("Receipt", { store.push(Route.Receipt(bill.no)) }, variant = BtnVariant.OUTLINE, size = BtnSize.LG, icon = Icons.Filled.Description)
                if (due > 0) {
                    Btn("Settle credit", { store.openSheet(SheetRoute.BillRow(bill.no)) }, size = BtnSize.LG, modifier = Modifier.weight(1f), icon = Icons.Filled.Payments)
                } else {
                    Btn("Share", { store.openSheet(SheetRoute.Share("text", bill.no)) }, size = BtnSize.LG, modifier = Modifier.weight(1f))
                }
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusStamp(bill.status)
                TagChip(bill.methodName ?: bill.method.label, "green")
                if (bill.demo) TagChip("Demo", "amber")
                Spacer(Modifier.weight(1f))
                Text(bill.no, fontSize = 12.sp, color = c.ink3)
            }
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(c.surface2)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ReceiptDoc(s, bill, compact = true)
                Spacer(Modifier.height(6.dp))
                Text("Receipt preview", fontSize = 11.sp, color = c.ink3)
            }
            Spacer(Modifier.height(10.dp))
            if (bill.archived) {
                NoteBox("This bill is archived. It does not appear in the History list but it still counts in statistics.", tone = "blue")
                Spacer(Modifier.height(8.dp))
                Btn("Unarchive", { store.unarchiveBill(bill.no); store.pop() }, variant = BtnVariant.TONAL, full = true, icon = Icons.Filled.Unarchive)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/* History sheets                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun HistFilterSheet(store: AppStore) {
    val s = store.state
    val options = listOf("all" to "All bills", "paid" to "Paid", "unpaid" to "Unpaid", "partial" to "Partially paid", "credit" to "Credit bills", "cash" to "Cash", "upi" to "UPI", "custom" to "Custom payment")
    UrbSheet(title = "Filter bills", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            options.forEachIndexed { i, (key, label) ->
                RowItem(
                    label,
                    icon = if (s.histFilter == key) Icons.Filled.CheckCircle else Icons.Filled.FilterList,
                    onClick = { store.set { it.copy(histFilter = key) }; store.closeSheet() },
                    showDivider = i < options.size - 1
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun HistMenuSheet(store: AppStore) {
    UrbSheet(title = "History", sub = "Import, export and selection", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            RowItem("Import History", icon = Icons.Filled.Upload, onClick = { store.closeSheet(); store.push(Route.HistImport) }, showDivider = true)
            RowItem("Export History", icon = Icons.Filled.Download, onClick = { store.closeSheet(); store.push(Route.HistExport) }, showDivider = true)
            RowItem("Sort bills", icon = Icons.Filled.Sort, onClick = { store.openSheet(SheetRoute.HistSort) }, showDivider = true)
            RowItem("Quick guide", icon = Icons.Filled.Info, onClick = { store.closeSheet(); store.push(Route.QuickGuide) })
        }
        Spacer(Modifier.height(10.dp))
        NoteBox("Import and export are simulated in this build. No file is read or created.", tone = "amber")
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun HistSortSheet(store: AppStore) {
    val s = store.state
    val options = listOf("new" to "Newest first", "old" to "Oldest first", "high" to "Highest amount", "low" to "Lowest amount")
    UrbSheet(title = "Sort bills", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            options.forEachIndexed { i, (key, label) ->
                RowItem(label, icon = Icons.Filled.Sort, onClick = { store.set { it.copy(histSort = key) }; store.closeSheet() }, showDivider = i < options.size - 1)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun BillRowSheet(store: AppStore, no: String) {
    val s = store.state
    val bill = s.bills.firstOrNull { it.no == no } ?: return
    var settle by remember { mutableStateOf("") }
    val due = outstanding(bill)
    UrbSheet(title = bill.no, sub = "${bill.customer ?: "No customer"} · ${inr(bill.total)} · ${methodLabel(bill)}", onClose = store::closeSheet) {
        if (due > 0) {
            CardBox {
                Text("Settle credit", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                Spacer(Modifier.height(8.dp))
                Field("Amount received now", settle, { settle = filterNumber(it) }, prefix = "₹", placeholder = trimNum(due), keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip("Full ${inr(due)}") { settle = trimNum(due) }
                    ChoiceChip("Half") { settle = trimNum(Math.round(due / 2).toDouble()) }
                }
                Spacer(Modifier.height(10.dp))
                Btn("Record payment", {
                    val amount = settle.toDoubleOrNull() ?: 0.0
                    if (amount <= 0 || amount > due + 0.01) store.toast("Enter an amount up to ${inr(due)}")
                    else {
                        store.settleBill(bill.no, amount)
                        store.closeSheet()
                    }
                }, full = true, enabled = settle.isNotBlank())
            }
            Spacer(Modifier.height(10.dp))
        }
        CardBox(pad = 0.dp) {
            RowItem("View bill and receipt", icon = Icons.Filled.Receipt, onClick = { store.closeSheet(); store.push(Route.BillDetail(bill.no)) }, showDivider = true)
            RowItem("Receipt actions", icon = Icons.Filled.Description, onClick = { store.closeSheet(); store.push(Route.Receipt(bill.no)) }, showDivider = true)
            if (due > 0) RowItem("Mark as paid", icon = Icons.Filled.CheckCircle, onClick = { store.openDialog(DialogRoute.MarkPaid(bill.no)) }, showDivider = true)
            if (!bill.archived) RowItem("Archive bill", icon = Icons.Filled.Archive, onClick = { store.closeSheet(); store.archiveBill(bill.no) }, showDivider = true)
            if (bill.status != BillStatus.CANCELLED) RowItem("Cancel bill", icon = Icons.Filled.Warning, danger = true, onClick = { store.openDialog(DialogRoute.BillVoid(bill.no)) })
        }
        Spacer(Modifier.height(10.dp))
        NoteBox("Settlement records the amount. It does not move money.", tone = "blue", icon = Icons.Filled.Info)
        Spacer(Modifier.height(10.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Archived bills                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun ArchivedScreen(store: AppStore) {
    val c = U
    val s = store.state
    val list = s.bills.filter { it.archived }
    var search by remember { mutableStateOf("") }
    val shown = list.filter { search.isBlank() || it.no.contains(search, true) || (it.customer?.contains(search, true) == true) }
    var deleteTarget by remember { mutableStateOf<Bill?>(null) }
    ScreenScaffold(title = "Archived Bills", sub = "${list.size} bills · ${inr(list.sumOf { it.total })}", onBack = store::pop) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            SearchField(search, { search = it }, "Search archived bills")
            Spacer(Modifier.height(8.dp))
            NoteBox("Archived bills are hidden from History but still count in statistics.", tone = "blue", icon = Icons.Filled.Info)
            Spacer(Modifier.height(10.dp))
            if (shown.isEmpty()) {
                EmptyState(icon = Icons.Filled.Archive, title = "No archived bills", body = "Swipe left on a bill in History and tap Archive.")
            }
            shown.forEach { bill ->
                Box(Modifier.padding(bottom = 6.dp)) {
                    SwipeRow(
                        listOf(
                            SwipeAction("Unarchive", Icons.Filled.Unarchive, "primary") { store.unarchiveBill(bill.no) },
                            SwipeAction("Delete", Icons.Filled.Delete, "danger") { deleteTarget = bill }
                        )
                    ) { BillRow(store, bill) }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    deleteTarget?.let { bill ->
        UrbDialog(
            title = "Delete ${bill.no}?",
            body = if (outstanding(bill) > 0) "This bill has an outstanding amount of ${inr(outstanding(bill))}. Deleting it removes the bill and its credit record. This cannot be undone."
            else "The archived bill is deleted permanently. This cannot be undone.",
            icon = Icons.Filled.Warning,
            tone = "danger",
            onDismiss = { deleteTarget = null },
            actions = {
                Btn("Keep", { deleteTarget = null }, variant = BtnVariant.TEXT)
                Btn("Delete", { store.deleteBill(bill.no); deleteTarget = null }, variant = BtnVariant.DANGER)
            }
        )
    }
}

/* ------------------------------------------------------------------ */
/* Import and export                                                  */
/* ------------------------------------------------------------------ */

@Composable
fun HistoryExportScreen(store: AppStore) {
    val c = U
    var format by remember { mutableStateOf("json") }
    var includeArchived by remember { mutableStateOf(false) }
    val formats = listOf("json" to "JSON", "csv" to "CSV", "xlsx" to "XLSX", "pdf" to "PDF report", "zip" to "ZIP receipts")
    ScreenScaffold(title = "Export History", sub = "Simulated in this build", onBack = store::pop, footer = {
        Btn(if (store.exportProgress >= 0) "Exporting… ${store.exportProgress}%" else "Create export", {
            if (store.exportProgress < 0) store.exportProgress = 0
        }, full = true, size = BtnSize.LG, icon = Icons.Filled.Download, enabled = store.exportProgress < 0)
    }) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            CardBox {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Description, null, tint = c.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${store.state.bills.count { !it.archived }} bills", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text("Value ${inr(store.state.bills.filter { !it.archived }.sumOf { it.total })}", fontSize = 12.sp, color = c.ink3)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            SectionLabel("Format")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                formats.forEach { (key, label) ->
                    CardBox(pad = 12.dp, modifier = Modifier.clickable { format = key }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioMark(format == key) { format = key }
                            Spacer(Modifier.width(10.dp))
                            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            CheckRow(includeArchived, { includeArchived = it }, "Include archived bills")
            Spacer(Modifier.height(10.dp))
            if (store.exportProgress >= 0) {
                CardBox {
                    Text("Preparing export", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    ProgressBar(store.exportProgress)
                    Spacer(Modifier.height(6.dp))
                    Text("Simulated · no file is written", fontSize = 12.sp, color = c.ink3)
                }
            }
            Spacer(Modifier.height(10.dp))
            NoteBox("Production export uses JSON, CSV, XLSX, PDF and ZIP receipts. No file is created in this build.", tone = "amber")
            LaunchedEffect(store.exportProgress) {
                if (store.exportProgress in 0..99) {
                    kotlinx.coroutines.delay(120)
                    store.exportProgress += 10
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun HistoryImportScreen(store: AppStore) {
    val c = U
    var format by remember { mutableStateOf("json") }
    var fileChosen by remember { mutableStateOf(false) }
    ScreenScaffold(title = "Import History", sub = "Simulated in this build", onBack = store::pop, footer = {
        Btn("Review import", {
            if (!fileChosen) store.toast("Choose a demo file first")
            else store.openDialog(DialogRoute.ImportConfirm)
        }, full = true, size = BtnSize.LG, enabled = fileChosen)
    }) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("json" to "JSON", "csv" to "CSV", "xlsx" to "XLSX").forEach { (key, label) ->
                    ChoiceChip(label, format == key) { format = key }
                }
            }
            Spacer(Modifier.height(10.dp))
            CardBox(modifier = Modifier.clickable { fileChosen = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Upload, null, tint = c.primary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (fileChosen) "history_sample.$format" else "Choose demo file", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text(if (fileChosen) "18 bills · 1.2 MB" else "No file is read in this build", fontSize = 12.sp, color = c.ink3)
                    }
                }
            }
            if (fileChosen) {
                Spacer(Modifier.height(10.dp))
                SectionLabel("Preview")
                CardBox {
                    Text("18 bills found", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Text("2 duplicates will be skipped. Column mapping uses Bill number, Date, Customer, Items, Total, Payment.", fontSize = 12.5.sp, color = c.ink3, lineHeight = 18.sp)
                }
                Spacer(Modifier.height(8.dp))
                NoteBox("Demo preview only. Nothing is imported.", tone = "amber")
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun RadioMark(on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(22.dp).clip(CircleShape).background(if (on) U.primary else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (on) Icon(Icons.Filled.CheckCircle, null, tint = U.onPrimary, modifier = Modifier.size(20.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Quick guide                                                        */
/* ------------------------------------------------------------------ */

@Composable
fun QuickGuideScreen(store: AppStore) {
    val c = U
    ScreenScaffold(title = "Quick guide", sub = "History and archive", onBack = store::pop) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            listOf(
                "Swipe a bill left" to "The Archive button appears. A swipe alone does nothing.",
                "Tap Archive" to "The bill leaves History and stays in statistics. Undo is offered.",
                "Find archived bills" to "Settings → Data & Storage → Archived Bills.",
                "Unarchive" to "Swipe left in Archived Bills and tap Unarchive.",
                "Settle credit" to "Open a credit bill and tap Settle credit. Record part or full payment.",
                "Search and filter" to "Use the search field and the filter icon in History."
            ).forEach { (title, body) ->
                CardBox(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                    Text(body, fontSize = 12.5.sp, color = c.ink3, lineHeight = 18.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Btn("Replay tutorials", { store.openSettings("set-tutorials") }, full = true, variant = BtnVariant.OUTLINE)
            Spacer(Modifier.height(20.dp))
        }
    }
}

/* ------------------------------------------------------------------ */
/* History dialogs                                                    */
/* ------------------------------------------------------------------ */

@Composable
fun BillVoidDialog(store: AppStore, no: String) {
    UrbDialog(
        title = "Cancel $no?",
        body = "The bill stays in History with a CANCELLED stamp. It no longer counts as a sale.",
        icon = Icons.Filled.Warning,
        tone = "danger",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Keep bill", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Cancel bill", {
                store.closeDialog(); store.closeSheet(); store.voidBill(no)
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun MarkPaidDialog(store: AppStore, no: String) {
    UrbDialog(
        title = "Mark $no as paid?",
        body = "This records the full amount as collected. It does not move money.",
        icon = Icons.Filled.CheckCircle,
        onDismiss = store::closeDialog,
        actions = {
            Btn("Cancel", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Mark paid", { store.closeDialog(); store.closeSheet(); store.markPaid(no) })
        }
    )
}

@Composable
fun ImportConfirmDialog(store: AppStore) {
    UrbDialog(
        title = "Import 18 bills?",
        body = "2 duplicates will be skipped. Import is simulated, so History will not change.",
        icon = Icons.Filled.Upload,
        onDismiss = store::closeDialog,
        actions = {
            Btn("Cancel", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Import", {
                store.closeDialog()
                store.toast("Import simulated · History unchanged")
            })
        }
    )
}
