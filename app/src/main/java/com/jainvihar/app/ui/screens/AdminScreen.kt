package com.jainvihar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Sighting
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.TirthUpdate
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.pendingSightings
import com.jainvihar.app.data.pendingTirthUpdates
import com.jainvihar.app.data.tirth
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.RejectRed
import com.jainvihar.app.ui.theme.VerifiedGreen
import java.io.File
import java.util.Locale

@Composable
fun AdminScreen(onBack: () -> Unit) {
    val data by Repo.data.collectAsState()

    if (!data.isAdmin) {
        ScreenScaffold(title = "Admin", onBack = onBack) { p ->
            EmptyState("Admin mode is off", "Enter the admin PIN from your Profile.", Modifier.padding(p))
        }
        return
    }

    val pending = data.pendingSightings()
    val pendingUpdates = data.pendingTirthUpdates()

    // Success metrics from the PRD
    val total = data.sightings.size
    val verified = data.sightings.count { it.status == Status.VERIFIED }
    val rejected = data.sightings.count { it.status == Status.REJECTED }
    val accuracy = if (total == 0) 0 else (verified * 100 / total)
    val contributors = (data.sightings.map { it.reporter } + data.tirthUpdates.map { it.reporter })
        .map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct().size

    ScreenScaffold(title = "Verification queue", subtitle = "${pending.size + pendingUpdates.size} pending", onBack = onBack) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard {
                    Text("Community metrics", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Stat("$accuracy%", "Accuracy rate")
                        Stat("$contributors", "Contributors")
                        Stat("$total", "Reports")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        Stat("${data.stats.monkDirectionClicks}", "Seva directions")
                        Stat("${data.stats.tirthDirectionClicks}", "Tirth directions")
                        Stat("${data.stats.bookingRequests}", "Booking req.")
                    }
                    Text("$verified verified · $rejected rejected · ${pending.size} pending", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }

            item { Text("Monk sightings", style = MaterialTheme.typography.titleMedium) }
            if (pending.isEmpty()) {
                item { Text("No sightings waiting. 🙏", color = Muted) }
            }
            items(pending, key = { it.id }) { s -> SightingReviewCard(s) }

            item { Text("Tirth updates", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (pendingUpdates.isEmpty()) {
                item { Text("No Tirth updates waiting.", color = Muted) }
            }
            items(pendingUpdates, key = { it.id }) { u -> TirthUpdateCard(u) }
        }
    }
}

@Composable
private fun SightingReviewCard(s: Sighting) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val m = data.monk(s.monkId)
    val isNewMonk = m?.status == Status.PENDING

    SectionCard {
        Text(m?.displayName ?: "Unknown", style = MaterialTheme.typography.titleMedium)
        if (isNewMonk && m != null) {
            Text(
                "New entry · ${listOf(m.samuday, m.sect).filter { it.isNotBlank() }.joinToString(" · ")} · Thana ${m.thana}",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Text("${s.place}${if (s.headingTo.isNotBlank()) " → ${s.headingTo}" else ""}", style = MaterialTheme.typography.bodyLarge)
        Text(
            "${timeAgo(s.reportedAt)} · by ${s.reporter} · ${String.format(Locale.US, "%.4f, %.4f", s.lat, s.lng)}",
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
        if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.bodyMedium)
        val photo = s.photoPath
        if (photo != null) {
            AsyncImage(
                model = File(photo), contentDescription = "Report photo", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
            )
        } else {
            Text("No photo attached", style = MaterialTheme.typography.bodySmall, color = Muted)
        }

        TextButton(onClick = { openDirections(context, s.lat, s.lng, s.place) }) {
            Icon(Icons.Filled.Map, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("View on map")
        }
        ReviewButtons(
            onReject = { Repo.reviewSighting(s.id, approve = false) },
            onApprove = { Repo.reviewSighting(s.id, approve = true) },
        )
    }
}

@Composable
private fun TirthUpdateCard(u: TirthUpdate) {
    val data by Repo.data.collectAsState()
    val t = data.tirth(u.tirthId)
    SectionCard {
        Text(t?.name ?: "Unknown Tirth", style = MaterialTheme.typography.titleMedium)
        Text("${timeAgo(u.submittedAt)} · by ${u.reporter}", style = MaterialTheme.typography.bodySmall, color = Muted)
        if (t != null && u.phone != t.phone) {
            Text("Phone: ${t.phone.ifBlank { "—" }} → ${u.phone.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium)
        }
        val added = u.facilities.filter { t == null || it !in t.facilities }
        val removed = t?.facilities?.filter { it !in u.facilities }.orEmpty()
        if (added.isNotEmpty()) Text("Add: ${added.joinToString { it.label }}", color = VerifiedGreen, style = MaterialTheme.typography.bodyMedium)
        if (removed.isNotEmpty()) Text("Remove: ${removed.joinToString { it.label }}", color = RejectRed, style = MaterialTheme.typography.bodyMedium)
        if (added.isEmpty() && removed.isEmpty() && (t == null || u.phone == t.phone)) {
            Text("No changes to facilities or phone.", style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (u.note.isNotBlank()) Text("“${u.note}”", style = MaterialTheme.typography.bodyMedium)
        ReviewButtons(
            onReject = { Repo.reviewTirthUpdate(u.id, approve = false) },
            onApprove = { Repo.reviewTirthUpdate(u.id, approve = true) },
        )
    }
}

@Composable
private fun ReviewButtons(onReject: () -> Unit, onApprove: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onReject,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = RejectRed),
        ) {
            Icon(Icons.Filled.Close, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Reject")
        }
        Button(
            onClick = onApprove,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = VerifiedGreen, contentColor = MaterialTheme.colorScheme.surface),
        ) {
            Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Verify")
        }
    }
}
