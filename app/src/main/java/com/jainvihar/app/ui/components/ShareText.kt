package com.jainvihar.app.ui.components

import com.jainvihar.app.data.shownFacilities
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.jainvihar.app.data.Monk
import com.jainvihar.app.data.Sighting
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.Tirth
import java.util.Locale

fun mapLink(lat: Double, lng: Double): String =
    String.format(Locale.US, "https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=14/%.5f/%.5f", lat, lng, lat, lng)

/** A tidy, forward-friendly message for WhatsApp / SMS that always says whether it is verified. */
fun sightingShareText(m: Monk, s: Sighting): String = buildString {
    append("🙏 Jai Jinendra\n")
    append("${m.displayName} (${m.thana} in Sangh)\n")
    append("📍 ${s.place}\n")
    if (s.headingTo.isNotBlank()) append("➡️ Heading to ${s.headingTo}\n")
    append("🕒 ${timeAgo(s.reportedAt)}\n")
    append(if (s.status == Status.VERIFIED) "✅ Verified by admin\n" else "⏳ Not yet verified\n")
    append(mapLink(s.lat, s.lng)).append('\n')
    append("Please confirm locally before travelling. Shared via Jain Vihar app.")
}

fun tirthShareText(t: Tirth): String = buildString {
    append("🙏 ${t.name}\n")
    append("${t.city}, ${t.state}\n")
    if (t.shownFacilities.isNotEmpty()) append("Facilities: ${t.shownFacilities.joinToString { it.label }}\n")
    if (t.phone.isNotBlank()) append("Office: ${t.phone}\n")
    append(mapLink(t.lat, t.lng)).append('\n')
    append("Shared via Jain Vihar app.")
}

/** Digits only, with India's +91 added to 10-digit numbers (needed for WhatsApp links). */
fun whatsAppNumber(phone: String): String {
    val d = phone.filter { it.isDigit() }
    return when {
        d.length == 10 -> "91$d"
        d.length == 11 && d.startsWith("0") -> "91" + d.drop(1)
        else -> d
    }
}

fun openWhatsApp(context: Context, phone: String, text: String) {
    val uri = Uri.parse("https://wa.me/${whatsAppNumber(phone)}?text=${Uri.encode(text)}")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "WhatsApp not found", Toast.LENGTH_SHORT).show()
    }
}

/** Opens a multi-stop driving route (first = start, last = destination) in the user's map app. */
fun openRoute(context: Context, stops: List<Pair<Double, Double>>) {
    if (stops.isEmpty()) return
    val dest = stops.last()
    val way = stops.dropLast(1).drop(1).joinToString("|") { "${it.first},${it.second}" }
    val origin = if (stops.size >= 2) "&origin=${stops.first().first},${stops.first().second}" else ""
    val url = "https://www.google.com/maps/dir/?api=1&destination=${dest.first},${dest.second}$origin" +
        (if (way.isNotEmpty()) "&waypoints=${Uri.encode(way)}" else "") + "&travelmode=driving"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        openDirections(context, dest.first, dest.second, "Destination")
    }
}
