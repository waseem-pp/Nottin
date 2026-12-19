package com.nottin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.Stats
import com.nottin.app.ui.components.*
import com.nottin.app.ui.fmtPattern
import com.nottin.app.ui.money
import com.nottin.app.ui.moneyShort
import com.nottin.app.ui.theme.NColors

@Composable
fun InsightsTab(data: AppData) {
    val ranges = listOf("7D" to 7, "30D" to 30, "3M" to 90, "1Y" to 365)
    var r by rememberSaveable { mutableIntStateOf(1) }
    val days = ranges[r].second
    val now = System.currentTimeMillis()
    val from = now - days * Stats.DAY
    val earned = Stats.earned(data.works, from, now + 1)
    val prev = Stats.earned(data.works, from - days * Stats.DAY, from)
    val spent = Stats.spent(data.expenses, from, now + 1)
    val pending = data.works.sumOf { it.pending }
    val points = when (days) { 7 -> 7; 30 -> 15; 90 -> 13; else -> 12 }
    val series = Stats.series(data.works, from, now, points)
    val pattern = if (days == 365) "MMM" else "MMM d"
    val labels = (0..4).map { fmtPattern(from + (now - from) * it / 4, pattern) }

    // earnings per client in this range
    val topClients = data.works
        .groupBy { it.clientId }
        .map { (id, ws) -> (data.client(id)?.name ?: ws.first().clientName) to Stats.earned(ws, from, now + 1) }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .take(5)
    val worksAdded = data.works.count { it.createdAt >= from }
    val worksFinished = data.works.count { it.createdAt >= from && it.finished }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        PageHeader("Insights")
        Spacer(Modifier.height(6.dp))
        TabChips(ranges.map { it.first }, r, { r = it }, fill = true)
        Spacer(Modifier.height(16.dp))
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Icons.Outlined.BarChart, 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Total Earnings", color = NColors.Muted, fontSize = 13.sp)
                    Text(money(earned), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
                GrowthChip(Stats.growth(earned, prev))
            }
            Spacer(Modifier.height(16.dp))
            LineChart(series, Modifier.fillMaxWidth().height(190.dp), labels)
        }
        Spacer(Modifier.height(18.dp))
        Text("Overview", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OverviewTile(Icons.AutoMirrored.Outlined.TrendingUp, "Profit", moneyShort(earned - spent), NColors.Green, Modifier.weight(1f))
            OverviewTile(Icons.Outlined.ReceiptLong, "Expenses", moneyShort(spent), NColors.Light, Modifier.weight(1f))
            OverviewTile(Icons.Outlined.Schedule, "Pending", moneyShort(pending), NColors.Amber, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OverviewTile(Icons.Outlined.Layers, "Works added", "$worksAdded", Color.White, Modifier.weight(1f))
            OverviewTile(Icons.Outlined.TaskAlt, "Finished", "$worksFinished", NColors.Green, Modifier.weight(1f))
            OverviewTile(Icons.Outlined.People, "Clients", "${data.clients.size}", Color.White, Modifier.weight(1f))
        }
        Spacer(Modifier.height(18.dp))
        Text("Top clients", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        if (topClients.isEmpty()) Text("No payments in this period yet", color = NColors.Muted)
        val max = topClients.firstOrNull()?.second ?: 1.0
        topClients.forEach { (name, amt) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                LetterAvatar(name, 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row {
                        Text(name, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(money(amt), color = NColors.Light, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (amt / max).toFloat() },
                        modifier = Modifier.fillMaxWidth().height(5.dp),
                        color = NColors.Primary, trackColor = NColors.Surface2,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OverviewTile(icon: ImageVector, label: String, value: String, color: Color, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(shape).background(NColors.Surface).border(1.dp, NColors.Stroke, shape).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Text(label, color = NColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}