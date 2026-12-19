package com.nottin.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.Client
import com.nottin.app.data.Repo
import com.nottin.app.ui.PdfUtils
import com.nottin.app.ui.components.*
import com.nottin.app.ui.money
import com.nottin.app.ui.theme.NColors

// ------------------------------------------------------------------ CLIENTS TAB

@Composable
fun ClientsTab(data: AppData, nav: Nav) {
    var filter by rememberSaveable { mutableIntStateOf(0) }   // 0 all, 1 active, 2 inactive
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var add by remember { mutableStateOf(false) }
    var invoiceClient by remember { mutableStateOf<Client?>(null) }

    val list = data.clients
        .filter { query.isBlank() || it.name.contains(query, true) }
        .filter { when (filter) { 1 -> data.isActive(it); 2 -> !data.isActive(it); else -> true } }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader("Clients") {
                PopIconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                    Icon(Icons.Outlined.Search, "Search", tint = Color.White)
                }
                AddCircleButton { add = true }
            }
        }
        if (searching) item { NField(query, { query = it }, "Search clients", leading = Icons.Outlined.Search) }
        item { TabChips(listOf("All", "Active", "Inactive"), filter, { filter = it }) }
        if (data.loaded && list.isEmpty()) item {
            EmptyHint(if (data.clients.isEmpty()) "No clients yet" else "Nothing here", if (data.clients.isEmpty()) "Tap + to add a company or person" else "Try another filter")
        }
        items(list, key = { it.id }) { c ->
            val active = data.isActive(c)
            val pending = data.worksOf(c.id).sumOf { it.pending }
            ListCard({ nav.push(Page.ClientDetail(c.id)) }) {
                LetterAvatar(c.name, 46.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
                    Text(if (active) "Active" else "Inactive", color = if (active) NColors.Green else NColors.Muted, fontSize = 13.sp)
                }
                if (pending > 0) Text(money(pending), color = NColors.Amber, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                PopIconButton(onClick = { invoiceClient = c }) {
                    Icon(Icons.Outlined.ReceiptLong, "Invoice", tint = NColors.Light)
                }
                Chevron()
            }
        }
    }
    if (add) ClientDialog(onDismiss = { add = false }, onSave = { name, phone ->
        Repo.saveClient(Client(Repo.newId(), name, phone)); add = false
    })
    invoiceClient?.let { c ->
        ClientInvoiceAction(c, data.worksOf(c.id)) { invoiceClient = null }
    }
}

@Composable
private fun ClientInvoiceAction(client: Client, allWorks: List<com.nottin.app.data.Work>, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val completed = allWorks.filter { it.finished }
    if (completed.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = NColors.Surface,
            title = { Text("No completed works", color = Color.White) },
            text = {
                Text(
                    "Only completed works are included in the invoice. Mark a work for ${client.name} as finished first.",
                    color = NColors.Muted,
                )
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text("OK", color = NColors.Light) } },
        )
    } else {
        val pending = completed.sumOf { it.pending }
        PdfActionDialog(
            title = "Invoice • ${client.name}",
            subtitle = "${completed.size} completed work${if (completed.size == 1) "" else "s"} • Total ${money(completed.sumOf { it.amount })} • Pending ${money(pending)}",
            onDismiss = onDismiss,
            onPrint = {
                PdfUtils.printPdf(ctx, "Invoice_${client.name}") {
                    PdfUtils.buildClientInvoice(client, completed, Repo.user?.displayName ?: "", Repo.user?.email ?: "")
                }
            },
            onShare = {
                PdfUtils.sharePdf(ctx, "Invoice_${client.name}", "Share Invoice for ${client.name}") {
                    PdfUtils.buildClientInvoice(client, completed, Repo.user?.displayName ?: "", Repo.user?.email ?: "")
                }
            },
        )
    }
}

// ------------------------------------------------------------------ CLIENT DETAIL

@Composable
fun ClientDetailPage(data: AppData, id: String, nav: Nav) {
    val c = data.client(id)
    if (c == null) { LaunchedEffect(Unit) { nav.pop() }; return }
    val ctx = LocalContext.current
    val works = data.worksOf(c.id)
    var edit by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }
    var invoice by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PageHeader("Client", onBack = nav.pop) {
                PopIconButton(onClick = { invoice = true }) { Icon(Icons.Outlined.ReceiptLong, "Invoice", tint = NColors.Light) }
                PopIconButton(onClick = { edit = true }) { Icon(Icons.Outlined.Edit, "Edit", tint = Color.White) }
                PopIconButton(onClick = { del = true }) { Icon(Icons.Outlined.Delete, "Delete", tint = Color.White) }
            }
        }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LetterAvatar(c.name, 60.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        val active = data.isActive(c)
                        Text(if (active) "Active" else "Inactive", color = if (active) NColors.Green else NColors.Muted, fontSize = 13.sp)
                        if (c.phone.isNotBlank()) Text(c.phone, color = NColors.Muted, fontSize = 13.sp)
                    }
                    if (c.phone.isNotBlank()) PopIconButton(onClick = {
                        ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${c.phone}")))
                    }) { Icon(Icons.Outlined.Call, "Call", tint = NColors.Light) }
                }
                Spacer(Modifier.height(14.dp))
                Row {
                    DetailStat("Total", money(works.sumOf { it.amount }), Color.White, Modifier.weight(1f))
                    DetailStat("Received", money(works.sumOf { it.received }), NColors.Green, Modifier.weight(1f))
                    DetailStat("Pending", money(works.sumOf { it.pending }), NColors.Amber, Modifier.weight(1f))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("+  Add work", onClick = { nav.push(Page.EditWork(clientId = c.id)) }, modifier = Modifier.weight(1f))
                OutlinedButton(
                    onClick = { invoice = true },
                    modifier = Modifier.weight(1f).height(54.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Outlined.ReceiptLong, null, tint = NColors.Light, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Invoice", color = NColors.Light, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item { SectionHeader("Works (${works.size})") }
        if (works.isEmpty()) item { Text("No works yet for this client", color = NColors.Muted) }
        items(works, key = { it.id }) { w -> WorkRow(w, w.category) { nav.push(Page.WorkDetail(w.id)) } }
    }

    if (edit) ClientDialog(c.name, c.phone, onDismiss = { edit = false }, onSave = { n, p ->
        Repo.saveClient(c.copy(name = n, phone = p)); edit = false
    })
    if (del) ConfirmDialog("Delete ${c.name}?", "All ${works.size} works and payments of this client will be deleted.", "Delete",
        onDismiss = { del = false }, onConfirm = { del = false; Repo.deleteClient(c.id); nav.pop() })
    if (invoice) {
        ClientInvoiceAction(c, works) { invoice = false }
    }
}
