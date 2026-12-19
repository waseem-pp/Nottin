package com.nottin.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.AppUpdate
import com.nottin.app.data.AppUpdater
import com.nottin.app.data.Work
import com.nottin.app.ui.components.ErrorText
import com.nottin.app.ui.components.NField
import com.nottin.app.ui.friendly
import com.nottin.app.ui.money
import com.nottin.app.ui.plain
import com.nottin.app.ui.theme.NColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DueDatePicker(initial: Long?, onPick: (Long?) -> Unit, onDismiss: () -> Unit, clearText: String = "No date") {
    val state = rememberDatePickerState(initialSelectedDateMillis = initial)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onPick(state.selectedDateMillis) }) { Text("OK") } },
        dismissButton = { TextButton(onClick = { onPick(null) }) { Text(clearText) } },
    ) { DatePicker(state) }
}

/** Record money received for a work. */
@Composable
fun AddPaymentDialog(work: Work, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var value by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NColors.Surface,
        title = { Text("Add payment received", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${work.title} • Pending ${money(work.pending)}", color = NColors.Muted)
                NField(value, { value = it.filter { c -> c.isDigit() || c == '.' } }, "Amount received now", keyboardType = KeyboardType.Decimal, prefix = "₹ ")
                AssistChip(onClick = { value = work.pending.plain() }, label = { Text("Full pending ${money(work.pending)}") })
                err?.let { ErrorText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = value.toDoubleOrNull()
                when {
                    v == null || v <= 0 -> err = "Enter an amount"
                    v > work.pending + 0.001 -> err = "More than pending (${money(work.pending)})"
                    else -> onSave(v)
                }
            }) { Text("Save", color = NColors.Light) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = NColors.Muted) } },
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NColors.Surface,
        title = { Text(title, color = Color.White) },
        text = { Text(text, color = NColors.Muted) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = NColors.Red) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = NColors.Muted) } },
    )
}

/** Add / edit a client (name + optional phone). */
@Composable
fun ClientDialog(initialName: String = "", initialPhone: String = "", onDismiss: () -> Unit, onSave: (name: String, phone: String) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NColors.Surface,
        title = { Text(if (initialName.isBlank()) "New client" else "Edit client", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NField(name, { name = it }, "Company / person name")
                NField(phone, { v -> phone = v.filter { it.isDigit() || it == '+' }.take(13) }, "Phone (optional)", keyboardType = KeyboardType.Phone)
                err?.let { ErrorText(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isBlank()) err = "Enter a name" else onSave(name.trim(), phone.trim()) }) {
                Text("Save", color = NColors.Light)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = NColors.Muted) } },
    )
}

@Composable
fun PdfActionDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onPrint: () -> Unit,
    onShare: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NColors.Surface,
        title = { Text(title, color = Color.White) },
        text = { Text(subtitle, color = NColors.Muted) },
        confirmButton = {
            TextButton(onClick = { onDismiss(); onPrint() }) { Text("Print / Save PDF", color = NColors.Light) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDismiss) { Text("Cancel", color = NColors.Muted) }
                TextButton(onClick = { onDismiss(); onShare() }) { Text("Share PDF", color = NColors.Green) }
            }
        },
    )
}

@Composable
fun AppUpdateDialog(update: AppUpdate, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        containerColor = NColors.Surface,
        title = {
            Text(
                if (downloading) "Updating Nottin…" else "Update Available • v${update.versionName}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (downloading) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = NColors.Primary,
                        trackColor = NColors.Surface2,
                    )
                    Text("Updating… ${(progress * 100).toInt()}%", color = NColors.Light, fontSize = 13.sp)
                } else {
                    Text("A new version is ready to install.", color = NColors.Muted, fontSize = 13.sp)
                }
                err?.let { ErrorText(it) }
            }
        },
        confirmButton = {
            if (!downloading) {
                TextButton(
                    onClick = {
                        downloading = true
                        err = null
                        scope.launch {
                            try {
                                AppUpdater.downloadAndInstall(ctx, update.apkUrl, update.apkSize) { progress = it }
                                downloading = false
                                onDismiss()
                            } catch (e: Exception) {
                                downloading = false
                                err = friendly(e)
                            }
                        }
                    },
                ) { Text("Update Now", color = NColors.Light) }
            }
        },
        dismissButton = {
            if (!downloading) {
                TextButton(onClick = onDismiss) { Text("Later", color = NColors.Muted) }
            }
        },
    )
}