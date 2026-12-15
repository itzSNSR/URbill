package com.snsr.urbill.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.state.Route
import com.snsr.urbill.ui.*
import kotlin.math.roundToInt

private data class StatRange(val key: String, val label: String)

private val RANGES = listOf(
    StatRange("day", "Today"),
    StatRange("week", "7 days"),
    StatRange("month", "30 days"),
    StatRange("all", "All time")
)

private fun dayIndex(bill: Bill): Long =
    if (bill.localDate.isBlank()) Long.MAX_VALUE else daysBetween(bill.localDate, todayLocalDate())

private fun inRange(bill: Bill, key: String) = when (key) {
    "day" -> dayIndex(bill) == 0L
    "week" -> dayIndex(bill) in 0..6
    "month" -> dayIndex(bill) in 0..29
    else -> true
}

/** Record-date index for a ledger row. A missing epoch stays unknown and is not dated. */
private fun eventIndex(entry: LedgerEntry): Long =
    if (entry.atEpochMs <= 0L) Long.MAX_VALUE else daysBetween(localDateOf(entry.atEpochMs), todayLocalDate())

private fun inEventRange(entry: LedgerEntry, key: String) = when (key) {
    "day" -> eventIndex(entry) == 0L
    "week" -> eventIndex(entry) in 0..6
    "month" -> eventIndex(entry) in 0..29
    else -> true
}

