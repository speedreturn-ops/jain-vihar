package com.jainvihar.app.sos

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.jainvihar.app.MainActivity
import com.jainvihar.app.R
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.ui.components.formatKm

object SosNotifier {
    const val CHANNEL_ID = "sos_alerts"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val ch = NotificationChannel(CHANNEL_ID, "SOS emergency alerts", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Someone within 100 km has asked the community for urgent help"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    @SuppressLint("MissingPermission")
    fun show(context: Context, d: Map<String, String>) {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return
        createChannel(context)
        val lat = d["lat"]?.toDoubleOrNull()
        val lng = d["lng"]?.toDoubleOrNull()
        val me = SosCells.lastLocation(context)
        val km = if (lat != null && lng != null && me != null) distanceKm(me.first, me.second, lat, lng) else null
        val type = runCatching { SosType.valueOf(d["type"] ?: "") }.getOrNull()?.label ?: "Help needed"
        val name = d["name"].orEmpty()
        val phone = d["phone"].orEmpty()
        val title = "🆘 SOS: $type"
        val text = buildString {
            append(name.ifBlank { "Someone" }).append(" needs help")
            if (km != null) append(" · ").append(formatKm(km)).append(" away")
            if (phone.isNotBlank()) append(". Call ").append(phone)
            append(".")
        }
        val open = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("open_sos", true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(0xFFC62828.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
        if (phone.isNotBlank()) {
            val call = PendingIntent.getActivity(
                context, 2, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            b.addAction(0, "Call", call)
        }
        if (lat != null && lng != null) {
            val map = PendingIntent.getActivity(
                context, 3, Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng(SOS)")),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            b.addAction(0, "Directions", map)
        }
        try { nm.notify((d["id"] ?: "sos").hashCode(), b.build()) } catch (e: SecurityException) { }
    }
}

class SosMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val d = message.data
        if (d["kind"] != "sos") return
        if (!SosCells.receiving(this)) return
        // The sender does not need their own alert.
        if (d["senderUid"] != null && d["senderUid"] == Sos.myUid()) return
        // The phone's cell can be old: drop alerts that are clearly too far away.
        val lat = d["lat"]?.toDoubleOrNull()
        val lng = d["lng"]?.toDoubleOrNull()
        val me = SosCells.lastLocation(this)
        if (lat != null && lng != null && me != null && distanceKm(me.first, me.second, lat, lng) > 110.0) return
        SosNotifier.show(this, d)
    }
}

/** Keeps the phone subscribed to the map cell it is in (hourly, even when the app is closed). */
class SosCellWorker(context: Context, params: androidx.work.WorkerParameters) : androidx.work.CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        SosCells.refresh(applicationContext)
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val req = androidx.work.PeriodicWorkRequestBuilder<SosCellWorker>(1, java.util.concurrent.TimeUnit.HOURS).build()
            androidx.work.WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("sos_cell", androidx.work.ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}

/** Set when a notification asks to open the SOS screen. */
object SosNav {
    val open = kotlinx.coroutines.flow.MutableStateFlow(false)
}
