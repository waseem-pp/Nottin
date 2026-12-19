package com.nottin.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.AppTheme
import com.nottin.app.data.AppUpdate
import com.nottin.app.data.AppUpdater
import com.nottin.app.data.Prefs
import com.nottin.app.data.Repo
import com.nottin.app.data.Stats
import com.nottin.app.data.WorkReminderScheduler
import com.nottin.app.ui.PdfUtils
import com.nottin.app.ui.components.*
import com.nottin.app.ui.fmtDateTime
import com.nottin.app.ui.fmtDay
import com.nottin.app.ui.fmtPattern
import com.nottin.app.ui.friendly
import com.nottin.app.ui.money
import com.nottin.app.ui.moneyShort
import com.nottin.app.ui.theme.NColors
import com.nottin.app.ui.theme.ThemePalette
import com.nottin.app.ui.theme.paletteFor
import kotlinx.coroutines.launch

const val APP_VERSION = "1.0.0"

@Composable
private fun PageColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

private fun openWhatsAppSupport(ctx: android.content.Context, onMissingNumber: () -> Unit) {
    val raw = Repo.SUPPORT_WHATSAPP
    val digits = raw.filter { it.isDigit() }
    if (digits.length >= 10 && !raw.contains("X", ignoreCase = true)) {
        val msg = Uri.encode("Hi Nottin Support, I need help with the Nottin app.")
        val url = "https://wa.me/$digits?text=$msg"
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    } else {
        onMissingNumber()
    }
}

// ------------------------------------------------------------------ USER MENU

@Composable
fun MenuPage(data: AppData, nav: Nav, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val user = Repo.user
    var askLogout by remember { mutableStateOf(false) }
    val version = remember { AppUpdater.installedVersionName(ctx) }
    val created = user?.metadata?.creationTimestamp ?: System.currentTimeMillis()
    val months = ((System.currentTimeMillis() - created) / (30 * Stats.DAY)).coerceAtLeast(1)
    val earned = data.works.sumOf { it.received }

    PageColumn {
        PageHeader("User Menu", onBack = nav.pop) {
            PopIconButton(onClick = { nav.push(Page.Privacy) }) { Icon(Icons.Outlined.Settings, "Settings", tint = Color.White) }
        }
        // profile card
        val p = NColors.palette
        val shape = RoundedCornerShape(24.dp)
        Row(
            Modifier.fillMaxWidth().clip(shape)
                .background(Brush.linearGradient(p.heroGradient))
                .border(1.dp, Brush.linearGradient(p.heroBorder), shape).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(user?.displayName, user?.photoUrl?.toString(), 96.dp, ring = true)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(user?.displayName ?: "", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                Text("@" + (user?.email?.substringBefore("@") ?: ""), color = NColors.Light, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0x33FBBF24))
                        .border(1.dp, Color(0x88FBBF24), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.WorkspacePremium, null, tint = NColors.Amber, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (Repo.isAdmin()) "Admin" else "Premium User", color = NColors.Amber, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        // stats
        GlassCard {
            Row(Modifier.height(IntrinsicSize.Min)) {
                MenuStat(Icons.Outlined.People, "${data.clients.size}", "Clients", Modifier.weight(1f))
                VerticalDivider(color = NColors.Stroke)
                MenuStat(Icons.Outlined.BarChart, moneyShort(earned), "Total Earned", Modifier.weight(1f))
                VerticalDivider(color = NColors.Stroke)
                MenuStat(Icons.Outlined.CalendarMonth, "$months", if (months == 1L) "Month" else "Months", Modifier.weight(1f))
            }
        }
        MenuRow(Icons.Outlined.BarChart, "Monthly Summary", "View & print monthly works and analytics") { nav.push(Page.Summary) }
        MenuRow(Icons.Outlined.Notifications, "Notifications", "Welcome greetings & announcements", badge = data.unreadNotices) { nav.push(Page.Notifications) }
        MenuRow(Icons.Outlined.Shield, "Privacy & Security", "Manage account security & reminders") { nav.push(Page.Privacy) }
        MenuRow(Icons.Outlined.DarkMode, "Appearance", "Theme (${Prefs.appTheme.label}) & display") { nav.push(Page.Appearance) }
        MenuRow(Icons.Outlined.HeadsetMic, "Help & Support", "WhatsApp support, user guide & FAQ") { nav.push(Page.Help) }
        MenuRow(Icons.Outlined.Info, "About Nottin", "Founder, contact info & app details", trailing = "v$version") { nav.push(Page.About) }
        if (Repo.isAdmin()) MenuRow(Icons.Outlined.AdminPanelSettings, "Admin Panel", "Approve payments & post announcements") { nav.push(Page.Admin) }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(NColors.Primary, NColors.PrimaryDeep)))
                .popClickable { askLogout = true },
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = Color.White)
            Spacer(Modifier.width(10.dp))
            Text("Log Out", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        Spacer(Modifier.height(16.dp))
    }
    if (askLogout) ConfirmDialog("Log out?", "You can log back in anytime with your Google account.", "Log out",
        onDismiss = { askLogout = false }, onConfirm = { askLogout = false; onLogout() })
}

