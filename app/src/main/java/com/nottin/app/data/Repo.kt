package com.nottin.app.data

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.nottin.app.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * All Firebase work lives here:
 *  - Google sign-in, password, email OTP
 *  - single-device session
 *  - email OTP (via our free Render server)
 *  - ₹99 UPI payment, approved by admin
 *  - clients & works (Firestore)
 */
object Repo {
    // ⚠️ CHANGE THESE 4 VALUES ⚠️
    /** Your Render URL (no slash at the end). */
    const val SERVER_URL = "https://nottin-server.onrender.com"
    /** Your UPI ID (from GPay / PhonePe / Paytm → profile). */
    const val UPI_ID = "nottin@ptyes"
    /** Name shown to the payer. */
    const val UPI_NAME = "Nottin"
    /** Your Gmail. Only this account sees the Admin screen and can approve payments. Also change it in firestore.rules. */
    const val ADMIN_EMAIL = "mohdwaseemofficial123@gmail.com"
    /** Support email shown in Help & Support. */
    const val SUPPORT_EMAIL = "nottin.support@gmail.com"
    /** Your WhatsApp support number with country code (+91 followed by 10 digits). */
    const val SUPPORT_WHATSAPP = "+91 8606253940"
    /** Founder name displayed in About Us (change to your name). */
    const val FOUNDER_NAME = "Waseem and Dilshad"
    /** GitHub repository ("username/repo") used for automatic APK updates on push. */
    const val GITHUB_REPO = "waseem-pp/Nottin"
    const val PRICE = 99

    private val auth get() = Firebase.auth
    private val db get() = Firebase.firestore

