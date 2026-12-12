package com.jainvihar.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.jainvihar.app.data.Repo
import com.jainvihar.app.ui.AppNav
import com.jainvihar.app.ui.theme.JainViharTheme

class MainActivity : ComponentActivity() {
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra("open_sos", false)) com.jainvihar.app.sos.SosNav.open.value = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App always uses the light "Satvik" theme, so keep dark system-bar icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        if (intent?.getBooleanExtra("open_sos", false) == true) com.jainvihar.app.sos.SosNav.open.value = true
        lifecycleScope.launch { com.jainvihar.app.sos.SosCells.refresh(applicationContext) }
        setContent {
            val data by Repo.data.collectAsState()
            val density = LocalDensity.current
            // "Large text" makes everything easier to read for elders.
            val scale = if (data.largeText) density.fontScale * 1.25f else density.fontScale
            CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                JainViharTheme {
                    AppNav()
                }
            }
        }
    }
}
