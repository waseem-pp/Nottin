package com.nottin.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nottin.app.data.Repo
import com.nottin.app.ui.components.*
import com.nottin.app.ui.friendly
import com.nottin.app.ui.theme.NColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Small helper: run a suspend action with loading + error state. */
class ActionState {
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
}

@Composable
fun rememberAction(): Pair<ActionState, (suspend () -> Unit) -> Unit> {
    val state = remember { ActionState() }
    val scope = rememberCoroutineScope()
    val run: (suspend () -> Unit) -> Unit = { block ->
        scope.launch {
            state.busy = true; state.error = null
            try { block() } catch (e: Exception) { state.error = friendly(e) } finally { state.busy = false }
        }
    }
    return state to run
}

@Composable
private fun AuthColumn(content: @Composable ColumnScope.() -> Unit) {
    GlowBackground {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@Composable
private fun Title(title: String, sub: String) {
    Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(6.dp))
    Text(sub, color = NColors.Muted, fontSize = 14.sp, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun OrDivider() {
    Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = NColors.Stroke)
        Text("  or  ", color = NColors.Muted, fontSize = 12.sp)
        HorizontalDivider(Modifier.weight(1f), color = NColors.Stroke)
    }
}

@Composable
private fun SwitchLink(text: String, link: String, onClick: () -> Unit) {
    Row(Modifier.padding(top = 24.dp)) {
        Text(text, color = NColors.Muted)
        Text(link, color = NColors.Light, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onClick))
    }
}

// ------------------------------------------------------------ LOGIN

@Composable
fun LoginScreen(
    onGoogle: suspend () -> Unit,
    onEmail: suspend (String, String) -> Unit,
    onForgot: suspend (String) -> Unit,
    toSignup: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var pw by rememberSaveable { mutableStateOf("") }
    val (st, act) = rememberAction()

    AuthColumn {
        Spacer(Modifier.height(40.dp))
        BrandHeader()
        Spacer(Modifier.height(48.dp))
        Title("Welcome back", "Log in to manage your work & payments")

        GoogleButton("Continue with Google", onClick = { act(onGoogle) }, enabled = !st.busy)
        OrDivider()
        NField(email, { email = it }, "Email", keyboardType = KeyboardType.Email, leading = Icons.Default.Email)
        Spacer(Modifier.height(12.dp))
        NField(pw, { pw = it }, "Password", isPassword = true, leading = Icons.Default.Lock)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            TextButton(onClick = {
                if (!email.contains("@")) st.error = "Enter your email first" else act { onForgot(email.trim()) }
            }) { Text("Forgot password?", color = NColors.Light) }
        }
        PrimaryButton("Log in", loading = st.busy, onClick = {
            when {
                !email.contains("@") -> st.error = "Enter a valid email"
                pw.length < 8 -> st.error = "Password must be at least 8 characters"
                else -> act { onEmail(email.trim(), pw) }
            }
        })
        st.error?.let { ErrorText(it) }
        SwitchLink("New to Nottin? ", "Create account", toSignup)
        Spacer(Modifier.height(24.dp))
    }
}

// ------------------------------------------------------------ SIGNUP

@Composable
fun SignupScreen(onGoogle: suspend () -> Unit, toLogin: () -> Unit) {
    val (st, act) = rememberAction()
    AuthColumn {
        Spacer(Modifier.height(40.dp))
        BrandHeader()
        Spacer(Modifier.height(48.dp))
        Title("Create your account", "Never lose track of a payment again")

        GlassCard {
            val steps = listOf(
                "Sign up with your Google account",
                "Set a password (8+ characters)",
                "Verify with an OTP sent to your Gmail",
                "Pay ₹${Repo.PRICE} once by UPI — lifetime access",
            )
            steps.forEachIndexed { i, s ->
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape).background(NColors.Primary.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) { Text("${i + 1}", color = NColors.Light, fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(12.dp))
                    Text(s, color = Color.White, fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        GoogleButton("Sign up with Google", onClick = { act(onGoogle) }, enabled = !st.busy)
        if (st.busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 12.dp), color = NColors.Primary)
        st.error?.let { ErrorText(it) }
        SwitchLink("Already have an account? ", "Log in", toLogin)
    }
}

// ------------------------------------------------------------ SETUP (password)

@Composable
fun SetupScreen(email: String, onDone: suspend (password: String) -> Unit, onBack: () -> Unit) {
    var pw by rememberSaveable { mutableStateOf("") }
    var pw2 by rememberSaveable { mutableStateOf("") }
    val (st, act) = rememberAction()

    AuthColumn {
        Row(Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
        }
        NottinLogo(72.dp)
        Spacer(Modifier.height(24.dp))
        Title("Create a password", email)

        NField(pw, { pw = it }, "Password (min 8 characters)", isPassword = true, leading = Icons.Default.Lock)
        Spacer(Modifier.height(12.dp))
        NField(pw2, { pw2 = it }, "Repeat password", isPassword = true, leading = Icons.Default.Lock)
        val ok = pw.length >= 8
        Text(
            (if (ok) "✓ " else "• ") + "At least 8 characters" +
                    if (pw2.isNotEmpty()) (if (pw == pw2) "   ✓ Passwords match" else "   ✗ Passwords don't match") else "",
            color = if (ok && (pw2.isEmpty() || pw == pw2)) NColors.Green else NColors.Muted,
            fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Continue", loading = st.busy, onClick = {
            when {
                pw.length < 8 -> st.error = "Password must be at least 8 characters"
                pw != pw2 -> st.error = "Passwords don't match"
                else -> act { onDone(pw) }
            }
        })
        st.error?.let { ErrorText(it) }
    }
}

// ------------------------------------------------------------ EMAIL OTP

@Composable
fun OtpScreen(email: String, onVerified: suspend (code: String) -> Unit, onBack: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var seconds by remember { mutableIntStateOf(0) }
    var sent by remember { mutableStateOf(false) }
    val (st, act) = rememberAction()

    fun send() = act { Repo.sendEmailOtp(); sent = true; seconds = 30 }

    LaunchedEffect(Unit) { send() }
    LaunchedEffect(seconds) { if (seconds > 0) { delay(1000); seconds-- } }

    AuthColumn {
        Row(Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
        }
        Box(
            Modifier.size(80.dp).clip(CircleShape).background(NColors.Primary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Default.MarkEmailRead, null, tint = NColors.Light, modifier = Modifier.size(36.dp)) }
        Spacer(Modifier.height(24.dp))
        Title("Check your Gmail", "We sent a 6-digit code to $email (check Spam too)")

        NField(code, { v -> code = v.filter { it.isDigit() }.take(6) }, "6-digit OTP", keyboardType = KeyboardType.NumberPassword)
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            "Verify", loading = st.busy, enabled = code.length == 6 && sent,
            onClick = { act { onVerified(code) } },
        )
        st.error?.let { ErrorText(it) }
        Spacer(Modifier.height(16.dp))
        if (seconds > 0) {
            Text("Resend code in ${seconds}s", color = NColors.Muted, textAlign = TextAlign.Center)
        } else if (!st.busy) {
            TextButton(onClick = { send() }) { Text("Resend code", color = NColors.Light) }
        }
    }
}

@Composable
fun LoadingScreen() {
    GlowBackground {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            NottinLogo(110.dp)
            Spacer(Modifier.height(28.dp))
            LinearProgressIndicator(
                modifier = Modifier.width(160.dp).height(4.dp).clip(CircleShape),
                color = NColors.Primary,
                trackColor = NColors.Surface2,
            )
        }
    }
}