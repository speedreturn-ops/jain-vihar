package com.jainvihar.app.alerts

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.jainvihar.app.MainActivity
import com.jainvihar.app.R

object AlertNotifier {
    const val CHANNEL_ID = "nearby_maharaj"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL_ID, "Nearby Maharaj Ji & Mata Ji", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Alerts when a Maharaj Ji or Mata Ji on Vihar is within your chosen distance"
        }
        nm.createNotificationChannel(ch)
    }

    @SuppressLint("MissingPermission")
    fun notify(context: Context, id: Int, title: String, text: String): Boolean {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return false
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(0xFFFF9933.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        return try {
            nm.notify(id, n)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
