@file:OptIn(ExperimentalLayoutApi::class)

package com.jainvihar.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.jainvihar.app.data.DhamKind
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.ViharDham
import com.jainvihar.app.data.dham
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.data.visibleDhams
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.MapPin
import com.jainvihar.app.ui.components.OsmMap
import com.jainvihar.app.ui.components.PinKind
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.StatusChip
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.dialNumber
import com.jainvihar.app.ui.components.formatKm
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.VerifiedGreen
import com.jainvihar.app.ui.tr
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.io.File
import java.util.Locale
import java.util.UUID

private fun where(d: ViharDham) = listOf(d.village, d.city, d.state).filter { it.isNotBlank() }.joinToString(", ")

private fun facts(d: ViharDham): String = buildList {
    if (d.canStay) add(if (d.capacity > 0) "Stay for ${d.capacity}" else "Stay")
    if (d.canAahar) add("Aahar")
}.joinToString(" · ")

/** Places where the Sangh can stay and take aahar during Vihar. */
@Composable
fun DhamListScreen(onBack: () -> Unit, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    ScreenScaffold(title = tr("Vihar Dham"), subtitle = tr("Places for Sangh stay and aahar"), onBack = onBack) { padding ->
        DhamListBody(onOpen, onAdd, Modifier.padding(padding))
    }
}

/** The Vihar Dham list without a scaffold, so it can sit inside the Tirth tab. */
@Composable
fun DhamListBody(onOpen: (String) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var me by remember { mutableStateOf<Pair<Double, Double>?>(null) }

    fun locate() {
        scope.launch {
            val loc = currentLocation(context)
            if (loc != null) me = loc.latitude to loc.longitude
            else Toast.makeText(context, "Couldn't get your location", Toast.LENGTH_SHORT).show()
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locate()
    }

    val q = query.trim()
    val list = data.visibleDhams()
        .filter { q.isEmpty() || it.name.contains(q, true) || it.city.contains(q, true) || it.village.contains(q, true) || it.state.contains(q, true) }
        .let { l -> me?.let { m -> l.sortedBy { distanceKm(m.first, m.second, it.lat, it.lng) } } ?: l.sortedBy { it.name.lowercase() } }

    run {
        Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionCard {
                Text(
                    tr("Vihar Dham are places on the Vihar route where Maharaj Ji and Mata Ji's Sangh can rest and take aahar. They can be a Jain place, a home, or another religion's place. Use a place only after talking to the owner."),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                Button(onClick = onAdd) { Text(tr("Add a Vihar Dham")) }
            }
            OutlinedTextField(
                value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(tr("Search by name, village, city or state")) },
            )
            FilterChip(
                selected = me != null,
                onClick = {
                    if (me != null) me = null
                    else if (hasLocationPermission(context)) locate() else permLauncher.launch(LocationPermissions)
                },
                label = { Text(tr("Nearest to me")) },
            )
            if (list.isEmpty()) {
                EmptyState("No Vihar Dham yet", "Add the first place where the Sangh can stay or take aahar. It appears after an admin verifies it.")
            }
            list.forEach { d ->
                SectionCard(Modifier.clickable { onOpen(d.id) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(d.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                where(d) + (me?.let { m -> " · ${formatKm(distanceKm(m.first, m.second, d.lat, d.lng))} away" } ?: ""),
                                style = MaterialTheme.typography.bodySmall, color = Muted,
                            )
                        }
                        StatusChip(d.status)
                    }
                    Text(tr(d.kind.label) + if (facts(d).isNotBlank()) " · ${facts(d)}" else "", style = MaterialTheme.typography.bodyMedium)
                }
            }
            BottomSpace()
        }
    }
}

