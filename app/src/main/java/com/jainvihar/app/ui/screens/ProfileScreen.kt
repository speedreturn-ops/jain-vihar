package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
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
import com.jainvihar.app.data.pendingSightings
import com.jainvihar.app.data.pendingTirthUpdates
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.JainFlag
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.UpdateCard
import com.jainvihar.app.ui.theme.Muted

/** One page of the Menu: profile, alerts, language, updates, admin or about. */
@Composable
fun MenuPageScreen(kind: String, onBack: () -> Unit, onOpenAdmin: () -> Unit) {
    val title = when (kind) {
        "profile" -> "My profile"
        "alerts" -> "Alerts & background"
        "language" -> "Language & text size"
        "updates" -> "App updates & data"
        "admin" -> "Admin / Moderator"
        else -> "About"
    }
    ScreenScaffold(title = tr(title), onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (kind) {
                "profile" -> {
                    ProfileHeaderCards()
                    ContributionCard()
                }
                "alerts" -> {
                    AlertsCard()
                    BackgroundCard()
                }
                "language" -> LanguageCard()
                "updates" -> {
                    UpdateCard()
                    CloudStatusCard()
                }
                "admin" -> AdminCard(onOpenAdmin)
                else -> AboutCard()
            }
            BottomSpace()
        }
    }
}

@Composable
private fun ProfileHeaderCards() {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    var name by remember(data.userName) { mutableStateOf(data.userName) }
    SectionCard {
        JainFlag(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)))
        Text(
            if (data.userName.isBlank()) "Jai Jinendra 🙏" else "Jai Jinendra, ${data.userName} 🙏",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            tr("The five colours of the Jain flag honour the Pancha Parameshthi: ") +
                "white – Arihant, red – Siddha, yellow – Acharya, green – Upadhyay, blue – Sadhu.",
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
    SectionCard {
        Text(tr("Your name"), style = MaterialTheme.typography.titleMedium)
        Text(tr("Shown on the sightings and updates you contribute."), style = MaterialTheme.typography.bodySmall, color = Muted)
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true,
            placeholder = { Text(tr("e.g. Ramesh Shah, Ahmedabad")) },
        )
        Button(
            onClick = {
                Repo.setUserName(name)
                Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
            },
            enabled = name.trim() != data.userName && name.isNotBlank(),
        ) { Text(tr("Save")) }
    }
}

@Composable
private fun AboutCard() {
    var taps by remember { mutableStateOf(0) }
    val context = androidx.compose.ui.platform.LocalContext.current
    SectionCard {
        Text(
            tr("About"), style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.clickable {
                taps++
                if (taps >= 7) {
                    taps = 0
                    Repo.revealAdmin()
                    android.widget.Toast.makeText(context, "Admin option is now in the Menu", android.widget.Toast.LENGTH_SHORT).show()
                }
            },
        )
        Text(
            tr("Jain Vihar supports Vihara Seva and Tirth yatra planning with community-reported, admin-verified information. ") +
                "Always confirm a Maharaj Ji's or Mata Ji's location locally before travelling, and follow the guidance of the sangh.",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            tr("Reports are shared online with other users. Map data © OpenStreetMap contributors."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
}

@Composable
private fun AdminCard(onOpenAdmin: () -> Unit) {
    val data by Repo.data.collectAsState()
    var showPin by remember { mutableStateOf(false) }
    var confirmRemoveDemo by remember { mutableStateOf(false) }
    val pendingCount = data.pendingSightings().size + data.pendingTirthUpdates().size

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(8.dp))
            Text(tr("Admin / Moderator"), style = MaterialTheme.typography.titleMedium)
        }
        if (data.isAdmin) {
            Text("Admin mode is on. $pendingCount item(s) waiting for review.", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenAdmin) { Text(tr("Open verification queue")) }
                OutlinedButton(onClick = { Repo.disableAdmin() }) { Text(tr("Exit admin")) }
            }
            if (data.monks.any { it.isSample }) {
                TextButton(onClick = { confirmRemoveDemo = true }) { Text(tr("Remove demo Vihar data")) }
            }
        } else {
            Text(
                tr("Trusted community moderators verify sightings to keep information accurate."),
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
            OutlinedButton(onClick = { showPin = true }) { Text(tr("Enter admin PIN")) }
        }
    }

    if (showPin) {
        var pin by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPin = false },
            title = { Text(tr("Admin PIN")) },
            text = {
                Column {
                    OutlinedTextField(
                        value = pin, onValueChange = { pin = it; wrong = false },
                        singleLine = true, isError = wrong,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        supportingText = { if (wrong) Text(tr("Incorrect PIN")) },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (Repo.tryEnableAdmin(pin)) showPin = false else wrong = true
                }) { Text(tr("Unlock")) }
            },
            dismissButton = { TextButton(onClick = { showPin = false }) { Text(tr("Cancel")) } },
        )
    }

    if (confirmRemoveDemo) {
        AlertDialog(
            onDismissRequest = { confirmRemoveDemo = false },
            title = { Text(tr("Remove demo data?")) },
            text = { Text(tr("This deletes the three demo Vihar groups and their sightings. The Tirth directory is kept. This can't be undone.")) },
            confirmButton = {
                TextButton(onClick = { Repo.removeSampleData(); confirmRemoveDemo = false }) { Text(tr("Remove")) }
            },
            dismissButton = { TextButton(onClick = { confirmRemoveDemo = false }) { Text(tr("Cancel")) } },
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
