package com.jainvihar.app.sos

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.messaging.FirebaseMessaging
import com.jainvihar.app.ui.components.currentLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.floor

/** Why the person is asking for help. */
enum class SosType(val label: String) {
    MEDICAL("Medical emergency"),
    ACCIDENT("Accident"),
    THREAT("Safety threat"),
    LOST("Stuck or lost"),
    SANGH("Sangh needs help"),
}

/** Whether this person may send SOS: NONE (never asked), PENDING, APPROVED, REJECTED or SUSPENDED. */
data class SosAccess(val status: String, val name: String = "", val phone: String = "", val note: String = "")

data class SosAlert(
    val id: String,
    val senderUid: String,
    val name: String,
    val phone: String,
    val type: String,
    val lat: Double,
    val lng: Double,
    val createdAt: Long,
    /** PENDING (just sent), ACTIVE, RESOLVED, REJECTED or FALSE_ALARM. */
    val status: String,
    val reason: String,
    val responding: Int,
    val falseCount: Int,
)

/**
 * Phones join a coarse map cell (about 50 km wide) as a push-notification topic.
 * The server sends an SOS to every cell within 100 km of the sender. No exact location is stored.
 */
object SosCells {
    const val CELL = 0.5
    private const val PREFS = "sos_prefs"

    fun cellOf(lat: Double, lng: Double): Pair<Int, Int> =
        floor((lat + 90.0) / CELL).toInt() to floor((lng + 180.0) / CELL).toInt()

    fun topic(c: Pair<Int, Int>) = "sos_${c.first}_${c.second}"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun receiving(context: Context): Boolean = prefs(context).getBoolean("receive", true)

    fun lastLocation(context: Context): Pair<Double, Double>? {
        val p = prefs(context)
        if (!p.contains("lat")) return null
        return Double.fromBits(p.getLong("lat", 0)) to Double.fromBits(p.getLong("lng", 0))
    }

    fun setReceiving(context: Context, on: Boolean) {
        val p = prefs(context)
        p.edit().putBoolean("receive", on).apply()
        if (!on) {
            p.getString("topic", null)?.let { runCatching { FirebaseMessaging.getInstance().unsubscribeFromTopic(it) } }
            p.edit().remove("topic").apply()
        }
    }

    /** Joins the topic of the cell the phone is in now (and leaves the old one). */
    suspend fun refresh(context: Context) {
        if (!receiving(context)) return
        val loc = currentLocation(context) ?: return
        val p = prefs(context)
        p.edit().putLong("lat", loc.latitude.toBits()).putLong("lng", loc.longitude.toBits()).apply()
        val topic = topic(cellOf(loc.latitude, loc.longitude))
        val old = p.getString("topic", null)
        if (old == topic) return
        runCatching {
            val fm = FirebaseMessaging.getInstance()
            if (old != null) fm.unsubscribeFromTopic(old)
            fm.subscribeToTopic(topic).addOnSuccessListener { p.edit().putString("topic", topic).apply() }
        }
    }
}

/** Talks to the shared database for SOS: access requests, alerts and flags. */
object Sos {
    private val db get() = FirebaseFirestore.getInstance()
    private val _access = MutableStateFlow<SosAccess?>(null)
    /** Null while loading. */
    val access: StateFlow<SosAccess?> = _access.asStateFlow()
    private val _alerts = MutableStateFlow<List<SosAlert>>(emptyList())
    val alerts: StateFlow<List<SosAlert>> = _alerts.asStateFlow()
    private var started = false
    private var regs: List<ListenerRegistration> = emptyList()

    fun myUid(): String? = FirebaseAuth.getInstance().currentUser?.uid

    fun start() {
        if (started) return
        started = true
        try {
            FirebaseAuth.getInstance().addAuthStateListener { a -> a.currentUser?.let { attach(it.uid) } }
        } catch (e: Exception) {
            _access.value = SosAccess("NONE")
        }
    }

    private fun attach(uid: String) {
        regs.forEach { it.remove() }
        val a = db.collection("sosusers").document(uid).addSnapshotListener { s, _ ->
            _access.value = if (s != null && s.exists()) {
                SosAccess(s.getString("status") ?: "PENDING", s.getString("name") ?: "", s.getString("phone") ?: "", s.getString("note") ?: "")
            } else SosAccess("NONE")
        }
        val since = System.currentTimeMillis() - 12L * 60 * 60 * 1000
        val b = db.collection("sos").whereGreaterThan("createdAt", since).addSnapshotListener { q, _ ->
            if (q != null) _alerts.value = q.documents.mapNotNull { parse(it) }.sortedByDescending { it.createdAt }
        }
        regs = listOf(a, b)
    }

    private fun parse(d: DocumentSnapshot): SosAlert? {
        val lat = d.getDouble("lat") ?: return null
        val lng = d.getDouble("lng") ?: return null
        return SosAlert(
            id = d.id, senderUid = d.getString("senderUid") ?: "", name = d.getString("name") ?: "",
            phone = d.getString("phone") ?: "", type = d.getString("type") ?: "", lat = lat, lng = lng,
            createdAt = d.getLong("createdAt") ?: 0L, status = d.getString("status") ?: "PENDING",
            reason = d.getString("reason") ?: "", responding = (d.getLong("responding") ?: 0L).toInt(),
            falseCount = (d.getLong("falseCount") ?: 0L).toInt(),
        )
    }

    /** Asks the admins for permission to send SOS. [done] gets an error text, or null on success. */
    fun requestAccess(name: String, phone: String, reason: String, done: (String?) -> Unit) {
        val uid = myUid() ?: return done("Not connected yet. Try again in a moment.")
        db.collection("sosusers").document(uid).set(
            mapOf("status" to "PENDING", "name" to name, "phone" to phone, "reason" to reason, "requestedAt" to System.currentTimeMillis()),
        ).addOnSuccessListener { done(null) }.addOnFailureListener { done(it.message ?: "Could not send the request") }
    }

    fun send(type: SosType, lat: Double, lng: Double, done: (String?) -> Unit) {
        val uid = myUid() ?: return done("Not connected yet. Try again in a moment.")
        val ref = db.collection("sos").document()
        ref.set(
            mapOf(
                "senderUid" to uid, "type" to type.name, "lat" to lat, "lng" to lng,
                "createdAt" to System.currentTimeMillis(), "status" to "PENDING",
            ),
        ).addOnSuccessListener { done(null) }.addOnFailureListener { done(it.message ?: "Could not send") }
    }

    /** kind is RESPONDING or FALSE_ALARM. */
    fun flag(alertId: String, kind: String) {
        val uid = myUid() ?: return
        db.collection("sos").document(alertId).collection("flags").document(uid)
            .set(mapOf("kind" to kind, "at" to System.currentTimeMillis()))
    }

    fun resolve(alertId: String) {
        db.collection("sos").document(alertId).update(mapOf("status" to "RESOLVED", "resolvedAt" to System.currentTimeMillis()))
    }
}
