package com.jainvihar.app.data

import kotlinx.serialization.Serializable

/** Verification tier for community-reported data. */
@Serializable
enum class Status { PENDING, VERIFIED, REJECTED }

@Serializable
enum class Facility(val label: String) {
    BHOJANSHALA("Bhojanshala"),
    DHARMSHALA("Dharmshala"),
    UPASHRAY("Upashray"),
    MEDICAL("Medical clinic"),
    LIBRARY("Library"),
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
    val stats: Stats = Stats(),
    val userName: String = "",
    val isAdmin: Boolean = false,
    /** Notify when a verified sighting is within [alertRadiusKm] of the user. */
    val alertsEnabled: Boolean = false,
    val alertRadiusKm: Int = 25,
    /** Sighting ids already notified, so each sighting alerts only once. */
    val notifiedSightingIds: List<String> = emptyList(),
)

// ---------- Queries ----------

fun AppData.monk(id: String): Monk? = monks.firstOrNull { it.id == id }
fun AppData.tirth(id: String): Tirth? = tirths.firstOrNull { it.id == id }

/** Monks that should be visible (not rejected). */
fun AppData.visibleMonks(): List<Monk> = monks.filter { it.status != Status.REJECTED }

fun AppData.sightingsFor(monkId: String): List<Sighting> =
    sightings.filter { it.monkId == monkId && it.status != Status.REJECTED }
        .sortedByDescending { it.reportedAt }

fun AppData.latestVerified(monkId: String): Sighting? =
    sightingsFor(monkId).firstOrNull { it.status == Status.VERIFIED }

/** Latest report of any non-rejected status. */
fun AppData.latestAny(monkId: String): Sighting? = sightingsFor(monkId).firstOrNull()

/** Verified walking path, oldest first. */
fun AppData.verifiedPath(monkId: String): List<Sighting> =
    sightingsFor(monkId).filter { it.status == Status.VERIFIED }.sortedBy { it.reportedAt }

fun AppData.pendingSightings(): List<Sighting> =
    sightings.filter { it.status == Status.PENDING }.sortedByDescending { it.reportedAt }

fun AppData.pendingTirthUpdates(): List<TirthUpdate> =
    tirthUpdates.filter { it.status == Status.PENDING }.sortedByDescending { it.submittedAt }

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