@Composable
fun DhamDetailScreen(dhamId: String, onBack: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val d = data.dham(dhamId)
    ScreenScaffold(title = d?.name ?: tr("Vihar Dham"), subtitle = d?.let { where(it) }, onBack = onBack) { padding ->
        if (d == null) {
            EmptyState("Not found", "This place is no longer available.")
            return@ScreenScaffold
        }
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            d.photoPath?.let { p ->
                AsyncImage(
                    model = File(p), contentDescription = d.name, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(18.dp)),
                )
            }
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(18.dp))) {
                OsmMap(
                    modifier = Modifier.fillMaxSize(),
                    pins = listOf(MapPin("d", d.lat, d.lng, PinKind.DHAM)),
                    initialCenter = GeoPoint(d.lat, d.lng), initialZoom = 13.0,
                )
            }
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(d.kind.label), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f))
                    StatusChip(d.status)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Stay"), style = MaterialTheme.typography.labelLarge, color = Muted, modifier = Modifier.width(80.dp))
                    Text(if (d.canStay) (if (d.capacity > 0) "Available · up to ${d.capacity} people" else "Available") else "Not available")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Aahar"), style = MaterialTheme.typography.labelLarge, color = Muted, modifier = Modifier.width(80.dp))
                    Text(if (d.canAahar) "Arrangement possible" else "Not available")
                }
                if (d.contactName.isNotBlank()) {
                    Row { Text(tr("Contact"), style = MaterialTheme.typography.labelLarge, color = Muted, modifier = Modifier.width(80.dp)); Text(d.contactName) }
                }
                if (d.notes.isNotBlank()) Text(d.notes, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { openDirections(context, d.lat, d.lng, d.name) }) {
                        Icon(Icons.Filled.Directions, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("Directions"))
                    }
                    if (d.phone.isNotBlank()) {
                        OutlinedButton(onClick = { dialNumber(context, d.phone) }) {
                            Icon(Icons.Filled.Call, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("Call"))
                        }
                    }
                }
                Text(
                    tr("Please speak to the owner before the Sangh comes. Availability is not guaranteed. This place may belong to an individual or another religion, so be respectful of their rules."),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
            BottomSpace()
        }
    }
}

