package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import java.io.File
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Facility
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.tirth
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.FacilityBadge
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.theme.Muted

@Composable
fun SuggestUpdateScreen(tirthId: String, onBack: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val t = data.tirth(tirthId)
    if (t == null) {
        ScreenScaffold(title = tr("Not found"), onBack = onBack) { p -> EmptyState("Not found", "", Modifier.padding(p)) }
        return
    }

    var phone by rememberSaveable { mutableStateOf(t.phone) }
    val selected = remember { mutableStateOf(t.facilities.filter { !it.hidden }.toSet()) }
    var note by rememberSaveable { mutableStateOf("") }
    var reporter by rememberSaveable { mutableStateOf(data.userName) }
    var photoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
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

    ScreenScaffold(title = tr("Suggest an update"), subtitle = t.name, onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                Text(tr("Office contact"), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text(tr("Phone number")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
            }
            SectionCard {
                Text(tr("Facilities available"), style = MaterialTheme.typography.titleMedium)
                Facility.shown.forEach { f ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FacilityBadge(f, size = 30)
                        Spacer(Modifier.width(12.dp))
                        Text(tr(f.label), modifier = Modifier.weight(1f))
                        Checkbox(
                            checked = f in selected.value,
                            onCheckedChange = { on -> selected.value = if (on) selected.value + f else selected.value - f },
                        )
                    }
                }
            }
            SectionCard {
                Text(tr("Photo * (required)"), style = MaterialTheme.typography.titleMedium)
                Text(tr("Add a recent photo that shows the update, such as the board, the building or the facility."), style = MaterialTheme.typography.bodySmall, color = Muted)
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
            SectionCard {
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text(tr("Note for admin (optional)")) },
                    placeholder = { Text(tr("e.g. New dharmshala block opened in 2026")) },
                    modifier = Modifier.fillMaxWidth(), minLines = 2,
                )
                OutlinedTextField(
                    value = reporter, onValueChange = { reporter = it },
                    label = { Text(tr("Your name *")) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
                Text(tr("Changes go live after an admin verifies them."), style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            Button(
                onClick = {
                    if (photoPath == null) {
                        Toast.makeText(context, "A photo is required", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (reporter.isBlank()) {
                        Toast.makeText(context, "Enter your name", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (data.userName.isBlank()) Repo.setUserName(reporter)
                    Repo.submitTirthUpdate(
                        tirthId, phone,
                        Facility.shown.filter { it in selected.value },
                        note, reporter, photoPath,
                    )
                    Toast.makeText(context, "Thank you! Sent for verification.", Toast.LENGTH_LONG).show()
                    onBack()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("Submit update")) }
            BottomSpace()
        }
    }
}
