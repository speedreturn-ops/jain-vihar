package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import androidx.compose.foundation.layout.Arrangement
import android.widget.Toast
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.IconButton
import com.jainvihar.app.data.BookingStatus
import com.jainvihar.app.ui.components.openWhatsApp
import com.jainvihar.app.ui.components.tirthShareText
import com.jainvihar.app.ui.theme.Saffron
import com.jainvihar.app.ui.theme.VerifiedGreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Facility
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.Tirth
import com.jainvihar.app.data.tirth
import com.jainvihar.app.data.fullPlace
import com.jainvihar.app.data.localityLine
import com.jainvihar.app.data.templesInCity
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.FacilityBadge
import com.jainvihar.app.ui.components.MapPin
import com.jainvihar.app.ui.components.OsmMap
import com.jainvihar.app.ui.components.PinKind
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.dialNumber
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.sendSms
import com.jainvihar.app.ui.components.shareText
import com.jainvihar.app.ui.theme.Muted
import org.osmdroid.util.GeoPoint

@Composable
fun TirthDetailScreen(tirthId: String, onBack: () -> Unit, onSuggest: () -> Unit, onOpenTirth: (String) -> Unit = {}) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val t = data.tirth(tirthId)
    var showBooking by remember { mutableStateOf(false) }

    if (t == null) {
        ScreenScaffold(title = tr("Not found"), onBack = onBack) { p ->
            EmptyState("Not found", "This Tirth may have been removed.", Modifier.padding(p))
        }
        return
    }
    val pendingUpdates = data.tirthUpdates.count { it.tirthId == tirthId && it.status == Status.PENDING }

    val saved = tirthId in data.savedTirthIds
    ScreenScaffold(
        title = t.name,
        subtitle = t.fullPlace(),
        onBack = onBack,
        actions = {
            IconButton(onClick = {
                Repo.toggleSavedTirth(tirthId)
                Toast.makeText(context, if (saved) "Removed from your yatra" else "Saved to your yatra", Toast.LENGTH_SHORT).show()
            }) {
                Icon(
                    if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = if (saved) "Remove from saved" else "Save for yatra",
                    tint = if (saved) Saffron else MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = { shareText(context, tirthShareText(t)) }) { Icon(Icons.Filled.Share, "Share") }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            t.photoPath?.let { path ->
                coil.compose.AsyncImage(
                    model = java.io.File(path), contentDescription = t.name,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp)),
                )
            }
            Box(Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp))) {
                OsmMap(
                    modifier = Modifier.fillMaxSize(),
                    pins = listOf(MapPin("t", t.lat, t.lng, PinKind.TIRTH)),
                    initialCenter = GeoPoint(t.lat, t.lng),
                    initialZoom = 12.0,
                )
            }

            SectionCard {
                if (t.sect.isNotBlank()) Text(t.sect, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                if (t.description.isNotBlank()) Text(t.description, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        Repo.recordTirthDirections()
                        openDirections(context, t.lat, t.lng, t.name)
                    }) {
                        Icon(Icons.Filled.Directions, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Directions"))
                    }
                    if (t.phone.isNotBlank()) {
                        OutlinedButton(onClick = { dialNumber(context, t.phone) }) {
                            Icon(Icons.Filled.Call, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Call"))
                        }
                    }
                }
            }

            if (listOf(t.abhishekTime, t.darshanTime, t.bhojanTime, t.stayNote).any { it.isNotBlank() }) {
                SectionCard {
                    Text(tr("Timings and stay"), style = MaterialTheme.typography.titleMedium)
                    if (t.abhishekTime.isNotBlank()) TimingRow("Abhishek", t.abhishekTime)
                    if (t.darshanTime.isNotBlank()) TimingRow("Mandir darshan", t.darshanTime)
                    if (t.bhojanTime.isNotBlank()) TimingRow("Bhojanshala", t.bhojanTime)
                    if (t.stayNote.isNotBlank()) TimingRow("Dharmshala", t.stayNote)
                    Text(tr("Timings can change. Please call the Tirth office to confirm."), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }

            SectionCard {
                Text(tr("Facilities"), style = MaterialTheme.typography.titleMedium)
                Facility.shown.forEach { f ->
                    val has = f in t.facilities
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(if (has) 1f else 0.4f)) {
                        FacilityBadge(f, size = 34)
                        Spacer(Modifier.width(12.dp))
                        Text(f.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(if (has) "Available" else "Not listed", style = MaterialTheme.typography.labelMedium, color = Muted)
                    }
                }
                val verifiedOn = t.lastVerified
                Text(
                    if (verifiedOn != null) "✓ Details verified by a community admin on ${java.text.DateFormat.getDateInstance().format(java.util.Date(verifiedOn))}."
                    else "Not yet verified by the community. Please confirm with the Tirth office before travelling.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (verifiedOn != null) VerifiedGreen else Muted,
                )
            }

            SectionCard {
                Text(tr("Stay & Bhojan booking"), style = MaterialTheme.typography.titleMedium)
                if (t.phone.isNotBlank()) {
                    Text("Office: ${t.phone}", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        tr("Office contact not added yet. You can still prepare a request and share it, or suggest the contact number."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
                Button(onClick = { showBooking = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.EventAvailable, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Request accommodation"))
                }
                val mine = data.bookings.filter { it.tirthId == tirthId }.sortedByDescending { it.createdAt }
                if (mine.isNotEmpty()) {
                    Text(tr("Your requests"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    mine.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${b.dates} · ${b.people} yatri${if (b.people == 1) "" else "s"}", style = MaterialTheme.typography.bodyMedium)
                                Text(b.status.label, style = MaterialTheme.typography.labelMedium, color = if (b.status == BookingStatus.CONFIRMED) VerifiedGreen else Muted)
                            }
                            if (b.status == BookingStatus.SENT) {
                                TextButton(onClick = { Repo.setBookingStatus(b.id, BookingStatus.CONFIRMED) }) { Text(tr("Confirmed")) }
                                TextButton(onClick = { Repo.setBookingStatus(b.id, BookingStatus.CANCELLED) }) { Text(tr("Cancel")) }
                            }
                        }
                    }
                    Text(
                        tr("Mark a request as Confirmed once the Tirth office replies."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
            }

            OutlinedButton(onClick = onSuggest, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.EditNote, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Suggest an update (contact / facilities)"))
            }
            if (pendingUpdates > 0) {
                Text("$pendingUpdates suggested update(s) awaiting admin review", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            val others = data.templesInCity(t).filter { it.id != t.id }
            if (others.isNotEmpty()) {
                SectionCard {
                    Text("${others.size + 1} Digambar Jain temples in ${t.city}", style = MaterialTheme.typography.titleMedium)
                    others.forEach { o ->
                        Column(Modifier.fillMaxWidth().clickable { onOpenTirth(o.id) }.padding(vertical = 4.dp)) {
                            Text(o.name, style = MaterialTheme.typography.titleSmall)
                            Text(o.localityLine(), style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                    }
                }
            }
            if (t.address.isNotBlank()) {
                SectionCard { Text(t.address, style = MaterialTheme.typography.bodyMedium) }
            }
            BottomSpace()
        }
    }

    if (showBooking) {
        BookingDialog(t, onDismiss = { showBooking = false })
    }
}

@Composable
private fun BookingDialog(t: Tirth, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val data by Repo.data.collectAsState()
    var name by remember { mutableStateOf(data.userName) }
    var dates by remember { mutableStateOf("") }
    var people by remember { mutableStateOf("2") }
    var phone by remember { mutableStateOf("") }
    var needBhojan by remember { mutableStateOf(true) }

    val message = buildString {
        append("Jai Jinendra! Accommodation request for ${t.name}, ${t.city}.\n")
        append("Name: $name\n")
        append("Dates: $dates\n")
        append("Yatris: $people\n")
        if (needBhojan) append("Bhojanshala: required\n")
        if (phone.isNotBlank()) append("Contact: $phone\n")
        append("(Sent via Jain Vihar app)")
    }
    val valid = name.isNotBlank() && dates.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Request accommodation")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, label = { Text(tr("Your name *")) }, singleLine = true)
                OutlinedTextField(dates, { dates = it }, label = { Text(tr("Dates *")) }, placeholder = { Text(tr("e.g. 12–14 Jan")) }, singleLine = true)
                OutlinedTextField(
                    people, { v -> people = v.filter { it.isDigit() }.take(3) },
                    label = { Text(tr("Number of yatris")) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    phone, { phone = it }, label = { Text(tr("Your phone (optional)")) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = needBhojan, onCheckedChange = { needBhojan = it })
                    Text(tr("Need Bhojanshala"))
                }
                Text(
                    tr("This sends your request to the Tirth office. Your booking is confirmed only when the office replies."),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
        },
        confirmButton = {
            Row {
                if (t.phone.isNotBlank()) {
                    TextButton(enabled = valid, onClick = {
                        Repo.recordBookingRequest()
                        Repo.addBooking(t.id, dates, people.toIntOrNull() ?: 1)
                        openWhatsApp(context, t.phone, message)
                        onDismiss()
                    }) { Text(tr("WhatsApp")) }
                }
                TextButton(enabled = valid, onClick = {
                    Repo.recordBookingRequest()
                    Repo.addBooking(t.id, dates, people.toIntOrNull() ?: 1)
                    if (t.phone.isNotBlank()) sendSms(context, t.phone, message) else shareText(context, message)
                    onDismiss()
                }) { Text(if (t.phone.isNotBlank()) "SMS" else "Share request") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel")) } },
    )
}

@Composable
private fun TimingRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(tr(label), style = MaterialTheme.typography.labelLarge, color = Muted, modifier = Modifier.width(110.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