@Composable
private fun MenuStat(icon: ImageVector, value: String, label: String, modifier: Modifier) {
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = NColors.Light)
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
        Text(label, color = NColors.Muted, fontSize = 12.sp)
    }
}

// ------------------------------------------------------------------ NOTIFICATIONS

@Composable
fun NotificationsPage(data: AppData, nav: Nav) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var askClear by remember { mutableStateOf(false) }
    var permGranted by remember { mutableStateOf(WorkReminderScheduler.hasNotificationPermission(ctx)) }
    val askPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permGranted = granted
    }
    val seenAt = remember { Prefs.noticesSeenAt }            // remember what was unread when opened
    LaunchedEffect(Unit) { Prefs.markNoticesSeen() }
    val list = data.allNotices
        .filter { it.createdAt > Prefs.noticesClearedAt }
        .filter { tab == 0 || it.type == "update" }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader("Notifications", onBack = nav.pop) {
                PopIconButton(onClick = { askClear = true }) { Icon(Icons.Outlined.Delete, "Clear", tint = Color.White) }
            }
        }
        if (!permGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconCircle(Icons.Outlined.NotificationsActive, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Enable pending work reminders", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Allow notifications to get reminders every 5 hours for pending works.", color = NColors.Muted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton("Enable Notifications", onClick = {
                        askPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                    })
                }
            }
        }
        item { TabChips(listOf("All", "Updates"), tab, { tab = it }, fill = true) }
        if (list.isEmpty()) item { EmptyHint("No notifications", "Announcements from Nottin will appear here") }
        items(list, key = { it.id }) { n ->
            ListCard {
                IconCircle(noticeIcon(n.type), 56.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(n.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(fmtDateTime(n.createdAt), color = NColors.Muted, fontSize = 10.sp, modifier = Modifier.padding(start = 6.dp))
                        if (n.createdAt > seenAt) {
                            Spacer(Modifier.width(6.dp))
                            Box(Modifier.padding(top = 3.dp).size(8.dp).clip(CircleShape).background(NColors.Primary))
                        }
                    }
                    Text(n.body, color = NColors.Light.copy(alpha = 0.85f), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (list.isNotEmpty()) item {
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = NColors.Stroke)
                Text("  End of Notifications  ", color = NColors.Muted, fontSize = 13.sp)
                HorizontalDivider(Modifier.weight(1f), color = NColors.Stroke)
            }
        }
    }
    if (askClear) ConfirmDialog("Clear notifications?", "They'll be removed from this phone.", "Clear",
        onDismiss = { askClear = false }, onConfirm = { askClear = false; Prefs.clearNotices() })
}

// ------------------------------------------------------------------ MONTHLY SUMMARY & PRINTOUT