/** Vihar Dham close to a point, for example near where a Sangh was last seen. */
@Composable
fun NearbyDhamCard(lat: Double, lng: Double, onOpen: (String) -> Unit) {
    val data by Repo.data.collectAsState()
    val near = data.dhams.filter { it.status == com.jainvihar.app.data.Status.VERIFIED }
        .map { it to distanceKm(lat, lng, it.lat, it.lng) }.filter { it.second <= 30.0 }.sortedBy { it.second }.take(4)
    if (near.isEmpty()) return
    SectionCard {
        Text(tr("Stay and aahar places nearby (Vihar Dham)"), style = MaterialTheme.typography.titleMedium)
        near.forEach { (d, km) ->
            Column(Modifier.fillMaxWidth().clickable { onOpen(d.id) }) {
                Text(d.name, style = MaterialTheme.typography.titleSmall)
                Text("${formatKm(km)} away · ${facts(d)}", style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}

@Composable
fun AddDhamScreen(onBack: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(DhamKind.JAIN_PLACE) }
    var village by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf("") }
    var contact by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var canStay by rememberSaveable { mutableStateOf(true) }
    var capacity by rememberSaveable { mutableStateOf("") }
    var canAahar by rememberSaveable { mutableStateOf(false) }
    var notes by rememberSaveable { mutableStateOf("") }
    var latText by rememberSaveable { mutableStateOf("") }
    var lngText by rememberSaveable { mutableStateOf("") }
    var reporter by rememberSaveable { mutableStateOf(data.userName) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun useMyLocation() {
        scope.launch {
            val loc = currentLocation(context)
            if (loc == null) Toast.makeText(context, "Couldn't get your location", Toast.LENGTH_SHORT).show()
            else {
                latText = String.format(Locale.US, "%.5f", loc.latitude)
                lngText = String.format(Locale.US, "%.5f", loc.longitude)
            }
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) useMyLocation()
    }
    fun storePhoto(uri: Uri) {
        scope.launch {
            val saved = Repo.savePhoto(context, uri)
            if (saved == null) Toast.makeText(context, "Couldn't save photo", Toast.LENGTH_SHORT).show() else photoPath = saved
        }
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) storePhoto(uri) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = pendingCameraUri
        if (ok && u != null) storePhoto(Uri.parse(u))
    }
    fun launchCamera() {
        try {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            pendingCameraUri = uri.toString()
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "Camera not available", Toast.LENGTH_SHORT).show()
        }
    }

    fun submit() {
        val la = latText.trim().toDoubleOrNull()
        val ln = lngText.trim().toDoubleOrNull()
        val error = when {
            name.isBlank() -> "Enter the place name"
            city.isBlank() && village.isBlank() -> "Enter the village or city"
            state.isBlank() -> "Enter the state"
            la == null || ln == null || la !in -90.0..90.0 || ln !in -180.0..180.0 -> "Add the location (use my location, or type latitude and longitude)"
            photoPath == null -> "A photo of the place is required"
            reporter.isBlank() -> "Enter your name"
            !canStay && !canAahar -> "Choose stay, aahar or both"
            phone.isNotBlank() && !agreed -> "Please confirm the owner agrees to share this number"
            else -> null
        }
        if (error != null || la == null || ln == null) {
            Toast.makeText(context, tr(error ?: ""), Toast.LENGTH_SHORT).show()
            return
        }
        Repo.setUserName(reporter)
        Repo.submitDham(
            ViharDham(
                id = UUID.randomUUID().toString().take(12), name = name.trim(), kind = kind,
                village = village.trim(), city = city.trim(), state = state.trim(), lat = la, lng = ln,
                contactName = contact.trim(), phone = phone.trim(), canStay = canStay,
                capacity = capacity.toIntOrNull() ?: 0, canAahar = canAahar, notes = notes.trim(),
                photoPath = photoPath, reporter = reporter.trim(), submittedAt = System.currentTimeMillis(),
            ),
        )
        Toast.makeText(context, tr("Thank you! Sent for verification."), Toast.LENGTH_LONG).show()
        onBack()
    }

    ScreenScaffold(title = tr("Add a Vihar Dham"), subtitle = tr("Goes live after an admin verifies it"), onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionCard {
                OutlinedTextField(name, { name = it }, label = { Text(tr("Place name *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text(tr("Type of place"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DhamKind.values().forEach { k -> FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(tr(k.label)) }) }
                }
                OutlinedTextField(village, { village = it }, label = { Text(tr("Village")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(city, { city = it }, label = { Text(tr("City / taluka")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(state, { state = it }, label = { Text(tr("State *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            SectionCard {
                Text(tr("What is available"), style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Stay for the Sangh"), modifier = Modifier.weight(1f)); Switch(checked = canStay, onCheckedChange = { canStay = it })
                }
                if (canStay) {
                    OutlinedTextField(
                        capacity, { capacity = it.filter { c -> c.isDigit() }.take(4) }, label = { Text(tr("How many people can stay")) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Aahar (shuddh food) can be arranged"), modifier = Modifier.weight(1f)); Switch(checked = canAahar, onCheckedChange = { canAahar = it })
                }
                OutlinedTextField(notes, { notes = it }, label = { Text(tr("Notes (rules, best time to call, distance from highway)")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
            SectionCard {
                Text(tr("Owner contact"), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(contact, { contact = it }, label = { Text(tr("Contact person")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(
                    phone, { phone = it }, label = { Text(tr("Phone number")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                Row(verticalAlignment = Alignment.Top) {
                    Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                    Text(
                        tr("I have spoken to the owner. They agree to list this place and to share this phone number with the community."),
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
            SectionCard {
                Text(tr("Location"), style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { if (hasLocationPermission(context)) useMyLocation() else permLauncher.launch(LocationPermissions) }) {
                    Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp)); Text(tr("Use my location"), modifier = Modifier.padding(start = 8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(latText, { latText = it }, label = { Text(tr("Latitude")) }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(lngText, { lngText = it }, label = { Text(tr("Longitude")) }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            }
            SectionCard {
                Text(tr("Photo * (required)"), style = MaterialTheme.typography.titleMedium)
                val p = photoPath
                if (p != null) {
                    AsyncImage(model = File(p), contentDescription = "Photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)))
                    OutlinedButton(onClick = { photoPath = null }) { Text(tr("Remove photo")) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { launchCamera() }) { Icon(Icons.Filled.AddAPhoto, null, Modifier.size(18.dp)); Text(tr("Camera"), modifier = Modifier.padding(start = 8.dp)) }
                    OutlinedButton(onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp)); Text(tr("Gallery"), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
            OutlinedTextField(reporter, { reporter = it }, label = { Text(tr("Your name *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = { submit() }, modifier = Modifier.fillMaxWidth()) { Text(tr("Submit for verification")) }
            BottomSpace()
        }
    }
}
