package com.jainvihar.app.data

import kotlinx.serialization.Serializable

/** Verification tier for community-reported data. */
@Serializable
enum class Status { PENDING, VERIFIED, REJECTED }

/** How precisely a Maharaj Ji / Mata Ji's location is shown to ordinary users (admins always see exact). */
@Serializable
enum class Visibility(val label: String) {
    EXACT("Exact location"),
    APPROXIMATE("Approximate (about 5 km)"),
    HIDDEN("Hidden"),
}

@Serializable
enum class Facility(val label: String, val hidden: Boolean = false) {
    BHOJANSHALA("Bhojanshala (shuddh aahar)"),
    DHARMSHALA("Dharmshala (stay)"),
    CHAUKA("Chauka for Sangh aahar"),
    MEDICAL("Medical clinic"),
    LIBRARY("Library"),
    // Not used in the Digambar tradition. Kept only so older saved data still loads; never shown.
    UPASHRAY("Upashray", hidden = true),
    AYAMBIL("Ayambil shala", hidden = true),
    PARKING("Parking"),
    WATER("Drinking water"),
    ACCESSIBLE("Wheelchair access"),
    ;

    companion object {
        /** Facilities people can pick and see. */
        val shown: List<Facility> get() = values().filter { !it.hidden }
    }
}

val Tirth.shownFacilities: List<Facility> get() = facilities.filter { !it.hidden }

@Serializable
enum class SevaKind(val label: String) {
    WATER("Water / Pani"),
    AAHAR("Aahar / Gochari"),
    VIHAR_SEVAK("Vihar sevak / escort"),
    MEDICAL("Medical help"),
    STAY("Stay for Sangh"),
    OTHER("Other"),
}

@Serializable
enum class BookingStatus(val label: String) {
    SENT("Request sent"),
    CONFIRMED("Confirmed"),
    CANCELLED("Cancelled"),
}

/** A Maharaj Ji / Mata Ji / Acharya Shree / Aryika Mata Ji, or the group (sangh) travelling together. */
@Serializable
data class Monk(
    val id: String,
    val name: String,
    val title: String = "",
    val samuday: String = "",
    val sect: String = "",
    val thana: Int = 1,
    val status: Status = Status.PENDING,
    val createdBy: String = "",
    val isSample: Boolean = false,
    val visibility: Visibility = Visibility.EXACT,
) {
    val displayName: String get() = if (title.isBlank()) name else "$title $name"
}

/** One community report of where a monk / group was seen during Vihar. */
@Serializable
data class Sighting(
    val id: String,
    val monkId: String,
    val lat: Double,
    val lng: Double,
    val place: String,
    val headingTo: String = "",
    val note: String = "",
    val photoPath: String? = null,
    val reporter: String,
    val reportedAt: Long,
    val status: Status = Status.PENDING,
    val reviewedBy: String? = null,
    val isSample: Boolean = false,
    /** Other users who say "I also saw this" / "this is not correct". */
    val confirmedBy: List<String> = emptyList(),
    val disputedBy: List<String> = emptyList(),
)

@Serializable
data class Tirth(
    val id: String,
    val name: String,
    val city: String,
    val state: String,
    val lat: Double,
    val lng: Double,
    val sect: String = "",
    val description: String = "",
    val facilities: List<Facility> = emptyList(),
    val phone: String = "",
    /** Set when an admin last verified details. Null = not yet verified by the community. */
    val lastVerified: Long? = null,
    /** Photo of the Tirth (local file path). */
    val photoPath: String? = null,
    val abhishekTime: String = "",
    val darshanTime: String = "",
    val bhojanTime: String = "",
    val stayNote: String = "",
    /** Locality inside the city, e.g. "Fatehgunj". A city can have many temples in different areas. */
    val area: String = "",
    val village: String = "",
    val taluka: String = "",
    val district: String = "",
    val pincode: String = "",
    /** Street address or landmark. */
    val address: String = "",
)

@Serializable
enum class DhamKind(val label: String) {
    JAIN_PLACE("Jain Mandir / Dharmshala"),
    HOME("Individual's home / farm"),
    OTHER_RELIGION("Other religion's place (temple, ashram, gurudwara)"),
    INSTITUTION("School / college / hospital"),
    OTHER("Other"),
}

