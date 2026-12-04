package com.jainvihar.app

import android.app.Application
import com.jainvihar.app.alerts.AlertNotifier
import com.jainvihar.app.alerts.AlertScheduler
import com.jainvihar.app.data.Repo
import org.osmdroid.config.Configuration
import java.io.File

class JainViharApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        AlertNotifier.createChannel(this)
        if (Repo.data.value.alertsEnabled) AlertScheduler.enable(this)

        // OpenStreetMap setup: identify the app and keep tile cache in private storage.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            val base = File(cacheDir, "osmdroid")
            osmdroidBasePath = base
            osmdroidTileCache = File(base, "tiles")
        }
    }
}