@Composable
fun SummaryPage(data: AppData, nav: Nav) {
    val ctx = LocalContext.current
    var offset by remember { mutableIntStateOf(0) }   // 0 = this month, -1 = last month, ...
    var printDialog by remember { mutableStateOf(false) }

    val from = Stats.monthStart(offset)
    val to = Stats.monthStart(offset + 1)
    val monthLabel = fmtPattern(from, "MMMM yyyy")
    val earned = Stats.earned(data.works, from, to)
    val prevEarned = Stats.earned(data.works, Stats.monthStart(offset - 1), from)
    val spent = Stats.spent(data.expenses, from, to)
    val added = data.works.filter { it.createdAt in from until to }
    val totalWorksAmount = added.sumOf { it.amount }
    val topClient = data.works.groupBy { data.clientName(it) }
        .map { (n, ws) -> n to Stats.earned(ws, from, to) }.filter { it.second > 0 }.maxByOrNull { it.second }
    val topExpense = data.expenses.filter { it.date in from until to }.groupBy { it.category }
        .map { (c, es) -> c to es.sumOf { it.amount } }.maxByOrNull { it.second }

    PageColumn {
        PageHeader("Monthly Summary", onBack = nav.pop) {
            PopIconButton(onClick = { printDialog = true }) {
                Icon(Icons.Outlined.Print, "Print month works", tint = Color.White)
            }
        }
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PopIconButton(onClick = { offset-- }) { Icon(Icons.Filled.ChevronLeft, "Previous", tint = Color.White) }
                Text(monthLabel, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                PopIconButton(onClick = { if (offset < 0) offset++ }, enabled = offset < 0) {
                    Icon(Icons.Filled.ChevronRight, "Next", tint = if (offset < 0) Color.White else NColors.Muted)
                }
            }
        }
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Earned", color = NColors.Muted, fontSize = 13.sp)
                    Text(money(earned), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                GrowthChip(Stats.growth(earned, prevEarned))
            }
            Spacer(Modifier.height(12.dp))
            Row {
                DetailStat("Expenses", money(spent), NColors.Light, Modifier.weight(1f))
                DetailStat("Profit", money(earned - spent), if (earned - spent >= 0) NColors.Green else NColors.Red, Modifier.weight(1f))
            }
        }
        GlassCard {
            SummaryLine("Present date", fmtDay(System.currentTimeMillis()))
            SummaryLine("Works added", "${added.size}")
            SummaryLine("Total works amount", money(totalWorksAmount))
            SummaryLine("Pending from month works", money(added.sumOf { it.pending }))
            SummaryLine("Finished (of month works)", "${added.count { it.finished }}")
            SummaryLine("Top client", topClient?.let { "${it.first} • ${money(it.second)}" } ?: "—")
            SummaryLine("Biggest expense", topExpense?.let { "${it.first} • ${money(it.second)}" } ?: "—")
        }
        PrimaryButton("Print Month Works Amount ($monthLabel)", onClick = { printDialog = true })
        if (added.isNotEmpty()) {
            SectionHeader("Works in $monthLabel (${added.size})")
            added.forEach { w ->
                WorkRow(w, data.clientName(w), showBothDates = true) { nav.push(Page.WorkDetail(w.id)) }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (printDialog) {
        val monthExpenses = data.expenses.filter { it.date in from until to }
        PdfActionDialog(
            title = "Print $monthLabel Report",
            subtitle = "${added.size} works (${money(totalWorksAmount)}) • Expenses ${money(spent)} • Profit ${money(earned - spent)}",
            onDismiss = { printDialog = false },
            onPrint = {
                PdfUtils.printPdf(ctx, "Nottin_Report_$monthLabel") {
                    PdfUtils.buildMonthlyWorksReport(
                        monthLabel = monthLabel,
                        worksInMonth = added,
                        earnedInMonth = earned,
                        spentInMonth = spent,
                        expensesInMonth = monthExpenses,
                        clientNameLookup = { data.clientName(it) },
                        userName = Repo.user?.displayName ?: "",
                        userEmail = Repo.user?.email ?: "",
                    )
                }
            },
            onShare = {
                PdfUtils.sharePdf(ctx, "Nottin_Report_$monthLabel", "Share $monthLabel Report") {
                    PdfUtils.buildMonthlyWorksReport(
                        monthLabel = monthLabel,
                        worksInMonth = added,
                        earnedInMonth = earned,
                        spentInMonth = spent,
                        expensesInMonth = monthExpenses,
                        clientNameLookup = { data.clientName(it) },
                        userName = Repo.user?.displayName ?: "",
                        userEmail = Repo.user?.email ?: "",
                    )
                }
            },
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
        Text(label, color = NColors.Muted, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

// ------------------------------------------------------------------ PRIVACY & SECURITY

@Composable
fun PrivacyPage(data: AppData, nav: Nav, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val user = Repo.user
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    var notifAllowed by remember { mutableStateOf(WorkReminderScheduler.hasNotificationPermission(ctx)) }
    val askPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifAllowed = granted
        if (granted && Prefs.reminderEnabled) WorkReminderScheduler.sync(ctx, data.works, reschedule = true)
    }
    var showCustomInterval by remember { mutableStateOf(false) }

    val intervalOptions = listOf(15, 30, 60, 120, 180, 300, 480, 720, 1440)

    PageColumn {
        PageHeader("Privacy & Security", onBack = nav.pop)
        GlassCard {
            Text("Account", color = NColors.Muted, fontSize = 12.sp)
            Text(user?.email ?: "", color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("✓ Google sign-in   ✓ Password   ✓ Email OTP", color = NColors.Green, fontSize = 13.sp)
        }
        MenuRow(Icons.Outlined.Lock, "Change password", "We'll email you a reset link") {
            scope.launch {
                msg = try { Repo.resetPassword(user?.email ?: ""); "Reset link sent to ${user?.email}" } catch (e: Exception) { friendly(e) }
            }
        }
        msg?.let { Text(it, color = NColors.Light, fontSize = 13.sp) }
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.NotificationsActive,
                    null,
                    tint = when {
                        !Prefs.reminderEnabled -> NColors.Muted
                        notifAllowed -> NColors.Green
                        else -> NColors.Amber
                    },
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Pending work reminders", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        when {
                            !Prefs.reminderEnabled -> "Turned off"
                            notifAllowed -> "Every ${WorkReminderScheduler.formatInterval(Prefs.reminderMinutes)} until marked as finished"
                            else -> "Allow notifications to receive reminders"
                        },
                        color = NColors.Muted, fontSize = 12.sp,
                    )
                }
                Switch(
                    checked = Prefs.reminderEnabled,
                    onCheckedChange = { enabled ->
                        Prefs.updateReminderEnabled(enabled)
                        if (enabled) {
                            if (!notifAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                askPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            WorkReminderScheduler.sync(ctx, data.works, reschedule = true)
                        } else {
                            WorkReminderScheduler.cancel(ctx)
                        }
                    },
                    colors = SwitchDefaults.colors(checkedTrackColor = NColors.Primary),
                )
            }
            if (Prefs.reminderEnabled) {
                if (!notifAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton("Allow Notifications", onClick = {
                        askPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                    })
                }
                HorizontalDivider(color = NColors.Stroke, modifier = Modifier.padding(vertical = 12.dp))
                Text("Notify after every", color = NColors.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                DropdownField(
                    selectedText = WorkReminderScheduler.formatInterval(Prefs.reminderMinutes),
                    leading = { Icon(Icons.Outlined.Schedule, null, tint = NColors.Light) },
                    options = intervalOptions,
                    optionText = { WorkReminderScheduler.formatInterval(it) },
                    onSelect = { mins ->
                        Prefs.updateReminderMinutes(mins)
                        WorkReminderScheduler.sync(ctx, data.works, reschedule = true)
                    },
                    extraItem = Pair("Custom time…") { showCustomInterval = true },
                )
            }
        }
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PhoneAndroid, null, tint = NColors.Light)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("This device", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("${Build.MANUFACTURER} ${Build.MODEL}", color = NColors.Muted, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Your account works on one phone at a time. Logging in on a new phone logs this one out automatically.",
                color = NColors.Muted, fontSize = 12.sp,
            )
        }
        MenuRow(Icons.AutoMirrored.Outlined.Logout, "Log out", "Sign out of this phone") { onLogout() }
    }

    if (showCustomInterval) {
        var hoursText by remember { mutableStateOf((Prefs.reminderMinutes / 60).takeIf { it > 0 }?.toString() ?: "") }
        var minsText by remember { mutableStateOf((Prefs.reminderMinutes % 60).takeIf { it > 0 }?.toString() ?: "") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCustomInterval = false },
            containerColor = NColors.Surface,
            title = { Text("Set reminder time", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose how often to receive pending work reminders (minimum 15 minutes).", color = NColors.Muted, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NField(hoursText, { hoursText = it.filter { c -> c.isDigit() }.take(3); err = null }, "Hours", Modifier.weight(1f), KeyboardType.Number)
                        NField(minsText, { minsText = it.filter { c -> c.isDigit() }.take(3); err = null }, "Minutes", Modifier.weight(1f), KeyboardType.Number)
                    }
                    err?.let { ErrorText(it) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val h = hoursText.toIntOrNull() ?: 0
                    val m = minsText.toIntOrNull() ?: 0
                    val total = h * 60 + m
                    if (total < 15) {
                        err = "Minimum reminder interval is 15 minutes"
                    } else {
                        Prefs.updateReminderMinutes(total)
                        WorkReminderScheduler.sync(ctx, data.works, reschedule = true)
                        showCustomInterval = false
                    }
                }) { Text("Save", color = NColors.Light) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomInterval = false }) { Text("Cancel", color = NColors.Muted) }
            },
        )
    }
}

