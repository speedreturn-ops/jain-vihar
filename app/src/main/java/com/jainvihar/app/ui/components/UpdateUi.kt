package com.jainvihar.app.ui.components

import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.update.UpdateManager
import com.jainvihar.app.update.UpdateManager.State

private fun installOrExplain(context: android.content.Context) {
    if (!UpdateManager.install(context)) {
        Toast.makeText(
            context,
            "If Android asks, switch on \"Allow from this source\", then come back and tap Install again.",
            Toast.LENGTH_LONG,
        ).show()
    }
}

/** "App updates" card on the Profile screen. */
@Composable
fun UpdateCard() {
    val context = LocalContext.current
    val state by UpdateManager.state.collectAsState()
    val versionName = remember { UpdateManager.currentVersion(context).second }

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.SystemUpdate, null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(8.dp))
            Text(tr("App updates"), style = MaterialTheme.typography.titleMedium)
        }
        Text("Installed version: $versionName", style = MaterialTheme.typography.bodyMedium)

        when (val s = state) {
            is State.Idle -> {
                Button(onClick = { UpdateManager.check(context, silent = false) }) { Text(tr("Check for updates")) }
            }
            is State.Checking -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("Checking…"), style = MaterialTheme.typography.bodyMedium)
                }
            }
            is State.UpToDate -> {
                Text(tr("You have the latest version. ✓"), style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = { UpdateManager.check(context, silent = false) }) { Text(tr("Check again")) }
            }
            is State.Available -> {
                Text("New version ${s.info.versionName} is available.", style = MaterialTheme.typography.titleSmall)
                if (s.info.notes.isNotBlank()) Text(s.info.notes, style = MaterialTheme.typography.bodySmall, color = Muted)
                Button(onClick = { UpdateManager.download(context) }) { Text(tr("Update now")) }
            }
            is State.Downloading -> {
                Text("Downloading ${s.info.versionName}… ${s.percent}%", style = MaterialTheme.typography.bodyMedium)
                LinearProgressIndicator(progress = { s.percent / 100f }, modifier = Modifier.fillMaxWidth())
            }
            is State.Ready -> {
                Text("Ready to install version ${s.info.versionName}.", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { installOrExplain(context) }) { Text(tr("Install")) }
            }
            is State.Error -> {
                Text(s.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                OutlinedButton(onClick = { UpdateManager.check(context, silent = false) }) { Text(tr("Try again")) }
            }
        }
        Text(
            tr("Updating keeps all your reports and settings. There's no need to uninstall."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
}

/** Pops up once per launch when a newer version is found. */
@Composable
fun UpdatePrompt() {
    val context = LocalContext.current
    val state by UpdateManager.state.collectAsState()
    var dismissed by rememberSaveable { mutableStateOf(false) }

    val s = state
    if (dismissed) return
    when (s) {
        is State.Available -> AlertDialog(
            onDismissRequest = { dismissed = true },
            title = { Text(tr("Update available")) },
            text = {
                Text(
                    "Version ${s.info.versionName} is ready." +
                        (if (s.info.notes.isNotBlank()) "\n\n${s.info.notes}" else "") +
                        "\n\nYour data will be kept.",
                )
            },
            confirmButton = {
                TextButton(onClick = { dismissed = true; UpdateManager.download(context) }) { Text(tr("Update now")) }
            },
            dismissButton = { TextButton(onClick = { dismissed = true }) { Text(tr("Later")) } },
        )
        is State.Ready -> AlertDialog(
            onDismissRequest = { dismissed = true },
            title = { Text(tr("Update downloaded")) },
            text = { Text("Tap Install to finish updating to version ${s.info.versionName}.") },
            confirmButton = {
                TextButton(onClick = { dismissed = true; installOrExplain(context) }) { Text(tr("Install")) }
            },
            dismissButton = { TextButton(onClick = { dismissed = true }) { Text(tr("Later")) } },
        )
        else -> Unit
    }
}
