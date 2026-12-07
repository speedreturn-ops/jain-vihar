package com.jainvihar.app.live

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.jainvihar.app.MainActivity
import com.jainvihar.app.R
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.myLiveShare

/**
 * Shares the phone's location while a person walks with the Sangh.
 * Every hour it asks "Is the Vihar still on?". No answer within 30 minutes stops sharing.
 */
class LiveShareService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var lm: LocationManager? = null
    private var listener: LocationListener? = null
    private var groupName = ""
    private var lastCheckIn = 0L
    private var askedAt = 0L
    private var lastPush = 0L
    private var lastSent: Location? = null

    private val ticker = object : Runnable {
        override fun run() {
            tick()
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                finish()
                return START_NOT_STICKY
            }
            ACTION_CONTINUE -> {
                askedAt = 0L
                lastCheckIn = System.currentTimeMillis()
                NotificationManagerCompat.from(this).cancel(ASK_ID)
                return START_NOT_STICKY
            }
        }
        val share = Repo.data.value.let { d -> d.myLiveShareId?.let { id -> d.liveShares.firstOrNull { it.id == id } } }
        if (share == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        groupName = Repo.data.value.monk(share.monkId)?.displayName ?: "the Sangh"
        createChannels()
        val n = foregroundNotification()
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ServiceCompat.startForeground(this, FG_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(FG_ID, n)
            }
        } catch (e: Exception) {
            Repo.stopLive()
            stopSelf()
            return START_NOT_STICKY
        }
        running = true
        lastCheckIn = System.currentTimeMillis()
        startLocationUpdates()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, TICK_MS)
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val manager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        lm = manager
        val l = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                // At most one update every 10 seconds. While the group is halted (barely moving) one update every 2 minutes is enough.
                val now = System.currentTimeMillis()
                val moved = lastSent?.distanceTo(location) ?: Float.MAX_VALUE
                if (now - lastPush >= MIN_PUSH_MS && (moved >= MIN_MOVE_M || now - lastPush >= HALT_PUSH_MS)) {
                    lastPush = now
                    lastSent = Location(location)
                    Repo.updateLive(location.latitude, location.longitude)
                }
                tick()
            }

            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        listener = l
        try {
            val providers = manager.getProviders(true)
            // One provider only: GPS when available, otherwise network. Using both doubled the updates.
            val provider = if (LocationManager.GPS_PROVIDER in providers) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
            manager.requestLocationUpdates(provider, UPDATE_MS, 0f, l, Looper.getMainLooper())
        } catch (e: Exception) {
            finish()
        }
    }

    /** Hourly "still on Vihar?" question, and automatic stop when it is not answered. */
    private fun tick() {
        val now = System.currentTimeMillis()
        if (Repo.data.value.myLiveShare() == null) {
            finish()
            return
        }
        if (askedAt != 0L) {
            if (now - askedAt > ANSWER_MS) finish()
            return
        }
        if (now - lastCheckIn >= CHECK_IN_MS) {
            askedAt = now
            askStillOnVihar()
        }
    }

    private fun askStillOnVihar() {
        val yes = PendingIntent.getService(
            this, 1, Intent(this, LiveShareService::class.java).setAction(ACTION_CONTINUE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val no = PendingIntent.getService(
            this, 2, Intent(this, LiveShareService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(this, ASK_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Is the Vihar still on?")
            .setContentText("You are sharing the live location of $groupName. Reply within 30 minutes or sharing will stop.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("You are sharing the live location of $groupName. Reply within 30 minutes or sharing will stop."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setColor(0xFFFF9933.toInt())
            .addAction(0, "Yes, still walking", yes)
            .addAction(0, "Vihar ended", no)
            .setContentIntent(openApp())
            .build()
        try {
            NotificationManagerCompat.from(this).notify(ASK_ID, n)
        } catch (_: SecurityException) {
        }
    }

    private fun finish() {
        running = false
        handler.removeCallbacksAndMessages(null)
        listener?.let { runCatching { lm?.removeUpdates(it) } }
        listener = null
        Repo.stopLive()
        NotificationManagerCompat.from(this).cancel(ASK_ID)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        listener?.let { runCatching { lm?.removeUpdates(it) } }
        super.onDestroy()
    }

    private fun openApp() = PendingIntent.getActivity(
        this, 0,
        Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun foregroundNotification(): Notification {
        val stop = PendingIntent.getService(
            this, 3, Intent(this, LiveShareService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, FG_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Sharing live Vihar location")
            .setContentText("With $groupName. Tap to open Jain Vihar.")
            .setOngoing(true)
            .setColor(0xFFFF9933.toInt())
            .addAction(0, "Stop sharing", stop)
            .setContentIntent(openApp())
            .build()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(FG_CHANNEL, "Live Vihar sharing", NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(ASK_CHANNEL, "Is the Vihar still on?", NotificationManager.IMPORTANCE_HIGH))
    }

    companion object {
        const val ACTION_STOP = "com.jainvihar.app.live.STOP"
        const val ACTION_CONTINUE = "com.jainvihar.app.live.CONTINUE"
        private const val FG_ID = 4100
        private const val ASK_ID = 4101
        private const val FG_CHANNEL = "live_share"
        private const val ASK_CHANNEL = "live_share_ask"
        private const val UPDATE_MS = 10_000L
        private const val MIN_PUSH_MS = 9_000L
        private const val MIN_MOVE_M = 15f
        private const val HALT_PUSH_MS = 2 * 60 * 1000L
        private const val TICK_MS = 5 * 60 * 1000L
        private const val CHECK_IN_MS = 60 * 60 * 1000L
        private const val ANSWER_MS = 30 * 60 * 1000L

        @Volatile
        var running = false

        /** Starts sharing. The caller must already hold location permission. */
        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, LiveShareService::class.java))
        }

        fun stop(context: Context) {
            if (running) context.startService(Intent(context, LiveShareService::class.java).setAction(ACTION_STOP))
            else Repo.stopLive()
        }
    }
}
