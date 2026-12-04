package com.jainvihar.app.alerts

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.data.latestVerified
import com.jainvihar.app.data.visibleMonks
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.formatKm
import java.util.concurrent.TimeUnit

/**
 * Looks at the newest VERIFIED sighting of every Maharaj Ji / Mata Ji and notifies the user
 * when one is within the distance they chose. Demo entries never trigger alerts.
 */
class NearbyAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val data = Repo.data.value
        if (!data.alertsEnabled) return Result.success()

        val me = currentLocation(applicationContext) ?: return Result.success()
        val radius = data.alertRadiusKm.toDouble()

        val hits = data.visibleMonks()
            .filter { !it.isSample }
            .mapNotNull { m ->
                val s = data.latestVerified(m.id) ?: return@mapNotNull null
                if (s.id in data.notifiedSightingIds) return@mapNotNull null
                val km = distanceKm(me.latitude, me.longitude, s.lat, s.lng)
                if (km <= radius) Triple(m, s, km) else null
            }
            .sortedBy { it.third }

        if (hits.isEmpty()) return Result.success()

        val shown = mutableListOf<String>()
        hits.take(3).forEach { (m, s, km) ->
            val where = s.place.ifBlank { "near you" }
            val text = "${formatKm(km)} away at $where" +
                (if (s.headingTo.isNotBlank()) ", heading to ${s.headingTo}" else "") +
                ". Tap to offer Vandana & Seva."
            if (AlertNotifier.notify(applicationContext, s.id.hashCode(), "🙏 ${m.displayName} is nearby", text)) {
                shown += s.id
            }
        }
        if (hits.size > 3) {
            AlertNotifier.notify(
                applicationContext, 7001, "${hits.size - 3} more on Vihar nearby",
                "Open the Vihar Map to see everyone within ${data.alertRadiusKm} km.",
            )
        }
        // Mark everything we considered as handled so the same sighting never alerts twice.
        Repo.markNotified(if (shown.isNotEmpty()) hits.map { it.second.id } else emptyList())
        return Result.success()
    }
}

object AlertScheduler {
    private const val PERIODIC = "nearby_alerts_periodic"
    private const val NOW = "nearby_alerts_now"

    /** Runs about every 15 minutes (Android's minimum), even when the app is closed. */
    fun enable(context: Context) {
        val req = PeriodicWorkRequestBuilder<NearbyAlertWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC)
        WorkManager.getInstance(context).cancelUniqueWork(NOW)
    }

    fun checkNow(context: Context) {
        if (!Repo.data.value.alertsEnabled) return
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<NearbyAlertWorker>().build())
    }
}
