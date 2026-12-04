package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.jainvihar.app.alerts.AlertNotifier
import com.jainvihar.app.alerts.AlertScheduler
import com.jainvihar.app.data.Repo
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.theme.Muted
import kotlin.math.roundToInt

/** Profile card: turn on "nearby" notifications and choose the distance. */
@Composable
fun AlertsCard() {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    var radius by remember(data.alertRadiusKm) { mutableFloatStateOf(data.alertRadiusKm.toFloat()) }
    var backgroundMissing by remember { mutableStateOf(false) }

    fun refreshBackground() {
        backgroundMissing = Build.VERSION.SDK_INT >= 29 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    LaunchedEffect(data.alertsEnabled) { refreshBackground() }

    fun finishEnable() {
        Repo.setAlerts(true, radius.roundToInt())
        AlertNotifier.createChannel(context)
        AlertScheduler.enable(context)
        AlertScheduler.checkNow(context)
        refreshBackground()
    }

    val backgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        finishEnable()
    }
    val basicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (!hasLocationPermission(context)) {
            Toast.makeText(context, "Location permission is needed to measure distance.", Toast.LENGTH_LONG).show()
        } else if (Build.VERSION.SDK_INT >= 29 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            // Android asks for "all the time" location separately so alerts work when the app is closed.
            backgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            finishEnable()
        }
    }

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NotificationsActive, null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(8.dp))
            Text(tr("Nearby Vihar alerts"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(
                checked = data.alertsEnabled,
                onCheckedChange = { on ->
                    if (on) {
                        val perms = buildList {
                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        basicLauncher.launch(perms.toTypedArray())
                    } else {
                        Repo.setAlerts(false, radius.roundToInt())
                        AlertScheduler.disable(context)
                    }
                },
            )
        }
        Text(
            tr("Get a notification when a verified Maharaj Ji, Mata Ji, Acharya Shree or Aryika Mata Ji on Vihar comes within this distance of you."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
        Text("Alert distance: ${radius.roundToInt()} km", style = MaterialTheme.typography.titleSmall)
        Slider(
            value = radius,
            onValueChange = { radius = it },
            onValueChangeFinished = {
                Repo.setAlerts(data.alertsEnabled, radius.roundToInt())
                if (data.alertsEnabled) AlertScheduler.checkNow(context)
            },
            valueRange = 5f..100f,
            steps = 18,
        )
        if (data.alertsEnabled && backgroundMissing) {
            Text(
                tr("For alerts while the app is closed, set Location to \"Allow all the time\" in the app's settings."),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
            )
            OutlinedButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }) { Text(tr("Open app settings")) }
        }
        if (data.alertsEnabled) {
            OutlinedButton(onClick = {
                val ok = AlertNotifier.notify(
                    context, 9001, "🙏 Test alert",
                    "Notifications are working. You'll be alerted when a Maharaj Ji or Mata Ji is within ${radius.roundToInt()} km.",
                )
                if (!ok) Toast.makeText(context, "Notifications are blocked. Allow them in app settings.", Toast.LENGTH_LONG).show()
            }) { Text(tr("Send test notification")) }
        }
        Text(
            tr("Alerts currently use the sightings stored on this phone. Alerts for sightings reported by other users need the shared online database."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
}
