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
        var out = if (monks == d.monks) d else d.copy(monks = monks)
        // Remove demo data left by older versions.
        if (out.tirths.any { it.id in SeedData.OLD_TIRTH_IDS }) out = out.copy(tirths = out.tirths.filterNot { it.id in SeedData.OLD_TIRTH_IDS })
        val demoIds = out.monks.filter { it.isSample }.map { it.id }.toSet()
        if (demoIds.isNotEmpty() || out.sightings.any { it.isSample } || out.seva.any { it.isSample }) {
            out = out.copy(
                monks = out.monks.filterNot { it.isSample },
                sightings = out.sightings.filterNot { it.isSample || it.monkId in demoIds },
                seva = out.seva.filterNot { it.isSample },
            )
        }
        return out
    }

    private fun newId() = UUID.randomUUID().toString().take(12)

    private fun mutate(block: (AppData) -> AppData) {
        val old = _data.value
        _data.update(block)
        persist()
        Cloud.onLocalChange(old, _data.value)
    }

    /** Applies changes that arrived from other phones. These are never pushed back. */
    fun mergeRemote(block: (AppData) -> AppData) {
        val before = _data.value
        _data.update(block)
        if (_data.value != before) persist()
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

    fun disableAdmin() = mutate { it.copy(isAdmin = false, adminRevealed = false) }
    fun revealAdmin() = mutate { it.copy(adminRevealed = true) }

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
    ): String {
        var resultMonkId = ""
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
            resultMonkId = monkId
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
        return resultMonkId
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

    fun submitTirthUpdate(tirthId: String, phone: String, facilities: List<Facility>, note: String, reporter: String, photoPath: String? = null) {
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
                    photoPath = photoPath,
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
                if (t.id == u.tirthId) t.copy(phone = u.phone.ifBlank { t.phone }, facilities = u.facilities, lastVerified = System.currentTimeMillis()) else t
            } else d.tirths
            d.copy(tirthUpdates = updates, tirths = tirths)
        }
    }

    fun submitNewTirth(n: NewTirth) = mutate { d -> d.copy(newTirths = d.newTirths + n) }

    fun reviewNewTirth(id: String, approve: Boolean) = mutate { d ->
        val n = d.newTirths.firstOrNull { it.id == id } ?: return@mutate d
        val list = d.newTirths.map { if (it.id == id) it.copy(status = if (approve) Status.VERIFIED else Status.REJECTED) else it }
        val tirths = if (approve) d.tirths + Tirth(
            id = "t_" + n.id, name = n.name, city = n.city, state = n.state, lat = n.lat, lng = n.lng,
            sect = n.sect, description = n.description, facilities = n.facilities, phone = n.phone,
            lastVerified = System.currentTimeMillis(), photoPath = n.photoPath,
            abhishekTime = n.abhishekTime, darshanTime = n.darshanTime, bhojanTime = n.bhojanTime, stayNote = n.stayNote,
            area = n.area, village = n.village, taluka = n.taluka, district = n.district, pincode = n.pincode, address = n.address,
        ) else d.tirths
        d.copy(newTirths = list, tirths = tirths)
    }

    // ---------- Vihar Dham ----------

    fun submitDham(d: ViharDham) = mutate { it.copy(dhams = it.dhams + d) }

    fun reviewDham(id: String, approve: Boolean) = mutate { d ->
        d.copy(dhams = d.dhams.map {
            if (it.id == id) it.copy(
                status = if (approve) Status.VERIFIED else Status.REJECTED,
                lastVerified = if (approve) System.currentTimeMillis() else it.lastVerified,
            ) else it
        })
    }

    // ---------- Live Vihar location ----------

    fun startLive(monkId: String, sharer: String, lat: Double, lng: Double): String {
        val now = System.currentTimeMillis()
        val id = newId()
        mutate { d ->
            // End any earlier share from this phone first.
            val ended = d.liveShares.map { if (it.id == d.myLiveShareId) it.copy(active = false) else it }
            d.copy(
                liveShares = ended + LiveShare(id, monkId, sharer.trim(), lat, lng, now, now),
                myLiveShareId = id,
            )
        }
        return id
    }

    fun updateLive(lat: Double, lng: Double) = mutate { d ->
        val id = d.myLiveShareId ?: return@mutate d
        d.copy(liveShares = d.liveShares.map {
            if (it.id == id && it.active) it.copy(lat = lat, lng = lng, updatedAt = System.currentTimeMillis()) else it
        })
    }

    /** Stops sharing from this phone. */
    fun stopLive() = mutate { d ->
        val id = d.myLiveShareId ?: return@mutate d
        d.copy(liveShares = d.liveShares.map { if (it.id == id) it.copy(active = false) else it }, myLiveShareId = null)
    }

    /** Admin: stop someone's live share (for example a wrong or misused one). */
    fun adminStopLive(id: String) = mutate { d ->
        d.copy(liveShares = d.liveShares.map { if (it.id == id) it.copy(active = false) else it })
    }

    // ---------- Trust: "I also saw this" / "this is not correct" ----------

    fun confirmSighting(sightingId: String, name: String) = mutate { d ->
        val who = name.trim()
        d.copy(sightings = d.sightings.map {
            if (it.id != sightingId) it
            else it.copy(
                confirmedBy = (it.confirmedBy.filterNot { n -> n.equals(who, true) } + who),
                disputedBy = it.disputedBy.filterNot { n -> n.equals(who, true) },
            )
        })
    }

    fun disputeSighting(sightingId: String, name: String) = mutate { d ->
        val who = name.trim()
        d.copy(sightings = d.sightings.map {
            if (it.id != sightingId) it
            else it.copy(
                disputedBy = (it.disputedBy.filterNot { n -> n.equals(who, true) } + who),
                confirmedBy = it.confirmedBy.filterNot { n -> n.equals(who, true) },
            )
        })
    }

    // ---------- Follow & save ----------

    fun toggleFollow(monkId: String) {
        mutate { d ->
            val nowFollowing = monkId !in d.followedMonkIds
            val list = if (nowFollowing) d.followedMonkIds + monkId else d.followedMonkIds - monkId
            // Only NEWER verified locations should notify, so mark today's latest as already seen.
            val latestId = d.sightings.filter { it.monkId == monkId && it.status == Status.VERIFIED }
                .maxByOrNull { it.reportedAt }?.id
            d.copy(
                followedMonkIds = list,
                notifiedSightingIds = if (nowFollowing && latestId != null) (d.notifiedSightingIds + latestId).distinct().takeLast(300) else d.notifiedSightingIds,
            )
        }
        appContext?.let { ctx ->
            if (_data.value.followedMonkIds.isNotEmpty() || _data.value.alertsEnabled) AlertScheduler.enable(ctx)
            AlertScheduler.checkNow(ctx)
        }
    }

    fun toggleSavedTirth(tirthId: String) = mutate { d ->
        d.copy(savedTirthIds = if (tirthId in d.savedTirthIds) d.savedTirthIds - tirthId else d.savedTirthIds + tirthId)
    }

    // ---------- Seva board ----------

    fun createSeva(
        monkId: String?, kind: SevaKind, place: String, lat: Double?, lng: Double?,
        neededBy: String, note: String, requester: String, phone: String,
    ) = mutate { d ->
        d.copy(
            seva = d.seva + SevaRequest(
                id = newId(), monkId = monkId, kind = kind, place = place.trim(), lat = lat, lng = lng,
                neededBy = neededBy.trim(), note = note.trim(), requester = requester.trim(),
                contactPhone = phone.trim(), createdAt = System.currentTimeMillis(),
            ),
        )
    }

    fun pledgeSeva(sevaId: String, name: String, phone: String) = mutate { d ->
        d.copy(seva = d.seva.map {
            if (it.id == sevaId) it.copy(pledges = it.pledges + Pledge(name.trim(), phone.trim(), System.currentTimeMillis())) else it
        })
    }

    fun setSevaFulfilled(sevaId: String, fulfilled: Boolean) = mutate { d ->
        d.copy(seva = d.seva.map { if (it.id == sevaId) it.copy(fulfilled = fulfilled) else it })
    }

    fun reviewSeva(sevaId: String, approve: Boolean) {
        mutate { d ->
            d.copy(seva = d.seva.map {
                if (it.id == sevaId) it.copy(status = if (approve) Status.VERIFIED else Status.REJECTED) else it
            })
        }
        if (approve) appContext?.let { AlertScheduler.checkNow(it) }
    }

    // ---------- Tirth booking history ----------

    fun addBooking(tirthId: String, dates: String, people: Int) = mutate { d ->
        d.copy(bookings = d.bookings + BookingRequest(newId(), tirthId, dates.trim(), people, System.currentTimeMillis()))
    }

    fun setBookingStatus(bookingId: String, status: BookingStatus) = mutate { d ->
        d.copy(bookings = d.bookings.map { if (it.id == bookingId) it.copy(status = status) else it })
    }

    // ---------- Privacy ----------

    fun setVisibility(monkId: String, v: Visibility) = mutate { d ->
        d.copy(monks = d.monks.map { if (it.id == monkId) it.copy(visibility = v) else it })
    }

    fun submitPrivacyRequest(monkId: String, note: String, requester: String) = mutate { d ->
        d.copy(
            privacyRequests = d.privacyRequests + PrivacyRequest(
                newId(), monkId, note.trim(), requester.trim().ifBlank { "Anonymous" }, System.currentTimeMillis(),
            ),
        )
    }

    /** Admin decision: hide the group's location (or just dismiss the request). */
    fun resolvePrivacyRequest(id: String, hide: Boolean) = mutate { d ->
        val req = d.privacyRequests.firstOrNull { it.id == id } ?: return@mutate d
        d.copy(
            privacyRequests = d.privacyRequests.map { if (it.id == id) it.copy(resolved = true) else it },
            monks = if (hide) d.monks.map { if (it.id == req.monkId) it.copy(visibility = Visibility.HIDDEN) else it } else d.monks,
        )
    }

    // ---------- Language & display ----------

    fun setLanguage(code: String) = mutate { it.copy(language = code) }
    fun setTripRadius(km: Int) = mutate { it.copy(tripRadiusKm = km) }

    fun setTripMaxKm(km: Int) = mutate { it.copy(tripMaxKmPerDay = km) }

    fun setTripStart(text: String) = mutate { it.copy(tripStart = text.take(40)) }

    fun toggleTripSangh(monkId: String) = mutate { d ->
        d.copy(tripSanghIds = if (monkId in d.tripSanghIds) d.tripSanghIds - monkId else d.tripSanghIds + monkId)
    }

    fun setBatteryAsked() = mutate { it.copy(batteryAsked = true) }

    fun setLargeText(on: Boolean) = mutate { it.copy(largeText = on) }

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
            seva = d.seva.filterNot { it.isSample },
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
