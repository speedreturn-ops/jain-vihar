@file:OptIn(ExperimentalMaterial3Api::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.data.shownFacilities
import androidx.compose.foundation.layout.height
import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Facility
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Tirth
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.FacilityBadge
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.facilityIcon
import com.jainvihar.app.ui.components.formatKm
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.Saffron
import kotlinx.coroutines.launch

@Composable
fun TirthListScreen(onOpenTirth: (String) -> Unit, onPlanYatra: () -> Unit, onAddTirth: () -> Unit, onOpenDhams: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf<String?>(null) }
    var facilityName by rememberSaveable { mutableStateOf<String?>(null) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var myLat by remember { mutableStateOf<Double?>(null) }
    var myLng by remember { mutableStateOf<Double?>(null) }
    var locating by remember { mutableStateOf(false) }
    val facility = facilityName?.let { Facility.valueOf(it) }

    fun locate() {
        locating = true
        scope.launch {
            val loc = currentLocation(context)
            locating = false
            if (loc == null) Toast.makeText(context, "Couldn't get your location", Toast.LENGTH_SHORT).show()
            else { myLat = loc.latitude; myLng = loc.longitude }
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locate()
    }

    val states = data.tirths.map { it.state }.distinct().sorted()
    val q = query.trim()
    val lat = myLat
    val lng = myLng
    val results = data.tirths
        .filter { t -> q.isEmpty() || t.name.contains(q, true) || t.city.contains(q, true) || t.state.contains(q, true) }
        .filter { state == null || it.state == state }
        .filter { facility == null || facility in it.facilities }
        .filter { !savedOnly || it.id in data.savedTirthIds }
        .let { list ->
            if (lat != null && lng != null) list.sortedBy { distanceKm(lat, lng, it.lat, it.lng) } else list.sortedBy { it.name.trim().lowercase() }
        }

    ScreenScaffold(
        title = tr("Tirth Directory"),
        subtitle = tr("Pilgrimage sites, lodging & bhojan"),
        topLevel = true,
        actions = {
            IconButton(onClick = onAddTirth) { Icon(Icons.Filled.Add, "Add a new Tirth") }
        },
        floatingActionButton = {
            androidx.compose.material3.ExtendedFloatingActionButton(
                onClick = onPlanYatra,
                icon = { Icon(Icons.Filled.Route, null) },
                text = { Text(tr("Plan trip") + if (data.savedTirthIds.isNotEmpty()) " (${data.savedTirthIds.size})" else "") },
                containerColor = MaterialTheme.colorScheme.primary,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text(tr("Search Tirth, city or state")) },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(selected = false, onClick = onOpenDhams, label = { Text(tr("Vihar Dham")) })
                    }
                    item {
                        FilterChip(
                            selected = myLat != null,
                            onClick = {
                                if (myLat != null) { myLat = null; myLng = null }
                                else if (hasLocationPermission(context)) locate()
                                else permLauncher.launch(LocationPermissions)
                            },
                            label = { Text(if (locating) "Locating…" else "Nearest to me") },
                            leadingIcon = { Icon(Icons.Filled.NearMe, null, Modifier.size(18.dp)) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = savedOnly,
                            onClick = { savedOnly = !savedOnly },
                            label = { Text("Saved (${data.savedTirthIds.size})") },
                            leadingIcon = { Icon(Icons.Filled.Bookmark, null, Modifier.size(18.dp)) },
                        )
                    }
                    item {
                        FilterChip(selected = state == null, onClick = { state = null }, label = { Text(tr("All states")) })
                    }
                    items(states) { s ->
                        FilterChip(selected = state == s, onClick = { state = if (state == s) null else s }, label = { Text(s) })
                    }
                }
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(Facility.shown) { f ->
                        FilterChip(
                            selected = facility == f,
                            onClick = { facilityName = if (facility == f) null else f.name },
                            label = { Text(tr(f.label)) },
                            leadingIcon = { Icon(facilityIcon(f), null, Modifier.size(18.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        )
                    }
                }
            }
            if (results.isEmpty()) {
                item {
                    EmptyState(
                        if (savedOnly) "No saved Tirths yet" else "No Tirths match",
                        if (savedOnly) "Tap the bookmark on a Tirth to save it for your yatra." else "Try a different name, state or facility.",
                    )
                }
            }
            items(results, key = { it.id }) { t ->
                val firstOfLetter = lat == null &&
                    results.indexOfFirst { it.name.trim().take(1).uppercase() == t.name.trim().take(1).uppercase() } == results.indexOf(t)
                if (firstOfLetter) {
                    Text(
                        t.name.trim().take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(start = 20.dp, top = 6.dp),
                    )
                }
                val km = if (lat != null && lng != null) distanceKm(lat, lng, t.lat, t.lng) else null
                TirthCard(
                    t = t,
                    km = km,
                    saved = t.id in data.savedTirthIds,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    onToggleSaved = { Repo.toggleSavedTirth(t.id) },
                ) { onOpenTirth(t.id) }
            }
        }
    }
}

@Composable
private fun TirthCard(
    t: Tirth,
    km: Double?,
    saved: Boolean,
    modifier: Modifier = Modifier,
    onToggleSaved: () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        t.photoPath?.let { p ->
            coil.compose.AsyncImage(
                model = java.io.File(p), contentDescription = t.name,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(130.dp),
            )
        }
        Column(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(t.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOf("${t.city}, ${t.state}", t.sect).filter { it.isNotBlank() }.joinToString(" · ") +
                            (km?.let { " · ${formatKm(it)} away" } ?: ""),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
                IconButton(onClick = onToggleSaved) {
                    Icon(
                        if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = if (saved) "Remove from saved" else "Save for yatra",
                        tint = if (saved) Saffron else Muted,
                    )
                }
            }
            if (t.shownFacilities.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    t.shownFacilities.take(7).forEach { FacilityBadge(it, size = 28) }
                }
            }
        }
    }
}
