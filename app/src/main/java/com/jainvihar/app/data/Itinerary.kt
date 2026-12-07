package com.jainvihar.app.data

import java.util.Locale

/** A place on the trip. [facilities] is empty for a Sangh darshan stop. */
data class PlanStop(
    val key: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val facilities: List<Facility> = emptyList(),
    val tirthId: String? = null,
)

data class PlanOptions(
    val maxKmPerDay: Int = 300,
    val startMinutes: Int = 7 * 60,
    val speedKmh: Double = 45.0,
    val roadFactor: Double = 1.3,
    val darshanMinutes: Int = 90,
)

enum class EventKind { START, DRIVE, DARSHAN, LUNCH, DINNER_STAY, END }

data class ItinEvent(
    val minutes: Int,
    val kind: EventKind,
    val title: String,
    val detail: String = "",
    val tirthId: String? = null,
)

data class ItinDay(val number: Int, val events: List<ItinEvent>, val km: Double, val driveHours: Double, val nightAt: String?)

data class NearbySuggestion(val tirth: Tirth, val offRouteKm: Double)

data class Itinerary(
    val ordered: List<PlanStop>,
    val days: List<ItinDay>,
    val totalKm: Double,
    val totalDriveHours: Double,
    val suggestions: List<NearbySuggestion>,
) {
    val nights: Int get() = (days.size - 1).coerceAtLeast(0)
}

fun clockText(minutes: Int): String {
    val m = minutes % (24 * 60)
    val h = m / 60
    val ap = if (h >= 12) "pm" else "am"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return String.format(Locale.US, "%d:%02d %s", h12, m % 60, ap)
}

/** Shortest-looking open route: nearest-next, then 2-opt improvement. [start] stays first when given. */
fun bestOrder(start: Pair<Double, Double>?, stops: List<PlanStop>): List<PlanStop> {
    if (stops.size <= 1) return stops
    fun d(a: PlanStop, b: PlanStop) = distanceKm(a.lat, a.lng, b.lat, b.lng)
    val origin = start?.let { PlanStop("start", "Start", it.first, it.second) }
    // nearest-next
    val remaining = stops.toMutableList()
    val path = mutableListOf<PlanStop>()
    if (origin != null) path += origin else path += remaining.removeAt(0)
    while (remaining.isNotEmpty()) {
        val last = path.last()
        val next = remaining.minByOrNull { d(last, it) } ?: break
        remaining.remove(next); path += next
    }
    // 2-opt (the first point stays fixed)
    var improved = true
    var guard = 0
    while (improved && guard++ < 50) {
        improved = false
        for (i in 1 until path.size - 1) {
            for (j in i + 1 until path.size) {
                val before = d(path[i - 1], path[i]) + if (j + 1 < path.size) d(path[j], path[j + 1]) else 0.0
                val after = d(path[i - 1], path[j]) + if (j + 1 < path.size) d(path[i], path[j + 1]) else 0.0
                if (after + 1e-6 < before) {
                    path.subList(i, j + 1).reverse()
                    improved = true
                }
            }
        }
    }
    return if (origin != null) path.drop(1) else path
}

private fun hasStay(t: Tirth) = Facility.DHARMSHALA in t.facilities || Facility.UPASHRAY in t.facilities
private fun hasFood(t: Tirth) = Facility.BHOJANSHALA in t.facilities || Facility.AYAMBIL in t.facilities

private fun nearestTirth(all: List<Tirth>, lat: Double, lng: Double, maxKm: Double, ok: (Tirth) -> Boolean): Pair<Tirth, Double>? =
    all.filter(ok).map { it to distanceKm(lat, lng, it.lat, it.lng) }.filter { it.second <= maxKm }.minByOrNull { it.second }

private fun nearestName(all: List<Tirth>, lat: Double, lng: Double): String =
    all.minByOrNull { distanceKm(lat, lng, it.lat, it.lng) }?.let { "${it.city}" } ?: "the area"

