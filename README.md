# Nottin — Work & Payment Tracker (Android)

Kotlin + Jetpack Compose · Firebase Auth/Firestore (free) · Render server · Brevo

## What's inside
- **Login / Signup** with Google → set 8+ char password (+ repeat) → **OTP sent to their Gmail**
- **Login with email + password** also works (email OTP is asked on every login)
- **₹249 one-time UPI payment** — user scans your QR, enters the transaction ID, you approve it in the in-app **Admin** screen
- **One device at a time** — newest login wins, the old phone is logged out automatically
- Clients (company/person) → works with **amount, received, pending, done/pending, optional due date**
- Add more work to the same client, add part-payments, overdue warnings, search & filters
- Works offline, syncs to cloud

## Setup (step by step)

### 1. Firebase project
1. Go to https://console.firebase.google.com → **Add project** → name it `Nottin`.
2. **Add app → Android**, package name: `com.nottin.app`.
3. Add your **SHA-1 and SHA-256** (in Android Studio: Gradle panel → `app > Tasks > android > signingReport`, or run `./gradlew signingReport`).
4. Download **google-services.json** and put it in the `app/` folder.
   *(The app will not build without this file.)*

### 2. Turn on login methods
Firebase Console → **Authentication → Sign-in method** → enable:
- **Google**
- **Email/Password**

Then **download google-services.json again** (Google sign-in adds the web client ID to it).

### 3. Firestore database (free Spark plan — no Blaze needed)
Firestore Database → **Create database** (region `asia-south1` Mumbai, production mode) → **Rules** tab → paste `firestore.rules` → **Publish**.

### 4. Free backend on Render (email OTP + payment check)
1. **Brevo** (free 300 emails/day): sign up at brevo.com → Senders → verify your Gmail → SMTP & API → create an **API key**.
2. **Firebase service account**: Project settings → Service accounts → **Generate new private key** (a .json file — keep it secret, never put it in the app).
3. Put the `server/` folder in a GitHub repo → render.com → New **Web Service** → connect the repo
   - Build command `npm install`, Start command `npm start`, Instance type **Free**
   - Environment variables: `FIREBASE_SERVICE_ACCOUNT` (paste whole JSON), `BREVO_API_KEY`, `SENDER_EMAIL`
4. Copy your Render URL into `SERVER_URL` in `app/.../data/Repo.kt`.

Free Render servers sleep after 15 min idle; the first request then takes ~30 s (the app wakes it on launch).

### 5. Your UPI + admin
In `data/Repo.kt` set `UPI_ID`, `UPI_NAME`, `ADMIN_EMAIL`. Put the same Gmail in `firestore.rules` (`isAdmin`) and publish the rules again.
Log in with that Gmail → shield icon on Home → approve payments after checking them in your bank app.

### 6. Run
Open the `Nottin` folder in Android Studio → let Gradle sync → Run ▶ on a phone with a Google account.

## Where things are
| File | What |
|---|---|
| `data/Repo.kt` | All Firebase code (auth, OTP, session, payment, data) |
| `ui/AppRoot.kt` | Screen flow + single-device logout |
| `ui/screens/` | Login, Signup, Password setup, Email OTP, Payment, Home, Client |
| `ui/components/Components.kt` | Purple theme pieces, logo |
| `server/index.js` | Render backend: email OTP (Brevo) + session |
| `ui/screens/PaymentScreen.kt` / `AdminScreen.kt` | UPI QR payment / approve payments |
| `firestore.rules` | Security (only paid owners can read/write data) |
