// Nottin backend (free on Render): email OTP via Brevo + single-device session.
// The app can never set its own session — only this server can (see firestore.rules).
const express = require("express");
const admin = require("firebase-admin");
const crypto = require("crypto");

// ---- Settings (Render → Environment) ----
const {
  FIREBASE_SERVICE_ACCOUNT,  // whole service-account JSON pasted as one value
  BREVO_API_KEY,             // from brevo.com → SMTP & API → API keys
  SENDER_EMAIL,              // your Gmail, verified as a sender in Brevo
  PORT = 3000,
} = process.env;

admin.initializeApp({ credential: admin.credential.cert(JSON.parse(FIREBASE_SERVICE_ACCOUNT)) });
const db = admin.firestore();

const OTP_TTL_MS = 10 * 60 * 1000;      // code valid 10 minutes
const RESEND_GAP_MS = 30 * 1000;        // 30 s between emails
const MAX_TRIES = 5;

class HttpError extends Error { constructor(status, msg) { super(msg); this.status = status; } }
const hash = (code, uid) => crypto.createHash("sha256").update(`${uid}:${code}`).digest("hex");

const app = express();

// Lets the iOS web app call this server from the browser (the Android app doesn't need this).
// Safe for any site: every /api call still needs the user's own Firebase login token.
app.use((req, res, next) => {
  res.set({
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type, Authorization",
    "Access-Control-Max-Age": "86400",
  });
  if (req.method === "OPTIONS") return res.sendStatus(204);
  next();
});

app.use(express.json());

app.get("/", (_req, res) => res.send("Nottin server is running"));
app.get("/health", (_req, res) => res.json({ ok: true }));

// Every /api call must carry the Firebase login token: "Authorization: Bearer <idToken>"
app.use("/api", async (req, _res, next) => {
  try {
    const token = (req.headers.authorization || "").replace("Bearer ", "");
    if (!token) throw new HttpError(401, "Please log in first.");
    req.user = await admin.auth().verifyIdToken(token);
    next();
  } catch (e) {
    next(e.status ? e : new HttpError(401, "Login expired. Please log in again."));
  }
});

const route = (fn) => (req, res, next) => fn(req, res).then((data) => res.json(data)).catch(next);

// ---------- EMAIL OTP ----------
app.post("/api/sendEmailOtp", route(async (req) => {
  const { uid, email } = req.user;
  if (!email) throw new HttpError(400, "No email on this account.");
  const ref = db.doc(`otps/${uid}`);
  const prev = await ref.get();
  if (prev.exists && Date.now() - prev.get("sentAt") < RESEND_GAP_MS) {
    throw new HttpError(429, "Please wait 30 seconds before asking for a new code.");
  }
  const code = String(crypto.randomInt(0, 1000000)).padStart(6, "0");
  await ref.set({ hash: hash(code, uid), sentAt: Date.now(), expiresAt: Date.now() + OTP_TTL_MS, tries: 0 });

  const r = await fetch("https://api.brevo.com/v3/smtp/email", {
    method: "POST",
    headers: { "api-key": BREVO_API_KEY, "content-type": "application/json", accept: "application/json" },
    body: JSON.stringify({
      sender: { name: "Nottin", email: SENDER_EMAIL },
      to: [{ email }],
      subject: `${code} is your Nottin code`,
      textContent: `Your Nottin verification code is ${code}. It expires in 10 minutes.`,
      htmlContent: `<div style="font-family:Arial,sans-serif;background:#07040F;color:#fff;padding:32px;border-radius:16px;max-width:420px">
        <h2 style="margin:0 0 8px;color:#C4B5FD">Nottin</h2>
        <p style="color:#9C93B5;margin:0 0 24px">Your verification code</p>
        <div style="font-size:36px;letter-spacing:10px;font-weight:bold;background:#1D1136;border:1px solid #7C3AED;border-radius:12px;padding:16px;text-align:center">${code}</div>
        <p style="color:#9C93B5;font-size:13px;margin-top:24px">Expires in 10 minutes. If this wasn't you, ignore this email.</p>
      </div>`,
    }),
  });
  if (!r.ok) {
    console.error("Brevo error", r.status, await r.text());
    throw new HttpError(502, "Couldn't send the email. Try again.");
  }
  return { sent: true };
}));

app.post("/api/verifyEmailOtp", route(async (req) => {
  const { uid, email, name } = req.user;
  const { code, sessionId, device } = req.body || {};
  if (!code || !sessionId) throw new HttpError(400, "Enter the code.");

  const ref = db.doc(`otps/${uid}`);
  const snap = await ref.get();
  if (!snap.exists) throw new HttpError(404, "Please request a new code.");
  const d = snap.data();
  if (Date.now() > d.expiresAt) throw new HttpError(410, "Code expired. Tap Resend.");
  if (d.tries >= MAX_TRIES) throw new HttpError(429, "Too many wrong tries. Tap Resend.");
  if (hash(String(code), uid) !== d.hash) {
    await ref.update({ tries: d.tries + 1 });
    throw new HttpError(403, "Wrong code. Please try again.");
  }
  await ref.delete();

  // Newest login wins: save this device's session. Older devices see the change and log out.
  await db.doc(`users/${uid}`).set({
    activeSession: sessionId,
    sessionAt: admin.firestore.FieldValue.serverTimestamp(),
    device: device || "", email: email || "", name: name || "",
  }, { merge: true });
  return { verified: true };
}));

app.use((err, _req, res, _next) => {
  if (!err.status) console.error(err);
  res.status(err.status || 500).json({ error: err.status ? err.message : "Server error. Try again." });
});

app.listen(PORT, () => console.log(`Nottin server on ${PORT}`));
