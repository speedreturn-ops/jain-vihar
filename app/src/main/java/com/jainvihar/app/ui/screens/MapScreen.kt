@file:OptIn(ExperimentalMaterial3Api::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.ui.unit.sp
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.latestAny
import com.jainvihar.app.data.liveFor
import com.jainvihar.app.data.latestVerified
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.sanghPoint
import com.jainvihar.app.data.visibleDhams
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
    onOpenDham: (String) -> Unit = {},
    onSos: () -> Unit = {},
) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPending by rememberSaveable { mutableStateOf(true) }
    var showTirths by rememberSaveable { mutableStateOf(true) }
    var showDhams by rememberSaveable { mutableStateOf(true) }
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
        if (showDhams) {
            data.visibleDhams().forEach { d ->
                add(MapPin("d-${d.id}", d.lat, d.lng, PinKind.DHAM) { onOpenDham(d.id) })
            }
        }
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

    var liveOnly by rememberSaveable { mutableStateOf(false) }
    val groups = data.visibleMonks()
        .mapNotNull { m -> data.sanghPoint(m)?.let { m to it } }
        .filter { !liveOnly || it.second.live }
        .sortedWith(compareByDescending<Pair<com.jainvihar.app.data.Monk, com.jainvihar.app.data.SanghPoint>> { it.second.live }.thenByDescending { it.second.whenMs })
    val liveCount = data.visibleMonks().count { data.liveFor(it.id) != null }

    Box(Modifier.fillMaxSize()) {
        OsmMap(
            modifier = Modifier.fillMaxSize(),
            pins = pins,
            path = selectedPath,
            focus = focus,
            focusZoom = focusZoom,
            onTap = { selection = null },
        )

        Column(Modifier.statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            ) {
                Column {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        com.jainvihar.app.ui.components.JainFlag(Modifier.width(44.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr("Jain Vihar"), style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${groups.size} " + tr("groups on Vihar") + if (liveCount > 0) " · $liveCount " + tr("live") else "",
                                style = MaterialTheme.typography.bodySmall, color = Muted,
                            )
                        }
                    }
                    com.jainvihar.app.ui.components.OfflineBanner()
                }
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val chipColors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                )
                @Composable
                fun chip(selected: Boolean, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, tint: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) {
                    FilterChip(
                        selected = selected, onClick = onClick,
                        label = { Text(label, maxLines = 1, softWrap = false, fontSize = 13.sp) },
                        leadingIcon = icon?.let { ic -> { androidx.compose.material3.Icon(ic, null, Modifier.size(16.dp), tint = if (selected) androidx.compose.ui.graphics.Color.Unspecified.takeIf { false } ?: tint ?: androidx.compose.ui.graphics.Color.Unspecified else tint ?: androidx.compose.ui.graphics.Color.Unspecified) } },
                        colors = chipColors,
                    )
                }
                chip(liveOnly, tr("Live")) { liveOnly = !liveOnly }
                chip(showDhams, tr("Vihar Dham") + " · ${data.visibleDhams().size}", Icons.Filled.Home, androidx.compose.ui.graphics.Color(0xFF00897B)) { showDhams = !showDhams }
                chip(showTirths, tr("Tirths") + " · ${data.tirths.size}") { showTirths = !showTirths }
                chip(showPending, tr("Pending")) { showPending = !showPending }
            }
        }

        val sel = selection
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.Bottom) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallFloatingActionButton(
                        onClick = { if (hasLocationPermission(context)) locateMe() else permLauncher.launch(LocationPermissions) },
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) { Icon(Icons.Filled.MyLocation, "My location") }
                    SmallFloatingActionButton(
                        onClick = onSos,
                        containerColor = androidx.compose.ui.graphics.Color(0xFFC62828),
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ) { Text("SOS", style = MaterialTheme.typography.labelLarge) }
                    LiveShareFab(preselectMonkId = (sel as? Selection.MonkSel)?.id)
                    ExtendedFloatingActionButton(
                        onClick = onReport,
                        icon = { Icon(Icons.Filled.AddLocationAlt, null) },
                        text = { Text(tr("Report")) },
                        containerColor = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (sel != null) {
                Box(Modifier.padding(horizontal = 12.dp)) {
                    when (sel) {
                        is Selection.MonkSel -> MonkPreviewCard(monkId = sel.id, onClose = { selection = null }, onOpen = { onOpenMonk(sel.id) })
                        is Selection.TirthSel -> TirthPreviewCard(tirthId = sel.id, onClose = { selection = null }, onOpen = { onOpenTirth(sel.id) })
                    }
                }
            } else if (groups.isEmpty()) {
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                ) {
                    Text(
                        tr("Seen a Maharaj Ji or Mata Ji on Vihar? Tap Report to add a sighting."),
                        style = MaterialTheme.typography.bodyMedium, color = Muted, modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Text(tr("On Vihar now"), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 16.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(groups.size) { i ->
                        val (m, sp) = groups[i]
                        VihariCard(m, sp, onFocus = {
                            selection = Selection.MonkSel(m.id)
                            focusZoom = 11.0
                            focus = GeoPoint(sp.lat, sp.lng)
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun VihariCard(m: com.jainvihar.app.data.Monk, sp: com.jainvihar.app.data.SanghPoint, onFocus: () -> Unit) {
    val context = LocalContext.current
    Card(
        onClick = onFocus,
        modifier = Modifier.width(240.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(9.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (sp.live) com.jainvihar.app.ui.theme.VerifiedGreen else MaterialTheme.colorScheme.primary),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    (if (sp.live) tr("Live") else tr("Verified")) + " · " + timeAgo(sp.whenMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (sp.live) com.jainvihar.app.ui.theme.VerifiedGreen else Muted,
                )
            }
            Text(m.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(
                if (sp.live) tr("Sharing live location") else (sp.place.ifBlank { tr("Location reported") } + if (sp.headingTo.isNotBlank()) " → ${sp.headingTo}" else ""),
                style = MaterialTheme.typography.bodySmall, color = Muted, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Button(
                onClick = {
                    Repo.recordMonkDirections()
                    openDirections(context, sp.lat, sp.lng, m.displayName)
                },
                modifier = Modifier.padding(top = 4.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Filled.Directions, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Directions"))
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
