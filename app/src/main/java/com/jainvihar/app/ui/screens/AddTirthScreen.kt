@file:OptIn(ExperimentalLayoutApi::class)

package com.jainvihar.app.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.jainvihar.app.data.Facility
import com.jainvihar.app.data.NewTirth
import com.jainvihar.app.data.Repo
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.tr
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID

/** Suggest a Tirth that is not yet in the directory. It appears after an admin verifies it. */
@Composable
fun AddTirthScreen(onBack: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var area by rememberSaveable { mutableStateOf("") }
    var village by rememberSaveable { mutableStateOf("") }
    var taluka by rememberSaveable { mutableStateOf("") }
    var district by rememberSaveable { mutableStateOf("") }
    var pincode by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf("") }
    var sect by rememberSaveable { mutableStateOf("") }
    var abhishek by rememberSaveable { mutableStateOf("") }
    var darshan by rememberSaveable { mutableStateOf("") }
    var bhojan by rememberSaveable { mutableStateOf("") }
    var stayNote by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var latText by rememberSaveable { mutableStateOf("") }
    var lngText by rememberSaveable { mutableStateOf("") }
    var reporter by rememberSaveable { mutableStateOf(data.userName) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val facilities = remember { mutableStateOf(setOf<Facility>()) }

    fun useMyLocation() {
        scope.launch {
            val loc = currentLocation(context)
            if (loc == null) {
                Toast.makeText(context, "Couldn't get your location", Toast.LENGTH_SHORT).show()
            } else {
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

    fun submit() {
        val la = latText.trim().toDoubleOrNull()
        val ln = lngText.trim().toDoubleOrNull()
        val error = when {
            name.isBlank() -> "Enter the Tirth name"
            city.isBlank() && village.isBlank() -> "Enter the city or village"
            state.isBlank() -> "Enter the state"
            la == null || ln == null || la !in -90.0..90.0 || ln !in -180.0..180.0 -> "Add the location (use my location, or type latitude and longitude)"
            photoPath == null -> "A photo of the Tirth is required"
            reporter.isBlank() -> "Enter your name"
            else -> null
        }
        if (error != null || la == null || ln == null) {
            Toast.makeText(context, tr(error ?: ""), Toast.LENGTH_SHORT).show()
            return
        }
        Repo.setUserName(reporter)
        Repo.submitNewTirth(
            NewTirth(
                id = UUID.randomUUID().toString().take(12), name = name.trim(), city = city.trim().ifBlank { village.trim() }, state = state.trim(),
                area = area.trim(), village = village.trim(), taluka = taluka.trim(), district = district.trim(), pincode = pincode.trim(), address = address.trim(),
                lat = la, lng = ln, sect = sect.trim(), description = description.trim(),
                abhishekTime = abhishek.trim(), darshanTime = darshan.trim(), bhojanTime = bhojan.trim(), stayNote = stayNote.trim(),
                facilities = facilities.value.toList(), phone = phone.trim(), photoPath = photoPath,
                reporter = reporter.trim(), submittedAt = System.currentTimeMillis(),
            ),
        )
        Toast.makeText(context, tr("Thank you! Sent for verification."), Toast.LENGTH_LONG).show()
        onBack()
    }

    ScreenScaffold(title = tr("Add a new Tirth"), subtitle = tr("Goes live after an admin verifies it"), onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                OutlinedTextField(name, { name = it }, label = { Text(tr("Tirth name *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(sect, { sect = it }, label = { Text(tr("Parampara / Panth (optional)")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }

            SectionCard {
                Text(tr("Where is it?"), style = MaterialTheme.typography.titleMedium)
                Text(tr("A city can have many Digambar Jain temples. Give the area so visitors can tell them apart."), style = MaterialTheme.typography.bodySmall, color = Muted)
                OutlinedTextField(area, { area = it }, label = { Text(tr("Area / locality / colony")) }, placeholder = { Text("e.g. Fatehgunj") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(city, { city = it }, label = { Text(tr("City / town *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(village, { village = it }, label = { Text(tr("Village (if in a village)")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(taluka, { taluka = it }, label = { Text(tr("Taluka / Tehsil")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(district, { district = it }, label = { Text(tr("District")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(state, { state = it }, label = { Text(tr("State *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(
                    pincode, { pincode = it.filter { c -> c.isDigit() }.take(6) }, label = { Text(tr("Pincode")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(address, { address = it }, label = { Text(tr("Street address / landmark")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }

            SectionCard {
                OutlinedTextField(
                    phone, { phone = it }, label = { Text(tr("Office contact")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
                OutlinedTextField(description, { description = it }, label = { Text(tr("Details (optional)")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }

            SectionCard {
                Text(tr("Timings and stay"), style = MaterialTheme.typography.titleMedium)
                Text(tr("Add what you know. Others can correct it later."), style = MaterialTheme.typography.bodySmall, color = Muted)
                OutlinedTextField(abhishek, { abhishek = it }, label = { Text(tr("Abhishek time")) }, placeholder = { Text("e.g. 6:30 am, daily") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(darshan, { darshan = it }, label = { Text(tr("Mandir darshan timings")) }, placeholder = { Text("e.g. 5 am – 12 pm, 4 pm – 8 pm") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(bhojan, { bhojan = it }, label = { Text(tr("Bhojanshala timings")) }, placeholder = { Text("e.g. Lunch 11 – 1, Dinner 5 – 6") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(stayNote, { stayNote = it }, label = { Text(tr("Dharmshala: rooms, charges, booking")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }

            SectionCard {
                Text(tr("Location"), style = MaterialTheme.typography.titleMedium)
                Text(
                    tr("Stand at the Tirth and tap the button, or type the latitude and longitude."),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                OutlinedButton(onClick = {
                    if (hasLocationPermission(context)) useMyLocation() else permLauncher.launch(LocationPermissions)
                }) {
                    Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp))
                    Text(tr("Use my location"), modifier = Modifier.padding(start = 8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        latText, { latText = it }, label = { Text(tr("Latitude")) }, modifier = Modifier.weight(1f), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    OutlinedTextField(
                        lngText, { lngText = it }, label = { Text(tr("Longitude")) }, modifier = Modifier.weight(1f), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
            }

            SectionCard {
                Text(tr("Facilities"), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Facility.shown.forEach { f ->
                        val on = f in facilities.value
                        FilterChip(
                            selected = on,
                            onClick = { facilities.value = if (on) facilities.value - f else facilities.value + f },
                            label = { Text(tr(f.label)) },
                        )
                    }
                }
            }

            SectionCard {
                Text(tr("Photo * (required)"), style = MaterialTheme.typography.titleMedium)
                val p = photoPath
                if (p != null) {
                    AsyncImage(
                        model = File(p), contentDescription = "Tirth photo", contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    OutlinedButton(onClick = { photoPath = null }) { Text(tr("Remove photo")) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { launchCamera() }) {
                        Icon(Icons.Filled.AddAPhoto, null, Modifier.size(18.dp))
                        Text(tr("Camera"), modifier = Modifier.padding(start = 8.dp))
                    }
                    OutlinedButton(onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Icon(Icons.Filled.PhotoLibrary, null, Modifier.size(18.dp))
                        Text(tr("Gallery"), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }

            OutlinedTextField(reporter, { reporter = it }, label = { Text(tr("Your name *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = { submit() }, modifier = Modifier.fillMaxWidth()) { Text(tr("Submit for verification")) }
            BottomSpace()
        }
    }
}
