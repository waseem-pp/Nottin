package com.nottin.app.ui

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val inr = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
    minimumFractionDigits = 0
    maximumFractionDigits = 2
}

fun money(v: Double): String = inr.format(v)
fun fmtDate(millis: Long): String = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(millis))
fun fmtDay(millis: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(millis))
fun fmtDateTime(millis: Long): String = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(millis))
fun fmtPattern(millis: Long, pattern: String): String = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))

/** ₹48K / ₹1.2L style for small spaces. */
fun moneyShort(v: Double): String = when {
    v >= 1_00_000 -> "₹" + String.format(Locale.US, "%.1f", v / 1_00_000).removeSuffix(".0") + "L"
    v >= 1_000 -> "₹" + String.format(Locale.US, "%.1f", v / 1_000).removeSuffix(".0") + "K"
    else -> money(v)
}

/** Hides money on Home when "Hide amounts" is on (Appearance). */
fun shown(v: Double): String = if (com.nottin.app.data.Prefs.hideAmounts) "₹ ••••" else money(v)

fun greeting(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good Morning"
    in 12..16 -> "Good Afternoon"
    else -> "Good Evening"
}

/** "12000.0" -> "12000" for text fields. */
fun Double.plain(): String = if (this == 0.0) "" else if (this % 1.0 == 0.0) toLong().toString() else toString()

fun friendly(e: Throwable): String = when (e) {
    is GetCredentialCancellationException -> "Sign-in cancelled"
    is NoCredentialException -> "No Google account found on this phone. Add one in Settings."
    is FirebaseAuthUserCollisionException -> "This email is already used by another account."
    is FirebaseAuthInvalidCredentialsException -> "Wrong code or password. Please check and try again."
    is FirebaseTooManyRequestsException -> "Too many attempts. Please wait a little and try again."
    is FirebaseNetworkException -> "No internet connection."
    is java.net.SocketTimeoutException -> "Server is waking up. Please try again in a few seconds."
    is java.net.UnknownHostException -> "No internet connection."
    else -> e.localizedMessage ?: "Something went wrong"
}