/**
 * A place where Maharaj Ji / Mata Ji's Sangh can stay and take aahar during Vihar.
 * It may belong to an individual or to another religion. It is used only after talking to the owner.
 */
@Serializable
data class ViharDham(
    val id: String,
    val name: String,
    val kind: DhamKind = DhamKind.OTHER,
    val village: String = "",
    val city: String = "",
    val state: String = "",
    val lat: Double,
    val lng: Double,
    val contactName: String = "",
    val phone: String = "",
    val canStay: Boolean = true,
    val capacity: Int = 0,
    val canAahar: Boolean = false,
    val notes: String = "",
    val photoPath: String? = null,
    val reporter: String = "",
    val submittedAt: Long = 0L,
    val status: Status = Status.PENDING,
    val lastVerified: Long? = null,
)

/** A new Tirth suggested by a user. It joins the directory once an admin approves it. */
@Serializable
data class NewTirth(
    val id: String,
    val name: String,
    val city: String,
    val state: String,
    val lat: Double,
    val lng: Double,
    val sect: String = "",
    val description: String = "",
    val facilities: List<Facility> = emptyList(),
    val phone: String = "",
    val photoPath: String? = null,
    val abhishekTime: String = "",
    val darshanTime: String = "",
    val bhojanTime: String = "",
    val stayNote: String = "",
    /** Locality inside the city, e.g. "Fatehgunj". A city can have many temples in different areas. */
    val area: String = "",
    val village: String = "",
    val taluka: String = "",
    val district: String = "",
    val pincode: String = "",
    /** Street address or landmark. */
    val address: String = "",
    val reporter: String,
    val submittedAt: Long,
    val status: Status = Status.PENDING,
)

/** A contributor's suggested correction to a Tirth's contact or facilities. */
@Serializable
data class TirthUpdate(
    val id: String,
    val tirthId: String,
    val phone: String,
    val facilities: List<Facility>,
    val note: String = "",
    val reporter: String,
    val submittedAt: Long,
    val status: Status = Status.PENDING,
    val photoPath: String? = null,
)

@Serializable
data class Pledge(val name: String, val phone: String, val at: Long)

/** A need for Vihara Seva (water, aahar, a Vihar sevak...), so devotees can help in time. */
@Serializable
data class SevaRequest(
    val id: String,
    val monkId: String? = null,
    val kind: SevaKind,
    val place: String,
    val lat: Double? = null,
    val lng: Double? = null,
    val neededBy: String = "",
    val note: String = "",
    val requester: String,
    val contactPhone: String,
    val createdAt: Long,
    val status: Status = Status.PENDING,
    val fulfilled: Boolean = false,
    val pledges: List<Pledge> = emptyList(),
    val isSample: Boolean = false,
)

/** A person walking with the Sangh who shares their live location until the Vihar ends. */
@Serializable
data class LiveShare(
    val id: String,
    val monkId: String,
    val sharer: String,
    val lat: Double,
    val lng: Double,
    val startedAt: Long,
    val updatedAt: Long,
    val active: Boolean = true,
)

@Serializable
data class BookingRequest(
    val id: String,
    val tirthId: String,
    val dates: String,
    val people: Int,
    val createdAt: Long,
    val status: BookingStatus = BookingStatus.SENT,
)

/** Someone (e.g. a sangh member) asking admins to hide or blur a group's location. */
@Serializable
data class PrivacyRequest(
    val id: String,
    val monkId: String,
    val note: String = "",
    val requester: String,
    val createdAt: Long,
    val resolved: Boolean = false,
)

@Serializable
data class Stats(
    val monkDirectionClicks: Int = 0,
    val tirthDirectionClicks: Int = 0,
    val bookingRequests: Int = 0,
)

