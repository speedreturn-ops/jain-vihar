package com.jainvihar.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.pendingSightings
import com.jainvihar.app.data.pendingTirthUpdates
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.JainFlag
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.UpdateCard
import com.jainvihar.app.ui.theme.Muted

@Composable
fun ProfileScreen(onOpenAdmin: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    var name by remember(data.userName) { mutableStateOf(data.userName) }
    var showPin by remember { mutableStateOf(false) }
    var confirmRemoveDemo by remember { mutableStateOf(false) }

    val mine = data.sightings.filter { it.reporter.isNotBlank() && it.reporter.equals(data.userName, ignoreCase = true) }
    val myVerified = mine.count { it.status == Status.VERIFIED }
    val pendingCount = data.pendingSightings().size + data.pendingTirthUpdates().size

    ScreenScaffold(title = "Profile", topLevel = true) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                JainFlag(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)))
                Text(
                    if (data.userName.isBlank()) "Jai Jinendra 🙏" else "Jai Jinendra, ${data.userName} 🙏",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    "The five colours of the Jain flag honour the Pancha Parameshthi: " +
                        "white – Arihant, red – Siddha, yellow – Acharya, green – Upadhyay, blue – Sadhu.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }

            SectionCard {
                Text("Your name", style = MaterialTheme.typography.titleMedium)
                Text("Shown on the sightings and updates you contribute.", style = MaterialTheme.typography.bodySmall, color = Muted)
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("e.g. Ramesh Shah, Ahmedabad") },
                )
                Button(
                    onClick = {
                        Repo.setUserName(name)
                        Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                    },
                    enabled = name.trim() != data.userName && name.isNotBlank(),
                ) { Text("Save") }
            }

            AlertsCard()

            UpdateCard()

            SectionCard {
                Text("Your Seva", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Stat("${mine.size}", "Reports")
                    Stat("$myVerified", "Verified")
                }
            }

            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text("Admin / Moderator", style = MaterialTheme.typography.titleMedium)
                }
                if (data.isAdmin) {
                    Text("Admin mode is on. $pendingCount item(s) waiting for review.", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onOpenAdmin) { Text("Open verification queue") }
                        OutlinedButton(onClick = { Repo.disableAdmin() }) { Text("Exit admin") }
                    }
                    if (data.monks.any { it.isSample }) {
                        TextButton(onClick = { confirmRemoveDemo = true }) { Text("Remove demo Vihar data") }
                    }
                } else {
                    Text(
                        "Trusted community moderators verify sightings to keep information accurate.",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                    OutlinedButton(onClick = { showPin = true }) { Text("Enter admin PIN") }
                }
            }

            SectionCard {
                Text("About", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Jain Vihar supports Vihara Seva and Tirth yatra planning with community-reported, admin-verified information. " +
                        "Always confirm a Maharaj Ji's or Mata Ji's location locally before travelling, and follow the guidance of the sangh.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "This version stores data on this phone only. Map data © OpenStreetMap contributors.",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
            }
            BottomSpace()
        }
    }

    if (showPin) {
        var pin by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPin = false },
            title = { Text("Admin PIN") },
            text = {
                Column {
                    OutlinedTextField(
                        value = pin, onValueChange = { pin = it; wrong = false },
                        singleLine = true, isError = wrong,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        supportingText = { if (wrong) Text("Incorrect PIN") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (Repo.tryEnableAdmin(pin)) showPin = false else wrong = true
                }) { Text("Unlock") }
            },
            dismissButton = { TextButton(onClick = { showPin = false }) { Text("Cancel") } },
        )
    }

    if (confirmRemoveDemo) {
        AlertDialog(
            onDismissRequest = { confirmRemoveDemo = false },
            title = { Text("Remove demo data?") },
            text = { Text("This deletes the three demo Vihar groups and their sightings. The Tirth directory is kept. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = { Repo.removeSampleData(); confirmRemoveDemo = false }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { confirmRemoveDemo = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.tertiary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
    }
}
