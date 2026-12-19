package com.nottin.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.nottin.app.data.Repo
import com.nottin.app.ui.components.popNavTransition
import com.nottin.app.ui.screens.*
import com.nottin.app.ui.theme.NColors
import kotlinx.coroutines.launch

sealed interface Route {
    data object Loading : Route
    data object Login : Route
    data object Signup : Route
    data object Setup : Route
    data object Otp : Route
    data object Payment : Route
    data object Home : Route
}

/**
 * Flow:  Login/Signup (Google) -> Setup (password, first time) -> Email OTP
 *        -> server claims single-device session -> Payment (₹249 once) -> Home
 */
@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    val activity = ctx as Activity
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var route by remember { mutableStateOf<Route>(Route.Loading) }
    var signedIn by remember { mutableStateOf(false) }

    fun toast(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    fun logout(message: String? = null) {
        Repo.signOut(ctx)
        signedIn = false
        route = Route.Login
        message?.let { toast(it) }
    }

    /** After Google / email login decide what's still missing. */
    fun afterAuth() {
        route = if (Repo.needsPassword()) Route.Setup else Route.Otp
    }

    LaunchedEffect(Unit) { launch { Repo.wakeServer() } }

    LaunchedEffect(Unit) {
        if (Repo.user != null && Repo.localSession(ctx) != null) signedIn = true
        else { Repo.signOut(ctx); route = Route.Login }
    }

    // Watches the user document: kicks this device out if a newer login happened,
    // and switches between Payment / Home based on the "paid" flag.
    if (signedIn) {
        DisposableEffect(Unit) {
            val reg = Repo.listenUser { active, paid, fromServer ->
                if (fromServer && active != null && active != Repo.localSession(ctx)) {
                    logout("Your account was opened on another device, so you were logged out here.")
                    return@listenUser
                }
                if (!paid && !Repo.isAdmin()) route = Route.Payment
                else if (route == Route.Loading || route == Route.Payment) route = Route.Home
            }
            // Extra admins (from the "admins" collection) skip the payment screen
            val adminReg = Repo.listenAdminStatus { isAdmin ->
                if (isAdmin && route == Route.Payment) route = Route.Home
            }
            onDispose { reg.remove(); adminReg.remove() }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = NColors.Bg,
        contentWindowInsets = WindowInsets(0),
    ) { pad ->
        Box(Modifier.padding(pad)) {
            AnimatedContent(
                targetState = route,
                transitionSpec = popNavTransition(),
                label = "rootNav",
            ) { r ->
                when (r) {
                    Route.Loading -> LoadingScreen()

                    Route.Login -> LoginScreen(
                        onGoogle = { Repo.signInWithGoogle(activity); afterAuth() },
                        onEmail = { e, p -> Repo.signInWithEmail(e, p); afterAuth() },
                        onForgot = { Repo.resetPassword(it); toast("Password reset link sent to $it") },
                        toSignup = { route = Route.Signup },
                    )

                    Route.Signup -> {
                        BackHandler { route = Route.Login }
                        SignupScreen(
                            onGoogle = { Repo.signInWithGoogle(activity); afterAuth() },
                            toLogin = { route = Route.Login },
                        )
                    }

                    Route.Setup -> {
                        BackHandler { logout() }
                        SetupScreen(
                            email = Repo.user?.email ?: "",
                            onDone = { pw -> Repo.linkPassword(pw); route = Route.Otp },
                            onBack = { logout() },
                        )
                    }

                    Route.Otp -> {
                        BackHandler { logout() }
                        OtpScreen(
                            email = Repo.user?.email ?: "",
                            onVerified = { code ->
                                Repo.verifyEmailOtp(ctx, code)   // newest device wins
                                route = Route.Loading
                                signedIn = true
                            },
                            onBack = { logout() },
                        )
                    }

                    Route.Payment -> PaymentScreen(onLogout = { logout() })

                    Route.Home -> MainShell(onLogout = { logout() })
                }
            }
        }
    }
}