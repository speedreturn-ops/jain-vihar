package com.jainvihar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Sighting
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.latestAny
import com.jainvihar.app.data.latestVerified
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.sightingsFor
import com.jainvihar.app.data.verifiedPath
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.MapPin
import com.jainvihar.app.ui.components.OsmMap
import com.jainvihar.app.ui.components.PinKind
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.StatusChip
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.PendingGrey
import com.jainvihar.app.ui.theme.Saffron
import org.osmdroid.util.GeoPoint
import java.io.File

@Composable
fun MonkDetailScreen(monkId: String, onBack: () -> Unit, onReport: (String) -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val m = data.monk(monkId)
    if (m == null) {
        ScreenScaffold(title = "Not found", onBack = onBack) { p ->
            EmptyState("Not found", "This entry may have been removed.", Modifier.padding(p))
        }
        return
    }
    val verified = data.latestVerified(monkId)
    val latest = data.latestAny(monkId)
    val target = verified ?: latest
    val path = data.verifiedPath(monkId).map { GeoPoint(it.lat, it.lng) }
    val all = data.sightingsFor(monkId)

    val pins = buildList {
        verified?.let { add(MapPin("v", it.lat, it.lng, PinKind.MONK_VERIFIED)) }
        if (latest != null && latest.status == Status.PENDING) add(MapPin("p", latest.lat, latest.lng, PinKind.MONK_PENDING))
    }

    ScreenScaffold(
        title = m.displayName,
        subtitle = listOf(m.samuday, m.sect).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
        onBack = onBack,
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(18.dp))) {
                OsmMap(
                    modifier = Modifier.fillMaxSize(),
                    pins = pins,
                    path = path,
                    initialCenter = target?.let { GeoPoint(it.lat, it.lng) } ?: GeoPoint(22.5, 78.5),
                    initialZoom = if (target != null) 9.0 else 4.5,
                )
            }

            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Current location", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    StatusChip(if (verified != null) Status.VERIFIED else Status.PENDING)
                }
                if (target == null) {
                    Text("No reports yet.", color = Muted)
                } else {
                    Text(target.place, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${timeAgo(target.reportedAt)} · reported by ${target.reporter}",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                    if (target.headingTo.isNotBlank()) {
                        Text("Heading towards: ${target.headingTo}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (verified == null) {
                        Text(
                            "This location is not verified yet. Please confirm locally before travelling.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Text("Thana: ${m.thana} ${if (m.thana == 1) "Maharaj Saheb" else "Maharaj Sahebs"}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (target != null) {
                        Button(onClick = {
                            Repo.recordMonkDirections()
                            openDirections(context, target.lat, target.lng, m.displayName)
                        }) {
                            Icon(Icons.Filled.Directions, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Get directions")
                        }
                    }
                    OutlinedButton(onClick = { onReport(monkId) }) {
                        Icon(Icons.Filled.AddLocationAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Report")
                    }
                }
            }

            Text("Vihar timeline", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            if (all.isEmpty()) {
                Text("No sightings yet.", color = Muted)
            }
            all.forEachIndexed { i, s -> TimelineItem(s, isLast = i == all.lastIndex) }
            BottomSpace()
        }
    }
}

@Composable
private fun TimelineItem(s: Sighting, isLast: Boolean) {
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp).fillMaxHeight()) {
            Box(
                Modifier.padding(top = 6.dp).size(12.dp).clip(CircleShape)
                    .background(if (s.status == Status.VERIFIED) Saffron else PendingGrey),
            )
            if (!isLast) {
                Box(Modifier.width(2.dp).weight(1f).background(MaterialTheme.colorScheme.outline))
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.place, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusChip(s.status)
            }
            Text("${timeAgo(s.reportedAt)} · by ${s.reporter}", style = MaterialTheme.typography.bodySmall, color = Muted)
            if (s.headingTo.isNotBlank()) Text("→ ${s.headingTo}", style = MaterialTheme.typography.bodySmall)
            if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.bodySmall)
            s.photoPath?.let { path ->
                AsyncImage(
                    model = File(path),
                    contentDescription = "Sighting photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.padding(top = 4.dp).fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)),
                )
            }
        }
    }
}
