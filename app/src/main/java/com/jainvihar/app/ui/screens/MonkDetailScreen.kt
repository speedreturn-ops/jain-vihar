@file:OptIn(ExperimentalLayoutApi::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Sighting
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.Visibility
import com.jainvihar.app.data.isStale
import com.jainvihar.app.data.liveFor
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
import com.jainvihar.app.ui.components.shareText
import com.jainvihar.app.ui.components.sightingShareText
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.PendingGrey
import com.jainvihar.app.ui.theme.Saffron
import com.jainvihar.app.ui.theme.VerifiedGreen
import org.osmdroid.util.GeoPoint
import java.io.File

@Composable
fun MonkDetailScreen(
    monkId: String,
    onBack: () -> Unit,
    onReport: (String) -> Unit,
    onRequestSeva: (String) -> Unit,
    onOpenSeva: (String) -> Unit,
    onOpenDham: (String) -> Unit = {},
) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val m = data.monk(monkId)
    if (m == null) {
        ScreenScaffold(title = tr("Not found"), onBack = onBack) { p ->
            EmptyState("Not found", "This entry may have been removed.", Modifier.padding(p))
        }
        return
    }
    val verified = data.latestVerified(monkId)
    val latest = data.latestAny(monkId)
    val target = verified ?: latest
    val path = data.verifiedPath(monkId).map { GeoPoint(it.lat, it.lng) }
    val all = data.sightingsFor(monkId)
    val following = monkId in data.followedMonkIds
    val hidden = m.visibility == Visibility.HIDDEN && !data.isAdmin
    val openSeva = data.seva.filter { it.monkId == monkId && it.status != Status.REJECTED && !it.fulfilled }

    var showPrivacyDialog by remember { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        Repo.toggleFollow(monkId)
    }

    val pins = buildList {
        verified?.let { add(MapPin("v", it.lat, it.lng, PinKind.MONK_VERIFIED)) }
        if (latest != null && latest.status == Status.PENDING) add(MapPin("p", latest.lat, latest.lng, PinKind.MONK_PENDING))
    }

    ScreenScaffold(
        title = m.displayName,
        subtitle = listOf(m.samuday, m.sect).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
        onBack = onBack,
        actions = {
            IconButton(onClick = {
                if (!following && Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    Repo.toggleFollow(monkId)
                }
                Toast.makeText(
                    context,
                    if (following) "You will no longer get updates" else "You'll be notified when a new verified location is reported",
                    Toast.LENGTH_SHORT,
                ).show()
            }) {
                Icon(
                    if (following) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                    contentDescription = if (following) "Following" else "Follow for updates",
                    tint = if (following) Saffron else MaterialTheme.colorScheme.onSurface,
                )
            }
            if (target != null) {
                IconButton(onClick = { shareText(context, sightingShareText(m, target)) }) {
                    Icon(Icons.Filled.Share, "Share")
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!hidden) {
                Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(18.dp))) {
                    OsmMap(
                        modifier = Modifier.fillMaxSize(),
                        pins = pins,
                        path = path,
                        initialCenter = target?.let { GeoPoint(it.lat, it.lng) } ?: GeoPoint(22.5, 78.5),
                        initialZoom = if (target != null) 9.0 else 4.5,
                    )
                }
            }

            LiveSection(monkId, hidden)

            run {
                val live = data.liveFor(monkId)
                val last = data.latestVerified(monkId)
                val pt = if (live != null) live.lat to live.lng else last?.let { it.lat to it.lng }
                if (pt != null && !hidden) NearbyDhamCard(pt.first, pt.second, onOpen = onOpenDham)
            }

            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Current location"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (!hidden) StatusChip(if (verified != null) Status.VERIFIED else Status.PENDING)
                }
                if (hidden) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VisibilityOff, null, Modifier.size(20.dp), tint = Muted)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tr("Location is hidden to respect the sangh's privacy."),
                            style = MaterialTheme.typography.bodyMedium, color = Muted,
                        )
                    }
                } else if (target == null) {
                    Text(tr("No reports yet."), color = Muted)
                } else {
                    Text(target.place, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${timeAgo(target.reportedAt)} · reported by ${target.reporter}",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                    if (target.headingTo.isNotBlank()) {
                        Text("Heading towards: ${target.headingTo}", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (target.isStale()) {
                        Text(
                            tr("This report is more than a day old. The group has probably moved on."),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (verified == null) {
                        Text(
                            tr("This location is not verified yet. Please confirm locally before travelling."),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (m.visibility == Visibility.APPROXIMATE && !data.isAdmin) {
                        Text(
                            tr("Shown approximately (about 5 km) to respect the sangh's privacy."),
                            style = MaterialTheme.typography.bodySmall, color = Muted,
                        )
                    }
                }
                Text("Number in Sangh: ${m.thana}", style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (target != null && !hidden) {
                        Button(onClick = {
                            Repo.recordMonkDirections()
                            openDirections(context, target.lat, target.lng, m.displayName)
                        }) {
                            Icon(Icons.Filled.Directions, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Get directions"))
                        }
                    }
                    OutlinedButton(onClick = { onReport(monkId) }) {
                        Icon(Icons.Filled.AddLocationAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Update location"))
                    }
                }
            }

            // ---- Seva linked to this group ----
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.VolunteerActivism, null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Seva needed"), style = MaterialTheme.typography.titleMedium)
                }
                if (openSeva.isEmpty()) {
                    Text(tr("No open Seva requests for this group."), style = MaterialTheme.typography.bodySmall, color = Muted)
                } else {
                    openSeva.take(3).forEach { r ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onOpenSeva(r.id) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(r.kind.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${r.place}${if (r.neededBy.isNotBlank()) " · ${r.neededBy}" else ""}",
                                    style = MaterialTheme.typography.bodySmall, color = Muted,
                                )
                            }
                            StatusChip(r.status)
                        }
                    }
                }
                OutlinedButton(onClick = { onRequestSeva(monkId) }) { Text(tr("Request Seva for this group")) }
            }

            // ---- Privacy ----
            if (data.isAdmin) {
                SectionCard {
                    Text(tr("Privacy (admin)"), style = MaterialTheme.typography.titleMedium)
                    Text(
                        tr("Controls how precisely ordinary users see this group's location. Admins always see the exact location."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Visibility.entries.forEach { v ->
                            FilterChip(
                                selected = m.visibility == v,
                                onClick = { Repo.setVisibility(monkId, v) },
                                label = { Text(tr(v.label)) },
                            )
                        }
                    }
                }
            }
            TextButton(onClick = { showPrivacyDialog = true }) {
                Icon(Icons.Filled.VisibilityOff, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Request privacy / report a concern"))
            }

            Text(tr("Vihar timeline"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            if (all.isEmpty()) {
                Text(if (hidden) "Timeline hidden." else "No sightings yet.", color = Muted)
            }
            all.forEachIndexed { i, s -> TimelineItem(s, isLast = i == all.lastIndex) }
            BottomSpace()
        }
    }

    if (showPrivacyDialog) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(tr("Request privacy")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("If you belong to this sangh or have a concern about how this location is shown, tell the admins. They can blur or hide it."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                    OutlinedTextField(
                        value = note, onValueChange = { note = it },
                        label = { Text(tr("Details (optional)")) }, minLines = 2, modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    Repo.submitPrivacyRequest(monkId, note, data.userName)
                    Toast.makeText(context, "Thank you. The admins will review this.", Toast.LENGTH_LONG).show()
                    showPrivacyDialog = false
                }) { Text(tr("Send")) }
            },
            dismissButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text(tr("Cancel")) } },
        )
    }
}

