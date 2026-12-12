package com.jainvihar.app

import android.app.Application
import com.jainvihar.app.alerts.AlertNotifier
import com.jainvihar.app.alerts.AlertScheduler
import com.jainvihar.app.data.Cloud
import com.jainvihar.app.data.Repo
import com.jainvihar.app.ui.Lang
import org.osmdroid.config.Configuration
import java.io.File

class JainViharApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        Lang.code = Repo.data.value.language
        Cloud.start(this)
        if (Repo.data.value.myLiveShareId != null && !com.jainvihar.app.live.LiveShareService.running) Repo.stopLive()
        AlertNotifier.createChannel(this)
        com.jainvihar.app.sos.SosNotifier.createChannel(this)
        com.jainvihar.app.sos.Sos.start()
        com.jainvihar.app.sos.SosCellWorker.schedule(this)
        val d = Repo.data.value
        if (d.alertsEnabled || d.followedMonkIds.isNotEmpty()) AlertScheduler.enable(this)

        // OpenStreetMap setup: identify the app and keep tile cache in private storage.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            val base = File(cacheDir, "osmdroid")
            osmdroidBasePath = base
            osmdroidTileCache = File(base, "tiles")
        }
    }
}
