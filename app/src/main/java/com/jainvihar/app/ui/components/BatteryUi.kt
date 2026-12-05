package com.jainvihar.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.jainvihar.app.data.Repo
import com.jainvihar.app.ui.tr

/** True when Android will not stop the app to save battery. */
fun isBatteryUnrestricted(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

/** Shows Android's own "Allow app to run in background?" dialog. */
@SuppressLint("BatteryLife")
fun requestBatteryUnrestricted(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: Exception) {
        openBatterySettings(context)
    }
}

fun openBatterySettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Asked once, on first use, so alerts and live sharing keep working with the screen off. */
@Composable
fun BatteryPrompt() {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    var show by remember { mutableStateOf(!data.batteryAsked && !isBatteryUnrestricted(context)) }
    if (!show) return
    AlertDialog(
        onDismissRequest = { },
        title = { Text(tr("Keep Jain Vihar running")) },
        text = {
            Text(
                tr("To get Maharaj Ji alerts and to share live Vihar location with the screen off, please allow Jain Vihar to run in the background. Android will ask you once."),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                Repo.setBatteryAsked()
                show = false
                requestBatteryUnrestricted(context)
            }) { Text(tr("Allow")) }
        },
        dismissButton = {
            TextButton(onClick = { Repo.setBatteryAsked(); show = false }) { Text(tr("Later")) }
        },
    )
}
