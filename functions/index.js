// Nottin backend: email OTP (sent from Gmail), single-device session, ₹249 Razorpay payment.
// The app can never mark itself as "paid" — only this code can (see firestore.rules).
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const admin = require("firebase-admin");
const Razorpay = require("razorpay");
const crypto = require("crypto");
const nodemailer = require("nodemailer");

admin.initializeApp();
const RAZORPAY_KEY_ID = defineSecret("RAZORPAY_KEY_ID");
const RAZORPAY_KEY_SECRET = defineSecret("RAZORPAY_KEY_SECRET");
const PRICE_PAISE = 24900; // ₹249
const GMAIL_USER = defineSecret("GMAIL_USER");                 // e.g. nottin.app@gmail.com
const GMAIL_APP_PASSWORD = defineSecret("GMAIL_APP_PASSWORD"); // 16-char Google App Password
const OTP_TTL_MS = 10 * 60 * 1000;   // code valid for 10 minutes
const RESEND_GAP_MS = 30 * 1000;     // 30 s between emails
const MAX_TRIES = 5;

const hash = (code, uid) => crypto.createHash("sha256").update(`${uid}:${code}`).digest("hex");

// ---------- EMAIL OTP ----------
exports.sendEmailOtp = onCall(
  { region: "asia-south1", secrets: [GMAIL_USER, GMAIL_APP_PASSWORD] },
  async (req) => {
    if (!req.auth || !req.auth.token.email) throw new HttpsError("unauthenticated", "Please log in first.");
    const uid = req.auth.uid;
    const email = req.auth.token.email;
    const ref = admin.firestore().doc(`otps/${uid}`); // not readable by the app (see firestore.rules)
    const prev = await ref.get();
    if (prev.exists && Date.now() - prev.get("sentAt") < RESEND_GAP_MS) {
      throw new HttpsError("resource-exhausted", "Please wait 30 seconds before asking for a new code.");
    }

    const code = String(crypto.randomInt(0, 1000000)).padStart(6, "0");
    await ref.set({ hash: hash(code, uid), sentAt: Date.now(), expiresAt: Date.now() + OTP_TTL_MS, tries: 0 });

    const mailer = nodemailer.createTransport({
      service: "gmail",
      auth: { user: GMAIL_USER.value(), pass: GMAIL_APP_PASSWORD.value() },
    });
    await mailer.sendMail({
      from: `Nottin <${GMAIL_USER.value()}>`,
      to: email,
      subject: `${code} is your Nottin code`,
      text: `Your Nottin verification code is ${code}. It expires in 10 minutes. If you didn't try to log in, ignore this email.`,
      html: `<div style="font-family:Arial,sans-serif;background:#07040F;color:#fff;padding:32px;border-radius:16px;max-width:420px">
        <h2 style="margin:0 0 8px;color:#C4B5FD">Nottin</h2>
        <p style="color:#9C93B5;margin:0 0 24px">Your verification code</p>
        <div style="font-size:36px;letter-spacing:10px;font-weight:bold;background:#1D1136;border:1px solid #7C3AED;border-radius:12px;padding:16px;text-align:center">${code}</div>
        <p style="color:#9C93B5;font-size:13px;margin-top:24px">Expires in 10 minutes. If this wasn't you, ignore this email.</p>
      </div>`,
    });
    return { sent: true };
  }
);

exports.verifyEmailOtp = onCall({ region: "asia-south1" }, async (req) => {
  if (!req.auth) throw new HttpsError("unauthenticated", "Please log in first.");
  const uid = req.auth.uid;
  const { code, sessionId, device } = req.data || {};
  if (!code || !sessionId) throw new HttpsError("invalid-argument", "Enter the code.");

  const ref = admin.firestore().doc(`otps/${uid}`);
  const snap = await ref.get();
  if (!snap.exists) throw new HttpsError("not-found", "Please request a new code.");
  const d = snap.data();
  if (Date.now() > d.expiresAt) throw new HttpsError("deadline-exceeded", "Code expired. Tap Resend.");
  if (d.tries >= MAX_TRIES) throw new HttpsError("resource-exhausted", "Too many wrong tries. Tap Resend.");
  if (hash(String(code), uid) !== d.hash) {
    await ref.update({ tries: d.tries + 1 });
    throw new HttpsError("permission-denied", "Wrong code. Please try again.");
  }
  await ref.delete();

  // Newest login wins: save this device's session. Older devices see the change and log out.
  await admin.firestore().doc(`users/${uid}`).set({
    activeSession: sessionId,
    sessionAt: admin.firestore.FieldValue.serverTimestamp(),
    device: device || "",
    email: req.auth.token.email || "",
    name: req.auth.token.name || "",
  }, { merge: true });
  return { verified: true };
});

// ---------- PAYMENT ----------
const opts = { region: "asia-south1", secrets: [RAZORPAY_KEY_ID, RAZORPAY_KEY_SECRET] };

const client = () => new Razorpay({ key_id: RAZORPAY_KEY_ID.value(), key_secret: RAZORPAY_KEY_SECRET.value() });

exports.createOrder = onCall(opts, async (req) => {
  if (!req.auth) throw new HttpsError("unauthenticated", "Please log in first.");
  const uid = req.auth.uid;
  const user = await admin.firestore().doc(`users/${uid}`).get();
  if (user.exists && user.get("paid") === true) return { alreadyPaid: true };

  const order = await client().orders.create({
    amount: PRICE_PAISE,
    currency: "INR",
    receipt: `nottin_${uid}`.slice(0, 40),
    notes: { uid },
  });
  return { orderId: order.id, amount: PRICE_PAISE, keyId: RAZORPAY_KEY_ID.value(), alreadyPaid: false };
});

exports.verifyPayment = onCall(opts, async (req) => {
  if (!req.auth) throw new HttpsError("unauthenticated", "Please log in first.");
  const uid = req.auth.uid;
  const { orderId, paymentId, signature } = req.data || {};
  if (!orderId || !paymentId || !signature) throw new HttpsError("invalid-argument", "Missing payment details.");

  const expected = crypto
    .createHmac("sha256", RAZORPAY_KEY_SECRET.value())
    .update(`${orderId}|${paymentId}`)
    .digest("hex");
  if (expected !== signature) throw new HttpsError("permission-denied", "Payment could not be verified.");

  const order = await client().orders.fetch(orderId);
  if (!order.notes || order.notes.uid !== uid || order.amount !== PRICE_PAISE) {
    throw new HttpsError("permission-denied", "This payment belongs to another account.");
  }

  await admin.firestore().doc(`users/${uid}`).set({
    paid: true, orderId, paymentId, paidAt: admin.firestore.FieldValue.serverTimestamp(),
  }, { merge: true });
  return { paid: true };
});
