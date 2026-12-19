package com.nottin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.Expense
import com.nottin.app.data.ExpenseCategories
import com.nottin.app.data.Repo
import com.nottin.app.data.Stats
import com.nottin.app.ui.components.*
import com.nottin.app.ui.fmtDate
import com.nottin.app.ui.money
import com.nottin.app.ui.plain
import com.nottin.app.ui.theme.NColors

// ------------------------------------------------------------------ EXPENSES TAB

@Composable
fun ExpensesTab(data: AppData, nav: Nav) {
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var catFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var filterMenu by remember { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }

    val total = data.expenses.sumOf { it.amount }
    val thisMonth = Stats.spent(data.expenses, Stats.monthStart(0), Stats.monthStart(1))
    val lastMonth = Stats.spent(data.expenses, Stats.monthStart(-1), Stats.monthStart(0))
    val bars = (-5..0).map { Stats.spent(data.expenses, Stats.monthStart(it), Stats.monthStart(it + 1)).toFloat() }
    val list = data.expenses
        .filter { catFilter == null || it.category == catFilter }
        .filter { query.isBlank() || it.description.contains(query, true) || it.category.contains(query, true) }
    val shownList = if (showAll) list else list.take(10)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader("Expenses") {
                PopIconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                    Icon(Icons.Outlined.Search, "Search", tint = Color.White)
                }
                Box {
                    PopIconButton(onClick = { filterMenu = true }) {
                        Icon(Icons.Outlined.FilterList, "Filter", tint = if (catFilter != null) NColors.Light else Color.White)
                    }
                    DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                        DropdownMenuItem(text = { Text("All categories") }, onClick = { catFilter = null; filterMenu = false })
                        ExpenseCategories.all.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c) }, leadingIcon = { Icon(expenseIcon(c), null) },
                                onClick = { catFilter = c; filterMenu = false },
                            )
                        }
                    }
                }
                AddCircleButton { nav.push(Page.EditExpense()) }
            }
        }
        if (searching) item { NField(query, { query = it }, "Search expenses", leading = Icons.Outlined.Search) }
        item {
            val p = NColors.palette
            val shape = RoundedCornerShape(22.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape)
                    .background(Brush.linearGradient(p.heroGradient))
                    .border(1.dp, Brush.linearGradient(p.heroBorder), shape).padding(18.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Outlined.AccountBalanceWallet, 44.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Total Expenses", color = Color.White.copy(alpha = 0.92f))
                    }
                    Text(money(total), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    Text("This month ${money(thisMonth)}", color = p.light, fontSize = 12.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    GrowthChip(Stats.growth(thisMonth, lastMonth), goodWhenUp = false)
                    Spacer(Modifier.height(10.dp))
                    MiniBars(bars, Modifier.width(110.dp).height(56.dp))
                }
            }
        }
        item {
            SectionHeader(
                if (catFilter != null) catFilter!! else "Recent Expenses",
                if (list.size > 10) (if (showAll) "Show less" else "View All") else null,
            ) { showAll = !showAll }
        }
        if (list.isEmpty()) item { EmptyHint("No expenses yet", "Tap + to add Adobe, internet bill, etc.") }
        items(shownList, key = { it.id }) { e ->
            ListCard({ nav.push(Page.EditExpense(e.id)) }) {
                IconCircle(expenseIcon(e.category), 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.description.ifBlank { e.category }, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(fmtDate(e.date), color = NColors.Muted, fontSize = 12.sp)
                }
                Text(money(e.amount), color = Color.White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(4.dp))
                Chevron()
            }
        }
    }
}

// ------------------------------------------------------------------ ADD / EDIT EXPENSE

@Composable
fun EditExpensePage(data: AppData, id: String?, nav: Nav) {
    val existing = id?.let { i -> data.expenses.find { it.id == i } }
    var category by remember { mutableStateOf(existing?.category ?: ExpenseCategories.all.first()) }
    var amount by remember { mutableStateOf(existing?.amount?.plain() ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var date by remember { mutableStateOf(existing?.date ?: System.currentTimeMillis()) }
    var picker by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
        PageHeader(if (existing == null) "Add Expense" else "Edit Expense", onBack = nav.pop) {
            if (existing != null) PopIconButton(onClick = { del = true }) { Icon(Icons.Outlined.Delete, "Delete", tint = Color.White) }
        }
        GlassCard {
            FieldLabel("Category", required = true)
            DropdownField(
                selectedText = category,
                leading = { Icon(expenseIcon(category), null, tint = NColors.Light) },
                options = ExpenseCategories.all,
                optionText = { it },
                optionLeading = { Icon(expenseIcon(it), null, tint = NColors.Light) },
                onSelect = { category = it },
            )
            FieldLabel("Amount (₹)", required = true)
            NField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, "Enter amount", keyboardType = KeyboardType.Decimal, prefix = "₹ ")
            FieldLabel("Description")
            NTextArea(desc, { desc = it }, "e.g. Adobe Creative Cloud")
            FieldLabel("Date")
            DateField(fmtDate(date)) { picker = true }
        }
        err?.let { ErrorText(it) }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("✓  Save Expense", onClick = {
            val a = amount.toDoubleOrNull()
            if (a == null || a <= 0) err = "Enter the amount"
            else {
                Repo.saveExpense(Expense(existing?.id ?: Repo.newId(), category, a, desc, date))
                nav.pop()
            }
        })
        Spacer(Modifier.height(24.dp))
    }
    if (picker) DueDatePicker(date, onPick = { if (it != null) date = it; picker = false }, onDismiss = { picker = false }, clearText = "Cancel")
    if (del && existing != null) ConfirmDialog("Delete expense?", "${money(existing.amount)} • ${existing.category}", "Delete",
        onDismiss = { del = false }, onConfirm = { del = false; Repo.deleteExpense(existing.id); nav.pop() })
}