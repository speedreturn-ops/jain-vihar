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
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.liveFor
import com.jainvihar.app.data.monk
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
        // Give shared data a few seconds to arrive when the app was started just for this check.
        kotlinx.coroutines.withTimeoutOrNull(10_000) { com.jainvihar.app.data.Cloud.firstSync.await() }
        val data = Repo.data.value
        val ctx = applicationContext
        val handled = mutableListOf<String>()
        fun isNew(id: String) = id !in data.notifiedSightingIds && id !in handled

        // 1) Followed Maharaj Ji / Mata Ji: any NEW verified location, wherever they are.
        data.followedMonkIds.forEach { id ->
            val m = data.monk(id) ?: return@forEach
            if (m.isSample) return@forEach
            val s = data.latestVerified(id) ?: return@forEach
            if (!isNew(s.id)) return@forEach
            val text = "Now at ${s.place.ifBlank { "a new location" }}" +
                (if (s.headingTo.isNotBlank()) ", heading to ${s.headingTo}" else "") + "."
            if (AlertNotifier.notify(ctx, s.id.hashCode(), "🙏 ${m.displayName}", text)) handled += s.id
        }

        // 1b) Followed Maharaj Ji / Mata Ji: someone started sharing a live location.
        data.followedMonkIds.forEach { id ->
            val m = data.monk(id) ?: return@forEach
            if (m.isSample) return@forEach
            val lv = data.liveFor(id) ?: return@forEach
            val key = "live:${lv.id}"
            if (!isNew(key)) return@forEach
            if (AlertNotifier.notify(ctx, key.hashCode(), "🙏 ${m.displayName} — live location", "${lv.sharer} is sharing the live Vihar location. Open the map to reach them.")) handled += key
        }

        // 2) Distance alerts need the user's location.
        if (data.alertsEnabled) {
            val me = currentLocation(ctx)
            if (me != null) {
                val radius = data.alertRadiusKm.toDouble()

                val hits = data.visibleMonks()
                    .filter { !it.isSample }
                    .mapNotNull { m ->
                        val s = data.latestVerified(m.id) ?: return@mapNotNull null
                        if (!isNew(s.id)) return@mapNotNull null
                        val km = distanceKm(me.latitude, me.longitude, s.lat, s.lng)
                        if (km <= radius) Triple(m, s, km) else null
                    }
                    .sortedBy { it.third }

                hits.take(3).forEach { (m, s, km) ->
                    val text = "${formatKm(km)} away at ${s.place.ifBlank { "near you" }}" +
                        (if (s.headingTo.isNotBlank()) ", heading to ${s.headingTo}" else "") +
                        ". Tap to offer Vandana & Seva."
                    if (AlertNotifier.notify(ctx, s.id.hashCode(), "🙏 ${m.displayName} is nearby", text)) handled += s.id
                }
                if (hits.size > 3) {
                    AlertNotifier.notify(
                        ctx, 7001, "${hits.size - 3} more on Vihar nearby",
                        "Open the Vihar Map to see everyone within ${data.alertRadiusKm} km.",
                    )
                    handled += hits.drop(3).map { it.second.id }
                }

                // Live locations near the user.
                data.visibleMonks().filter { !it.isSample }.forEach { m ->
                    val lv = data.liveFor(m.id) ?: return@forEach
                    val key = "live:${lv.id}"
                    if (!isNew(key)) return@forEach
                    val km = distanceKm(me.latitude, me.longitude, lv.lat, lv.lng)
                    if (km <= radius &&
                        AlertNotifier.notify(ctx, key.hashCode(), "🙏 ${m.displayName} is nearby", "Live location, ${formatKm(km)} away. Tap to open the map.")
                    ) handled += key
                }

                // 3) Verified Seva requests near the user that still need help.
                data.seva
                    .filter { !it.isSample && it.status == Status.VERIFIED && !it.fulfilled && it.lat != null && it.lng != null }
                    .filter { isNew("seva:${it.id}") }
                    .mapNotNull { r ->
                        val km = distanceKm(me.latitude, me.longitude, r.lat!!, r.lng!!)
                        if (km <= radius) r to km else null
                    }
                    .sortedBy { it.second }
                    .take(3)
                    .forEach { (r, km) ->
                        val text = "${r.kind.label} needed at ${r.place} (${formatKm(km)} away)" +
                            (if (r.neededBy.isNotBlank()) ". ${r.neededBy}." else ".")
                        if (AlertNotifier.notify(ctx, ("seva:" + r.id).hashCode(), "🙏 Seva needed nearby", text)) handled += "seva:${r.id}"
                    }
            }
        }

        if (handled.isNotEmpty()) Repo.markNotified(handled)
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
        val d = Repo.data.value
        if (!d.alertsEnabled && d.followedMonkIds.isEmpty()) return
        WorkManager.getInstance(context)
            .enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<NearbyAlertWorker>().build())
    }
}
