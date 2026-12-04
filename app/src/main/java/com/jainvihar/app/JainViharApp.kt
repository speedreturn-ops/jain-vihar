package com.jainvihar.app

import android.app.Application
import com.jainvihar.app.data.Repo
import org.osmdroid.config.Configuration
import java.io.File

class JainViharApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)

        // OpenStreetMap setup: identify the app and keep tile cache in private storage.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            val base = File(cacheDir, "osmdroid")
            osmdroidBasePath = base
            osmdroidTileCache = File(base, "tiles")
        }
    }
}
