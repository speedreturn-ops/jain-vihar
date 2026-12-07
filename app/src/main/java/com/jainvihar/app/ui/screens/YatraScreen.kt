@file:OptIn(ExperimentalLayoutApi::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TempleHindu
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.EventKind
import com.jainvihar.app.data.ItinDay
import com.jainvihar.app.data.PlanOptions
import com.jainvihar.app.data.PlanStop
import com.jainvihar.app.data.SanghNear
import com.jainvihar.app.data.buildItinerary
import com.jainvihar.app.data.clockText
import com.jainvihar.app.data.toShareText
import com.jainvihar.app.data.Tirth
import com.jainvihar.app.data.allSanghPoints
import com.jainvihar.app.data.alongRoute
import com.jainvihar.app.data.near
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.sanghPoint
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.formatKm
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.openRoute
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.VerifiedGreen
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.Saffron
import kotlinx.coroutines.launch

private data class Stop(
    val key: String,
    val name: String,
    val sub: String,
    val lat: Double,
    val lng: Double,
    val tirthId: String? = null,
    val monkId: String? = null,
)

/** Orders stops so each next one is the closest unvisited stop (a simple, sensible yatra order). */
private fun orderStops(start: Pair<Double, Double>?, stops: List<Stop>): List<Stop> {
    if (stops.size <= 1) return stops
    val remaining = stops.toMutableList()
    val out = mutableListOf<Stop>()
    var cur: Pair<Double, Double> = start ?: remaining.removeAt(0).also { out += it }.let { it.lat to it.lng }
    while (remaining.isNotEmpty()) {
        val next = remaining.minByOrNull { distanceKm(cur.first, cur.second, it.lat, it.lng) } ?: break
        remaining.remove(next)
        out += next
        cur = next.lat to next.lng
    }
    return out
}

@Composable
private fun SanghRow(n: SanghNear, added: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val p = n.point
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(p.monk.displayName + if (p.monk.isSample) " (demo)" else "", style = MaterialTheme.typography.titleSmall)
            val where = if (p.live) "Live" else p.place.ifBlank { "Reported" }
            Text(
                "$where · ${formatKm(n.km)} away · ${timeAgo(p.whenMs)}" + if (p.headingTo.isNotBlank()) " · heading to ${p.headingTo}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = if (p.live) VerifiedGreen else Muted,
            )
        }
        IconButton(onClick = { openDirections(context, p.lat, p.lng, p.monk.displayName) }) { Icon(Icons.Filled.Directions, "Directions") }
        IconButton(onClick = onToggle) {
            Icon(if (added) Icons.Filled.RemoveCircle else Icons.Filled.AddCircle, if (added) "Remove darshan stop" else "Add darshan stop")
        }
    }
}

