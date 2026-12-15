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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsr.urbill.model.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import com.snsr.urbill.state.*
import com.snsr.urbill.ui.*

private fun methodColor(m: PayMethod, name: String?): String = when (m) {
    PayMethod.CASH -> "mint"
    PayMethod.UPI -> "blue"
    PayMethod.CREDIT -> "peach"
    PayMethod.CARD, PayMethod.CUSTOM -> "lavender"
}

private fun methodLabel(bill: Bill) = bill.methodName ?: bill.method.label

private fun outstanding(bill: Bill) = bill.outstanding

@Composable
fun HistoryTab(store: AppStore) {
    val c = U
    val s = store.state
    var search by rememberSaveable { mutableStateOf("") }
    val filters = listOf("all" to "All", "paid" to "Paid", "unpaid" to "Unpaid", "partial" to "Part paid", "credit" to "Credit", "cash" to "Cash", "upi" to "UPI", "custom" to "Custom")
    // Status, search, date and order all combine. The date filter reads the bill's own saved
    // business date, so a bill never moves day because the phone's zone changed, and a legacy bill
    // with no saved date is never given an invented one (it appears under All time only).
    val bills = HistoryFilter.sort(
        (if (s.tutorialPractice) listOfNotNull(s.practiceBill) else s.bills)
            .filter { !it.archived }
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
            .filter { HistoryFilter.inRange(it.localDate, s.histDate, s.histFrom, s.histTo) }
            .filter { b ->
                search.isBlank() || b.no.contains(search, true) || (b.customer?.contains(search, true) == true)
            },
        s.histSort
    )
    val today = s.sales.filter { it.localDate == todayLocalDate() }
    // Bill figures are in each bill's own currency. Totals here are shown in the active shop
    // currency and only add bills saved in it, so an older rupee bill is never silently added to a
    // dollar total. Bills in other currencies are still listed and opened normally.
    val active = s.currency
    val todaySame = today.filter { it.currency == active }
    val todayTotal = todaySame.sumOf { it.netSale }
    val creditTotal = s.sales
        .filter { it.currency == active }
        .sumOf { outstanding(it) }
    val groups = bills.groupBy { it.date }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(6.dp))
            TopBar(
                title = if (store.selecting) "${store.selection.size} selected" else "History",
                sub = if (store.selecting) "Tap bills to add or remove"
                else "${s.bills.count { !it.archived }} bills" +
                    if (s.histDate != "all") " · " + HistoryFilter.rangeHint(s.histDate, s.histFrom, s.histTo) else "",
                actions = {
                    if (store.selecting) {
                        IconBtn(Icons.Filled.Archive, "Archive selected", { store.archiveSelected() }, size = 44.dp)
                        IconBtn(Icons.Filled.Close, "Cancel selection", { store.clearSelection() }, size = 44.dp)
                    } else {
                        IconBtn(Icons.Filled.FilterList, "Filter", { store.openSheet(SheetRoute.HistFilter) }, size = 48.dp)
                        IconBtn(Icons.Filled.MoreVert, "History menu", { store.openSheet(SheetRoute.HistMenu) }, size = 44.dp)
                    }
                }
            )
            // Saveable, so returning from an opened bill restores the same list position. The tab
            // itself is already wrapped in a SaveableStateProvider in MainActivity.
            val listScroll = rememberSaveable(
                saver = androidx.compose.foundation.ScrollState.Saver
            ) { androidx.compose.foundation.ScrollState(0) }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(listScroll)
                    .padding(bottom = 24.dp)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    SearchField(search, { search = it }, "Search bill number or customer")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()).tutorialAnchor("history.tabs"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filters.forEach { (key, label) ->
                            ChoiceChip(label, s.histFilter == key) { store.set { it.copy(histFilter = key) } }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CardBox(modifier = Modifier.weight(1f), pad = 12.dp) {
                            Text(tr("Today"), fontSize = 11.5.sp, color = c.ink3)
                            Text(inr(todayTotal), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            Text("${todaySame.size} ${tr("Bills")} · ${active.code}", fontSize = 11.sp, color = c.ink3)
                        }
                        CardBox(modifier = Modifier.weight(1f), pad = 12.dp, bg = c.pastel("peach")) {
                            Text(tr("Outstanding credit"), fontSize = 11.5.sp, color = c.inkOn("peach").copy(alpha = 0.7f))
                            Text(inr(creditTotal), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.inkOn("peach"))
                            Text("${s.bills.count { it.liveSale && it.currency == active && outstanding(it) > 0 }} bills", fontSize = 11.sp, color = c.inkOn("peach").copy(alpha = 0.7f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (bills.isEmpty()) {
                    // A filtered empty list is not an empty shop. The owner gets the action that
                    // brings bills back, not a button that leaves History.
                    val narrowed = search.isNotBlank() || s.histFilter != "all" || s.histDate != "all"
                    if (narrowed) {
                        EmptyState(
                            icon = Icons.Filled.FilterList,
                            title = "No matching bills",
                            body = "No bill matches this search and filter.",
                            action = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (search.isNotBlank()) {
                                        Btn("Clear search", { search = "" }, variant = BtnVariant.OUTLINE, icon = Icons.Filled.Close)
                                    }
                                    Btn("Clear filters", {
                                        store.set {
                                            it.copy(
                                                histFilter = "all",
                                                histDate = "all",
                                                histFrom = "",
                                                histTo = "",
                                                histSort = "new"
                                            )
                                        }
                                    })
                                }
                            }
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Outlined.History,
                            title = "No bills yet",
                            body = "Bills you save appear here.",
                            action = { Btn("Go to Billing", { store.tab("billing") }) }
                        )
                    }
                }

                groups.forEach { (date, list) ->
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(date, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.ink3)
                        Text("${inr(list.filter { it.liveSale && it.currency == active }.sumOf { it.netSale })} · ${list.count { it.liveSale && it.currency == active }} sales", fontSize = 11.sp, color = c.ink3)
                    }
                    list.forEach { bill ->
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 3.dp)) {
                            BillRow(
                                store, bill,
                                selecting = store.selecting,
                                selected = bill.no in store.selection,
                                onToggle = { store.toggleBill(bill.no) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun BillRow(
    store: AppStore,
    bill: Bill,
    selecting: Boolean = false,
    selected: Boolean = false,
    onToggle: () -> Unit = {}
) {
    val c = U
    Row(
        Modifier
            .fillMaxWidth()
            .tutorialAnchor("history.row")
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) c.primarySoft else c.surface)
            .clickable { if (selecting) onToggle() else store.push(Route.BillDetail(bill.no)) }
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
                    PayMethod.CARD, PayMethod.CUSTOM -> Icons.Filled.Description
                },
                contentDescription = null,
                tint = c.ink,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(bill.customer ?: "No customer", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (bill.details?.uncertainDemo == true) TagChip("Review", "amber")
                if (bill.demo) {
                    Spacer(Modifier.width(5.dp))
                    TagChip("Demo", "amber")
                }
            }
            Text("${bill.no} · ${bill.time} · ${bill.currency.code} · ${methodLabel(bill)}",
                fontSize = 11.5.sp,
                color = c.ink3,
                maxLines = 1
            )
            if (outstanding(bill) > 0) {
                Text(tr("Due") + " ${inr(outstanding(bill), false, bill.currency)}", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.warn)
            }
            if (bill.refunded > 0) {
                Text(tr("Refunded") + " ${inr(bill.refunded, false, bill.currency)}", fontSize = 11.5.sp, color = c.ink3)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(inr(bill.totalPaise, false, bill.currency), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            Spacer(Modifier.height(3.dp))
            TagChip(bill.status.short, bill.status.tone)
        }
        if (selecting) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(24.dp).clip(CircleShape)
                    .background(if (selected) c.primary else c.surface2),
                contentAlignment = Alignment.Center
            ) {
                if (selected) Icon(Icons.Filled.CheckCircle, null, tint = c.onPrimary, modifier = Modifier.size(16.dp))
            }
        } else {
            Box(Modifier.tutorialAnchor("history.rowmenu")) {
                IconBtn(Icons.Filled.MoreVert, "Bill actions", { store.openSheet(SheetRoute.BillRow(bill.no)) }, size = 30.dp)
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Bill detail                                                        */
/* ------------------------------------------------------------------ */

@Composable
fun BillDetailScreen(store: AppStore, no: String) {
    val c = U
    val s = store.state
    // Resolves the saved bill, or the in-memory tour bill that is deliberately kept out of History.
    val bill = s.billByNo(no)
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
                    Btn("Share", {
                        // Plain-text share: capture the bill and its current options now, and never
                        // generate a PDF on this path.
                        store.openSheet(SheetRoute.Share("text", bill.no, ReceiptOptions.of(store.state, bill), bill))
                    }, size = BtnSize.LG, modifier = Modifier.weight(1f), icon = Icons.Filled.Share)
                }
            }
        }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusStamp(bill.status)
                TagChip(bill.methodName ?: bill.method.label, "green")
                if (bill.details?.uncertainDemo == true) TagChip("Review", "amber")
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
                Text(tr("Receipt preview"), fontSize = 11.sp, color = c.ink3)
            }
            Spacer(Modifier.height(10.dp))
            if (bill.payments.isNotEmpty()) {
                SectionLabel("Payment history · append-only")
                CardBox(pad = 0.dp) {
                    bill.payments.sortedBy { it.seq }.forEachIndexed { index, entry ->
                        LedgerRow(bill, entry, index < bill.payments.lastIndex)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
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

/**
 * The one filter sheet, opened only by the filter icon in the History top bar.
 *
 * Status, date and order are edited as a draft and applied together, so a half-chosen custom range
 * never changes the list. Reset returns everything to the defaults (all bills, all time, newest
 * first). The existing status options and the ordinary search field are unchanged.
 */
@Composable
fun HistFilterSheet(store: AppStore) {
    val s = store.state
    var status by remember(s.histFilter) { mutableStateOf(s.histFilter) }
    var date by remember(s.histDate) { mutableStateOf(s.histDate) }
    var sort by remember(s.histSort) { mutableStateOf(s.histSort) }
    var from by remember(s.histFrom) { mutableStateOf(s.histFrom) }
    var to by remember(s.histTo) { mutableStateOf(s.histTo) }
    var problem by remember { mutableStateOf<String?>(null) }
    val options = listOf("all" to "All bills", "paid" to "Paid", "unpaid" to "Unpaid", "partial" to "Partially paid", "credit" to "Credit bills", "cash" to "Cash", "upi" to "UPI", "custom" to "Custom payment")
    val sorts = listOf("new" to "Newest first", "old" to "Oldest first", "high" to "Highest amount", "low" to "Lowest amount")

    fun apply() {
        if (date == "custom") {
            val bad = HistoryFilter.rangeProblem(from, to)
            if (bad != null) {
                problem = bad
                return
            }
        }
        store.set {
            it.copy(
                histFilter = status,
                histDate = date,
                histFrom = if (date == "custom") from.trim() else "",
                histTo = if (date == "custom") to.trim() else "",
                histSort = sort
            )
        }
        store.closeSheet()
    }

    UrbSheet(
        title = "Filter & sort",
        sub = "Bills, dates and order",
        onClose = store::closeSheet,
        footer = {
            ActionPair({
                Btn("Reset", {
                    store.set {
                        it.copy(histFilter = "all", histDate = "all", histFrom = "", histTo = "", histSort = "new")
                    }
                    store.closeSheet()
                }, variant = BtnVariant.OUTLINE, full = true, icon = Icons.Filled.RestartAlt)
            }, {
                Btn("Apply", { apply() }, full = true, icon = Icons.Filled.Check)
            })
        }
    ) {
        SectionLabel("Status")
        ChipFlow {
            options.forEach { (key, label) ->
                ChoiceChip(label, status == key) { status = key }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionLabel("Date")
        ChipFlow {
            HistoryFilter.DATE_KEYS.forEach { key ->
                ChoiceChip(HistoryFilter.dateLabel(key), date == key) {
                    date = key
                    problem = null
                }
            }
        }
        if (date == "custom") {
            Spacer(Modifier.height(8.dp))
            // A calendar, not a typed date: the owner taps a day and reads it as DD/MM/YYYY.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateField("From", from, Modifier.weight(1f)) { from = it; problem = null }
                DateField("To", to, Modifier.weight(1f)) { to = it; problem = null }
            }
            problem?.let {
                Spacer(Modifier.height(6.dp))
                NoteBox(it, "amber")
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionLabel("Sort")
        ChipFlow {
            sorts.forEach { (key, label) ->
                ChoiceChip(label, sort == key) { sort = key }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tr("Dates use the business date saved with the bill."),
            fontFamily = Inter, fontSize = 11.5.sp, color = U.ink3
        )
        Spacer(Modifier.height(10.dp))
    }
}

/**
 * A date field that opens a calendar.
 *
 * The stored value stays ISO (`yyyy-MM-dd`) so filtering and sorting never depend on the display
 * format; the owner only ever sees DD/MM/YYYY.
 */
@Composable
private fun DateField(label: String, iso: String, modifier: Modifier = Modifier, onPick: (String) -> Unit) {
    val c = U
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Text(tr(label), fontSize = 11.sp, color = c.ink3)
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface2)
                .clickable { open = true }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.CalendarMonth, null, tint = c.ink3, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (iso.isBlank()) tr("Choose date") else HistoryFilter.displayDate(iso),
                fontSize = 13.sp,
                color = if (iso.isBlank()) c.ink3 else c.ink,
                modifier = Modifier.weight(1f)
            )
        }
    }
    if (open) {
        CalendarDialog(
            initial = HistoryFilter.parse(iso),
            onDismiss = { open = false }
        ) { day ->
            onPick(day.toString())
            open = false
        }
    }
}

/** A compact month calendar. Monday is the first column, like the rest of the app. */
@Composable
private fun CalendarDialog(initial: LocalDate?, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val c = U
    val today = LocalDate.now()
    var month by remember { mutableStateOf(YearMonth.from(initial ?: today)) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(c.surface)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Filled.ChevronLeft, "Previous month", { month = month.minusMonths(1) }, size = 36.dp)
                Text(
                    month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                    fontFamily = Inter, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f)
                )
                IconBtn(Icons.Filled.ChevronRight, "Next month", { month = month.plusMonths(1) }, size = 36.dp)
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { day ->
                    Text(
                        day, fontSize = 10.5.sp, color = c.ink3, textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            val offset = month.atDay(1).dayOfWeek.value - 1
            val days = month.lengthOfMonth()
            repeat(6) { week ->
                Row(Modifier.fillMaxWidth()) {
                    repeat(7) { col ->
                        val day = week * 7 + col - offset + 1
                        if (day in 1..days) {
                            val date = month.atDay(day)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(if (date == today) c.primarySoft else c.surface)
                                    .clickable { onPick(date) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$day", fontSize = 13.sp,
                                    color = if (date == today) c.primary else c.ink,
                                    fontWeight = if (date == today) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Btn("Cancel", onDismiss, variant = BtnVariant.OUTLINE, full = true)
        }
    }
}

@Composable
fun HistMenuSheet(store: AppStore) {
    UrbSheet(title = "History", sub = "Import, export and selection", onClose = store::closeSheet) {
        CardBox(pad = 0.dp) {
            RowItem("Import History", icon = Icons.Filled.Upload, onClick = { store.closeSheet(); store.push(Route.HistImport) }, showDivider = true)
            RowItem("Export History", icon = Icons.Filled.Download, onClick = { store.closeSheet(); store.push(Route.HistExport()) }, showDivider = true)
            RowItem("Sort bills", icon = Icons.Filled.Sort, onClick = { store.openSheet(SheetRoute.HistSort) }, showDivider = true)
            RowItem("Select bills", icon = Icons.Filled.CheckCircle, onClick = { store.closeSheet(); store.startSelecting() }, showDivider = true)
            RowItem("Quick guide", icon = Icons.Filled.Info, onClick = { store.closeSheet(); store.push(Route.QuickGuide) })
        }
        Spacer(Modifier.height(10.dp))
        NoteBox("Export writes a real file to a folder you choose. Import checks the file before it changes History.")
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

/* ------------------------------------------------------------------ */
/* Bill actions                                                       */
/* ------------------------------------------------------------------ */

/** Tender choices for recording money by hand. Credit is a billing state, not a tender. */
private val LEDGER_METHODS = listOf(PayMethod.CASH, PayMethod.UPI, PayMethod.CARD)

@Composable
private fun MethodPicker(bill: Bill, selected: PayMethod, onSelect: (PayMethod) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        LEDGER_METHODS.filter { it != PayMethod.UPI || bill.currency.isRupee }.forEach { method ->
            ChoiceChip(tr(method.label), selected == method) { onSelect(method) }
        }
    }
}

@Composable
private fun AmountCell(label: String, value: String, modifier: Modifier = Modifier, tone: String = "ink", highlight: Boolean = false) {
    val c = U
    Column(modifier) {
        Text(tr(label), fontSize = 11.sp, color = c.ink3)
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (tone == "warn" && highlight) c.warn else c.ink,
            maxLines = 1
        )
    }
}

/** One append-only ledger row: payment, refund or a recorded method correction. */
@Composable
private fun LedgerRow(bill: Bill, entry: LedgerEntry, showDivider: Boolean) {
    val c = U
    val title = when (entry.kind) {
        LedgerKind.PAYMENT -> "Payment"
        LedgerKind.REFUND -> "Refund"
        LedgerKind.ADJUSTMENT -> "Adjustment"
        LedgerKind.WRITE_OFF -> "Write-off"
        LedgerKind.CORRECTION -> "Method corrected"
    }
    val method = when (entry.kind) {
        LedgerKind.PAYMENT -> effectiveMethodName(entry, bill.payments)
            ?: effectiveMethod(entry, bill.payments).label
        LedgerKind.CORRECTION -> bill.payments.firstOrNull { it.id == entry.ref }
            ?.let { "from " + (it.methodName ?: it.method.label) } ?: "earlier payment"
        else -> entry.methodName ?: entry.method.label
    }
    val amount = when (entry.kind) {
        LedgerKind.PAYMENT -> "+ ${inr(entry.amountPaise, false, bill.currency)}"
        LedgerKind.CORRECTION -> "No money"
        else -> "− ${inr(entry.amountPaise, false, bill.currency)}"
    }
    val tone = when (entry.kind) {
        LedgerKind.PAYMENT -> c.primary
        LedgerKind.CORRECTION -> c.ink3
        else -> c.danger
    }
    RowItem(
        title = "$title · $method",
        sub = stampLabel(entry.atEpochMs) + (entry.note?.let { " · $it" } ?: ""),
        trailing = {
            Text(amount, fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = tone)
        },
        showDivider = showDivider
    )
}

@Composable
fun BillRowSheet(store: AppStore, no: String) {
    val bill = store.state.billByNo(no) ?: return
    var mode by remember(no) { mutableStateOf("main") }
    if (mode == "fix") {
        PaymentMethodSheet(store, bill) { mode = "main" }
        return
    }
    val due = bill.outstanding
    var settle by remember(no) { mutableStateOf("") }
    var settleMethod by remember(no) { mutableStateOf(PayMethod.CASH) }
    var refund by remember(no) { mutableStateOf("") }
    var refundMethod by remember(no) { mutableStateOf(PayMethod.CASH) }
    UrbSheet(
        title = bill.no,
        sub = "${bill.customer ?: "No customer"} · ${inr(bill.totalPaise, false, bill.currency)} · ${bill.methodName ?: bill.method.label}",
        onClose = store::closeSheet
    ) {
        if (bill.details?.uncertainDemo == true) {
            NoteBox("The old app flagged this bill as demo. It is kept out of sales until reviewed.")
            Btn("Count as a real sale", { store.confirmLive(bill.no) }, full = true)
            Spacer(Modifier.height(10.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusStamp(bill.status)
            if (bill.archived) TagChip("Archived", "neutral")
            if (bill.demo) TagChip("Demo", "amber")
            Spacer(Modifier.weight(1f))
            Text("${bill.date} · ${bill.time}", fontSize = 11.sp, color = U.ink3)
        }
        Spacer(Modifier.height(10.dp))
        CardBox {
            Row(Modifier.fillMaxWidth()) {
                AmountCell("Paid", inr(bill.paid, false, bill.currency), Modifier.weight(1f))
                AmountCell("Refunded", inr(bill.refunded, false, bill.currency), Modifier.weight(1f))
                AmountCell("Due", inr(due, false, bill.currency), Modifier.weight(1f), tone = "warn", highlight = due > 0)
            }
        }
        if (bill.payments.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SectionLabel("Payment history")
            CardBox(pad = 0.dp) {
                bill.payments.sortedByDescending { it.seq }.forEachIndexed { index, entry ->
                    LedgerRow(bill, entry, index < bill.payments.lastIndex)
                }
            }
            if (bill.status != BillStatus.CANCELLED && bill.payments.any { it.kind == LedgerKind.PAYMENT }) {
                Spacer(Modifier.height(6.dp))
                Btn(
                    "Change a payment method",
                    { mode = "fix" },
                    full = true,
                    variant = BtnVariant.OUTLINE,
                    icon = Icons.Filled.SwapHoriz
                )
            }
        }
        if (due > 0) {
            Spacer(Modifier.height(12.dp))
            CardBox {
                Text(tr("Record a payment"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                Text(tr("Outstanding") + " " + inr(due, false, bill.currency), fontSize = 12.sp, color = U.ink3)
                Spacer(Modifier.height(8.dp))
                Field(
                    "Amount received now",
                    settle,
                    { settle = filterNumber(it) },
                    prefix = bill.currency.symbol,
                    placeholder = Moneys.text(due, bill.currency),
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(tr("Full") + " ${inr(due, false, bill.currency)}") { settle = Moneys.text(due, bill.currency) }
                    ChoiceChip(tr("Half")) { settle = Moneys.text((due + 1) / 2, bill.currency) }
                }
                Spacer(Modifier.height(10.dp))
                MethodPicker(bill, settleMethod) { settleMethod = it }
                Spacer(Modifier.height(10.dp))
                Btn("Record payment", {
                    val amount = Money.parse(settle, currency = bill.currency) ?: 0L
                    if (amount <= 0 || amount > due) store.toast("Enter an amount up to ${inr(due, false, bill.currency)}")
                    else {
                        store.settleBill(bill.no, amount, settleMethod)
                        store.closeSheet()
                    }
                }, full = true, enabled = settle.isNotBlank())
                Spacer(Modifier.height(6.dp))
                Btn(
                    tr("Mark as paid") + " · " + inr(due, false, bill.currency),
                    { store.openDialog(DialogRoute.MarkPaid(bill.no, settleMethod.key)) },
                    full = true,
                    variant = BtnVariant.OUTLINE,
                    icon = Icons.Filled.CheckCircle
                )
            }
        }
        if (bill.paid > 0 && bill.status != BillStatus.CANCELLED) {
            Spacer(Modifier.height(12.dp))
            CardBox {
                Text(tr("Record a refund"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = U.ink)
                Text(tr("Collected") + " " + inr(bill.paid, false, bill.currency), fontSize = 12.sp, color = U.ink3)
                Spacer(Modifier.height(8.dp))
                Field(
                    "Amount returned",
                    refund,
                    { refund = filterNumber(it) },
                    prefix = bill.currency.symbol,
                    placeholder = Moneys.text(bill.paid, bill.currency),
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(tr("Full") + " ${inr(bill.paid, false, bill.currency)}") { refund = Moneys.text(bill.paid, bill.currency) }
                    ChoiceChip(tr("Half")) { refund = Moneys.text((bill.paid + 1) / 2, bill.currency) }
                }
                Spacer(Modifier.height(10.dp))
                MethodPicker(bill, refundMethod) { refundMethod = it }
                Spacer(Modifier.height(10.dp))
                Btn("Refund", {
                    val amount = Money.parse(refund, currency = bill.currency) ?: 0L
                    if (amount <= 0 || amount > bill.paid) store.toast("Enter an amount up to ${inr(bill.paid, false, bill.currency)}")
                    else store.openDialog(DialogRoute.Refund(bill.no, amount, refundMethod.key))
                }, full = true, variant = BtnVariant.DANGER_TONAL, icon = Icons.AutoMirrored.Filled.Undo, enabled = refund.isNotBlank())
            }
        }
        Spacer(Modifier.height(12.dp))
        CardBox(pad = 0.dp) {
            RowItem("View bill and receipt", icon = Icons.Filled.Receipt, onClick = { store.closeSheet(); store.push(Route.BillDetail(bill.no)) }, showDivider = true)
            RowItem("Receipt actions", icon = Icons.Filled.Description, onClick = { store.closeSheet(); store.push(Route.Receipt(bill.no)) }, showDivider = true)
            if (bill.archived) RowItem("Unarchive bill", icon = Icons.Filled.Unarchive, onClick = { store.closeSheet(); store.unarchiveBill(bill.no) }, showDivider = true)
            else RowItem("Archive bill", icon = Icons.Filled.Archive, onClick = { store.closeSheet(); store.archiveBill(bill.no) }, showDivider = true)
            if (bill.archived && due == 0L) RowItem(
                "Delete permanently",
                sub = "Keeps the audit record and sales totals",
                icon = Icons.Filled.Delete,
                danger = true,
                onClick = { store.openDialog(DialogRoute.BillDelete(bill.no)) },
                showDivider = bill.status != BillStatus.CANCELLED
            )
            if (bill.status != BillStatus.CANCELLED) RowItem("Cancel bill", icon = Icons.Filled.Warning, danger = true, onClick = { store.openDialog(DialogRoute.BillVoid(bill.no)) })
        }
        Spacer(Modifier.height(10.dp))
        NoteBox("Payments and refunds are recorded by hand. The app never moves money, and corrections change the method only.", tone = "blue", icon = Icons.Filled.Info)
        Spacer(Modifier.height(10.dp))
    }
}

/** Append-only correction screen: choose a recorded payment, then its corrected method. */
@Composable
private fun PaymentMethodSheet(store: AppStore, bill: Bill, onBack: () -> Unit) {
    val paid = bill.payments.filter { it.kind == LedgerKind.PAYMENT }.sortedByDescending { it.seq }
    var selected by remember(bill.no) { mutableStateOf(paid.firstOrNull()?.id) }
    var method by remember(bill.no) { mutableStateOf(PayMethod.CASH) }
    val target = paid.firstOrNull { it.id == selected }
    UrbSheet(title = "Change payment method", sub = "${bill.no} · no money moves", onClose = store::closeSheet) {
        Text(tr("Choose the recorded payment to correct. The original row stays in the history."), fontSize = 13.sp, color = U.ink3)
        Spacer(Modifier.height(8.dp))
        CardBox(pad = 0.dp) {
            paid.forEach { entry ->
                RadioRow(
                    on = entry.id == selected,
                    onClick = { selected = entry.id; method = effectiveMethod(entry, bill.payments) },
                    label = "${inr(entry.amountPaise, false, bill.currency)} · ${effectiveMethod(entry, bill.payments).label}",
                    sub = stampLabel(entry.atEpochMs)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionLabel("Corrected method")
        MethodPicker(bill, method) { method = it }
        Spacer(Modifier.height(12.dp))
        Btn(
            "Record correction",
            {
                val id = selected
                if (id != null && store.correctPayment(bill.no, id, method)) onBack()
            },
            full = true,
            enabled = target != null && effectiveMethod(target, bill.payments) != method
        )
        Spacer(Modifier.height(6.dp))
        Btn("Back", onBack, full = true, variant = BtnVariant.TEXT)
        Spacer(Modifier.height(10.dp))
        NoteBox("A correction is not a refund. Amounts and totals do not change.", tone = "blue")
        Spacer(Modifier.height(10.dp))
    }
}

/* ------------------------------------------------------------------ */
/* Archived bills                                                     */
/* ------------------------------------------------------------------ */

@Composable
fun ArchivedScreen(store: AppStore) {
    val s = store.state
    val list = s.bills.filter { it.archived }
    var search by rememberSaveable { mutableStateOf("") }
    val shown = list.filter { search.isBlank() || it.no.contains(search, true) || (it.customer?.contains(search, true) == true) }
    ScreenScaffold(title = "Archived Bills", sub = "${list.size} bills · ${inr(list.filter { it.liveSale && it.currency == s.currency }.sumOf { it.netSale })}", onBack = store::pop) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            SearchField(search, { search = it }, "Search archived bills")
            Spacer(Modifier.height(8.dp))
            NoteBox("Archived bills are hidden from History but still count in statistics. Open a bill's menu to unarchive or delete it.", tone = "blue", icon = Icons.Filled.Info)
            Spacer(Modifier.height(10.dp))
            if (shown.isEmpty()) {
                EmptyState(icon = Icons.Filled.Archive, title = "No archived bills", body = "Open a bill in History, tap its menu and choose Archive bill.")
            }
            shown.forEach { bill ->
                Box(Modifier.padding(bottom = 6.dp)) { BillRow(store, bill) }
            }
            Spacer(Modifier.height(20.dp))
        }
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
                "Open a bill's menu" to "Tap the three-dot menu on a bill to record a payment, refund, correct a method or archive it.",
                "Archive" to "The bill leaves History and stays in statistics. Undo is offered.",
                "Find archived bills" to "Settings → Data & Storage → Archived Bills.",
                "Unarchive" to "Open an archived bill's menu and tap Unarchive bill.",
                "Delete an archived bill" to "Only a settled archived bill can be deleted. The audit record and sales totals stay.",
                "Select several bills" to "History menu → Select bills, tap the bills, then Archive in the top bar.",
                "Settle credit" to "Open a bill, record part or full payment and choose the method used.",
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
    val bill = store.state.bills.firstOrNull { it.no == no }
    val paid = bill?.paid ?: 0L
    val hasStock = bill?.items?.any { it.stockDeducted } == true
    var returnStock by remember(no) { mutableStateOf(true) }
    UrbDialog(
        title = "Cancel $no?",
        body = "The bill stays in History and its payment history is kept." +
            (if (paid > 0) " Confirm that " + inr(paid, false, bill?.currency ?: Money.active) + " was returned to the customer. The app records the refund but moves no money." else "") +
            (if (hasStock) " Stock returns only when the box below is ticked." else ""),
        icon = Icons.Filled.Warning,
        tone = "danger",
        onDismiss = store::closeDialog,
        content = {
            if (hasStock) {
                CheckRow(returnStock, { returnStock = it }, "Goods returned to stock")
            }
        },
        actions = {
            Btn("Keep bill", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Cancel bill", {
                store.closeDialog(); store.closeSheet(); store.voidBill(no, returnStock && hasStock)
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun MarkPaidDialog(store: AppStore, no: String, methodKey: String = "cash") {
    val method = PayMethod.of(methodKey) ?: PayMethod.CASH
    val target = store.state.bills.firstOrNull { it.no == no }
    val due = target?.outstanding ?: 0L
    val cur = target?.currency ?: Money.active
    UrbDialog(
        title = tr("Mark as paid") + " · $no",
        body = inr(due, false, cur) + " · " + tr(method.label) + "\n" + tr("Confirm you received the payment. This only records it."),
        icon = Icons.Filled.CheckCircle,
        onDismiss = store::closeDialog,
        actions = {
            Btn("Cancel", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Mark paid", { store.closeDialog(); store.closeSheet(); store.markPaid(no, method) })
        }
    )
}

@Composable
fun RefundDialog(store: AppStore, no: String, amount: Long, methodKey: String) {
    val method = PayMethod.of(methodKey) ?: PayMethod.CASH
    val cur = store.state.bills.firstOrNull { it.no == no }?.currency ?: Money.active
    UrbDialog(
        title = tr("Refund") + " · $no",
        body = inr(amount, false, cur) + " · " + tr(method.label) + "\n" + tr("Confirm you returned the money. This only records it."),
        icon = Icons.AutoMirrored.Filled.Undo,
        tone = "danger",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Keep", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Record refund", {
                store.closeDialog()
                store.refundBill(no, amount, method)
            }, variant = BtnVariant.DANGER)
        }
    )
}

@Composable
fun BillDeleteDialog(store: AppStore, no: String) {
    val bill = store.state.bills.firstOrNull { it.no == no }
    val due = bill?.outstanding ?: 0L
    UrbDialog(
        title = "Delete $no?",
        body = if (due > 0) "Settle the outstanding amount first."
        else "The bill leaves the list. Its number, items and payment history stay in the audit record.",
        icon = Icons.Filled.Delete,
        tone = "danger",
        onDismiss = store::closeDialog,
        actions = {
            Btn("Keep", store::closeDialog, variant = BtnVariant.TEXT)
            Btn("Delete", {
                store.closeDialog(); store.closeSheet(); store.deleteBill(no)
            }, variant = BtnVariant.DANGER, enabled = due == 0L)
        }
    )
}
