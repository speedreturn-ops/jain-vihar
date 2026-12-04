package com.jainvihar.app.data

import android.content.Context
import android.net.Uri
import com.jainvihar.app.alerts.AlertScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * Single source of truth for the app. Data is kept in memory as a StateFlow and
 * saved to a JSON file on the device.
 *
 * In this version all data lives on the phone. To share reports between users,
 * replace persist()/load with calls to a backend (e.g. Firebase / Supabase).
 */
object Repo {
    const val ADMIN_PIN = "1008"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeLock = Mutex()

    private var appContext: Context? = null
    private lateinit var dataFile: File
    lateinit var photoDir: File
        private set

    private val _data = MutableStateFlow(AppData())
    val data: StateFlow<AppData> = _data.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        dataFile = File(context.filesDir, "jainvihar_data.json")
        photoDir = File(context.filesDir, "photos").apply { mkdirs() }
        val loaded = try {
            if (dataFile.exists()) json.decodeFromString(AppData.serializer(), dataFile.readText()) else null
        } catch (e: Exception) {
            null
        }
        val start = loaded ?: SeedData.create()
        val migrated = migrateTitles(start)
        _data.value = migrated
        if (loaded == null || migrated != start) persist()
    }

    /** Older versions saved titles like "Muni"; show the current wording instead. */
    private fun migrateTitles(d: AppData): AppData {
        val map = mapOf(
            "Acharya" to "Acharya Shree",
            "Upadhyay" to "Maharaj Ji", "Panyas" to "Maharaj Ji", "Gani" to "Maharaj Ji", "Muni" to "Maharaj Ji",
            "Sadhvi" to "Mata Ji", "Pravartini" to "Mata Ji",
            "Aryika" to "Aryika Mata Ji",
        )
        val monks = d.monks.map { m ->
            val newTitle = map[m.title]
            val newName = if (m.name == "Demo Sadhvi Group C") "Demo Group C" else m.name
            if (newTitle != null || newName != m.name) m.copy(title = newTitle ?: m.title, name = newName) else m
        }
        return if (monks == d.monks) d else d.copy(monks = monks)
    }

    private fun newId() = UUID.randomUUID().toString().take(12)

    private fun mutate(block: (AppData) -> AppData) {
        _data.update(block)
        persist()
    }

    private fun persist() {
        scope.launch {
            writeLock.withLock {
                val text = json.encodeToString(AppData.serializer(), _data.value)
                val tmp = File(dataFile.path + ".tmp")
                tmp.writeText(text)
                if (!tmp.renameTo(dataFile)) {
                    dataFile.writeText(text)
                    tmp.delete()
                }
            }
        }
    }

    // ---------- Profile ----------

    fun setUserName(name: String) = mutate { it.copy(userName = name.trim()) }

    fun tryEnableAdmin(pin: String): Boolean {
        if (pin.trim() != ADMIN_PIN) return false
        mutate { it.copy(isAdmin = true) }
        return true
    }

    fun disableAdmin() = mutate { it.copy(isAdmin = false) }

    // ---------- Nearby alerts ----------

    fun setAlerts(enabled: Boolean, radiusKm: Int) =
        mutate { it.copy(alertsEnabled = enabled, alertRadiusKm = radiusKm.coerceIn(1, 500)) }

    fun markNotified(ids: List<String>) = mutate {
        it.copy(notifiedSightingIds = (it.notifiedSightingIds + ids).distinct().takeLast(300))
    }

    // ---------- Monk sightings ----------

    data class NewMonk(
        val name: String,
        val title: String,
        val samuday: String,
        val sect: String,
        val thana: Int,
    )

    fun reportSighting(
        existingMonkId: String?,
        newMonk: NewMonk?,
        lat: Double,
        lng: Double,
        place: String,
        headingTo: String,
        note: String,
        photoPath: String?,
        reporter: String,
    ) {
        mutate { d ->
            var monks = d.monks
            val monkId = existingMonkId ?: run {
                val nm = requireNotNull(newMonk)
                val m = Monk(
                    id = newId(),
                    name = nm.name.trim(),
                    title = nm.title.trim(),
                    samuday = nm.samuday.trim(),
                    sect = nm.sect.trim(),
                    thana = nm.thana.coerceAtLeast(1),
                    status = Status.PENDING,
                    createdBy = reporter,
                )
                monks = monks + m
                m.id
            }
            val s = Sighting(
                id = newId(),
                monkId = monkId,
                lat = lat,
                lng = lng,
                place = place.trim(),
                headingTo = headingTo.trim(),
                note = note.trim(),
                photoPath = photoPath,
                reporter = reporter.trim(),
                reportedAt = System.currentTimeMillis(),
            )
            d.copy(monks = monks, sightings = d.sightings + s)
        }
    }

    /** Admin decision on a pending sighting. */
    fun reviewSighting(sightingId: String, approve: Boolean) {
        mutate { d ->
            val target = d.sightings.firstOrNull { it.id == sightingId } ?: return@mutate d
            val newStatus = if (approve) Status.VERIFIED else Status.REJECTED
            val sightings = d.sightings.map {
                if (it.id == sightingId) it.copy(status = newStatus, reviewedBy = d.userName.ifBlank { "Admin" }) else it
            }
            val monks = d.monks.map { m ->
                if (m.id != target.monkId) return@map m
                when {
                    approve && m.status != Status.VERIFIED -> m.copy(status = Status.VERIFIED)
                    !approve && m.status == Status.PENDING &&
                        sightings.none { it.monkId == m.id && it.status != Status.REJECTED } ->
                        m.copy(status = Status.REJECTED)
                    else -> m
                }
            }
            d.copy(sightings = sightings, monks = monks)
        }
        if (approve) appContext?.let { AlertScheduler.checkNow(it) }
    }

    // ---------- Tirth ----------

    fun submitTirthUpdate(tirthId: String, phone: String, facilities: List<Facility>, note: String, reporter: String) {
        mutate { d ->
            d.copy(
                tirthUpdates = d.tirthUpdates + TirthUpdate(
                    id = newId(),
                    tirthId = tirthId,
                    phone = phone.trim(),
                    facilities = facilities,
                    note = note.trim(),
                    reporter = reporter.trim(),
                    submittedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun reviewTirthUpdate(updateId: String, approve: Boolean) {
        mutate { d ->
            val u = d.tirthUpdates.firstOrNull { it.id == updateId } ?: return@mutate d
            val updates = d.tirthUpdates.map {
                if (it.id == updateId) it.copy(status = if (approve) Status.VERIFIED else Status.REJECTED) else it
            }
            val tirths = if (approve) d.tirths.map { t ->
                if (t.id == u.tirthId) t.copy(phone = u.phone.ifBlank { t.phone }, facilities = u.facilities) else t
            } else d.tirths
            d.copy(tirthUpdates = updates, tirths = tirths)
        }
    }

    // ---------- Metrics ----------

    fun recordMonkDirections() = mutate { it.copy(stats = it.stats.copy(monkDirectionClicks = it.stats.monkDirectionClicks + 1)) }
    fun recordTirthDirections() = mutate { it.copy(stats = it.stats.copy(tirthDirectionClicks = it.stats.tirthDirectionClicks + 1)) }
    fun recordBookingRequest() = mutate { it.copy(stats = it.stats.copy(bookingRequests = it.stats.bookingRequests + 1)) }

    /** Removes the demo monks and their sightings (Tirth directory is kept). */
    fun removeSampleData() = mutate { d ->
        val sampleMonkIds = d.monks.filter { it.isSample }.map { it.id }.toSet()
        d.copy(
            monks = d.monks.filterNot { it.isSample },
            sightings = d.sightings.filterNot { it.isSample || it.monkId in sampleMonkIds },
        )
    }

    // ---------- Photos ----------

    /** Copies a picked/captured image into private app storage; returns its path. */
    suspend fun savePhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val out = File(photoDir, "${newId()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { input.copyTo(it) }
            } ?: return@withContext null
            out.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