@Composable
fun SalesTab(store: AppStore) {
    val c = U
    val s = store.state
    val range = RANGES.firstOrNull { it.key == s.salesRange } ?: RANGES[2]

    val sales = s.sales
    // Statistics add up money, so they only count saved bills whose currency snapshot matches the
    // shop currency being shown. Bills saved in another currency stay visible in History and in
    // each bill's own detail, where they are printed with their original symbol and precision —
    // a rupee bill and a dollar bill are never added together.
    val cur = s.currency
    val same = sales.filter { it.currency == cur }
    val bills = same.filter { inRange(it, range.key) }
    val gross = bills.sumOf { it.netSale }
    val discount = bills.sumOf { it.discountPaise }
    val outstanding = bills.sumOf { it.outstanding }
    val count = bills.size
    val avg = if (count == 0) 0L else (gross + count / 2) / count
    // Sale-date sales and record-date money are kept apart, so settling a credit bill is never
    // counted twice: net sales use the sale date, collections and refunds use the ledger date.
    val events = same
        .flatMap { bill -> bill.payments.filter { inEventRange(it, range.key) } }
    val collected = netCollected(events)
    val refunded = events.filter { it.kind == LedgerKind.REFUND }.sumOf { it.amountPaise }
    val thisWeek = same.filter { inRange(it, "week") }.sumOf { it.netSale }
    val lastWeek = same.filter { dayIndex(it) in 7..13 }.sumOf { it.netSale }
    val trend = if (lastWeek <= 0) 0.0 else ((thisWeek - lastWeek) / lastWeek.toDouble()) * 100

    val demoPresent = s.bills.any { it.demo || it.details?.uncertainDemo == true }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(8.dp))
            TopBar(
                title = "Statistics",
                sub = tr("From your saved bills") + " · " + cur.code,
                actions = {
                    IconBtn(Icons.Filled.Download, "Export report", {
                        store.push(Route.HistExport("pdf"))
                    }, size = 48.dp, tone = "soft")
                }
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                Column(Modifier.padding(horizontal = 14.dp)) {
                    Spacer(Modifier.height(8.dp))
                    Segmented(
                        options = RANGES.map { it.label },
                        selected = RANGES.indexOf(range),
                        onSelect = { index -> store.set { it.copy(salesRange = RANGES[index].key) } }
                    )
                    if (demoPresent) {
                        Spacer(Modifier.height(8.dp))
                        NoteBox(
                            "Demo bills and unreviewed legacy demo flags are excluded.",
                            tone = "amber",
                            icon = Icons.Filled.Info
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    // Headline card
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(c.primary)
                            .padding(18.dp)
                    ) {
                        Text(tr("Net sales · by sale date"), fontFamily = Inter, fontSize = 12.5.sp, color = c.onPrimary.copy(alpha = 0.78f))
                        Text(
                            inr(gross),
                            fontFamily = Inter,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.5).sp,
                            color = c.onPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (trend != 0.0) {
                                Text("${if (trend >= 0) "▲" else "▼"} ${trimNum(kotlin.math.abs(trend).roundToInt().toDouble())}%",
                                    fontFamily = Inter,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.onPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(tr("vs last week"), fontFamily = Inter, fontSize = 11.5.sp, color = c.onPrimary.copy(alpha = 0.7f))
                            } else {
                                Text("$count ${tr("Bills")} · ${tr("Average bill")} ${inr(avg)}", fontFamily = Inter, fontSize = 11.5.sp, color = c.onPrimary.copy(alpha = 0.7f))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Collected", inr(collected), "green", Modifier.weight(1f))
                        StatCard("Refunded", inr(refunded), if (refunded > 0) "amber" else "neutral", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Bills · sold", "$count", "neutral", Modifier.weight(1f))
                        StatCard("Outstanding", inr(outstanding), if (outstanding > 0) "amber" else "neutral", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatCard("Discounts", inr(discount), "neutral", Modifier.weight(1f))
                        StatCard("Average bill", inr(avg), "neutral", Modifier.weight(1f))
                    }

                    if (count == 0) {
                        Spacer(Modifier.height(18.dp))
                        EmptyState(
                            icon = Icons.Outlined.BarChart,
                            title = "No bills in this range",
                            body = "Save a bill to see real totals, payment split and best-selling products.",
                            compact = true
                        )
                    } else {
                        Spacer(Modifier.height(18.dp))
                        SectionLabel("Last 7 days")
                        CardBox {
                            WeekChart(same)
                            Spacer(Modifier.height(6.dp))
                            Text(tr("Net sales by sale date · archived bills included"),
                                fontFamily = Inter,
                                fontSize = 11.sp,
                                color = c.ink3
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                        SectionLabel("Collected by method · recorded in range")
                        CardBox {
                            val methods = netByMethod(same) { inEventRange(it, range.key) }.sortedByDescending { it.second }
                            if (methods.isEmpty()) {
                                Text(tr("No money recorded in this range."),
                                    fontFamily = Inter,
                                    fontSize = 12.5.sp,
                                    color = c.ink3
                                )
                            }
                            methods.forEachIndexed { index, (name, amount) ->
                                val share = if (collected <= 0) 0f else amount.toFloat() / collected
                                Column(Modifier.padding(vertical = 5.dp)) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(name, fontFamily = Inter, fontSize = 13.sp, color = c.ink, modifier = Modifier.weight(1f))
                                        Text(
                                            if (amount > 0) "${inr(amount)} · ${(share * 100).roundToInt()}%"
                                            else inr(amount),
                                            fontFamily = Inter,
                                            fontSize = 12.sp,
                                            color = c.ink3
                                        )
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)).background(c.surface2)) {
                                        Box(
                                            Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(share.coerceIn(0f, 1f))
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (index == 0) c.primary else c.primary.copy(alpha = 0.55f))
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        SectionLabel("Best-selling products")
                        val top = bills.flatMap { it.items }
                            .groupBy { it.name }
                            .mapValues { entry -> entry.value.sumOf { it.qtyMilli } to entry.value.sumOf { lineAmount(it) } }
                            .toList()
                            .sortedByDescending { it.second.first }
                            .take(5)
                        CardBox(pad = 0.dp) {
                            top.forEachIndexed { index, (name, pair) ->
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(c.surface2),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("${index + 1}", fontFamily = Inter, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = c.ink2)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        name,
                                        fontFamily = Inter,
                                        fontSize = 13.5.sp,
                                        color = c.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(inr(pair.second), fontFamily = Inter, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = c.ink)
                                        Text("${Qty.text(pair.first)} sold", fontFamily = Inter, fontSize = 10.5.sp, color = c.ink3)
                                    }
                                }
                                if (index != top.lastIndex) HorizontalDivider(c.line.copy(alpha = 0.7f), startInset = 14.dp)
                            }
                            if (s.products.none { it.currency == cur && it.costPaise != null }) {
                                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                    Text(tr("Add a cost price in Items to see profit. URbill does not guess it."),
                                        fontFamily = Inter,
                                        fontSize = 10.5.sp,
                                        color = c.ink3
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, tone: String, modifier: Modifier = Modifier) {
    val c = U
    val valueColor = when (tone) {
        "green" -> c.primary
        "amber" -> if (c.dark) c.warn else Color(0xFF8A5A00)
        else -> c.ink
    }
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(tr(label), fontFamily = Inter, fontSize = 11.5.sp, color = c.ink3)
        Spacer(Modifier.height(2.dp))
        Text(
            value,
            fontFamily = Inter,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun WeekChart(bills: List<Bill>) {
    val c = U
    val days = (6 downTo 0).map { back ->
        bills.filter { dayIndex(it) == back.toLong() }.sumOf { it.netSale }
    }
    val labels = listOf("6", "5", "4", "3", "2", "1", "Today")
    val max = maxOf(1L, days.maxOrNull() ?: 0L).toDouble()
    Column {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val barSpace = size.width / days.size
            val barWidth = barSpace * 0.46f
            days.forEachIndexed { index, value ->
                val h = (value / max).toFloat() * (size.height - 8f)
                drawRoundRect(
                    color = if (index == days.lastIndex) c.primary else c.surface3,
                    topLeft = Offset(barSpace * index + (barSpace - barWidth) / 2, size.height - h),
                    size = Size(barWidth, h.coerceAtLeast(3f)),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, label ->
                Text(
                    label,
                    fontFamily = Inter,
                    fontSize = 9.5.sp,
                    color = if (index == labels.lastIndex) c.primary else c.ink3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
