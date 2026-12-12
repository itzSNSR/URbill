package com.snsr.urbill.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsr.urbill.model.*
import com.snsr.urbill.state.AppStore
import com.snsr.urbill.ui.*
import kotlin.math.roundToInt

private data class Range(
    val key: String,
    val label: String,
    val gross: Double,
    val discount: Double,
    val collected: Double,
    val outstanding: Double,
    val refunds: Double,
    val bills: Int,
    val avg: Double,
    val comparison: Double
)

private val RANGES = listOf(
    Range("day", "Today", 12460.0, 210.0, 10820.0, 1640.0, 0.0, 18, 692.0, 8.4),
    Range("yesterday", "Yesterday", 11200.0, 160.0, 9940.0, 1260.0, 120.0, 16, 700.0, -2.1),
    Range("week", "This week", 68420.0, 1080.0, 60210.0, 8210.0, 320.0, 96, 712.0, 6.2),
    Range("month", "This month", 248300.0, 3960.0, 221480.0, 26820.0, 1240.0, 342, 726.0, 12.7),
    Range("custom", "Custom", 48620.0, 820.0, 42100.0, 6520.0, 0.0, 64, 760.0, 3.4)
)

@Composable
fun SalesTab(store: AppStore) {
    val c = U
    val s = store.state
    val range = RANGES.firstOrNull { it.key == s.salesRange } ?: RANGES[3]
    val net = range.gross - range.discount - range.refunds
    val hasCost = s.products.any { it.cost != null }
    val profit = s.products.sumOf { p ->
        val sold = if (p.unit == SellUnit.KG) 24.0 else 60.0
        maxOf(0.0, (p.price - (p.cost ?: p.price)) * sold)
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Spacer(Modifier.height(6.dp))
            TopBar(
                title = "Statistics",
                sub = "Your shop at a glance",
                actions = {
                    IconBtn(Icons.Filled.Download, "Export report", {
                        store.toast("Report export is simulated in this build")
                    }, size = 44.dp)
                }
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 100.dp)) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RANGES.forEach { r ->
                            ChoiceChip(r.label, r.key == range.key) { store.set { it.copy(salesRange = r.key) } }
                        }
                    }
                    if (s.sampleMode) {
                        Spacer(Modifier.height(8.dp))
                        NoteBox("Demonstration data. Numbers are representative while the sample catalogue is active.", tone = "amber", icon = Icons.Filled.Info)
                    }
                    Spacer(Modifier.height(10.dp))

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(c.primary)
                            .padding(18.dp)
                    ) {
                        Text("Net sales", fontSize = 12.5.sp, color = c.onPrimary.copy(alpha = 0.75f))
                        Text(inr(net), fontSize = 34.sp, fontWeight = FontWeight.SemiBold, color = c.onPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${if (range.comparison >= 0) "▲" else "▼"} ${trimNum(kotlin.math.abs(range.comparison))}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.onPrimary
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("vs previous period", fontSize = 11.5.sp, color = c.onPrimary.copy(alpha = 0.7f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    MetricGrid(range, net)
                    Spacer(Modifier.height(10.dp))

                    if (hasCost) {
                        CardBox {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Estimated profit", fontSize = 12.sp, color = c.ink3)
                                    Text(inr(profit), fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                                    Text("Uses cost price from your products", fontSize = 11.sp, color = c.ink3)
                                }
                                TagChip("Private", "green")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    CardBox {
                        Text("Hourly sales", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Text(range.label, fontSize = 11.5.sp, color = c.ink3)
                        Spacer(Modifier.height(12.dp))
                        BarChart(HOURLY_SERIES.map { it.second }, HOURLY_SERIES.map { it.first })
                        Spacer(Modifier.height(4.dp))
                    }
                    Spacer(Modifier.height(10.dp))

                    CardBox {
                        Text("30-day trend", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Spacer(Modifier.height(12.dp))
                        TrendChart(DAILY_SERIES)
                    }
                    Spacer(Modifier.height(10.dp))

                    CardBox {
                        Text("Payment split", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Spacer(Modifier.height(8.dp))
                        val parts = listOf(
                            Triple("UPI", 0.52, "blue"),
                            Triple("Cash", 0.31, "mint"),
                            Triple("Credit", 0.11, "peach"),
                            Triple("Custom", 0.06, "lavender")
                        )
                        parts.forEach { (label, share, color) ->
                            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(c.pastel(color)))
                                Spacer(Modifier.width(8.dp))
                                Text(label, fontSize = 13.sp, color = c.ink2, modifier = Modifier.width(60.dp))
                                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(c.surface2)) {
                                    Box(Modifier.fillMaxWidth(share.toFloat()).fillMaxHeight().clip(CircleShape).background(c.primary))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("${(share * 100).roundToInt()}%", fontSize = 12.sp, color = c.ink3, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    CardBox {
                        Text("Best products", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Spacer(Modifier.height(8.dp))
                        BEST_PRODUCTS.forEach { (id, pair) ->
                            val p = s.products.firstOrNull { it.id == id }
                            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(34.dp).clip(CircleShape).background(c.pastel(p?.color ?: "mint")),
                                    contentAlignment = Alignment.Center
                                ) { ProductVisual(p?.visual ?: Visual(), 26.dp, p?.name ?: id, ring = false) }
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(p?.name ?: id, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(pair.first, fontSize = 11.sp, color = c.ink3)
                                }
                                Text(inr(pair.second), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    CardBox {
                        Text("Best categories", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BEST_CATS.forEach { (name, value, color) ->
                                Row(
                                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.pastel(color)).padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.inkOn(color), modifier = Modifier.weight(1f))
                                    Text(inr(value), fontSize = 13.sp, color = c.inkOn(color))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))

                    CardBox {
                        Text("This period vs last", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Net sales are ${if (range.comparison >= 0) "up" else "down"} ${trimNum(kotlin.math.abs(range.comparison))}% compared with the previous ${range.label.lowercase()}.",
                            fontSize = 13.sp, color = c.ink2, lineHeight = 19.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Statistics use sample figures in this UI testing build.",
                        fontSize = 11.sp,
                        color = c.ink3,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun MetricGrid(range: Range, net: Double) {
    val c = U
    val metrics = listOf(
        Triple("Gross sales", inr(range.gross), "mint"),
        Triple("Net sales", inr(net), "blue"),
        Triple("Discounts", inr(range.discount), "lavender"),
        Triple("Collected", inr(range.collected), "peach"),
        Triple("Outstanding", inr(range.outstanding), "coral"),
        Triple("Refunds", inr(range.refunds), "yellow"),
        Triple("Bills", "${range.bills}", "neutral"),
        Triple("Average bill", inr(range.avg), "pink")
    )
    metrics.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (label, value, color) ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.pastel(color))
                        .padding(12.dp)
                ) {
                    Text(label, fontSize = 11.5.sp, color = c.inkOn(color).copy(alpha = 0.7f))
                    Text(value, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = c.inkOn(color))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BarChart(values: List<Double>, labels: List<String>) {
    val c = U
    val max = values.maxOrNull() ?: 1.0
    Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((100 * (v / max)).dp.coerceAtLeast(6.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (i == values.lastIndex) c.primary else c.primarySoft)
                )
                Spacer(Modifier.height(4.dp))
                Text(labels[i], fontSize = 9.sp, color = c.ink3, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TrendChart(values: List<Double>) {
    val c = U
    Canvas(Modifier.fillMaxWidth().height(110.dp)) {
        val max = values.maxOrNull() ?: 1.0
        val min = values.minOrNull() ?: 0.0
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        values.forEachIndexed { i, v ->
            val x = stepX * i
            val y = size.height - ((v - min) / (max - min + 0.001) * (size.height - 12)).toFloat() - 6
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, c.primary, style = Stroke(width = 3f))
        values.forEachIndexed { i, v ->
            if (i % 6 == 0) {
                val x = stepX * i
                val y = size.height - ((v - min) / (max - min + 0.001) * (size.height - 12)).toFloat() - 6
                drawCircle(c.primary, radius = 3.5f, center = Offset(x, y))
            }
        }
    }
}