@Serializable
data class AppData(
    val monks: List<Monk> = emptyList(),
    val sightings: List<Sighting> = emptyList(),
    val tirths: List<Tirth> = emptyList(),
    val tirthUpdates: List<TirthUpdate> = emptyList(),
    val newTirths: List<NewTirth> = emptyList(),
    val dhams: List<ViharDham> = emptyList(),
    val seva: List<SevaRequest> = emptyList(),
    val bookings: List<BookingRequest> = emptyList(),
    val liveShares: List<LiveShare> = emptyList(),
    /** The live share started on THIS phone (never shared online). */
    val myLiveShareId: String? = null,
    val privacyRequests: List<PrivacyRequest> = emptyList(),
    val stats: Stats = Stats(),
    val userName: String = "",
    val isAdmin: Boolean = false,
    /** The Admin row in Menu stays hidden until revealed (About, tap 7 times). */
    val adminRevealed: Boolean = false,
    /** Notify when a verified sighting is within [alertRadiusKm] of the user. */
    val alertsEnabled: Boolean = false,
    val alertRadiusKm: Int = 25,
    /** Ids already notified (sightings and "seva:<id>"), so each alerts only once. */
    val notifiedSightingIds: List<String> = emptyList(),
    val followedMonkIds: List<String> = emptyList(),
    val savedTirthIds: List<String> = emptyList(),
    /** "en", "hi" or "gu". */
    val language: String = "en",
    val largeText: Boolean = false,
    /** The background-running prompt has been shown once. */
    val batteryAsked: Boolean = false,
    /** Trip planner: how close a Sangh must be to a stop or the route to be listed. */
    val tripRadiusKm: Int = 25,
    val tripStart: String = "",
    val tripMaxKmPerDay: Int = 300,
    /** Sangh added to the trip as darshan stops. */
    val tripSanghIds: List<String> = emptyList(),
)

// ---------- Basic lookups ----------

fun AppData.monk(id: String): Monk? = monks.firstOrNull { it.id == id }
fun AppData.tirth(id: String): Tirth? = tirths.firstOrNull { it.id == id }
fun AppData.sevaRequest(id: String): SevaRequest? = seva.firstOrNull { it.id == id }

/** Monks that should be visible (not rejected). */
fun AppData.visibleMonks(): List<Monk> = monks.filter { it.status != Status.REJECTED }

// ---------- Privacy-aware sighting queries ----------
// Every screen reads sightings through these, so a sangh's privacy setting is applied everywhere.

private const val APPROX_STEP = 0.05 // about 5 km

internal fun approx(v: Double): Double = Math.round(v / APPROX_STEP) * APPROX_STEP

private fun AppData.applyPrivacy(m: Monk?, list: List<Sighting>): List<Sighting> {
    if (m == null || isAdmin) return list
    return when (m.visibility) {
        Visibility.EXACT -> list
        Visibility.HIDDEN -> emptyList()
        Visibility.APPROXIMATE -> list.map { it.copy(lat = approx(it.lat), lng = approx(it.lng)) }
    }
}

fun AppData.sightingsFor(monkId: String): List<Sighting> =
    applyPrivacy(
        monk(monkId),
        sightings.filter { it.monkId == monkId && it.status != Status.REJECTED }.sortedByDescending { it.reportedAt },
    )

fun AppData.latestVerified(monkId: String): Sighting? =
    sightingsFor(monkId).firstOrNull { it.status == Status.VERIFIED }

/** Latest report of any non-rejected status. */
fun AppData.latestAny(monkId: String): Sighting? = sightingsFor(monkId).firstOrNull()

/** Verified walking path, oldest first. */
fun AppData.verifiedPath(monkId: String): List<Sighting> =
    sightingsFor(monkId).filter { it.status == Status.VERIFIED }.sortedBy { it.reportedAt }

fun AppData.pendingSightings(): List<Sighting> =
    sightings.filter { it.status == Status.PENDING }.sortedByDescending { it.reportedAt }

fun AppData.pendingNewTirths(): List<NewTirth> = newTirths.filter { it.status == Status.PENDING }

fun AppData.pendingTirthUpdates(): List<TirthUpdate> =
    tirthUpdates.filter { it.status == Status.PENDING }.sortedByDescending { it.submittedAt }

fun AppData.pendingSeva(): List<SevaRequest> =
    seva.filter { it.status == Status.PENDING }.sortedByDescending { it.createdAt }

fun AppData.openPrivacyRequests(): List<PrivacyRequest> =
    privacyRequests.filter { !it.resolved }.sortedByDescending { it.createdAt }

// ---------- Trust helpers ----------

private const val HOUR_MS = 60L * 60 * 1000