@Composable
private fun DayCard(day: ItinDay, onOpenTirth: (String) -> Unit) {
    SectionCard {
        Text(
            "Day ${day.number} · ${formatKm(day.km)} · ${"%.1f".format(day.driveHours)} h driving",
            style = MaterialTheme.typography.titleMedium,
        )
        day.events.forEach { e ->
            val icon = when (e.kind) {
                EventKind.START -> Icons.Filled.PlayArrow
                EventKind.DRIVE -> Icons.Filled.DirectionsCar
                EventKind.DARSHAN -> Icons.Filled.TempleHindu
                EventKind.LUNCH -> Icons.Filled.Restaurant
                EventKind.DINNER_STAY -> Icons.Filled.Hotel
                EventKind.END -> Icons.Filled.Flag
            }
            Row(
                Modifier.fillMaxWidth().clickable(enabled = e.tirthId != null) { e.tirthId?.let(onOpenTirth) },
                verticalAlignment = Alignment.Top,
            ) {
                Text(clockText(e.minutes), style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.width(64.dp).padding(top = 3.dp))
                Icon(icon, null, Modifier.size(20.dp).padding(top = 2.dp), tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.title, style = MaterialTheme.typography.titleSmall)
                    if (e.detail.isNotBlank()) Text(e.detail, style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
    }
}

@Composable
fun YatraScreen(onBack: () -> Unit, onOpenTirth: (String) -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var me by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var locating by remember { mutableStateOf(false) }

    fun locate() {
        locating = true
        scope.launch {
            val loc = currentLocation(context)
            locating = false
            if (loc == null) Toast.makeText(context, "Couldn't get your location", Toast.LENGTH_SHORT).show()
            else me = loc.latitude to loc.longitude
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locate()
    }

    val radius = data.tripRadiusKm.toDouble()
    val sangh = data.allSanghPoints()
    val tirthStops = data.tirths.filter { it.id in data.savedTirthIds }
        .map { Stop("t-${it.id}", it.name, "${it.city}, ${it.state}", it.lat, it.lng, tirthId = it.id) }
    val sanghStops = data.tripSanghIds.mapNotNull { id ->
        val m = data.monk(id) ?: return@mapNotNull null
        val sp = data.sanghPoint(m) ?: return@mapNotNull null
        Stop("m-$id", m.displayName, (if (sp.live) "Live location" else "Last seen " + sp.place.ifBlank { "reported" }) + " · " + timeAgo(sp.whenMs), sp.lat, sp.lng, monkId = id)
    }
    val saved = tirthStops + sanghStops
    val planStops = saved.map { st ->
        PlanStop(st.key, st.name, st.lat, st.lng, data.tirths.firstOrNull { it.id == st.tirthId }?.facilities.orEmpty(), st.tirthId)
    }
    val itin = buildItinerary(me, planStops, data.tirths, PlanOptions(maxKmPerDay = data.tripMaxKmPerDay))
    val ordered = itin.ordered.mapNotNull { p -> saved.firstOrNull { it.key == p.key } }

    val routePoints = buildList {
        me?.let { add(it) }
        ordered.forEach { add(it.lat to it.lng) }
    }
    // Sangh on the way, but not already listed under a stop.
    val nearStops = ordered.flatMap { st -> sangh.near(st.lat, st.lng, radius).map { it.point.monk.id } }.toSet()
    val onTheWay = sangh.alongRoute(routePoints, radius).filter { it.point.monk.id !in nearStops && it.point.monk.id !in data.tripSanghIds }

    val legs = ordered.mapIndexed { i, t ->
        val from: Pair<Double, Double>? = if (i == 0) me else ordered[i - 1].let { it.lat to it.lng }
        from?.let { distanceKm(it.first, it.second, t.lat, t.lng) }
    }
    val total = legs.filterNotNull().sum()

    ScreenScaffold(title = tr("Plan your trip"), subtitle = tr("Tirths and Sangh darshan on the way"), onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (tirthStops.isEmpty() && sanghStops.isEmpty()) {
                EmptyState(
                    "No Tirths saved yet",
                    "Tap the bookmark on any Tirth in the directory. They will appear here as a route, with the Maharaj Ji and Mata Ji near each stop.",
                )
            } else {
                SectionCard {
                    Text("${ordered.size} stop${if (ordered.size == 1) "" else "s"} · about ${formatKm(total)} in a straight line", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = data.tripStart, onValueChange = { Repo.setTripStart(it) },
                        label = { Text(tr("Trip dates (optional)")) }, placeholder = { Text("e.g. 12–16 Jan") },
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    Text(tr("Show Sangh within"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 25, 50, 100).forEach { km ->
                            FilterChip(selected = data.tripRadiusKm == km, onClick = { Repo.setTripRadius(km) }, label = { Text("$km km") })
                        }
                    }
                    Text(tr("Driving per day"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(200, 300, 400).forEach { km ->
                            FilterChip(selected = data.tripMaxKmPerDay == km, onClick = { Repo.setTripMaxKm(km) }, label = { Text("up to $km km") })
                        }
                    }
                    Text(
                        tr("Order is nearest-next. Distances are straight-line estimates. Maharaj Ji and Mata Ji keep moving, so check the latest location again just before you travel."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = {
                            if (me != null) me = null
                            else if (hasLocationPermission(context)) locate()
                            else permLauncher.launch(LocationPermissions)
                        }) {
                            Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (locating) "Locating…" else if (me != null) "Starting from me ✓" else "Start from my location")
                        }
                        Button(onClick = {
                            val stops = routePoints.take(10)
                            if (routePoints.size > 10) Toast.makeText(context, "Map apps allow about 9 stops. Showing the first ones.", Toast.LENGTH_LONG).show()
                            openRoute(context, stops)
                        }) {
                            Icon(Icons.Filled.Route, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Open route in Maps"))
                        }
                        OutlinedButton(onClick = {
                            val text = itin.toShareText("Jain Vihar trip plan", data.tripStart)
                            context.startActivity(
                                android.content.Intent.createChooser(
                                    android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text),
                                    "Share trip",
                                ),
                            )
                        }) {
                            Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Share"))
                        }
                    }
                }

                SectionCard {
                    Text(tr("Your itinerary"), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${itin.days.size} day${if (itin.days.size == 1) "" else "s"} · ${itin.nights} night${if (itin.nights == 1) "" else "s"} · about ${formatKm(itin.totalKm)} by road · about ${"%.1f".format(itin.totalDriveHours)} h driving",
                        style = MaterialTheme.typography.titleSmall, color = com.jainvihar.app.ui.theme.VerifiedGreen,
                    )
                    Text(
                        tr("Road distance is estimated (straight line × 1.3) at about 45 km/h including small breaks, starting 7:00 am. Real road time can differ. Check stay and Bhojanshala timings by phone."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
                itin.days.forEach { day -> DayCard(day, onOpenTirth) }

                if (itin.suggestions.isNotEmpty()) {
                    SectionCard {
                        Text(tr("Also near your route"), style = MaterialTheme.typography.titleMedium)
                        Text(tr("Tirths close to your route that are not on your trip yet. Tap + to add."), style = MaterialTheme.typography.bodySmall, color = Muted)
                        itin.suggestions.forEach { sg ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).clickable { onOpenTirth(sg.tirth.id) }) {
                                    Text(sg.tirth.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${sg.tirth.city}, ${sg.tirth.state} · about ${formatKm(sg.offRouteKm)} off your route",
                                        style = MaterialTheme.typography.bodySmall, color = Muted,
                                    )
                                }
                                IconButton(onClick = { Repo.toggleSavedTirth(sg.tirth.id) }) { Icon(Icons.Filled.AddCircle, "Add to trip") }
                            }
                        }
                    }
                }

                SectionCard {
                    Text(tr("Need a cab for this trip?"), style = MaterialTheme.typography.titleMedium)
                    Text(
                        tr("Contacts of taxi agencies will appear here soon, so you can call and book from the app."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }

                Text(tr("Stops and Sangh near each stop"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                ordered.forEachIndexed { i, st ->
                    SectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(enabled = st.tirthId != null) { st.tirthId?.let(onOpenTirth) },
                        ) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(if (st.monkId != null) VerifiedGreen else Saffron),
                                contentAlignment = Alignment.Center,
                            ) { Text("${i + 1}", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(st.name, style = MaterialTheme.typography.titleMedium)
                                val leg = legs[i]
                                Text(
                                    st.sub + (leg?.let { " · ${formatKm(it)} from ${if (i == 0) "you" else "previous stop"}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall, color = Muted,
                                )
                            }
                            IconButton(onClick = {
                                st.tirthId?.let { Repo.toggleSavedTirth(it) }
                                st.monkId?.let { Repo.toggleTripSangh(it) }
                            }) { Icon(Icons.Filled.BookmarkRemove, "Remove from yatra") }
                        }
                        if (st.tirthId != null) {
                            val here = sangh.near(st.lat, st.lng, radius).filter { it.point.monk.id !in data.tripSanghIds }
                            if (here.isEmpty()) {
                                Text("No Maharaj Ji or Mata Ji reported within ${data.tripRadiusKm} km.", style = MaterialTheme.typography.bodySmall, color = Muted)
                            } else {
                                Text("Maharaj Ji / Mata Ji near here (${here.size})", style = MaterialTheme.typography.labelLarge, color = VerifiedGreen)
                                here.forEach { n -> SanghRow(n, added = false, onToggle = { Repo.toggleTripSangh(n.point.monk.id) }) }
                            }
                        }
                    }
                }

                if (onTheWay.isNotEmpty()) {
                    SectionCard {
                        Text("On the way (${onTheWay.size})", style = MaterialTheme.typography.titleMedium)
                        Text("Within ${data.tripRadiusKm} km of your route between stops. Tap + to add a darshan stop.", style = MaterialTheme.typography.bodySmall, color = Muted)
                        onTheWay.forEach { n -> SanghRow(n, added = false, onToggle = { Repo.toggleTripSangh(n.point.monk.id) }) }
                    }
                }
            }
            BottomSpace()
        }
    }
}
