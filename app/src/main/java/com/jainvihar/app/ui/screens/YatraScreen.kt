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
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Button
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
import com.jainvihar.app.data.Tirth
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.formatKm
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.openRoute
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.Saffron
import kotlinx.coroutines.launch

/** Orders stops so each next Tirth is the closest unvisited one (a simple, sensible yatra order). */
private fun orderStops(start: Pair<Double, Double>?, tirths: List<Tirth>): List<Tirth> {
    if (tirths.size <= 1) return tirths
    val remaining = tirths.toMutableList()
    val out = mutableListOf<Tirth>()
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

    val saved = data.tirths.filter { it.id in data.savedTirthIds }
    val ordered = orderStops(me, saved)

    // Straight-line leg distances (a guide only; the map app shows real road distance).
    val legs = ordered.mapIndexed { i, t ->
        val from: Pair<Double, Double>? = if (i == 0) me else ordered[i - 1].let { it.lat to it.lng }
        from?.let { distanceKm(it.first, it.second, t.lat, t.lng) }
    }
    val total = legs.filterNotNull().sum()

    ScreenScaffold(title = tr("Plan your Yatra"), subtitle = tr("Saved Tirths in a sensible order"), onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (saved.isEmpty()) {
                EmptyState(
                    "No Tirths saved yet",
                    "Tap the bookmark on any Tirth in the directory. They will appear here as a route you can open in your map app.",
                )
            } else {
                SectionCard {
                    Text("${saved.size} Tirth${if (saved.size == 1) "" else "s"} · about ${formatKm(total)} in a straight line", style = MaterialTheme.typography.titleMedium)
                    Text(
                        tr("Order is nearest-next. Distances are straight-line estimates. Your map app shows real road distance and time."),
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
                            val stops = buildList {
                                me?.let { add(it) }
                                ordered.forEach { add(it.lat to it.lng) }
                            }.take(10)
                            if (ordered.size > 9) Toast.makeText(context, "Map apps allow about 9 stops. Showing the first ones.", Toast.LENGTH_LONG).show()
                            openRoute(context, stops)
                        }) {
                            Icon(Icons.Filled.Route, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Open route in Maps"))
                        }
                    }
                }

                ordered.forEachIndexed { i, t ->
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onOpenTirth(t.id) }) {
                            Box(
                                Modifier.size(30.dp).clip(CircleShape).background(Saffron),
                                contentAlignment = Alignment.Center,
                            ) { Text("${i + 1}", style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t.name, style = MaterialTheme.typography.titleMedium)
                                val leg = legs[i]
                                Text(
                                    "${t.city}, ${t.state}" + (leg?.let { " · ${formatKm(it)} from ${if (i == 0) "you" else "previous stop"}" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall, color = Muted,
                                )
                            }
                            IconButton(onClick = { Repo.toggleSavedTirth(t.id) }) {
                                Icon(Icons.Filled.BookmarkRemove, "Remove from yatra")
                            }
                        }
                    }
                }
            }
            BottomSpace()
        }
    }
}