/** Reports older than a day are shown as "old" so nobody travels on stale information. */
fun Sighting.isStale(now: Long = System.currentTimeMillis()): Boolean = now - reportedAt > 24 * HOUR_MS

data class Jump(val km: Double, val hours: Double)

/**
 * Walking monks cover roughly 20-40 km a day. A report far from the previous one in too
 * little time is flagged for admins to double-check.
 */
fun AppData.suspiciousJump(s: Sighting): Jump? {
    val prev = sightings
        .filter { it.monkId == s.monkId && it.id != s.id && it.status != Status.REJECTED && it.reportedAt < s.reportedAt }
        .maxByOrNull { it.reportedAt } ?: return null
    val km = distanceKm(prev.lat, prev.lng, s.lat, s.lng)
    val hours = (s.reportedAt - prev.reportedAt) / HOUR_MS.toDouble()
    return if (km > 10 && km / maxOf(hours, 0.25) > 10.0) Jump(km, hours) else null
}

// ---------- Contributors ----------

data class Contributor(
    val name: String,
    val reports: Int,
    val verified: Int,
    val confirmations: Int,
    val tirthUpdates: Int,
    val pledges: Int,
) {
    val points: Int get() = reports * 10 + verified * 20 + confirmations * 2 + tirthUpdates * 15 + pledges * 5
    /** Share of this person's reports that were verified (0-100). */
    val accuracy: Int get() = if (reports == 0) 0 else verified * 100 / reports
    val level: String get() = levelFor(points)
}

fun levelFor(points: Int): String = when {
    points >= 500 -> "Seva Ratna"
    points >= 200 -> "Trusted contributor"
    points >= 50 -> "Active contributor"
    else -> "New contributor"
}

fun AppData.contributors(): List<Contributor> {
    fun key(n: String) = n.trim().lowercase()
    val display = LinkedHashMap<String, String>()
    fun see(n: String) { if (n.isNotBlank()) display.putIfAbsent(key(n), n.trim()) }

    val real = sightings.filter { !it.isSample }
    real.forEach { s -> see(s.reporter); s.confirmedBy.forEach { see(it) } }
    tirthUpdates.forEach { see(it.reporter) }
    seva.filter { !it.isSample }.forEach { r -> r.pledges.forEach { see(it.name) } }
    val realSeva = seva.filter { !it.isSample }

    return display.map { (k, name) ->
        Contributor(
            name = name,
            reports = real.count { key(it.reporter) == k },
            verified = real.count { key(it.reporter) == k && it.status == Status.VERIFIED },
            confirmations = real.count { s -> s.confirmedBy.any { key(it) == k } },
            tirthUpdates = tirthUpdates.count { key(it.reporter) == k && it.status == Status.VERIFIED },
            pledges = realSeva.sumOf { r -> r.pledges.count { key(it.name) == k } },
        )
    }.sortedByDescending { it.points }
}

fun AppData.myContributor(): Contributor? =
    contributors().firstOrNull { it.name.equals(userName.trim(), ignoreCase = true) }

/** Great-circle distance in kilometres. */
fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
        Math.sin(dLng / 2) * Math.sin(dLng / 2)
    return 2 * r * Math.asin(Math.sqrt(a))
}

// ---------- Live Vihar location ----------

const val LIVE_FRESH_MS = 3 * 60 * 60 * 1000L
const val LIVE_RECENT_MS = 15 * 60 * 1000L

/** The newest live location for a group, with the group's privacy setting applied. */
fun AppData.liveFor(monkId: String, now: Long = System.currentTimeMillis()): LiveShare? {
    val m = monk(monkId) ?: return null
    if (m.status == Status.REJECTED) return null
    val live = liveShares
        .filter { it.monkId == monkId && it.active && now - it.updatedAt < LIVE_FRESH_MS }
        .maxByOrNull { it.updatedAt } ?: return null
    if (isAdmin) return live
    return when (m.visibility) {
        Visibility.EXACT -> live
        Visibility.HIDDEN -> null
        Visibility.APPROXIMATE -> live.copy(lat = approx(live.lat), lng = approx(live.lng))
    }
}

