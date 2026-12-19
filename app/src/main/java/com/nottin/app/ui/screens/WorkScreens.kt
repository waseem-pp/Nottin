package com.nottin.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.*
import com.nottin.app.ui.PdfUtils
import com.nottin.app.ui.components.*
import com.nottin.app.ui.fmtDate
import com.nottin.app.ui.fmtDateTime
import com.nottin.app.ui.fmtDay
import com.nottin.app.ui.fmtPattern
import com.nottin.app.ui.money
import com.nottin.app.ui.plain
import com.nottin.app.ui.theme.NColors

// ------------------------------------------------------------------ WORKS TAB

@Composable
fun WorksTab(data: AppData, nav: Nav) {
    val ctx = LocalContext.current
    var filter by rememberSaveable { mutableIntStateOf(0) }   // 0 all, 1 work pending, 2 cash pending, 3 finished
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableIntStateOf(0) }     // 0 newest, 1 due date, 2 amount
    var sortMenu by remember { mutableStateOf(false) }
    var printDialog by remember { mutableStateOf(false) }

    val list = data.works
        .filter { query.isBlank() || it.title.contains(query, true) || data.clientName(it).contains(query, true) }
        .filter {
            when (filter) {
                1 -> !it.finished
                2 -> it.pending > 0
                3 -> it.finished
                else -> true
            }
        }
        .let { l ->
            when (sort) {
                1 -> l.sortedBy { it.dueDate ?: Long.MAX_VALUE }
                2 -> l.sortedByDescending { it.amount }
                else -> l
            }
        }

    val from = Stats.monthStart(0)
    val to = Stats.monthStart(1)
    val monthLabel = fmtPattern(from, "MMMM yyyy")
    val monthWorks = data.works.filter { it.createdAt in from until to }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader("Works") {
                PopIconButton(onClick = { printDialog = true }) {
                    Icon(Icons.Outlined.Print, "Print monthly works", tint = Color.White)
                }
                PopIconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                    Icon(Icons.Outlined.Search, "Search", tint = Color.White)
                }
                Box {
                    PopIconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Filled.Sort, "Sort", tint = Color.White) }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        listOf("Newest first", "Due date", "Highest amount").forEachIndexed { i, s ->
                            DropdownMenuItem(text = { Text((if (sort == i) "✓ " else "   ") + s) }, onClick = { sort = i; sortMenu = false })
                        }
                    }
                }
                AddCircleButton { nav.push(Page.EditWork()) }
            }
        }
        if (searching) item { NField(query, { query = it }, "Search work or client", leading = Icons.Outlined.Search) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Work Pending", "Cash Pending", "Finished").forEachIndexed { i, label ->
                    SelectChip(label, filter == i) { filter = i }
                }
            }
        }
        item {
            Text(
                "${list.size} work${if (list.size == 1) "" else "s"} • ${list.count { !it.finished }} work pending • ${money(list.sumOf { it.pending })} cash pending",
                color = NColors.Muted, fontSize = 13.sp,
            )
        }
        if (data.loaded && list.isEmpty()) item {
            EmptyHint(if (data.works.isEmpty()) "No works yet" else "Nothing here", if (data.works.isEmpty()) "Tap + to add your first work" else "Try another filter")
        }
        items(list, key = { it.id }) { w -> WorkRow(w, data.clientName(w)) { nav.push(Page.WorkDetail(w.id)) } }
    }

    if (printDialog) {
        val monthEarned = Stats.earned(data.works, from, to)
        val monthSpent = Stats.spent(data.expenses, from, to)
        val monthExpenses = data.expenses.filter { it.date in from until to }
        val totalAmt = monthWorks.sumOf { it.amount }
        PdfActionDialog(
            title = "Print $monthLabel Report",
            subtitle = "${monthWorks.size} works (${money(totalAmt)}) • Expenses ${money(monthSpent)} • Profit ${money(monthEarned - monthSpent)}",
            onDismiss = { printDialog = false },
            onPrint = {
                PdfUtils.printPdf(ctx, "Nottin_Report_$monthLabel") {
                    PdfUtils.buildMonthlyWorksReport(
                        monthLabel = monthLabel,
                        worksInMonth = monthWorks,
                        earnedInMonth = monthEarned,
                        spentInMonth = monthSpent,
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
                        worksInMonth = monthWorks,
                        earnedInMonth = monthEarned,
                        spentInMonth = monthSpent,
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

// ------------------------------------------------------------------ WORK DETAIL

@Composable
fun WorkDetailPage(data: AppData, id: String, nav: Nav) {
    val w = data.work(id)
    if (w == null) { LaunchedEffect(Unit) { nav.pop() }; return }
    var pay by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        PageHeader("Work", onBack = nav.pop) {
            PopIconButton(onClick = { nav.push(Page.EditWork(w.id)) }) { Icon(Icons.Outlined.Edit, "Edit", tint = Color.White) }
            PopIconButton(onClick = { del = true }) { Icon(Icons.Outlined.Delete, "Delete", tint = Color.White) }
        }
        Spacer(Modifier.height(8.dp))
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryTile(w.category, 64.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(w.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(
                        data.clientName(w), color = NColors.Light, fontSize = 14.sp,
                        modifier = Modifier.popClickable { nav.push(Page.ClientDetail(w.clientId)) },
                    )
                    Text(w.category, color = NColors.Muted, fontSize = 12.sp)
                }
                StatusBadge(w.finished) {
                    val nowFinished = !w.finished
                    Repo.saveWork(w.copy(finished = nowFinished, completedAt = if (nowFinished) System.currentTimeMillis() else null))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard {
            Row {
                DetailStat("Amount", if (w.amount > 0) money(w.amount) else "TBD", if (w.amount > 0) Color.White else NColors.Muted, Modifier.weight(1f))
                DetailStat("Received", money(w.received), NColors.Green, Modifier.weight(1f))
                DetailStat(
                    "Pending",
                    if (w.amount > 0) money(w.pending) else "TBD",
                    when {
                        w.amount <= 0 -> NColors.Muted
                        w.pending > 0 -> NColors.Amber
                        else -> NColors.Green
                    },
                    Modifier.weight(1f),
                )
            }
            if (w.amount > 0) {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { (w.received / w.amount).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = NColors.Green, trackColor = NColors.Surface2,
                )
            }
            if (w.createdAt > 0L || w.finished || w.dueDate != null) {
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (w.createdAt > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CalendarToday, null, tint = NColors.Muted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Added: ${fmtDay(w.createdAt)}", color = NColors.Muted, fontSize = 13.sp)
                        }
                    }
                    if (w.finished) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CheckCircle, null, tint = NColors.Green, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Finished: ${w.completedAt?.takeIf { it > 0L }?.let { fmtDay(it) } ?: "—"}",
                                color = NColors.Green,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    if (w.dueDate != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Event, null, tint = if (w.isOverdue) NColors.Red else NColors.Muted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text((if (w.isOverdue) "Overdue • " else "Due ") + fmtDate(w.dueDate), color = if (w.isOverdue) NColors.Red else NColors.Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        if (w.description.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            GlassCard {
                Text("Description", color = NColors.Muted, fontSize = 12.sp)
                Text(w.description, color = Color.White)
            }
        }
        Spacer(Modifier.height(12.dp))
        GlassCard {
            Text("Payments received", color = Color.White, fontWeight = FontWeight.SemiBold)
            if (w.payments.isEmpty()) Text("No payments yet", color = NColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            w.payments.sortedByDescending { it.at }.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Payments, null, tint = NColors.Green, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(fmtDateTime(p.at), color = NColors.Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("+" + money(p.amount), color = NColors.Green, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        if (w.amount <= 0) {
            PrimaryButton("Set amount", onClick = { nav.push(Page.EditWork(w.id)) })
            Spacer(Modifier.height(10.dp))
        } else if (w.pending > 0) {
            PrimaryButton("Add payment received", onClick = { pay = true })
            Spacer(Modifier.height(10.dp))
        }
        OutlinedButton(onClick = {
            val nowFinished = !w.finished
            Repo.saveWork(w.copy(finished = nowFinished, completedAt = if (nowFinished) System.currentTimeMillis() else null))
        }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text(if (w.finished) "Mark as pending" else "Mark work as finished", color = NColors.Light)
        }
        Spacer(Modifier.height(24.dp))
    }

    if (pay) AddPaymentDialog(w, onDismiss = { pay = false }, onSave = { v ->
        Repo.saveWork(w.copy(payments = w.payments + Payment(v, System.currentTimeMillis()))); pay = false
    })
    if (del) ConfirmDialog("Delete work?", "“${w.title}” and its payments will be removed.", "Delete",
        onDismiss = { del = false }, onConfirm = { del = false; Repo.deleteWork(w.id); nav.pop() })
}

@Composable
fun DetailStat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, color = NColors.Muted, fontSize = 12.sp)
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

// ------------------------------------------------------------------ ADD / EDIT WORK

@Composable
fun EditWorkPage(data: AppData, workId: String?, presetClientId: String?, nav: Nav) {
    val existing = workId?.let { data.work(it) }
    var clientId by remember { mutableStateOf(existing?.clientId ?: presetClientId ?: "") }
    var newClientName by remember { mutableStateOf("") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: WorkCategories.all.first()) }
    var amount by remember { mutableStateOf(existing?.amount?.plain() ?: "") }
    var received by remember { mutableStateOf("") }
    var due by remember { mutableStateOf(existing?.dueDate) }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var finished by remember { mutableStateOf(existing?.finished ?: false) }
    var picker by remember { mutableStateOf(false) }
    var addClient by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val clientLabel = data.client(clientId)?.name ?: newClientName.ifBlank { "Select client" }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        PageHeader(if (existing == null) "Add Work" else "Edit Work", onBack = nav.pop)
        GlassCard {
            FieldLabel("Client", required = true)
            DropdownField(
                selectedText = clientLabel,
                leading = { if (clientId.isNotBlank()) LetterAvatar(clientLabel, 30.dp) else Icon(Icons.Outlined.Person, null, tint = NColors.Light) },
                options = data.clients,
                optionText = { it.name },
                optionLeading = { LetterAvatar(it.name, 28.dp) },
                onSelect = { clientId = it.id },
                extraItem = Pair<String, () -> Unit>("New client") { addClient = true },
            )
            FieldLabel("Work Name", required = true)
            NField(title, { title = it }, "e.g. Poster Design")
            FieldLabel("Category")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkCategories.all.forEach { SelectChip(it, it == category) { category = it } }
            }
            FieldLabel("Work Status")
            DropdownField(
                selectedText = if (finished) "Finished" else "Pending",
                leading = {
                    Icon(
                        if (finished) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
                        null,
                        tint = if (finished) NColors.Green else Color(0xFFFB923C),
                    )
                },
                options = listOf(false, true),
                optionText = { if (it) "Finished" else "Pending" },
                optionLeading = {
                    Icon(
                        if (it) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
                        null,
                        tint = if (it) NColors.Green else Color(0xFFFB923C),
                    )
                },
                onSelect = { finished = it },
            )
            FieldLabel("Amount (₹)")
            NField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, "Optional (set after work if undecided)", keyboardType = KeyboardType.Decimal, prefix = "₹ ")
            if (existing == null) {
                FieldLabel("Already received (₹)")
                NField(received, { received = it.filter { c -> c.isDigit() || c == '.' } }, "0", keyboardType = KeyboardType.Decimal, prefix = "₹ ")
            }
            FieldLabel("Due date")
            DateField(due?.let { "Due " + fmtDate(it) } ?: "Select date (optional)") { picker = true }
            FieldLabel("Description")
            NTextArea(desc, { desc = it }, "Add details, links, or notes…")
        }
        err?.let { ErrorText(it) }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("✓  Save Work", onClick = {
            val a = if (amount.isBlank()) 0.0 else amount.toDoubleOrNull()
            val r = received.toDoubleOrNull() ?: 0.0
            when {
                clientId.isBlank() -> err = "Select a client"
                title.isBlank() -> err = "Enter the work name"
                a == null || a < 0 -> err = "Enter a valid amount"
                a == 0.0 && r > 0 -> err = "Enter the total amount when recording a payment"
                a > 0 && r > a -> err = "Received can't be more than the amount"
                existing != null && existing.received > a -> err = "Amount can't be less than already received (${money(existing.received)})"
                else -> {
                    val name = data.client(clientId)?.name ?: newClientName
                    val now = System.currentTimeMillis()
                    val doneAt = if (finished) (existing?.completedAt ?: now) else null
                    val w = existing?.copy(
                        clientId = clientId, clientName = name, title = title.trim(), category = category,
                        amount = a, description = desc.trim(), dueDate = due, finished = finished,
                        completedAt = doneAt,
                    ) ?: Work(
                        id = Repo.newId(), clientId = clientId, clientName = name, title = title.trim(), category = category,
                        amount = a, payments = if (r > 0) listOf(Payment(r, now)) else emptyList(),
                        finished = finished, description = desc.trim(), dueDate = due, createdAt = now,
                        completedAt = doneAt,
                    )
                    Repo.saveWork(w)
                    nav.pop()
                }
            }
        })
        Spacer(Modifier.height(24.dp))
    }

    if (picker) DueDatePicker(due, onPick = { due = it; picker = false }, onDismiss = { picker = false })
    if (addClient) ClientDialog(onDismiss = { addClient = false }, onSave = { name, phone ->
        val id = Repo.newId()
        Repo.saveClient(Client(id, name, phone))
        clientId = id; newClientName = name; addClient = false
    })
}