    /** Calls our Render server with the user's Firebase login token. */
    private suspend fun api(path: String, body: Map<String, Any?> = emptyMap()): JSONObject {
        val token = user!!.getIdToken(false).await().token
        return withContext(Dispatchers.IO) {
            val conn = (URL("$SERVER_URL/api/$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 60_000   // free server may need ~30 s to wake up
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
            }
            conn.outputStream.use { it.write(JSONObject(body).toString().toByteArray()) }
            val ok = conn.responseCode in 200..299
            val text = (if (ok) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() } ?: "{}"
            val json = runCatching { JSONObject(text) }.getOrDefault(JSONObject())
            if (!ok) throw Exception(json.optString("error", "Server error (${conn.responseCode})"))
            json
        }
    }

    /** Wakes up the free server early so OTP/payment feel faster. */
    suspend fun wakeServer() = withContext(Dispatchers.IO) {
        runCatching {
            (URL("$SERVER_URL/health").openConnection() as HttpURLConnection).apply {
                connectTimeout = 60_000; readTimeout = 60_000
            }.responseCode
        }
    }

    val user: FirebaseUser? get() = auth.currentUser

    private fun userRef() = db.collection("users").document(user!!.uid)
    private fun clientsRef() = userRef().collection("clients")

    // ---------------- AUTH ----------------

    suspend fun signInWithGoogle(activity: Activity) {
        val cm = CredentialManager.create(activity)
        val clientId = activity.getString(R.string.default_web_client_id)
        val result = try {
            val explicitOption = GetSignInWithGoogleOption.Builder(clientId).build()
            cm.getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(explicitOption).build())
        } catch (_: NoCredentialException) {
            val fallbackOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .setServerClientId(clientId)
                .build()
            cm.getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build())
        }
        val cred = result.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
            auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        } else error("Google sign-in failed. Please try again.")
    }

    suspend fun signInWithEmail(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun resetPassword(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    fun needsPassword(): Boolean = user?.providerData?.none { it.providerId == EmailAuthProvider.PROVIDER_ID } ?: true
    /** Adds the 8+ character password to the Google account (so email+password login also works). */
    suspend fun linkPassword(password: String) {
        val u = user!!
        if (!needsPassword()) return
        u.linkWithCredential(EmailAuthProvider.getCredential(u.email!!, password)).await()
    }

    // ---------------- EMAIL OTP (sent to Gmail by the Cloud Function) ----------------

    suspend fun sendEmailOtp() {
        api("sendEmailOtp")
    }

    // ---------------- SINGLE DEVICE SESSION ----------------

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("nottin", Context.MODE_PRIVATE)
    fun localSession(ctx: Context): String? = prefs(ctx).getString("session", null)

    /**
     * Checks the OTP on the server. If correct, the server saves this device's new session id
     * (newest login wins: other devices see it changed and log out).
     */
    suspend fun verifyEmailOtp(ctx: Context, code: String) {
        val id = UUID.randomUUID().toString()
        api("verifyEmailOtp", mapOf("code" to code, "sessionId" to id, "device" to "${Build.MANUFACTURER} ${Build.MODEL}"))
        prefs(ctx).edit().putString("session", id).apply()
    }

    /** fromServer = false means it's an old copy from the phone's cache (don't trust it for the session check). */
    fun listenUser(onChange: (activeSession: String?, paid: Boolean, fromServer: Boolean) -> Unit): ListenerRegistration =
        userRef().addSnapshotListener(com.google.firebase.firestore.MetadataChanges.INCLUDE) { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            onChange(snap.getString("activeSession"), snap.getBoolean("paid") == true, !snap.metadata.isFromCache)
        }

    fun signOut(ctx: Context) {
        extraAdmin = false
        WorkReminderScheduler.cancel(ctx)
        prefs(ctx).edit().remove("session").apply()
        auth.signOut()
    }

    // ---------------- PAYMENT (₹99 via UPI, approved by admin) ----------------

    // ---------------- ADMINS ----------------
    // Main admin = ADMIN_EMAIL. Extra admins = documents in the "admins" collection (document id = their Gmail).

    /** true when the logged-in user is in the "admins" collection (kept live by listenAdminStatus). */
    var extraAdmin by mutableStateOf(false)
        private set

    val OWNER_EMAILS = listOf(ADMIN_EMAIL, "firozfiroz75711@gmail.com")
    fun isSuperAdmin(): Boolean = OWNER_EMAILS.any { user?.email.equals(it, ignoreCase = true) }
    fun isAdmin(): Boolean = isSuperAdmin() || extraAdmin

    fun listenAdminStatus(onChange: (Boolean) -> Unit): ListenerRegistration {
        val email = user?.email?.lowercase()?.ifBlank { null } ?: "none"
        return db.collection("admins").document(email).addSnapshotListener { snap, err ->
            val v = err == null && snap?.exists() == true
            extraAdmin = v
            onChange(v)
        }
    }

    /** All extra admins: (email, addedAt). Owner only. */
    fun listenAdmins(onChange: (List<Pair<String, Long>>) -> Unit): ListenerRegistration =
        db.collection("admins").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            onChange(snap.documents.map { it.id to (it.getLong("addedAt") ?: 0L) }.sortedBy { it.second })
        }

    fun addAdmin(email: String) {
        val e = email.trim().lowercase()
        db.collection("admins").document(e).set(
            mapOf("email" to e, "addedAt" to System.currentTimeMillis(), "addedBy" to (user?.email ?: ""))
        )
    }

    fun removeAdmin(email: String) { db.collection("admins").document(email).delete() }

    fun upiLink(): String =
        "upi://pay?pa=$UPI_ID&pn=${android.net.Uri.encode(UPI_NAME)}&am=$PRICE.00&cu=INR&tn=${android.net.Uri.encode("Nottin lifetime access")}"

    /** User submits the UPI transaction ID (UTR) after paying. */
    suspend fun submitPaymentRef(utr: String) {
        userRef().set(
            mapOf("paymentUtr" to utr, "paymentStatus" to "pending", "paymentSubmittedAt" to System.currentTimeMillis()),
            SetOptions.merge(),
        ).await()
    }

    fun listenMyPayment(onChange: (status: String?, utr: String?) -> Unit): ListenerRegistration =
        userRef().addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            onChange(snap.getString("paymentStatus"), snap.getString("paymentUtr"))
        }

    // --- Admin only ---
    fun listenPendingPayments(onChange: (List<PendingPayment>) -> Unit): ListenerRegistration =
        db.collection("users").whereEqualTo("paymentStatus", "pending").addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            onChange(snap.documents.map {
                PendingPayment(
                    uid = it.id,
                    name = it.getString("name") ?: "",
                    email = it.getString("email") ?: "",
                    utr = it.getString("paymentUtr") ?: "",
                    submittedAt = it.getLong("paymentSubmittedAt") ?: 0L,
                )
            }.sortedBy { it.submittedAt })
        }

    fun approvePayment(uid: String) {
        db.collection("users").document(uid).update(
            mapOf("paid" to true, "paymentStatus" to "approved", "paidAt" to FieldValue.serverTimestamp())
        )
    }

    fun rejectPayment(uid: String) {
        db.collection("users").document(uid).update("paymentStatus", "rejected")
    }

    // ---------------- CLIENTS, WORKS, EXPENSES ----------------
    // Writes are not awaited, so the app also works offline (Firestore syncs later).

    private fun col(name: String) = userRef().collection(name)
    fun newId(): String = db.collection("ids").document().id

    private fun <T> listen(
        name: String, map: (DocumentSnapshot) -> T,
        onChange: (List<T>) -> Unit, onError: (String) -> Unit,
    ): ListenerRegistration = col(name).addSnapshotListener { snap, err ->
        if (err != null) { onError(err.message ?: "Couldn't load your data"); return@addSnapshotListener }
        if (snap != null) onChange(snap.documents.map(map))
    }

    fun listenClients(onChange: (List<Client>) -> Unit, onError: (String) -> Unit) =
        listen("clients", ::toClient, { onChange(it.sortedBy { c -> c.name.lowercase() }) }, onError)

    fun listenWorks(onChange: (List<Work>) -> Unit, onError: (String) -> Unit) =
        listen("works", ::toWork, { onChange(it.sortedByDescending { w -> w.createdAt }) }, onError)

    fun listenExpenses(onChange: (List<Expense>) -> Unit, onError: (String) -> Unit) =
        listen("expenses", ::toExpense, { onChange(it.sortedByDescending { e -> e.date }) }, onError)

    fun saveClient(c: Client) {
        col("clients").document(c.id).set(mapOf("name" to c.name.trim(), "phone" to c.phone.trim(), "createdAt" to c.createdAt))
    }

    /** Deletes the client and all their works. */
    fun deleteClient(id: String) {
        col("clients").document(id).delete()
        col("works").whereEqualTo("clientId", id).get().addOnSuccessListener { q ->
            q.documents.forEach { it.reference.delete() }
        }
    }

    fun saveWork(w: Work) { col("works").document(w.id).set(w.toMap()) }
    fun deleteWork(id: String) { col("works").document(id).delete() }

    fun saveExpense(e: Expense) {
        col("expenses").document(e.id).set(
            mapOf("category" to e.category, "amount" to e.amount, "description" to e.description.trim(), "date" to e.date)
        )
    }
    fun deleteExpense(id: String) { col("expenses").document(id).delete() }

    // ---------------- NOTIFICATIONS (admin announcements) ----------------

    fun listenNotices(onChange: (List<Notice>) -> Unit): ListenerRegistration =
        db.collection("notifications").orderBy("createdAt", Query.Direction.DESCENDING).limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                onChange(snap.documents.map {
                    Notice(
                        id = it.id,
                        title = it.getString("title") ?: "",
                        body = it.getString("body") ?: "",
                        type = it.getString("type") ?: "general",
                        createdAt = it.getLong("createdAt") ?: 0L,
                    )
                })
            }

    fun postNotice(title: String, body: String, type: String) {
        db.collection("notifications").add(
            mapOf("title" to title.trim(), "body" to body.trim(), "type" to type, "createdAt" to System.currentTimeMillis())
        )
    }

    fun deleteNotice(id: String) { db.collection("notifications").document(id).delete() }

    // ---------------- parsing ----------------

    private fun num(v: Any?): Double = (v as? Number)?.toDouble() ?: 0.0

    private fun toClient(d: DocumentSnapshot) = Client(
        id = d.id,
        name = d.getString("name") ?: "",
        phone = d.getString("phone") ?: "",
        createdAt = d.getLong("createdAt") ?: 0L,
    )

    private fun toWork(d: DocumentSnapshot) = Work(
        id = d.id,
        clientId = d.getString("clientId") ?: "",
        clientName = d.getString("clientName") ?: "",
        title = d.getString("title") ?: "Work",
        category = d.getString("category") ?: "Other",
        amount = num(d.get("amount")),
        payments = (d.get("payments") as? List<*>)?.mapNotNull { p ->
            val m = p as? Map<*, *> ?: return@mapNotNull null
            Payment(num(m["amount"]), (m["at"] as? Number)?.toLong() ?: 0L)
        } ?: emptyList(),
        finished = d.getBoolean("finished") ?: false,
        description = d.getString("description") ?: "",
        dueDate = d.getLong("dueDate"),
        createdAt = d.getLong("createdAt") ?: d.getLong("created_at") ?: 0L,
        completedAt = (d.getLong("completedAt") ?: d.getLong("completed_at"))?.takeIf { it > 0L },
    )

    private fun toExpense(d: DocumentSnapshot) = Expense(
        id = d.id,
        category = d.getString("category") ?: "Other",
        amount = num(d.get("amount")),
        description = d.getString("description") ?: "",
        date = d.getLong("date") ?: 0L,
    )
}