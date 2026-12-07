@file:OptIn(ExperimentalMaterial3Api::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.theme.PendingGrey
import com.jainvihar.app.ui.theme.VerifiedSoft
import com.jainvihar.app.ui.theme.VerifiedGreen
import com.jainvihar.app.data.liveFor
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Directions
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.jainvihar.app.data.Monk
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Sighting
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.Visibility
import com.jainvihar.app.data.isStale
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.data.latestAny
import com.jainvihar.app.data.latestVerified
import com.jainvihar.app.data.visibleMonks
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.StatusChip
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.formatKm
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import kotlinx.coroutines.launch

private data class MonkRow(val monk: Monk, val shown: Sighting?, val isVerified: Boolean, val km: Double?)

@Composable
fun MonksScreen(onOpenMonk: (String) -> Unit, onReport: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by rememberSaveable { mutableStateOf("") }
    var verifiedOnly by rememberSaveable { mutableStateOf(false) }
    var myLat by remember { mutableStateOf<Double?>(null) }
    var myLng by remember { mutableStateOf<Double?>(null) }
    var locating by remember { mutableStateOf(false) }

    fun locate() {
        locating = true
        scope.launch {
            val loc = currentLocation(context)
            locating = false
            if (loc == null) {
                Toast.makeText(context, "Couldn't get your location", Toast.LENGTH_SHORT).show()
            } else {
                myLat = loc.latitude; myLng = loc.longitude
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locate()
    }

    val rows = data.visibleMonks()
        .filter { m ->
            query.isBlank() || listOf(m.name, m.title, m.samuday, m.sect).any { it.contains(query.trim(), ignoreCase = true) }
        }
        .map { m ->
            val v = data.latestVerified(m.id)
            val shown = v ?: data.latestAny(m.id)
            val lat = myLat
            val lng = myLng
            val km = if (shown != null && lat != null && lng != null) distanceKm(lat, lng, shown.lat, shown.lng) else null
            MonkRow(m, shown, v != null, km)
        }
        .filter { !verifiedOnly || it.isVerified }
        .let { list ->
            if (myLat != null) list.sortedBy { it.km ?: Double.MAX_VALUE }
            else list.sortedByDescending { it.shown?.reportedAt ?: 0L }
        }

    ScreenScaffold(
        title = tr("Maharaj Ji & Mata Ji on Vihar"),
        subtitle = "${rows.size} shown · tap for path & directions",
        topLevel = true,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onReport,
                icon = { Icon(Icons.Filled.AddLocationAlt, null) },
                text = { Text(tr("Report")) },
                containerColor = MaterialTheme.colorScheme.primary,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(tr("Search name, sangh, parampara")) },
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    FilterChip(
                        selected = verifiedOnly,
                        onClick = { verifiedOnly = !verifiedOnly },
                        label = { Text(tr("Verified only")) },
                    )
                }
            }
            if (rows.isEmpty()) {
                item { EmptyState("No one found", "Seen a Maharaj Ji or Mata Ji on Vihar? Tap Report to add a sighting.") }
            }
            items(rows, key = { it.monk.id }) { r ->
                MonkCard(r.monk, r.shown, r.isVerified, r.km) { onOpenMonk(r.monk.id) }
            }
        }
    }
}

@Composable
private fun MonkCard(m: Monk, s: Sighting?, isVerified: Boolean, km: Double?, onClick: () -> Unit) {
    val data by Repo.data.collectAsState()
    val live = data.liveFor(m.id)
    val context = LocalContext.current
    val accent = when {
        live != null -> VerifiedGreen
        isVerified -> MaterialTheme.colorScheme.primary
        else -> PendingGrey
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(accent))
            Column(Modifier.padding(16.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.displayName, style = MaterialTheme.typography.titleMedium)
                        val meta = listOfNotNull(
                            m.samuday.takeIf { it.isNotBlank() },
                            m.sect.takeIf { it.isNotBlank() },
                            "${m.thana} in Sangh",
                        ).joinToString(" · ")
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    if (live != null) {
                        Text(
                            "● " + tr("Live"),
                            style = MaterialTheme.typography.labelMedium, color = VerifiedGreen,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(VerifiedSoft).padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    } else {
                        StatusChip(if (isVerified) Status.VERIFIED else Status.PENDING)
                    }
                }
                if (s != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Place, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            s.place + (km?.let { " · ${formatKm(it)} away" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, null, Modifier.size(16.dp), tint = Muted)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            timeAgo(s.reportedAt) +
                                (if (s.headingTo.isNotBlank()) " · heading to ${s.headingTo}" else "") +
                                (if (s.isStale()) " · old report" else ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted,
                        )
                    }
                    val to = live?.let { it.lat to it.lng } ?: (s.lat to s.lng)
                    androidx.compose.material3.FilledTonalButton(
                        onClick = {
                            Repo.recordMonkDirections()
                            com.jainvihar.app.ui.components.openDirections(context, to.first, to.second, m.displayName)
                        },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.Directions, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Directions"))
                    }
                } else if (m.visibility == Visibility.HIDDEN) {
                    Text(tr("Location hidden for privacy"), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
    }
}
