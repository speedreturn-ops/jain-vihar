package com.jainvihar.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.pendingSightings
import com.jainvihar.app.data.pendingTirthUpdates
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.SaffronSoft
import com.jainvihar.app.ui.tr

/** The Menu tab: every feature and setting in one place. New features are added here as rows. */
@Composable
fun MenuScreen(onSos: () -> Unit, onProfile: () -> Unit, onPlanTrip: () -> Unit, onAddTirth: () -> Unit, onDhams: () -> Unit, onAddDham: () -> Unit, onPage: (String) -> Unit) {
    val data by Repo.data.collectAsState()
    val pending = if (data.isAdmin) data.pendingSightings().size + data.pendingTirthUpdates().size else 0

    ScreenScaffold(title = tr("Menu"), subtitle = if (data.userName.isBlank()) null else data.userName, topLevel = true) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MenuRow(Icons.Filled.Warning, "SOS emergency", "Ask the community within 100 km for urgent help", onSos)
            Section("You")
            MenuRow(Icons.Filled.Person, "My profile", "Name, points and level", onProfile)
            Section("Yatra")
            MenuRow(Icons.Filled.Route, "Plan your trip", "Saved Tirths, route and Sangh near each stop", onPlanTrip)
            MenuRow(Icons.Filled.AddLocationAlt, "Add a new Tirth", "Suggest a Tirth with photo for verification", onAddTirth)
            Section("Vihar Dham")
            MenuRow(Icons.Filled.Home, "Vihar Dham", "Places for Sangh stay and aahar", onDhams)
            MenuRow(Icons.Filled.AddLocationAlt, "Add a Vihar Dham", "Home, Jain or other place, with owner's consent", onAddDham)
            Section("Settings")
            MenuRow(Icons.Filled.Notifications, "Alerts & background", "Nearby Maharaj Ji alerts, battery", { onPage("alerts") })
            MenuRow(Icons.Filled.Language, "Language & text size", "English, Hindi, Gujarati, large text", { onPage("language") })
            MenuRow(Icons.Filled.SystemUpdate, "App updates & data", "Check for updates, shared data status", { onPage("updates") })
            Section("More")
            if (data.adminRevealed || data.isAdmin) {
                MenuRow(Icons.Filled.AdminPanelSettings, "Admin / Moderator", "Verify reports and requests", { onPage("admin") }, badge = pending)
            }
            MenuRow(Icons.Filled.Info, "About", "How Jain Vihar works", { onPage("about") })
            BottomSpace()
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(tr(title), style = MaterialTheme.typography.labelLarge, color = Muted, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, badge: Int = 0) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(SaffronSoft), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.tertiary)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(tr(title), style = MaterialTheme.typography.titleMedium)
            Text(tr(subtitle), style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (badge > 0) {
            Text(
                "$badge", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary).padding(horizontal = 8.dp, vertical = 2.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Muted)
    }
}
