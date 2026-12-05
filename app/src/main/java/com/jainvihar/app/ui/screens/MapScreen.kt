@file:OptIn(ExperimentalMaterial3Api::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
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
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.latestAny
import com.jainvihar.app.data.liveFor
import com.jainvihar.app.data.latestVerified
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.tirth
import com.jainvihar.app.data.verifiedPath
import com.jainvihar.app.data.visibleMonks
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.MapPin
import com.jainvihar.app.ui.components.OsmMap
import com.jainvihar.app.ui.components.PinKind
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.StatusChip
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

private sealed interface Selection {
    data class MonkSel(val id: String) : Selection
    data class TirthSel(val id: String) : Selection
}

@Composable
fun MapScreen(
    onOpenMonk: (String) -> Unit,
    onOpenTirth: (String) -> Unit,
    onReport: () -> Unit,
) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPending by rememberSaveable { mutableStateOf(true) }
    var showTirths by rememberSaveable { mutableStateOf(true) }
    var selection by remember { mutableStateOf<Selection?>(null) }
    var me by remember { mutableStateOf<GeoPoint?>(null) }
    var focus by remember { mutableStateOf<GeoPoint?>(null) }
    var focusZoom by remember { mutableStateOf<Double?>(null) }

    fun locateMe() {
        scope.launch {
            val loc = currentLocation(context)
            if (loc == null) {
                Toast.makeText(context, "Couldn't get your location. Is GPS on?", Toast.LENGTH_SHORT).show()
            } else {
                val p = GeoPoint(loc.latitude, loc.longitude)
                me = p
                focusZoom = 11.0
                focus = p
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locateMe()
    }

    // Build pins
    val pins = buildList {
        if (showTirths) {
            data.tirths.forEach { t ->
                add(MapPin("t-${t.id}", t.lat, t.lng, PinKind.TIRTH) { selection = Selection.TirthSel(t.id) })
            }
        }
        data.visibleMonks().forEach { m ->
            val verified = data.latestVerified(m.id)
            val latest = data.latestAny(m.id)
            if (verified != null) {
                add(MapPin("m-${m.id}", verified.lat, verified.lng, PinKind.MONK_VERIFIED) { selection = Selection.MonkSel(m.id) })
            }
            data.liveFor(m.id)?.let { lv ->
                add(MapPin("live-${lv.id}", lv.lat, lv.lng, PinKind.LIVE) { selection = Selection.MonkSel(m.id) })
            }
            if (showPending && latest != null && latest.status == Status.PENDING) {
                add(MapPin("p-${latest.id}", latest.lat, latest.lng, PinKind.MONK_PENDING) { selection = Selection.MonkSel(m.id) })
            }
        }
        me?.let { add(MapPin("me", it.latitude, it.longitude, PinKind.ME)) }
    }
    val selectedPath = (selection as? Selection.MonkSel)?.let { sel ->
        data.verifiedPath(sel.id).map { GeoPoint(it.lat, it.lng) }
    } ?: emptyList()

    ScreenScaffold(
        title = tr("Vihar Map"),
        subtitle = tr("Live locations of Maharaj Ji & Mata Ji on Vihar"),
        topLevel = true,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onReport,
                icon = { Icon(Icons.Filled.AddLocationAlt, null) },
                text = { Text(tr("Report sighting")) },
                containerColor = MaterialTheme.colorScheme.primary,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            OsmMap(
                modifier = Modifier.fillMaxSize(),
                pins = pins,
                path = selectedPath,
                focus = focus,
                focusZoom = focusZoom,
                onTap = { selection = null },
            )

            // Filter chips
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = showPending,
                    onClick = { showPending = !showPending },
                    label = { Text(tr("Pending reports")) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                )
                FilterChip(
                    selected = showTirths,
                    onClick = { showTirths = !showTirths },
                    label = { Text(tr("Tirths")) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                )
            }

            SmallFloatingActionButton(
                onClick = {
                    if (hasLocationPermission(context)) locateMe() else permLauncher.launch(LocationPermissions)
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 60.dp, end = 12.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) { Icon(Icons.Filled.MyLocation, "My location") }

            // Selection card
            val sel = selection
            if (sel != null) {
                Box(Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = 84.dp)) {
                    when (sel) {
                        is Selection.MonkSel -> MonkPreviewCard(
                            monkId = sel.id,
                            onClose = { selection = null },
                            onOpen = { onOpenMonk(sel.id) },
                        )
                        is Selection.TirthSel -> TirthPreviewCard(
                            tirthId = sel.id,
                            onClose = { selection = null },
                            onOpen = { onOpenTirth(sel.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonkPreviewCard(monkId: String, onClose: () -> Unit, onOpen: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val m = data.monk(monkId) ?: return
    val verified = data.latestVerified(monkId)
    val latest = data.latestAny(monkId)
    val live = data.liveFor(monkId)
    val target = verified ?: latest

    PreviewCard(onClose = onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(m.displayName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusChip(if (verified != null) Status.VERIFIED else Status.PENDING)
        }
        if (live != null) {
            Text(
                "● " + tr("Live") + " · " + timeAgo(live.updatedAt) + " · " + tr("Shared by") + " ${live.sharer}",
                style = MaterialTheme.typography.titleSmall, color = com.jainvihar.app.ui.theme.VerifiedGreen,
            )
        }
        if (target != null) {
            Text(
                "${if (verified != null) "Last verified at" else "Reported at"} ${target.place} · ${timeAgo(target.reportedAt)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (target.headingTo.isNotBlank()) {
                Text("Heading towards ${target.headingTo}", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
        if (latest != null && verified != null && latest.status == Status.PENDING) {
            Text("Newer report awaiting verification: ${latest.place}", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (live != null || target != null) {
                Button(onClick = {
                    Repo.recordMonkDirections()
                    if (live != null) openDirections(context, live.lat, live.lng, m.displayName)
                    else openDirections(context, target!!.lat, target.lng, m.displayName)
                }) {
                    Icon(Icons.Filled.Directions, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Directions"))
                }
            }
            OutlinedButton(onClick = onOpen) { Text(tr("Details")) }
        }
    }
}

@Composable
private fun TirthPreviewCard(tirthId: String, onClose: () -> Unit, onOpen: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val t = data.tirth(tirthId) ?: return
    PreviewCard(onClose = onClose) {
        Text(t.name, style = MaterialTheme.typography.titleMedium)
        Text("${t.city}, ${t.state}", style = MaterialTheme.typography.bodyMedium, color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                Repo.recordTirthDirections()
                openDirections(context, t.lat, t.lng, t.name)
            }) {
                Icon(Icons.Filled.Directions, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Directions"))
            }
            OutlinedButton(onClick = onOpen) { Text(tr("Details")) }
        }
    }
}

@Composable
private fun PreviewCard(onClose: () -> Unit, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Box {
            Column(Modifier.padding(16.dp).padding(end = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                content()
            }
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(Icons.Filled.Close, "Close")
            }
        }
    }
}
