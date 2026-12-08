package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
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
import com.jainvihar.app.data.NewTirth
import com.jainvihar.app.data.ViharDham
import com.jainvihar.app.data.pendingDhams
import com.jainvihar.app.data.PrivacyRequest
import com.jainvihar.app.data.pendingNewTirths
import com.jainvihar.app.data.SevaRequest
import com.jainvihar.app.data.Sighting
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.TirthUpdate
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.openPrivacyRequests
import com.jainvihar.app.data.pendingSeva
import com.jainvihar.app.data.pendingSightings
import com.jainvihar.app.data.suspiciousJump
import com.jainvihar.app.data.pendingTirthUpdates
import com.jainvihar.app.data.tirth
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.formatKm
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
        ScreenScaffold(title = tr("Admin"), onBack = onBack) { p ->
            EmptyState("Admin mode is off", "Enter the admin PIN from your Profile.", Modifier.padding(p))
        }
        return
    }

    val pending = data.pendingSightings()
    val pendingUpdates = data.pendingTirthUpdates()
    val pendingSeva = data.pendingSeva()
    val newTirths = data.pendingNewTirths()
    val dhams = data.pendingDhams()
    val privacy = data.openPrivacyRequests()

    // Success metrics from the PRD
    val total = data.sightings.size
    val verified = data.sightings.count { it.status == Status.VERIFIED }
    val rejected = data.sightings.count { it.status == Status.REJECTED }
    val accuracy = if (total == 0) 0 else (verified * 100 / total)
    val contributors = (data.sightings.map { it.reporter } + data.tirthUpdates.map { it.reporter })
        .map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.distinct().size

    ScreenScaffold(title = tr("Verification queue"), subtitle = "${pending.size + pendingUpdates.size + pendingSeva.size + privacy.size + newTirths.size + dhams.size} pending", onBack = onBack) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard {
                    Text(tr("Community metrics"), style = MaterialTheme.typography.titleMedium)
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

            item { Text(tr("Monk sightings"), style = MaterialTheme.typography.titleMedium) }
            if (pending.isEmpty()) {
                item { Text(tr("No sightings waiting. 🙏"), color = Muted) }
            }
            items(pending, key = { it.id }) { s -> SightingReviewCard(s) }

            item { Text(tr("Tirth updates"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (pendingUpdates.isEmpty()) {
                item { Text(tr("No Tirth updates waiting."), color = Muted) }
            }
            items(pendingUpdates, key = { it.id }) { u -> TirthUpdateCard(u) }

            item { Text(tr("Vihar Dham"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (dhams.isEmpty()) {
                item { Text(tr("No Vihar Dham waiting."), color = Muted) }
            }
            items(dhams, key = { it.id }) { d -> DhamReviewCard(d) }

            item { Text(tr("New Tirths"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (newTirths.isEmpty()) {
                item { Text(tr("No new Tirths waiting."), color = Muted) }
            }
            items(newTirths, key = { it.id }) { n -> NewTirthReviewCard(n) }

            item { Text(tr("Seva requests"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (pendingSeva.isEmpty()) {
                item { Text(tr("No Seva requests waiting."), color = Muted) }
            }
            items(pendingSeva, key = { it.id }) { r -> SevaReviewCard(r) }

            item { Text(tr("Privacy requests"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (privacy.isEmpty()) {
                item { Text(tr("No privacy requests."), color = Muted) }
            }
            items(privacy, key = { it.id }) { pr -> PrivacyReviewCard(pr) }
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
                "New entry · ${listOf(m.samuday, m.sect).filter { it.isNotBlank() }.joinToString(" · ")} · ${m.thana} in Sangh",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Text("${s.place}${if (s.headingTo.isNotBlank()) " → ${s.headingTo}" else ""}", style = MaterialTheme.typography.bodyLarge)
        Text(
            "${timeAgo(s.reportedAt)} · by ${s.reporter} · ${String.format(Locale.US, "%.4f, %.4f", s.lat, s.lng)}",
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
        if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.bodyMedium)
        val jump = data.suspiciousJump(s)
        if (jump != null) {
            Text(
                "⚠ Unusual jump: ${formatKm(jump.km)} from the previous report in ${String.format(Locale.US, "%.1f", jump.hours)} h. Please check carefully.",
                style = MaterialTheme.typography.bodySmall, color = RejectRed,
            )
        }
        if (s.confirmedBy.isNotEmpty() || s.disputedBy.isNotEmpty()) {
            Text(
                "Community: ✓ ${s.confirmedBy.size} confirmed · ⚠ ${s.disputedBy.size} disputed",
                style = MaterialTheme.typography.bodySmall,
                color = if (s.disputedBy.size > s.confirmedBy.size) RejectRed else VerifiedGreen,
            )
        }
        val photo = s.photoPath
        if (photo != null) {
            AsyncImage(
                model = File(photo), contentDescription = "Report photo", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)),
            )
        } else {
            Text(tr("No photo attached"), style = MaterialTheme.typography.bodySmall, color = Muted)
        }

        TextButton(onClick = { openDirections(context, s.lat, s.lng, s.place) }) {
            Icon(Icons.Filled.Map, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("View on map"))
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
            Text(tr("No changes to facilities or phone."), style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (u.note.isNotBlank()) Text("“${u.note}”", style = MaterialTheme.typography.bodyMedium)
        u.photoPath?.let { p ->
            AsyncImage(model = File(p), contentDescription = "Photo", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)))
        }
        ReviewButtons(
            onReject = { Repo.reviewTirthUpdate(u.id, approve = false) },
            onApprove = { Repo.reviewTirthUpdate(u.id, approve = true) },
        )
    }
}

@Composable
private fun DhamReviewCard(d: ViharDham) {
    SectionCard {
        Text(d.name, style = MaterialTheme.typography.titleMedium)
        Text("${tr(d.kind.label)} · ${listOf(d.village, d.city, d.state).filter { it.isNotBlank() }.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
        Text(
            listOfNotNull(
                if (d.canStay) "Stay" + if (d.capacity > 0) " for ${d.capacity}" else "" else null,
                if (d.canAahar) "Aahar" else null,
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
        )
        if (d.contactName.isNotBlank() || d.phone.isNotBlank()) Text("${d.contactName} ${d.phone}".trim(), style = MaterialTheme.typography.bodySmall)
        if (d.notes.isNotBlank()) Text(d.notes, style = MaterialTheme.typography.bodySmall)
        d.photoPath?.let { p ->
            AsyncImage(model = File(p), contentDescription = "Photo", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)))
        }
        Text("${timeAgo(d.submittedAt)} · by ${d.reporter}. Please call the contact to check the owner agrees.", style = MaterialTheme.typography.bodySmall, color = Muted)
        ReviewButtons(
            onReject = { Repo.reviewDham(d.id, approve = false) },
            onApprove = { Repo.reviewDham(d.id, approve = true) },
        )
    }
}

@Composable
private fun NewTirthReviewCard(n: NewTirth) {
    SectionCard {
        Text(n.name, style = MaterialTheme.typography.titleMedium)
        Text(listOf(n.area, n.village, n.city, n.taluka, n.district, n.state, n.pincode).filter { it.isNotBlank() }.joinToString(", ") + if (n.sect.isNotBlank()) " · ${n.sect}" else "", style = MaterialTheme.typography.bodyLarge)
        if (n.address.isNotBlank()) Text(n.address, style = MaterialTheme.typography.bodySmall)
        Text("${String.format(Locale.US, "%.5f", n.lat)}, ${String.format(Locale.US, "%.5f", n.lng)}", style = MaterialTheme.typography.bodySmall, color = Muted)
        if (n.phone.isNotBlank()) Text(n.phone, style = MaterialTheme.typography.bodyMedium)
        if (n.facilities.isNotEmpty()) Text(n.facilities.filter { !it.hidden }.joinToString { it.label }, style = MaterialTheme.typography.bodySmall)
        if (n.description.isNotBlank()) Text(n.description, style = MaterialTheme.typography.bodyMedium)
        listOf("Abhishek" to n.abhishekTime, "Darshan" to n.darshanTime, "Bhojanshala" to n.bhojanTime, "Stay" to n.stayNote)
            .filter { it.second.isNotBlank() }.forEach { Text("${it.first}: ${it.second}", style = MaterialTheme.typography.bodySmall) }
        n.photoPath?.let { p ->
            AsyncImage(model = File(p), contentDescription = "Tirth photo", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)))
        }
        Text("${timeAgo(n.submittedAt)} · by ${n.reporter}", style = MaterialTheme.typography.bodySmall, color = Muted)
        ReviewButtons(
            onReject = { Repo.reviewNewTirth(n.id, approve = false) },
            onApprove = { Repo.reviewNewTirth(n.id, approve = true) },
        )
    }
}

@Composable
private fun SevaReviewCard(r: SevaRequest) {
    val data by Repo.data.collectAsState()
    val monk = r.monkId?.let { data.monk(it) }
    SectionCard {
        Text(r.kind.label, style = MaterialTheme.typography.titleMedium)
        if (monk != null) Text("For ${monk.displayName}", style = MaterialTheme.typography.bodyMedium)
        Text("${r.place}${if (r.neededBy.isNotBlank()) " · ${r.neededBy}" else ""}", style = MaterialTheme.typography.bodyLarge)
        if (r.note.isNotBlank()) Text(r.note, style = MaterialTheme.typography.bodyMedium)
        Text("${timeAgo(r.createdAt)} · by ${r.requester} · ${r.contactPhone}", style = MaterialTheme.typography.bodySmall, color = Muted)
        ReviewButtons(
            onReject = { Repo.reviewSeva(r.id, approve = false) },
            onApprove = { Repo.reviewSeva(r.id, approve = true) },
        )
    }
}

@Composable
private fun PrivacyReviewCard(pr: PrivacyRequest) {
    val data by Repo.data.collectAsState()
    val monk = data.monk(pr.monkId)
    SectionCard {
        Text(monk?.displayName ?: "Unknown group", style = MaterialTheme.typography.titleMedium)
        Text("Asked by ${pr.requester} · ${timeAgo(pr.createdAt)}", style = MaterialTheme.typography.bodySmall, color = Muted)
        if (pr.note.isNotBlank()) Text("“${pr.note}”", style = MaterialTheme.typography.bodyMedium)
        Text("Current setting: ${monk?.visibility?.label ?: "-"}", style = MaterialTheme.typography.bodySmall, color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { Repo.resolvePrivacyRequest(pr.id, hide = false) }, modifier = Modifier.weight(1f)) { Text(tr("Dismiss")) }
            Button(onClick = { Repo.resolvePrivacyRequest(pr.id, hide = true) }, modifier = Modifier.weight(1f)) { Text(tr("Hide location")) }
        }
        Text(tr("Tip: open the group's page to choose \"Approximate\" instead of hiding fully."), style = MaterialTheme.typography.bodySmall, color = Muted)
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
            Text(tr("Reject"))
        }
        Button(
            onClick = onApprove,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = VerifiedGreen, contentColor = MaterialTheme.colorScheme.surface),
        ) {
            Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr("Verify"))
        }
    }
}
