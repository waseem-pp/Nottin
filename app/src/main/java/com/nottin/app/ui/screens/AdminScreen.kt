package com.nottin.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.NoticeTypes
import com.nottin.app.data.PendingPayment
import com.nottin.app.data.Repo
import com.nottin.app.ui.components.*
import com.nottin.app.ui.fmtDateTime
import com.nottin.app.ui.theme.NColors

/** For admins: approve UPI payments, post announcements. Owner (ADMIN_EMAIL) can also manage admins. */
@Composable
fun AdminScreen(data: AppData, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var pending by remember { mutableStateOf<List<PendingPayment>?>(null) }
    DisposableEffect(Unit) {
        val reg = Repo.listenPendingPayments { pending = it }
        onDispose { reg.remove() }
    }
    var reject by remember { mutableStateOf<PendingPayment?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("general") }
    var posted by remember { mutableStateOf(false) }
    val owner = Repo.isSuperAdmin()
    var admins by remember { mutableStateOf<List<Pair<String, Long>>>(emptyList()) }
    if (owner) DisposableEffect(Unit) {
        val reg = Repo.listenAdmins { admins = it }
        onDispose { reg.remove() }
    }
    var newAdmin by remember { mutableStateOf("") }
    var adminErr by remember { mutableStateOf<String?>(null) }
    var removeAdmin by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { PageHeader("Admin Panel", onBack = onBack) }
        item {
            val tabs = listOf("Payments (${pending?.size ?: 0})", "Announce") + if (owner) listOf("Admins") else emptyList()
            TabChips(tabs, tab, { tab = it }, fill = true)
        }

        if (tab == 0) {
            item { Text("Check each transaction ID in your bank / UPI app for ₹${Repo.PRICE} before approving.", color = NColors.Muted, fontSize = 13.sp) }
            when {
                pending == null -> item { CircularProgressIndicator(color = NColors.Primary) }
                pending!!.isEmpty() -> item { EmptyHint("No pending payments 🎉", "New requests will show up here") }
                else -> items(pending!!, key = { it.uid }) { p ->
                    GlassCard {
                        Text(p.name.ifBlank { "No name" }, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(p.email, color = NColors.Muted, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("UTR: ${p.utr}", color = NColors.Light, fontWeight = FontWeight.SemiBold)
                        if (p.submittedAt > 0) Text("Submitted ${fmtDateTime(p.submittedAt)}", color = NColors.Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { Repo.approvePayment(p.uid) },
                                colors = ButtonDefaults.buttonColors(containerColor = NColors.Green, contentColor = Color.Black),
                                modifier = Modifier.weight(1f),
                            ) { Text("Approve") }
                            OutlinedButton(onClick = { reject = p }, modifier = Modifier.weight(1f)) { Text("Reject", color = NColors.Red) }
                        }
                    }
                }
            }
        } else if (tab == 2 && owner) {
            item {
                GlassCard {
                    Text("Add an admin", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("They can approve payments and post announcements, and don't need to pay.",
                        color = NColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
                    NField(newAdmin, { newAdmin = it; adminErr = null }, "Their Gmail address", keyboardType = KeyboardType.Email)
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Add admin", enabled = newAdmin.isNotBlank(), onClick = {
                        val e = newAdmin.trim().lowercase()
                        when {
                            !e.contains("@") || !e.contains(".") -> adminErr = "Enter a valid email"
                            e == Repo.ADMIN_EMAIL.lowercase() -> adminErr = "That's you — you're already the owner"
                            admins.any { it.first == e } -> adminErr = "Already an admin"
                            else -> { Repo.addAdmin(e); newAdmin = "" }
                        }
                    })
                    adminErr?.let { ErrorText(it) }
                }
            }
            item { SectionHeader("Admins (${admins.size + 1})") }
            item {
                ListCard {
                    LetterAvatar(Repo.ADMIN_EMAIL, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Repo.ADMIN_EMAIL, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("Owner", color = NColors.Amber, fontSize = 12.sp)
                    }
                }
            }
            items(admins, key = { it.first }) { (email, at) ->
                ListCard {
                    LetterAvatar(email, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(email, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text(if (at > 0) "Added ${fmtDateTime(at)}" else "Admin", color = NColors.Muted, fontSize = 12.sp)
                    }
                    PopIconButton(onClick = { removeAdmin = email }) { Icon(Icons.Outlined.Delete, "Remove", tint = NColors.Muted) }
                }
            }
        } else {
            item {
                GlassCard {
                    Text("Post to all users", color = Color.White, fontWeight = FontWeight.SemiBold)
                    FieldLabel("Type")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoticeTypes.all.forEach { (key, label) -> SelectChip(label, type == key) { type = key } }
                    }
                    FieldLabel("Title", required = true)
                    NField(title, { title = it; posted = false }, "e.g. New Update Available")
                    FieldLabel("Message", required = true)
                    NTextArea(body, { body = it; posted = false }, "Write the announcement…")
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Post announcement", enabled = title.isNotBlank() && body.isNotBlank(), onClick = {
                        Repo.postNotice(title, body, type); title = ""; body = ""; posted = true
                    })
                    if (posted) Text("✓ Posted", color = NColors.Green, modifier = Modifier.padding(top = 8.dp))
                }
            }
            item { SectionHeader("Posted (${data.notices.size})") }
            items(data.notices, key = { it.id }) { n ->
                ListCard {
                    IconCircle(noticeIcon(n.type), 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(n.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(fmtDateTime(n.createdAt), color = NColors.Muted, fontSize = 11.sp)
                    }
                    PopIconButton(onClick = { Repo.deleteNotice(n.id) }) { Icon(Icons.Outlined.Delete, "Delete", tint = NColors.Muted) }
                }
            }
        }
    }
    removeAdmin?.let { e ->
        ConfirmDialog("Remove admin?", "$e will lose admin access.", "Remove",
            onDismiss = { removeAdmin = null }, onConfirm = { Repo.removeAdmin(e); removeAdmin = null })
    }
    reject?.let { p ->
        ConfirmDialog("Reject payment?", "${p.email} will be asked to check the ID and submit again.", "Reject",
            onDismiss = { reject = null }, onConfirm = { Repo.rejectPayment(p.uid); reject = null })
    }
}