@file:OptIn(ExperimentalMaterial3Api::class)

package com.jainvihar.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Facility
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.Tirth
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.FacilityBadge
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.facilityIcon
import com.jainvihar.app.ui.theme.Muted

@Composable
fun TirthListScreen(onOpenTirth: (String) -> Unit) {
    val data by Repo.data.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf<String?>(null) }
    var facilityName by rememberSaveable { mutableStateOf<String?>(null) }
    val facility = facilityName?.let { Facility.valueOf(it) }

    val states = data.tirths.map { it.state }.distinct().sorted()
    val q = query.trim()
    val results = data.tirths
        .filter { t ->
            q.isEmpty() || t.name.contains(q, true) || t.city.contains(q, true) || t.state.contains(q, true)
        }
        .filter { state == null || it.state == state }
        .filter { facility == null || facility in it.facilities }
        .sortedBy { it.name }

    ScreenScaffold(title = "Tirth Directory", subtitle = "Pilgrimage sites, lodging & bhojan", topLevel = true) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    placeholder = { Text("Search Tirth, city or state") },
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                )
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(selected = state == null, onClick = { state = null }, label = { Text("All states") })
                    }
                    items(states) { s ->
                        FilterChip(selected = state == s, onClick = { state = if (state == s) null else s }, label = { Text(s) })
                    }
                }
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(Facility.entries.toList()) { f ->
                        FilterChip(
                            selected = facility == f,
                            onClick = { facilityName = if (facility == f) null else f.name },
                            label = { Text(f.label) },
                            leadingIcon = { Icon(facilityIcon(f), null, Modifier.size(18.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        )
                    }
                }
            }
            if (results.isEmpty()) {
                item { EmptyState("No Tirths match", "Try a different name, state or facility.") }
            }
            items(results, key = { it.id }) { t ->
                TirthCard(t, Modifier.padding(horizontal = 16.dp)) { onOpenTirth(t.id) }
            }
        }
    }
}

@Composable
private fun TirthCard(t: Tirth, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(t.name, style = MaterialTheme.typography.titleMedium)
            Text(
                listOf("${t.city}, ${t.state}", t.sect).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
            if (t.facilities.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    t.facilities.forEach { FacilityBadge(it, size = 28) }
                }
            }
        }
    }
}
