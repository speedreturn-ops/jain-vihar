@file:OptIn(ExperimentalLayoutApi::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.contributors
import com.jainvihar.app.data.myContributor
import com.jainvihar.app.ui.Lang
import com.jainvihar.app.ui.tr
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.Saffron

/** Your points, level and accuracy, plus the top contributors. */
@Composable
fun ContributionCard() {
    val data by Repo.data.collectAsState()
    val me = data.myContributor()
    val top = data.contributors().take(5)

    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.EmojiEvents, null, tint = Saffron)
            Spacer(Modifier.width(8.dp))
            Text(tr("Your Seva"), style = MaterialTheme.typography.titleMedium)
        }
        if (me == null) {
            Text(
                tr("Add your name above, then report a sighting, confirm one, offer Seva or suggest a Tirth update to earn points."),
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
        } else {
            Text(me.level, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.tertiary)
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Stat("${me.points}", "Points")
                Stat("${me.reports}", "Reports")
                Stat("${me.verified}", "Verified")
                if (me.reports > 0) Stat("${me.accuracy}%", "Accuracy")
            }
        }
        if (top.isNotEmpty()) {
            Text(tr("Top contributors"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
            top.forEachIndexed { i, c ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}.", style = MaterialTheme.typography.bodyMedium, color = Muted, modifier = Modifier.width(26.dp))
                    Text(
                        c.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (c.name.equals(data.userName.trim(), true)) Saffron else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Text("${c.points} pts", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Text(
            tr("Points: report 10 · verified +20 · confirming a report 2 · offering Seva 5 · verified Tirth update 15."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
}

/** Language and large-text settings for easier reading. */
@Composable
fun LanguageCard() {
    val data by Repo.data.collectAsState()
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Language, null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.width(8.dp))
            Text(tr("Language & text size"), style = MaterialTheme.typography.titleMedium)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lang.options.forEach { (code, name) ->
                FilterChip(
                    selected = data.language == code,
                    onClick = {
                        Repo.setLanguage(code)
                        Lang.code = code
                    },
                    label = { Text(name) },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Large text (easier to read)"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = data.largeText, onCheckedChange = { Repo.setLargeText(it) })
        }
    }
}

/** Shows whether data is being shared with other phones. */
@Composable
fun CloudStatusCard() {
    val status by com.jainvihar.app.data.Cloud.status.collectAsState()
    SectionCard {
        Text(tr("Shared data"), style = MaterialTheme.typography.titleMedium)
        Text(status, style = MaterialTheme.typography.bodyMedium, color = Muted)
        Text(
            tr("Reports, Tirths and Seva requests are shared with other users. Your bookings, follows and settings stay on this phone."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
}
