package com.jainvihar.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
fun TirthDetailScreen(tirthId: String, onBack: () -> Unit, onSuggest: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val t = data.tirth(tirthId)
    var showBooking by remember { mutableStateOf(false) }

    if (t == null) {
        ScreenScaffold(title = "Not found", onBack = onBack) { p ->
            EmptyState("Not found", "This Tirth may have been removed.", Modifier.padding(p))
        }
        return
    }
    val pendingUpdates = data.tirthUpdates.count { it.tirthId == tirthId && it.status == Status.PENDING }

    ScreenScaffold(title = t.name, subtitle = "${t.city}, ${t.state}", onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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
                        Text("Directions")
                    }
                    if (t.phone.isNotBlank()) {
                        OutlinedButton(onClick = { dialNumber(context, t.phone) }) {
                            Icon(Icons.Filled.Call, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call")
                        }
                    }
                }
            }

            SectionCard {
                Text("Facilities", style = MaterialTheme.typography.titleMedium)
                Facility.entries.forEach { f ->
                    val has = f in t.facilities
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(if (has) 1f else 0.4f)) {
                        FacilityBadge(f, size = 34)
                        Spacer(Modifier.width(12.dp))
                        Text(f.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(if (has) "Available" else "Not listed", style = MaterialTheme.typography.labelMedium, color = Muted)
                    }
                }
                Text(
                    "Facility details are community-maintained. Please confirm with the Tirth office.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }

            SectionCard {
                Text("Stay & Bhojan booking", style = MaterialTheme.typography.titleMedium)
                if (t.phone.isNotBlank()) {
                    Text("Office: ${t.phone}", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(
                        "Office contact not added yet. You can still prepare a request and share it, or suggest the contact number.",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
                Button(onClick = { showBooking = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.EventAvailable, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Request accommodation")
                }
            }

            OutlinedButton(onClick = onSuggest, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.EditNote, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Suggest an update (contact / facilities)")
            }
            if (pendingUpdates > 0) {
                Text("$pendingUpdates suggested update(s) awaiting admin review", style = MaterialTheme.typography.bodySmall, color = Muted)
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
        title = { Text("Request accommodation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, label = { Text("Your name *") }, singleLine = true)
                OutlinedTextField(dates, { dates = it }, label = { Text("Dates *") }, placeholder = { Text("e.g. 12–14 Jan") }, singleLine = true)
                OutlinedTextField(
                    people, { v -> people = v.filter { it.isDigit() }.take(3) },
                    label = { Text("Number of yatris") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    phone, { phone = it }, label = { Text("Your phone (optional)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Checkbox(checked = needBhojan, onCheckedChange = { needBhojan = it })
                    Text("Need Bhojanshala")
                }
                Text(
                    "This sends your request to the Tirth office. Your booking is confirmed only when the office replies.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                Repo.recordBookingRequest()
                if (t.phone.isNotBlank()) sendSms(context, t.phone, message) else shareText(context, message)
                onDismiss()
            }) { Text(if (t.phone.isNotBlank()) "Send SMS" else "Share request") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
