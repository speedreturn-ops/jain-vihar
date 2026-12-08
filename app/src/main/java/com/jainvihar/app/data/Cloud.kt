package com.jainvihar.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Shares data between everyone's phones using Firebase (free plan).
 *
 * Every shared item is stored as one Firestore document {json, updatedAt} in a collection
 * named "jainvihar_<kind>". Changes made on this phone are pushed; changes from other
 * phones are merged into [Repo]. Photos are shrunk and stored as small text documents,
 * because Firebase Storage needs a paid plan.
 *
 * Private things (bookings, follows, saved Tirths, settings, sample data) never leave the phone.
 */
object Cloud {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _status = MutableStateFlow("Connecting…")
    val status: StateFlow<String> = _status.asStateFlow()

    /** Completes once the first data has arrived (or failed), so background work can wait briefly. */
    val firstSync = CompletableDeferred<Unit>()

    private var started = false
    private var db: FirebaseFirestore? = null
    private var ready = false

    /** Photo file names we know exist online, by item id (so a push never drops a photo). */
    private val knownPhoto = HashMap<String, String>()

    private class Kind<T : Any>(
        val name: String,
        val ser: KSerializer<T>,
        val id: (T) -> String,
        val get: (AppData) -> List<T>,
        val set: (AppData, List<T>) -> AppData,
        val isSample: (T) -> Boolean = { false },
        val photo: ((T) -> String?)? = null,
        val withPhoto: ((T, String?) -> T)? = null,
        val seedIds: Set<String> = emptySet(),
    ) {
        private val coll get() = db!!.collection("jainvihar_$name")
        private var firstSnapshot = true

        /** Ids deleted from the web admin page. They are removed here and never pushed back. */
        private var tombstones: Set<String> = emptySet()

        private fun encode(item: T): String {
            if (photo == null || withPhoto == null) return json.encodeToString(ser, item)
            val local = photo.invoke(item)
            val nameOnly = local?.let { File(it).name } ?: knownPhoto[id(item)]
            return json.encodeToString(ser, withPhoto.invoke(item, nameOnly))
        }

        fun write(item: T) {
            if (!ready || id(item) in tombstones) return
            val local = photo?.invoke(item)
            if (local != null && File(local).exists()) uploadPhoto(local)
            coll.document(id(item)).set(mapOf("json" to encode(item), "updatedAt" to System.currentTimeMillis()))
                .addOnFailureListener { _status.value = "Couldn't sync: ${it.message?.take(80)}" }
        }

        fun push(old: AppData, new: AppData) {
            val before = get(old).associateBy(id)
            get(new).forEach { item ->
                if (isSample(item)) return@forEach
                if (before[id(item)] != item) write(item)
            }
        }

        /** Remote item -> local form. Photo name becomes a local path (downloaded if missing). */
        private fun normalize(item: T): T {
            val p = photo?.invoke(item) ?: return item
            val f = File(Repo.photoDir, File(p).name)
            knownPhoto[id(item)] = f.name
            return if (f.exists()) withPhoto!!.invoke(item, f.absolutePath)
            else {
                fetchPhoto(f.name) { path ->
                    Repo.mergeRemote { d ->
                        set(d, get(d).map { if (id(it) == id(item) && photo!!.invoke(it) == null) withPhoto!!.invoke(it, path) else it })
                    }
                }
                withPhoto!!.invoke(item, null)
            }
        }

        fun attach() {
            coll.addSnapshotListener { snap, err ->
                if (err != null) {
                    _status.value = "Couldn't sync: ${err.message?.take(80)}"
                    firstSync.complete(Unit)
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val gone = snap.documents.filter { it.getBoolean("deleted") == true }.map { it.id }.toSet()
                tombstones = gone
                val remote = snap.documents.filter { it.id !in gone }.mapNotNull { doc ->
                    try { normalize(json.decodeFromString(ser, doc.getString("json") ?: return@mapNotNull null)) } catch (e: Exception) { null }
                }
                Repo.mergeRemote { d ->
                    val cur = LinkedHashMap<String, T>()
                    get(d).forEach { cur[id(it)] = it }
                    var changed = false
                    gone.forEach { if (cur.remove(it) != null) changed = true }
                    remote.forEach { r ->
                        if (cur[id(r)] != r) { cur[id(r)] = r; changed = true }
                    }
                    if (changed) set(d, cur.values.toList()) else d
                }
                if (firstSnapshot && !snap.metadata.isFromCache) {
                    firstSnapshot = false
                    // Items that were created on this phone before sharing existed.
                    val remoteIds = remote.map(id).toSet() + gone
                    get(Repo.data.value).forEach { item ->
                        if (!isSample(item) && id(item) !in remoteIds && id(item) !in seedIds) write(item)
                    }
                    _status.value = "Online · shared data"
                    firstSync.complete(Unit)
                }
            }
        }
    }

    private var kinds: List<Kind<*>> = emptyList()

    fun start(context: Context) {
        if (started) return
        started = true
        try {
            db = FirebaseFirestore.getInstance()
            val seedTirths = SeedData.OLD_TIRTH_IDS
            kinds = listOf(
                Kind("monks", Monk.serializer(), { it.id }, { it.monks }, { d, l -> d.copy(monks = l) }, { it.isSample }),
                Kind("sightings", Sighting.serializer(), { it.id }, { it.sightings }, { d, l -> d.copy(sightings = l) },
                    { it.isSample }, { it.photoPath }, { s, p -> s.copy(photoPath = p) }),
                Kind("tirths", Tirth.serializer(), { it.id }, { it.tirths }, { d, l -> d.copy(tirths = l) },
                    photo = { it.photoPath }, withPhoto = { t, p -> t.copy(photoPath = p) }, seedIds = seedTirths),
                Kind("newtirths", NewTirth.serializer(), { it.id }, { it.newTirths }, { d, l -> d.copy(newTirths = l) },
                    photo = { it.photoPath }, withPhoto = { t, p -> t.copy(photoPath = p) }),
                Kind("tirthupdates", TirthUpdate.serializer(), { it.id }, { it.tirthUpdates }, { d, l -> d.copy(tirthUpdates = l) },
                    photo = { it.photoPath }, withPhoto = { t, p -> t.copy(photoPath = p) }),
                Kind("seva", SevaRequest.serializer(), { it.id }, { it.seva }, { d, l -> d.copy(seva = l) }, { it.isSample }),
                Kind("dhams", ViharDham.serializer(), { it.id }, { it.dhams }, { d, l -> d.copy(dhams = l) },
                    photo = { it.photoPath }, withPhoto = { t, p -> t.copy(photoPath = p) }),
                Kind("live", LiveShare.serializer(), { it.id }, { it.liveShares }, { d, l -> d.copy(liveShares = l) }),
                Kind("privacy", PrivacyRequest.serializer(), { it.id }, { it.privacyRequests }, { d, l -> d.copy(privacyRequests = l) }),
            )
            val auth = FirebaseAuth.getInstance()
            fun go() {
                ready = true
                kinds.forEach { it.attach() }
            }
            if (auth.currentUser != null) go()
            else auth.signInAnonymously()
                .addOnSuccessListener { go() }
                .addOnFailureListener {
                    _status.value = "Couldn't sign in: ${it.message?.take(80)}"
                    firstSync.complete(Unit)
                }
        } catch (e: Exception) {
            _status.value = "Shared data unavailable: ${e.message?.take(80)}"
            firstSync.complete(Unit)
        }
    }

    /** Called by [Repo] after every local change. */
    fun onLocalChange(old: AppData, new: AppData) {
        if (!ready) return
        kinds.forEach { it.push(old, new) }
    }

    // ---------- Photos (small JPEG as text, free plan friendly) ----------

    private fun uploadPhoto(path: String) {
        val name = File(path).name
        scope.launch {
            try {
                val bytes = shrink(File(path)) ?: return@launch
                db!!.collection("jainvihar_photos").document(name)
                    .set(mapOf("b64" to Base64.encodeToString(bytes, Base64.NO_WRAP)))
            } catch (_: Exception) {
            }
        }
    }

    private fun fetchPhoto(name: String, done: (String) -> Unit) {
        db!!.collection("jainvihar_photos").document(name).get().addOnSuccessListener { doc ->
            val b64 = doc.getString("b64") ?: return@addOnSuccessListener
            scope.launch {
                try {
                    val out = File(Repo.photoDir, name)
                    out.writeBytes(Base64.decode(b64, Base64.DEFAULT))
                    done(out.absolutePath)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun shrink(file: File): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val bmp = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val scale = 960f / maxOf(bmp.width, bmp.height)
        val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
        var q = 65
        var bytes: ByteArray
        do {
            val o = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, o)
            bytes = o.toByteArray()
            q -= 10
        } while (bytes.size > 600_000 && q > 15)
        return bytes
    }
}
