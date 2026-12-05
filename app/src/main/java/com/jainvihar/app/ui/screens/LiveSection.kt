package com.jainvihar.app.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.LIVE_RECENT_MS
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.liveFor
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.myLiveShare
import com.jainvihar.app.live.LiveShareService
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.VerifiedGreen
import com.jainvihar.app.ui.tr
import kotlinx.coroutines.launch

/** Live Vihar location: see it, reach it, or share it if you are walking with the Sangh. */
@Composable
fun LiveSection(monkId: String, hidden: Boolean) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val monk = data.monk(monkId) ?: return
    val live = if (hidden) null else data.liveFor(monkId)
    val mine = data.myLiveShare()
    val sharingThis = mine != null && mine.monkId == monkId
    var showConsent by remember { mutableStateOf(false) }
    var agreed by remember { mutableStateOf(false) }

    fun begin() {
        if (data.userName.isBlank()) {
            Toast.makeText(context, tr("Please add your name in Profile first."), Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            val loc = currentLocation(context)
            if (loc == null) {
                Toast.makeText(context, tr("Couldn't get your location. Is GPS on?"), Toast.LENGTH_SHORT).show()
            } else {
                Repo.startLive(monkId, data.userName, loc.latitude, loc.longitude)
                LiveShareService.start(context)
                if (!com.jainvihar.app.ui.components.isBatteryUnrestricted(context)) com.jainvihar.app.ui.components.requestBatteryUnrestricted(context)
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (LocationPermissions.any { res[it] == true }) begin()
        else Toast.makeText(context, tr("Location permission is needed to share."), Toast.LENGTH_SHORT).show()
    }

    if (live == null && !sharingThis && hidden) return

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DirectionsWalk, null, tint = VerifiedGreen)
            Spacer(Modifier.width(8.dp))
            Text(tr("Live Vihar location"), style = MaterialTheme.typography.titleMedium)
        }
        if (live != null) {
            val recent = System.currentTimeMillis() - live.updatedAt < LIVE_RECENT_MS
            Text(
                (if (recent) "● " + tr("Live now") else tr("Last live location")) + " · " + timeAgo(live.updatedAt),
                style = MaterialTheme.typography.titleSmall,
                color = if (recent) VerifiedGreen else Muted,
            )
            Text(
                tr("Shared by") + " ${live.sharer}, " + tr("who is walking with the Sangh."),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    Repo.recordMonkDirections()
                    openDirections(context, live.lat, live.lng, monk.displayName)
                }) {
                    Icon(Icons.Filled.Directions, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Directions"))
                }
                if (data.isAdmin) {
                    OutlinedButton(onClick = { Repo.adminStopLive(live.id) }) { Text(tr("Stop this share")) }
                }
            }
        } else {
            Text(
                tr("No one is sharing a live location right now."),
                style = MaterialTheme.typography.bodyMedium, color = Muted,
            )
        }

        if (sharingThis) {
            Text(
                tr("You are sharing your live location. The app will ask every hour if the Vihar is still on."),
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
            OutlinedButton(onClick = { LiveShareService.stop(context) }) { Text(tr("Stop sharing")) }
        } else if (!hidden) {
            OutlinedButton(onClick = { agreed = false; showConsent = true }) {
                Icon(Icons.Filled.DirectionsWalk, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("I am walking with them – share live location"))
            }
        }
    }

    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text(tr("Share your live location?")) },
            text = {
                androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("Your phone's location will be shown to everyone as the location of this Sangh, so devotees can reach the Vihar for Vandana and Seva. Your name is shown. Every hour the app asks if the Vihar is still on, and sharing stops if you do not reply."),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(verticalAlignment = Alignment.Top) {
                        Checkbox(checked = agreed, onCheckedChange = { agreed = it })
                        Text(
                            tr("I am walking with the Sangh and the Sangh is comfortable with this."),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = agreed, onClick = {
                    showConsent = false
                    val perms = buildList {
                        addAll(LocationPermissions)
                        if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                    }.toTypedArray()
                    if (hasLocationPermission(context)) {
                        if (Build.VERSION.SDK_INT >= 33) permLauncher.launch(perms) else begin()
                    } else permLauncher.launch(perms)
                }) { Text(tr("Start sharing")) }
            },
            dismissButton = { TextButton(onClick = { showConsent = false }) { Text(tr("Cancel")) } },
        )
    }
}
