package com.nottin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.Repo
import com.nottin.app.data.Stats
import com.nottin.app.data.Work
import com.nottin.app.ui.components.*
import com.nottin.app.ui.fmtDay
import com.nottin.app.ui.greeting
import com.nottin.app.ui.money
import com.nottin.app.ui.shown
import com.nottin.app.ui.theme.NColors

@Composable
fun HomeTab(data: AppData, nav: Nav) {
    val user = Repo.user
    val now = System.currentTimeMillis()
    val day = Stats.DAY
    val received = data.works.sumOf { it.received }
    val spent = data.expenses.sumOf { it.amount }
    val pending = data.works.sumOf { it.pending }
    val growth = Stats.growth(Stats.earned(data.works, now - 30 * day, now + 1), Stats.earned(data.works, now - 60 * day, now - 30 * day))
    val series = Stats.series(data.works, now - 30 * day, now, 15)
    val overdue = data.works.count { it.isOverdue }
    val firstName = user?.displayName?.substringBefore(" ")?.replaceFirstChar { it.uppercase() } ?: ""

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NottinLogo(40.dp)
                Spacer(Modifier.width(10.dp))
                Text("Nottin", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                BadgedIconButton(Icons.Outlined.Notifications, data.unreadNotices) { nav.push(Page.Notifications) }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.popClickable(pressedScale = 0.9f) { nav.push(Page.Menu) }) {
                    Avatar(user?.displayName, user?.photoUrl?.toString(), 42.dp, ring = true)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(11.dp).clip(CircleShape)
                            .background(NColors.palette.dotAccent).border(1.5.dp, NColors.Bg, CircleShape),
                    )
                }
            }
        }
        item {
            Column {
                Text("${greeting()}, $firstName 👋", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Text("Here's your business overview", color = NColors.Muted, fontSize = 14.sp)
            }
        }
        data.error?.let { e -> item { GlassCard { Text("Couldn't load your data", color = NColors.Red, fontWeight = FontWeight.SemiBold); Text(e, color = NColors.Muted, fontSize = 12.sp) } } }

        // ---------- Live earnings card ----------
        item {
            val p = NColors.palette
            val shape = RoundedCornerShape(26.dp)
            Column(
                Modifier.fillMaxWidth().clip(shape)
                    .background(Brush.linearGradient(p.heroGradient))
                    .border(1.dp, Brush.linearGradient(p.heroBorder), shape)
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        Modifier.clip(RoundedCornerShape(50))
                            .background(p.heroPillBg)
                            .border(1.dp, p.heroPillBorder, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiveDot()
                        Spacer(Modifier.width(6.dp))
                        Text("Live Earnings", color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Outlined.BarChart, null, tint = p.light, modifier = Modifier.size(15.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    GrowthChip(growth)
                    if (growth != null) Spacer(Modifier.width(8.dp))
                    val trendShape = RoundedCornerShape(12.dp)
                    Box(
                        Modifier.size(38.dp).clip(trendShape)
                            .background(p.heroTrendBg)
                            .border(1.dp, p.heroPillBorder, trendShape)
                            .popClickable(pressedScale = 0.9f) { nav.goTab(4) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.TrendingUp, "Insights", tint = p.light, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(shown(received), color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                LineChart(series, Modifier.fillMaxWidth().height(92.dp))
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = p.heroDivider)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.height(IntrinsicSize.Min)) {
                    HomeStat(Icons.Outlined.BarChart, "Profit", shown(received - spent), Modifier.weight(1f))
                    VerticalDivider(color = p.heroDivider)
                    HomeStat(Icons.Outlined.AccountBalanceWallet, "Expenses", shown(spent), Modifier.weight(1f).padding(start = 12.dp))
                    VerticalDivider(color = p.heroDivider)
                    HomeStat(Icons.Outlined.Schedule, "Pending", shown(pending), Modifier.weight(1f).padding(start = 12.dp))
                }
            }
        }

        if (overdue > 0) item {
            ListCard({ nav.goTab(2) }) {
                IconCircle(Icons.Outlined.Warning, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("$overdue overdue payment${if (overdue > 1) "s" else ""}", color = NColors.Red, fontWeight = FontWeight.SemiBold)
                    Text("Due date passed and money still pending", color = NColors.Muted, fontSize = 12.sp)
                }
                Chevron()
            }
        }

        item { SectionHeader("Pending Works", "View All") { nav.goTab(2) } }
        val pendingWorks = data.works.filter { !it.finished }.take(5)
        if (data.loaded && pendingWorks.isEmpty()) item {
            EmptyHint(
                "No pending works",
                if (data.works.isEmpty()) "Open the Works tab to add your first job" else "All works are completed!",
            )
        }
        items(pendingWorks, key = { it.id }) { w -> WorkRow(w, data.clientName(w), showAmount = false) { nav.push(Page.WorkDetail(w.id)) } }
    }
}

@Composable
private fun HomeStat(icon: ImageVector, label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Icon(icon, null, tint = NColors.Light, modifier = Modifier.size(16.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = NColors.Muted, fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun StatusIconBadge(icon: ImageVector, pending: Boolean, neutral: Boolean = false) {
    val p = NColors.palette
    Box(Modifier.size(40.dp)) {
        Box(
            Modifier.fillMaxSize().clip(CircleShape)
                .background(Brush.linearGradient(p.badgeBgGradient))
                .border(1.dp, p.badgeBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(19.dp))
        }
        val dotColor = when {
            neutral -> p.muted
            pending -> p.primary
            else -> p.green
        }
        Box(
            Modifier.align(Alignment.BottomEnd).size(15.dp).clip(CircleShape)
                .background(dotColor).border(1.5.dp, p.surface, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (pending || neutral) {
                Text("!", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
            } else {
                Icon(Icons.Filled.Check, null, tint = p.bg, modifier = Modifier.size(10.dp))
            }
        }
    }
}

/** Work card used on Home, Works and Client pages. Uses theme-matched gradient tile + clock/wallet status icons. */
@Composable
fun WorkRow(w: Work, clientName: String, showAmount: Boolean = true, showBothDates: Boolean = false, onClick: () -> Unit) {
    val p = NColors.palette
    ListCard(onClick) {
        CategoryTile(w.category, 54.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(w.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(clientName, color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val addedText = w.createdAt.takeIf { it > 0L }?.let { fmtDay(it) } ?: "—"
            val finishedText = if (w.finished) w.completedAt?.takeIf { it > 0L }?.let { fmtDay(it) } ?: "—" else "—"
            if (showBothDates) {
                Text("Added: $addedText", color = p.muted.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1)
                Text("Finished: $finishedText", color = if (w.finished && w.completedAt != null) p.green else p.muted.copy(alpha = 0.85f), fontSize = 11.sp, maxLines = 1)
            } else {
                val dateSummary = buildString {
                    if (w.createdAt > 0L) append("Added: $addedText")
                    if (w.finished && w.completedAt != null) {
                        if (isNotEmpty()) append(" • ")
                        append("Finished: $finishedText")
                    }
                }
                if (dateSummary.isNotEmpty()) {
                    Text(dateSummary, color = p.muted.copy(alpha = 0.8f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (showAmount) {
                val amtText = when {
                    w.amount <= 0 -> "Amount TBD"
                    w.pending > 0 -> "${money(w.amount)} • ${money(w.pending)} due"
                    else -> money(w.amount)
                }
                Text(
                    amtText,
                    color = when {
                        w.amount <= 0 -> p.muted
                        w.pending > 0 -> p.light
                        else -> p.green
                    },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusIconBadge(Icons.Outlined.Schedule, pending = !w.finished)
            StatusIconBadge(
                Icons.Outlined.AccountBalanceWallet,
                pending = w.pending > 0,
                neutral = w.amount <= 0,
            )
            Chevron()
        }
    }
}