@Composable
private fun TimelineItem(s: Sighting, isLast: Boolean) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val me = data.userName.trim()
    val iConfirmed = me.isNotEmpty() && s.confirmedBy.any { it.equals(me, true) }
    val iDisputed = me.isNotEmpty() && s.disputedBy.any { it.equals(me, true) }
    val ownReport = me.isNotEmpty() && s.reporter.equals(me, true)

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
            if (s.confirmedBy.isNotEmpty() || s.disputedBy.isNotEmpty()) {
                Text(
                    buildString {
                        if (s.confirmedBy.isNotEmpty()) append("✓ ${s.confirmedBy.size} also saw this")
                        if (s.confirmedBy.isNotEmpty() && s.disputedBy.isNotEmpty()) append("  ·  ")
                        if (s.disputedBy.isNotEmpty()) append("⚠ ${s.disputedBy.size} say it's not correct")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (s.disputedBy.size > s.confirmedBy.size) MaterialTheme.colorScheme.error else VerifiedGreen,
                )
            }
            s.photoPath?.let { path ->
                AsyncImage(
                    model = File(path),
                    contentDescription = "Sighting photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.padding(top = 4.dp).fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)),
                )
            }
            if (s.status == Status.PENDING && !ownReport) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (me.isEmpty()) toast(context) else Repo.confirmSighting(s.id, me)
                        },
                        enabled = !iConfirmed,
                    ) {
                        Icon(Icons.Filled.ThumbUp, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (iConfirmed) "You confirmed" else "I also saw this")
                    }
                    OutlinedButton(
                        onClick = {
                            if (me.isEmpty()) toast(context) else Repo.disputeSighting(s.id, me)
                        },
                        enabled = !iDisputed,
                    ) {
                        Icon(Icons.Filled.Flag, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (iDisputed) "Reported" else "Not correct")
                    }
                }
            }
        }
    }
}

private fun toast(context: android.content.Context) {
    Toast.makeText(context, "Please add your name in Profile first.", Toast.LENGTH_SHORT).show()
}