fun AppData.myLiveShare(): LiveShare? = myLiveShareId?.let { id -> liveShares.firstOrNull { it.id == id && it.active } }

// ---------- Trip planner: Sangh near a stop or route ----------

const val TRIP_MAX_AGE_MS = 3 * 24 * 60 * 60 * 1000L

/** A Sangh's best known position, with the group's privacy setting applied. */
data class SanghPoint(val monk: Monk, val lat: Double, val lng: Double, val whenMs: Long, val live: Boolean, val place: String, val headingTo: String)

fun AppData.sanghPoint(m: Monk, now: Long = System.currentTimeMillis()): SanghPoint? {
    liveFor(m.id, now)?.let { return SanghPoint(m, it.lat, it.lng, it.updatedAt, true, "", "") }
    val s = latestVerified(m.id) ?: return null
    if (now - s.reportedAt > TRIP_MAX_AGE_MS) return null
    return SanghPoint(m, s.lat, s.lng, s.reportedAt, false, s.place, s.headingTo)
}

fun AppData.allSanghPoints(): List<SanghPoint> = visibleMonks().mapNotNull { sanghPoint(it) }

/** Distance in km from a point to a straight segment (flat-earth approximation, fine at yatra scale). */
fun distToSegmentKm(pLat: Double, pLng: Double, aLat: Double, aLng: Double, bLat: Double, bLng: Double): Double {
    val k = Math.cos(Math.toRadians((aLat + bLat) / 2))
    val ax = aLng * k; val ay = aLat; val bx = bLng * k; val by = bLat; val px = pLng * k; val py = pLat
    val dx = bx - ax; val dy = by - ay
    val len2 = dx * dx + dy * dy
    val t = if (len2 == 0.0) 0.0 else (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0.0, 1.0)
    return distanceKm(pLat, pLng, ay + t * dy, (ax + t * dx) / k)
}

data class SanghNear(val point: SanghPoint, val km: Double)

fun List<SanghPoint>.near(lat: Double, lng: Double, radiusKm: Double): List<SanghNear> =
    map { SanghNear(it, distanceKm(lat, lng, it.lat, it.lng)) }.filter { it.km <= radiusKm }.sortedBy { it.km }

fun List<SanghPoint>.alongRoute(route: List<Pair<Double, Double>>, radiusKm: Double): List<SanghNear> {
    if (route.isEmpty()) return emptyList()
    return map { sp ->
        val km = if (route.size == 1) distanceKm(route[0].first, route[0].second, sp.lat, sp.lng)
        else route.zipWithNext().minOf { (a, b) -> distToSegmentKm(sp.lat, sp.lng, a.first, a.second, b.first, b.second) }
        SanghNear(sp, km)
    }.filter { it.km <= radiusKm }.sortedBy { it.km }
}

// ---------- Vihar Dham ----------

fun AppData.dham(id: String): ViharDham? = dhams.firstOrNull { it.id == id }

/** Verified places for everyone, plus your own pending ones. Admins see every pending place too. */
fun AppData.visibleDhams(): List<ViharDham> = dhams.filter {
    it.status == Status.VERIFIED ||
        (it.status == Status.PENDING && (isAdmin || (userName.isNotBlank() && it.reporter.equals(userName, ignoreCase = true))))
}

fun AppData.pendingDhams(): List<ViharDham> = dhams.filter { it.status == Status.PENDING }

/** Full place line: area, village, city, taluka, district, state, pincode. */
fun Tirth.fullPlace(): String = listOf(
    area, village, city,
    if (taluka.isNotBlank()) "Tal. $taluka" else "",
    if (district.isNotBlank()) "Dist. $district" else "",
    state, pincode,
).filter { it.isNotBlank() }.distinct().joinToString(", ")

/** Short line used on cards: locality and city. */
fun Tirth.localityLine(): String = listOf(area, city).filter { it.isNotBlank() }.distinct().joinToString(", ")

/** Key that groups temples of one city. */
fun Tirth.cityKey(): String = city.trim().lowercase() + "|" + state.trim().lowercase()

/** Other temples in the same city, A to Z. */
fun AppData.templesInCity(t: Tirth): List<Tirth> =
    tirths.filter { it.cityKey() == t.cityKey() }.sortedBy { it.name.trim().lowercase() }
