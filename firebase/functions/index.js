// Jain Vihar SOS: validates an SOS, applies limits, and sends the push notification
// to every map cell within 100 km of the sender.
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

// Must match the location of your Firestore database (Firebase console -> Firestore).
const REGION = process.env.FUNCTION_REGION || "us-central1";

const CELL = 0.5;              // degrees; must match SosCells.CELL in the app
const RADIUS_KM = 100;
const MIN_GAP_MS = 30 * 60 * 1000;   // one SOS per 30 minutes
const MAX_PER_DAY = 3;
const FALSE_LIMIT = 3;         // false-alarm reports that pause a sender
const TYPES = ["MEDICAL", "ACCIDENT", "THREAT", "LOST", "SANGH"];

// Topic names of every cell that may hold a phone within RADIUS_KM of the point.
function topicsWithin(lat, lng, km) {
  const dLat = km / 111.32;
  const iMin = Math.floor((lat - dLat + 90) / CELL);
  const iMax = Math.floor((lat + dLat + 90) / CELL);
  const out = new Set();
  for (let i = iMin; i <= iMax; i++) {
    const lo = i * CELL - 90, hi = lo + CELL;
    const worstLat = Math.min(89, Math.max(Math.abs(lo), Math.abs(hi)));
    const dLng = km / (111.32 * Math.cos((worstLat * Math.PI) / 180));
    const jMin = Math.floor((lng - dLng + 180) / CELL);
    const jMax = Math.floor((lng + dLng + 180) / CELL);
    for (let j = jMin; j <= jMax; j++) {
      const w = ((j % 720) + 720) % 720;
      out.add(`sos_${i}_${w}`);
    }
  }
  return [...out].slice(0, 120);
}

exports.onSosCreated = onDocumentCreated({ document: "sos/{id}", region: REGION }, async (event) => {
  const snap = event.data;
  if (!snap) return;
  const d = snap.data();
  const ref = snap.ref;
  const db = getFirestore();
  if (d.status !== "PENDING") return;
  const reject = (reason) => ref.update({ status: "REJECTED", reason });

  const lat = d.lat, lng = d.lng;
  if (typeof lat !== "number" || typeof lng !== "number" || Math.abs(lat) > 90 || Math.abs(lng) > 180) {
    return reject("Invalid location.");
  }
  if (!TYPES.includes(d.type)) return reject("Invalid type.");

  const user = await db.collection("sosusers").doc(d.senderUid).get();
  if (!user.exists || user.data().status !== "APPROVED") return reject("SOS access is not approved.");

  const now = Date.now();
  const mine = await db.collection("sos").where("senderUid", "==", d.senderUid).get();
  const recent = mine.docs.filter((x) => x.id !== snap.id && x.data().status !== "REJECTED"
    && (x.data().createdAt || 0) > now - 24 * 60 * 60 * 1000);
  if (recent.some((x) => (x.data().createdAt || 0) > now - MIN_GAP_MS)) {
    return reject("Please wait 30 minutes between SOS alerts.");
  }
  if (recent.length >= MAX_PER_DAY) return reject("Daily SOS limit reached.");

  const name = user.data().name || "";
  const phone = user.data().phone || "";
  await ref.update({ status: "ACTIVE", name, phone, createdAt: now, responding: 0, falseCount: 0 });

  const topics = topicsWithin(lat, lng, RADIUS_KM);
  const data = {
    kind: "sos", id: snap.id, senderUid: d.senderUid, name, phone,
    type: d.type, lat: String(lat), lng: String(lng), createdAt: String(now),
  };
  const results = await Promise.allSettled(topics.map((topic) =>
    getMessaging().send({ topic, data, android: { priority: "high", ttl: 60 * 60 * 1000 } })));
  const sent = results.filter((r) => r.status === "fulfilled").length;
  await ref.update({ topicsSent: sent, topicsTotal: topics.length });
});

exports.onSosFlag = onDocumentCreated({ document: "sos/{id}/flags/{uid}", region: REGION }, async (event) => {
  const snap = event.data;
  if (!snap) return;
  const db = getFirestore();
  const ref = db.collection("sos").doc(event.params.id);
  const alert = await ref.get();
  if (!alert.exists) return;
  const a = alert.data();
  if (event.params.uid === a.senderUid) return;        // the sender cannot flag their own alert
  const kind = snap.data().kind;
  if (kind === "RESPONDING") {
    await ref.update({ responding: FieldValue.increment(1) });
  } else if (kind === "FALSE_ALARM") {
    await ref.update({ falseCount: FieldValue.increment(1) });
    const fresh = (await ref.get()).data();
    if ((fresh.falseCount || 0) >= FALSE_LIMIT && fresh.status === "ACTIVE") {
      await ref.update({ status: "FALSE_ALARM" });
      await db.collection("sosusers").doc(a.senderUid).update({
        status: "SUSPENDED",
        note: "Paused after several false-alarm reports. An admin will review.",
      });
    }
  }
});