/** Builds a day-by-day plan: driving, darshan, lunch, dinner and night stay. Distances are estimates. */
fun buildItinerary(
    start: Pair<Double, Double>?,
    stops: List<PlanStop>,
    allTirths: List<Tirth>,
    opt: PlanOptions = PlanOptions(),
): Itinerary {
    val ordered = bestOrder(start, stops)
    if (ordered.isEmpty()) return Itinerary(emptyList(), emptyList(), 0.0, 0.0, emptyList())

    val days = mutableListOf<ItinDay>()
    var events = mutableListOf<ItinEvent>()
    var clock = opt.startMinutes
    var dayKm = 0.0
    var totalKm = 0.0
    var lunchDone = false
    var dayNo = 1

    fun road(a: Pair<Double, Double>, b: Pair<Double, Double>) = distanceKm(a.first, a.second, b.first, b.second) * opt.roadFactor

    fun endDay(at: Pair<Double, Double>, stop: PlanStop?, final: Boolean) {
        var nightAt: String? = null
        if (!final) {
            val tirthHere = stop?.tirthId?.let { id -> allTirths.firstOrNull { it.id == id } }
            val stayTirth: Pair<Tirth, Double>? =
                if (tirthHere != null && hasStay(tirthHere)) tirthHere to 0.0
                else nearestTirth(allTirths, at.first, at.second, 40.0) { hasStay(it) }
            val title: String
            val detail: String
            if (stayTirth != null) {
                val (t, km) = stayTirth
                nightAt = t.name
                title = "Night stay: ${t.name}"
                val food = if (hasFood(t)) "Dinner at the Bhojanshala." else "Dinner in ${t.city}."
                detail = (if (km > 1) "About ${"%.0f".format(Locale.US, km)} km from where you stop. " else "") + "Dharmshala / Upashray available. $food Please book in advance."
            } else {
                val near = nearestName(allTirths, at.first, at.second)
                nightAt = "near $near"
                title = "Night stay: a town near $near"
                detail = "No Jain Dharmshala found close by in the app. Ask the local sangh, or book a hotel with pure-veg food. Dinner there."
            }
            events += ItinEvent(maxOf(clock, 18 * 60), EventKind.DINNER_STAY, title, detail, stayTirth?.first?.id)
        } else {
            events += ItinEvent(clock, EventKind.END, "Trip ends", "Jai Jinendra 🙏")
        }
        days += ItinDay(dayNo, events.toList(), dayKm, dayKm / opt.speedKmh, nightAt)
        events = mutableListOf()
        dayNo++
        dayKm = 0.0
        clock = opt.startMinutes
        lunchDone = false
        if (!final) events += ItinEvent(clock, EventKind.START, "Set out for the day")
    }

    fun addLunch(at: Pair<Double, Double>) {
        val food = nearestTirth(allTirths, at.first, at.second, 30.0) { hasFood(it) }
        if (food != null) {
            val (t, km) = food
            events += ItinEvent(clock, EventKind.LUNCH, "Lunch: ${t.name}", (if (km > 1) "About ${"%.0f".format(Locale.US, km)} km off your route. " else "") + "Bhojanshala / Ayambil available. Call ahead to confirm timings.", t.id)
        } else {
            events += ItinEvent(clock, EventKind.LUNCH, "Lunch break", "No Jain Bhojanshala found nearby in the app. Look for a pure-veg restaurant or ask the local sangh.")
        }
        clock += 45
        lunchDone = true
    }

    var pos: Pair<Double, Double> = start ?: (ordered.first().lat to ordered.first().lng)
    events += ItinEvent(clock, EventKind.START, if (start != null) "Start from your location" else "Start at ${ordered.first().name}")

    for ((index, stop) in ordered.withIndex()) {
        val target = stop.lat to stop.lng
        val skipDrive = start == null && index == 0
        if (!skipDrive) {
            val from = pos
            val legKm = road(from, target)
            var covered = 0.0
            var guard = 0
            while (covered < legKm - 0.05 && guard++ < 200) {
                val frac = if (legKm == 0.0) 1.0 else covered / legKm
                val here = (from.first + (target.first - from.first) * frac) to (from.second + (target.second - from.second) * frac)
                if (!lunchDone && clock >= 12 * 60 + 30) { addLunch(here); continue }
                val capKm = opt.maxKmPerDay - dayKm
                val duskKm = (19 * 60 - clock) / 60.0 * opt.speedKmh
                if (capKm < 1.0 || duskKm < 1.0) { pos = here; endDay(here, null, false); continue }
                val lunchKm = if (lunchDone) Double.MAX_VALUE else (12 * 60 + 30 - clock) / 60.0 * opt.speedKmh
                val step = minOf(legKm - covered, capKm, duskKm, lunchKm.coerceAtLeast(0.5))
                val startClock = clock
                val after = covered + step
                val dest = if (after >= legKm - 0.05) "${stop.name}" else null
                events += ItinEvent(
                    startClock, EventKind.DRIVE,
                    "Drive ${"%.0f".format(Locale.US, step)} km" + (dest?.let { " to $it" } ?: ""),
                    "About ${"%.1f".format(Locale.US, step / opt.speedKmh)} h",
                )
                clock += (step / opt.speedKmh * 60).toInt()
                dayKm += step; totalKm += step; covered = after
            }
            pos = target
        }
        events += ItinEvent(clock, EventKind.DARSHAN, "Darshan: ${stop.name}", "About ${"%.1f".format(Locale.US, opt.darshanMinutes / 60.0)} h", stop.tirthId)
        clock += opt.darshanMinutes
        val last = index == ordered.lastIndex
        if (last) endDay(pos, stop, true)
        else if (clock >= 16 * 60 + 30) endDay(pos, stop, false)
    }

    // Tirths close to the route that are not on the trip
    val routePts = buildList { start?.let { add(it) }; ordered.forEach { add(it.lat to it.lng) } }
    val chosen = ordered.mapNotNull { it.tirthId }.toSet()
    val suggestions = allTirths.filter { it.id !in chosen }.mapNotNull { t ->
        val off = if (routePts.size == 1) distanceKm(routePts[0].first, routePts[0].second, t.lat, t.lng)
        else routePts.zipWithNext().minOf { (a, b) -> distToSegmentKm(t.lat, t.lng, a.first, a.second, b.first, b.second) }
        if (off <= 25.0) NearbySuggestion(t, off) else null
    }.sortedBy { it.offRouteKm }.take(8)

    return Itinerary(ordered, days, totalKm, totalKm / opt.speedKmh, suggestions)
}

fun Itinerary.toShareText(title: String, startNote: String): String = buildString {
    append("🙏 $title")
    if (startNote.isNotBlank()) append(" ($startNote)")
    append("\n${days.size} day(s) · about ${"%.0f".format(Locale.US, totalKm)} km · about ${"%.1f".format(Locale.US, totalDriveHours)} h driving (estimates)\n")
    days.forEach { d ->
        append("\nDay ${d.number} — ${"%.0f".format(Locale.US, d.km)} km\n")
        d.events.forEach { e -> append("${clockText(e.minutes)}  ${e.title}\n") }
    }
    append("\nPlease confirm Sangh locations and stay/food timings locally before travelling. Made with Jain Vihar app.")
}
