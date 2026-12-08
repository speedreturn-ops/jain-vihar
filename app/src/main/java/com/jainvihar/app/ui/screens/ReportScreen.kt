@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.latestAny
import com.jainvihar.app.data.visibleMonks
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.MapPin
import com.jainvihar.app.ui.components.OsmMap
import com.jainvihar.app.ui.components.PinKind
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.suggestPlace
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.theme.Muted
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.io.File
import java.util.Locale

private const val NEW_MONK = "__new__"
private val titles = listOf("Maharaj Ji", "Mata Ji", "Acharya Shree", "Aryika Mata Ji")
private val sects = listOf("Bispanth", "Terapanth", "Taranpanth")

@Composable
fun ReportScreen(preselectedMonkId: String?, onBack: () -> Unit, onSubmitted: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val monks = data.visibleMonks().sortedBy { it.displayName }

    var monkId by rememberSaveable { mutableStateOf(preselectedMonkId ?: monks.firstOrNull()?.id ?: NEW_MONK) }
    var menuOpen by remember { mutableStateOf(false) }

    // New monk fields
    var name by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("Maharaj Ji") }
    var samuday by rememberSaveable { mutableStateOf("") }
    var sect by rememberSaveable { mutableStateOf("") }
    var thana by rememberSaveable { mutableStateOf("1") }

    // Sighting fields
    var lat by rememberSaveable { mutableStateOf<Double?>(null) }
    var lng by rememberSaveable { mutableStateOf<Double?>(null) }
    var place by rememberSaveable { mutableStateOf("") }
    var headingTo by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var reporter by rememberSaveable { mutableStateOf(data.userName) }
    var locating by remember { mutableStateOf(false) }
    var focus by remember { mutableStateOf<GeoPoint?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    var walking by rememberSaveable { mutableStateOf(false) }
    var lastSuggested by rememberSaveable { mutableStateOf("") }

    // Start the map near the monk's last known position, if any.
    val startPoint = remember {
        preselectedMonkId?.let { data.latestAny(it) }?.let { GeoPoint(it.lat, it.lng) }
    }

    fun suggestFor(la: Double, ln: Double) {
        scope.launch {
            val guess = suggestPlace(context, la, ln) ?: return@launch
            if (place.isBlank() || place == lastSuggested) {
                place = guess
                lastSuggested = guess
            }
        }
    }

    fun useMyLocation() {
        locating = true
        scope.launch {
            val loc = currentLocation(context)
            locating = false
            if (loc == null) {
                Toast.makeText(context, "Couldn't get location. Tap the map to place the pin.", Toast.LENGTH_LONG).show()
            } else {
                lat = loc.latitude; lng = loc.longitude
                focus = GeoPoint(loc.latitude, loc.longitude)
                suggestFor(loc.latitude, loc.longitude)
            }
        }
    }

    // Quick report: if location permission is already granted, pin the user's position straight away.
    LaunchedEffect(Unit) {
        if (lat == null && hasLocationPermission(context)) useMyLocation()
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) useMyLocation()
        else Toast.makeText(context, "Tap the map to place the pin instead.", Toast.LENGTH_SHORT).show()
    }

    fun storePhoto(uri: Uri) {
        scope.launch {
            val saved = Repo.savePhoto(context, uri)
            if (saved == null) Toast.makeText(context, "Couldn't save photo", Toast.LENGTH_SHORT).show()
            else photoPath = saved
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) storePhoto(uri)
    }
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

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun submit() {
        val la = lat
        val ln = lng
        val isNew = monkId == NEW_MONK
        val error = when {
            isNew && name.isBlank() -> "Enter the name or group"
            la == null || ln == null -> "Pin the location on the map"
            place.isBlank() -> "Enter the village / place name"
            photoPath == null -> "A photo is required. Use the camera or gallery."
            reporter.isBlank() -> "Enter your name"
            !agreed -> "Please tick the confirmation box"
            walking && !hasLocationPermission(context) -> "Allow location access to share your live location"
            else -> null
        }
        if (error != null || la == null || ln == null) {
            Toast.makeText(context, error ?: "Pin the location on the map", Toast.LENGTH_SHORT).show()
            return
        }
        if (data.userName.isBlank()) Repo.setUserName(reporter)
        val reportedMonkId = Repo.reportSighting(
            existingMonkId = if (isNew) null else monkId,
            newMonk = if (isNew) Repo.NewMonk(name, title, samuday, sect, thana.toIntOrNull() ?: 1) else null,
            lat = la, lng = ln,
            place = place, headingTo = headingTo, note = note,
            photoPath = photoPath, reporter = reporter,
        )
        if (walking && hasLocationPermission(context)) {
            Repo.startLive(reportedMonkId, reporter, la, ln)
            com.jainvihar.app.live.LiveShareService.start(context)
        }
        Toast.makeText(context, "Thank you! Report sent for verification.", Toast.LENGTH_LONG).show()
        onSubmitted()
    }

    ScreenScaffold(title = tr("Report a sighting"), subtitle = tr("Help others offer Vandana & Seva"), onBack = onBack) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ---- Who ----
            SectionCard {
                Text(tr("Who did you see?"), style = MaterialTheme.typography.titleMedium)
                val selectedLabel = if (monkId == NEW_MONK) "+ New Maharaj Ji / Mata Ji / group"
                else monks.firstOrNull { it.id == monkId }?.displayName ?: "Select"
                ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(tr("Maharaj Ji / Mata Ji / group")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(tr("+ New Maharaj Ji / Mata Ji / group")) },
                            onClick = { monkId = NEW_MONK; menuOpen = false },
                        )
                        monks.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m.displayName) },
                                onClick = { monkId = m.id; menuOpen = false },
                            )
                        }
                    }
                }

                if (monkId == NEW_MONK) {
                    Text(tr("Title"), style = MaterialTheme.typography.labelLarge, color = Muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        titles.forEach { t ->
                            FilterChip(selected = title == t, onClick = { title = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(
                        value = name, onValueChange = { name = it },
                        label = { Text(tr("Name *")) },
                        placeholder = { Text(tr("e.g. Shri Hemchandra Vijayji")) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                    )
                    OutlinedTextField(
                        value = samuday, onValueChange = { samuday = it },
                        label = { Text(tr("Sangh / Parampara (optional)")) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                    )
                    Text(tr("Sampraday"), style = MaterialTheme.typography.labelLarge, color = Muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sects.forEach { s ->
                            FilterChip(selected = sect == s, onClick = { sect = if (sect == s) "" else s }, label = { Text(s) })
                        }
                    }
                    OutlinedTextField(
                        value = thana, onValueChange = { v -> thana = v.filter { it.isDigit() }.take(3) },
                        label = { Text(tr("Number of members in the Sangh")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                    )
                }
            }

            // ---- Where ----
            SectionCard {
                Text(tr("Where?"), style = MaterialTheme.typography.titleMedium)
                Text(tr("Use your GPS location, or tap the map to drop the pin."), style = MaterialTheme.typography.bodySmall, color = Muted)
                val la = lat
                val ln = lng
                Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(14.dp))) {
                    OsmMap(
                        modifier = Modifier.fillMaxSize(),
                        pins = if (la != null && ln != null) listOf(MapPin("sel", la, ln, PinKind.MONK_VERIFIED)) else emptyList(),
                        initialCenter = startPoint ?: GeoPoint(22.5, 78.5),
                        initialZoom = if (startPoint != null) 10.0 else 4.5,
                        focus = focus,
                        focusZoom = 14.0,
                        onTap = { p -> lat = p.latitude; lng = p.longitude; suggestFor(p.latitude, p.longitude) },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        if (hasLocationPermission(context)) useMyLocation() else permLauncher.launch(LocationPermissions)
                    }) {
                        Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (locating) "Locating…" else "Use my location")
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (la != null && ln != null) String.format(Locale.US, "%.5f, %.5f", la, ln) else "No pin yet",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
                OutlinedTextField(
                    value = place, onValueChange = { place = it },
                    label = { Text(tr("Village / place *")) },
                    placeholder = { Text(tr("e.g. Bagodara, near highway temple")) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
                OutlinedTextField(
                    value = headingTo, onValueChange = { headingTo = it },
                    label = { Text(tr("Heading towards (optional)")) },
                    placeholder = { Text(tr("Next stop, if known")) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
            }

            // ---- Photo ----
            SectionCard {
                Text(tr("Photo * (required)"), style = MaterialTheme.typography.titleMedium)
                Text(
                    tr("A photo is required so admins can verify the report. Please take photos respectfully and only where permitted."),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                val p = photoPath
                if (p != null) {
                    Box {
                        AsyncImage(
                            model = File(p), contentDescription = "Selected photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)),
                        )
                        FilledIconButton(
                            onClick = { photoPath = null },
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                        ) { Icon(Icons.Filled.Close, "Remove photo") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { launchCamera() }) {
                        Icon(Icons.Filled.AddAPhoto, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Camera"))
                    }
                    OutlinedButton(onClick = {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Gallery"))
                    }
                }
            }

            // ---- Notes & reporter ----
            SectionCard {
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text(tr("Notes (optional)")) },
                    placeholder = { Text(tr("e.g. Seva needed: water, Vihar sevak for tomorrow")) },
                    modifier = Modifier.fillMaxWidth(), minLines = 2,
                )
                OutlinedTextField(
                    value = reporter, onValueChange = { reporter = it },
                    label = { Text(tr("Your name *")) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
            }

            SectionCard {
                Text(tr("Are you walking with them?"), style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.FilterChip(selected = !walking, onClick = { walking = false }, label = { Text(tr("I only saw them")) })
                    Spacer(Modifier.width(8.dp))
                    androidx.compose.material3.FilterChip(selected = walking, onClick = {
                        walking = true
                        if (android.os.Build.VERSION.SDK_INT >= 33) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }, label = { Text(tr("I am walking with them")) })
                }
                if (walking) {
                    Text(
                        tr("Your live location will be shared on the map so devotees can reach the Vihar. The app asks every hour if the Vihar is still on. You can stop any time."),
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
            }

            Row(verticalAlignment = Alignment.Top) {
                Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                Text(
                    tr("I confirm this report is accurate and respectful. I did not disturb the Maharaj Ji / Mata Ji, and I have permission for any photo attached."),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Button(onClick = { submit() }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(tr("Submit for verification"))
            }
            BottomSpace()
        }
    }
}