// ------------------------------------------------------------------ APPEARANCE

@Composable
private fun ThemePreviewIcon(tp: ThemePalette) {
    val boxShape = RoundedCornerShape(14.dp)
    Box(
        Modifier.size(48.dp).clip(boxShape)
            .background(Brush.linearGradient(tp.heroGradient))
            .border(1.dp, Brush.linearGradient(tp.heroBorder), boxShape)
            .padding(7.dp),
    ) {
        // Top mini live pill & accent bar
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(tp.liveDot))
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier.height(5.dp).weight(1f).clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(tp.tileGradient)),
            )
        }
        // Bottom mini glass card & accent dot
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(5.dp))
                    .background(Brush.linearGradient(tp.cardGradient))
                    .border(0.75.dp, tp.cardBorder, RoundedCornerShape(5.dp)),
            )
            Box(
                Modifier.size(14.dp).clip(CircleShape)
                    .background(Brush.verticalGradient(tp.activeTabGradient))
                    .border(0.75.dp, tp.activeTabBorder, CircleShape),
            )
        }
    }
}

@Composable
fun AppearancePage(nav: Nav) {
    PageColumn {
        PageHeader("Appearance", onBack = nav.pop)
        Text("Theme", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        AppTheme.entries.forEach { theme ->
            val selected = Prefs.appTheme == theme
            val tp = paletteFor(theme)
            val shape = RoundedCornerShape(20.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .background(Brush.linearGradient(NColors.palette.cardGradient))
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) NColors.Light else NColors.Stroke,
                        shape = shape,
                    )
                    .popClickable(pressedScale = 0.97f) { Prefs.updateTheme(theme) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemePreviewIcon(tp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(theme.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(theme.subtitle, color = NColors.Muted, fontSize = 12.sp)
                }
                if (selected) {
                    Icon(Icons.Outlined.CheckCircle, "Selected", tint = NColors.Green)
                } else {
                    Icon(Icons.Outlined.RadioButtonUnchecked, null, tint = NColors.Muted)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.VisibilityOff, null, tint = NColors.Light)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Hide amounts on Home", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("Shows ₹ •••• when someone is looking at your screen", color = NColors.Muted, fontSize = 12.sp)
                }
                Switch(
                    checked = Prefs.hideAmounts, onCheckedChange = { Prefs.setHide(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = NColors.Primary),
                )
            }
        }
    }
}

// ------------------------------------------------------------------ HELP & SUPPORT

private data class GuideItem(val icon: ImageVector, val title: String, val steps: String)

@Composable
fun HelpPage(nav: Nav) {
    val ctx = LocalContext.current
    val catalogue = listOf(
        GuideItem(
            Icons.Outlined.Home,
            "1. Home Dashboard",
            "See your Live Earnings, Profit, Expenses, and Pending cash at a glance. Pending Works on Home shows only pending works so you stay focused on unfinished tasks.",
        ),
        GuideItem(
            Icons.Outlined.Layers,
            "2. Works & Pending Status",
            "Go to the Works tab and tap + to add a job. Pick the client, category, Work Status (Pending or Finished), amount, and optional due date. Each work card clearly shows whether Work or Cash is pending. Open a work to record partial or full payments or mark it as finished.",
        ),
        GuideItem(
            Icons.Outlined.People,
            "3. Clients & PDF Invoices",
            "In the Clients tab, tap + to add a client and their phone number. Tap any client to view their works and total/pending balances, call them in one tap, or tap the Invoice icon on any client row or detail page to print or share a PDF Invoice (includes completed works only).",
        ),
        GuideItem(
            Icons.Outlined.AccountBalanceWallet,
            "4. Expenses & Insights",
            "Log software, travel, hardware, or other business expenses in the Expense tab. Open Insights to view 7D, 30D, 3M, and 1Y earnings charts, net profit, and top clients.",
        ),
        GuideItem(
            Icons.Outlined.Print,
            "5. Monthly Works Amount Printout",
            "Tap the Print icon in the Works tab or open User Menu → Monthly Summary to switch months and print or share a complete PDF report of total works amount, received cash, and pending balance.",
        ),
        GuideItem(
            Icons.Outlined.NotificationsActive,
            "6. Pending Work Reminders",
            "Allow notifications when asked (or in Privacy & Security). Nottin reminds you on your chosen schedule (every 5 hours by default) while you have unfinished works, and stops once all works are marked as finished. You can turn reminders on/off or change the time in Privacy & Security.",
        ),
    )
    val faqs = listOf(
        "How do I record a payment?" to "Open a work → “Add payment received”. Part payments are fine — cash pending updates automatically.",
        "How do I generate an invoice for a client?" to "Go to the Clients tab and tap the Invoice icon on any client, or open the client and tap Invoice to print or share a PDF.",
        "How do I print my monthly works amount?" to "Tap the Print icon in the Works tab, or open User Menu → Monthly Summary and tap Print Month Works Amount.",
        "What does Active / Inactive mean?" to "Active clients have unfinished work or cash still pending.",
        "Why was I logged out?" to "Your account was opened on another phone. Nottin works on one phone at a time.",
        "Is my data safe?" to "Your data is stored in the cloud on your own account. Only you can see it.",
    )
    var openGuide by remember { mutableIntStateOf(0) }
    var openFaq by remember { mutableIntStateOf(-1) }
    var waHint by remember { mutableStateOf(false) }

    val waDigits = Repo.SUPPORT_WHATSAPP.filter { it.isDigit() }
    val waLabel = if (waDigits.length >= 10 && !Repo.SUPPORT_WHATSAPP.contains("X", ignoreCase = true)) {
        Repo.SUPPORT_WHATSAPP
    } else {
        "+91 • Chat with us on WhatsApp"
    }

    PageColumn {
        PageHeader("Help & Support", onBack = nav.pop)
        MenuRow(Icons.Outlined.Chat, "WhatsApp Support", waLabel) {
            openWhatsAppSupport(ctx) { waHint = true }
        }
        MenuRow(Icons.Outlined.Email, "Email us", Repo.SUPPORT_EMAIL) {
            ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Repo.SUPPORT_EMAIL}?subject=${Uri.encode("Nottin help")}")))
        }

        Text("User Catalogue • How to Use", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        catalogue.forEachIndexed { i, item ->
            GlassCard(Modifier.popClickable(pressedScale = 0.97f) { openGuide = if (openGuide == i) -1 else i }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(item.icon, 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Icon(if (openGuide == i) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = NColors.Muted)
                }
                if (openGuide == i) {
                    Text(item.steps, color = NColors.Light.copy(alpha = 0.88f), fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                }
            }
        }

        Text("FAQ", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
        faqs.forEachIndexed { i, (q, a) ->
            GlassCard(Modifier.popClickable(pressedScale = 0.97f) { openFaq = if (openFaq == i) -1 else i }) {
                Text(q, color = Color.White, fontWeight = FontWeight.SemiBold)
                if (openFaq == i) Text(a, color = NColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (waHint) {
        AlertDialog(
            onDismissRequest = { waHint = false },
            containerColor = NColors.Surface,
            title = { Text("WhatsApp number not set", color = Color.White) },
            text = { Text("Add your 10-digit +91 WhatsApp number to Repo.SUPPORT_WHATSAPP in Repo.kt to launch WhatsApp chat directly.", color = NColors.Muted) },
            confirmButton = { TextButton(onClick = { waHint = false }) { Text("OK", color = NColors.Light) } },
        )
    }
}

// ------------------------------------------------------------------ ABOUT

@Composable
fun AboutPage(nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val installedVersion = remember { AppUpdater.installedVersionName(ctx) }
    var waHint by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<AppUpdate?>(null) }

    PageColumn {
        PageHeader("About Nottin", onBack = nav.pop)
        Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            NottinLogo(104.dp)
            Spacer(Modifier.height(8.dp))
            Text("Nottin", color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("Version $installedVersion", color = NColors.Muted, fontSize = 13.sp)
        }
        GlassCard {
            Text("About the App", color = NColors.Light, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Nottin is a complete work, client, and payment tracker built for designers, freelancers, and creative studios. Replace scattered notebooks with clear pending work & cash tracking, client PDF invoices, monthly work printouts, expense logs, and smart customizable reminders.",
                color = NColors.Muted, fontSize = 14.sp,
            )
        }
        GlassCard {
            Text("Founder", color = NColors.Light, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(Repo.FOUNDER_NAME, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        GlassCard {
            Text("Contact Info", color = NColors.Light, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).popClickable {
                    ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Repo.SUPPORT_EMAIL}?subject=${Uri.encode("About Nottin")}")))
                }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Email, null, tint = NColors.Light, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Email", color = NColors.Muted, fontSize = 11.sp)
                    Text(Repo.SUPPORT_EMAIL, color = Color.White, fontSize = 14.sp)
                }
                Chevron()
            }
            HorizontalDivider(color = NColors.Stroke, modifier = Modifier.padding(vertical = 6.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).popClickable {
                    openWhatsAppSupport(ctx) { waHint = true }
                }.padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Chat, null, tint = NColors.Green, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("WhatsApp Support", color = NColors.Muted, fontSize = 11.sp)
                    Text(Repo.SUPPORT_WHATSAPP, color = Color.White, fontSize = 14.sp)
                }
                Chevron()
            }
        }
        MenuRow(
            Icons.Outlined.SystemUpdate,
            "Check for Updates",
            updateStatus ?: "Tap to check for updates",
            trailing = if (checkingUpdate) "Checking…" else "v$installedVersion",
        ) {
            if (!checkingUpdate) {
                checkingUpdate = true
                updateStatus = "Checking..."
                scope.launch {
                    val found = runCatching { AppUpdater.checkForUpdate(ctx) }.getOrNull()
                    checkingUpdate = false
                    if (found != null) {
                        availableUpdate = found
                        updateStatus = "Update v${found.versionName} available"
                    } else {
                        updateStatus = "You are on the latest version (v$installedVersion)"
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    availableUpdate?.let { u ->
        AppUpdateDialog(u) { availableUpdate = null }
    }

    if (waHint) {
        AlertDialog(
            onDismissRequest = { waHint = false },
            containerColor = NColors.Surface,
            title = { Text("WhatsApp number not set", color = Color.White) },
            text = { Text("Add your 10-digit +91 WhatsApp number to Repo.SUPPORT_WHATSAPP in Repo.kt to open WhatsApp directly.", color = NColors.Muted) },
            confirmButton = { TextButton(onClick = { waHint = false }) { Text("OK", color = NColors.Light) } },
        )
    }
}
