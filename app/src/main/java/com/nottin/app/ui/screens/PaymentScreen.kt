package com.nottin.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.nottin.app.data.Repo
import com.nottin.app.ui.components.*
import com.nottin.app.ui.theme.NColors

/** Makes a QR code image from the UPI payment link. */
fun qrBitmap(text: String, size: Int = 600): Bitmap {
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val px = IntArray(size * size) { i -> if (m[i % size, i / size]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt() }
    return Bitmap.createBitmap(px, size, size, Bitmap.Config.ARGB_8888)
}

@Composable
fun PaymentScreen(onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var status by remember { mutableStateOf<String?>(null) }
    var savedUtr by remember { mutableStateOf<String?>(null) }
    var resubmit by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val reg = Repo.listenMyPayment { s, u -> status = s; savedUtr = u }
        onDispose { reg.remove() }
    }
    var utr by rememberSaveable { mutableStateOf("") }
    val (st, act) = rememberAction()
    var copied by remember { mutableStateOf(false) }
    val qr = remember { qrBitmap(Repo.upiLink()).asImageBitmap() }

    GlowBackground {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NottinLogo(80.dp)
            Spacer(Modifier.height(12.dp))
            Text("Unlock Nottin", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Pay ₹${Repo.PRICE} once by UPI. Use forever.", color = NColors.Muted)
            Spacer(Modifier.height(24.dp))

            if (status == "pending" && !resubmit) {
                // ---------- Waiting for approval ----------
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HourglassTop, null, tint = NColors.Amber)
                        Spacer(Modifier.width(10.dp))
                        Text("Waiting for approval", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Transaction ID: ${savedUtr ?: ""}", color = NColors.Light)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "We're checking your payment. The app unlocks automatically once it's approved — you can close it and come back later.",
                        color = NColors.Muted, fontSize = 13.sp,
                    )
                }
                TextButton(onClick = { resubmit = true }) { Text("Entered a wrong ID? Submit again", color = NColors.Light) }
            } else {
                if (status == "rejected") {
                    GlassCard {
                        Text("Payment not found", color = NColors.Red, fontWeight = FontWeight.SemiBold)
                        Text("We couldn't find ₹${Repo.PRICE} with ID ${savedUtr ?: ""}. Check the ID in your UPI app and submit again.",
                            color = NColors.Muted, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(16.dp))
                }
                // ---------- Step 1: pay ----------
                GlassCard {
                    Text("Step 1 • Pay ₹${Repo.PRICE}", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier.align(Alignment.CenterHorizontally).size(210.dp).clip(RoundedCornerShape(16.dp))
                            .background(Color.White).padding(10.dp)
                    ) { Image(qr, "UPI QR code", Modifier.fillMaxSize()) }
                    Spacer(Modifier.height(8.dp))
                    Text("Scan with GPay, PhonePe or Paytm", color = NColors.Muted, fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("UPI ID", color = NColors.Muted, fontSize = 11.sp)
                            Text(Repo.UPI_ID, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = { clipboard.setText(AnnotatedString(Repo.UPI_ID)); copied = true }) {
                            Icon(Icons.Default.ContentCopy, null, tint = NColors.Light, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (copied) "Copied" else "Copy", color = NColors.Light)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton("Pay with UPI app", onClick = {
                        try {
                            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, Uri.parse(Repo.upiLink())), "Pay with"))
                        } catch (e: ActivityNotFoundException) {
                            st.error = "No UPI app found. Scan the QR from another phone."
                        }
                    })
                }
                Spacer(Modifier.height(16.dp))
                // ---------- Step 2: submit UTR ----------
                GlassCard {
                    Text("Step 2 • Enter the transaction ID", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("After paying, copy the 12-digit UPI transaction ID (UTR / Ref no.) from your UPI app.",
                        color = NColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                    NField(utr, { v -> utr = v.filter { it.isDigit() }.take(12) }, "12-digit transaction ID", keyboardType = KeyboardType.Number)
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Submit for approval", loading = st.busy, enabled = utr.length == 12, onClick = {
                        act { Repo.submitPaymentRef(utr); resubmit = false }
                    })
                }
            }
            st.error?.let { ErrorText(it) }
            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onLogout) { Text("Log out", color = NColors.Muted) }
        }
    }
}
