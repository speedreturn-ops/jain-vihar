@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.SevaKind
import com.jainvihar.app.data.SevaRequest
import com.jainvihar.app.data.Status
import com.jainvihar.app.data.monk
import com.jainvihar.app.data.sevaRequest
import com.jainvihar.app.data.visibleMonks
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.EmptyState
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.StatusChip
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.dialNumber
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.mapLink
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.openWhatsApp
import com.jainvihar.app.ui.components.shareText
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.VerifiedGreen
import kotlinx.coroutines.launch
import java.util.Locale

fun sevaIcon(kind: SevaKind): ImageVector = when (kind) {
    SevaKind.WATER -> Icons.Filled.WaterDrop
    SevaKind.AAHAR -> Icons.Filled.Restaurant
    SevaKind.VIHAR_SEVAK -> Icons.AutoMirrored.Filled.DirectionsWalk
    SevaKind.MEDICAL -> Icons.Filled.LocalHospital
    SevaKind.STAY -> Icons.Filled.Hotel
    SevaKind.OTHER -> Icons.Filled.VolunteerActivism
}

// ======================= LIST =======================

@Composable
fun SevaListScreen(onOpen: (String) -> Unit, onCreate: () -> Unit) {
    val data by Repo.data.collectAsState()
    var kindFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var openOnly by rememberSaveable { mutableStateOf(true) }
    val kind = kindFilter?.let { SevaKind.valueOf(it) }

    val items = data.seva
        .filter { it.status != Status.REJECTED }
        .filter { kind == null || it.kind == kind }
        .filter { !openOnly || !it.fulfilled }
        .sortedWith(compareBy<SevaRequest> { it.fulfilled }.thenByDescending { it.createdAt })

    ScreenScaffold(
        title = tr("Seva Board"),
        subtitle = tr("Vihara Seva needed on the way"),
        topLevel = true,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreate,
                icon = { Icon(Icons.Filled.AddCircle, null) },
                text = { Text(tr("Request Seva")) },
                containerColor = MaterialTheme.colorScheme.primary,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = openOnly, onClick = { openOnly = !openOnly }, label = { Text(tr("Still needed")) })
                    FilterChip(selected = kind == null, onClick = { kindFilter = null }, label = { Text(tr("All")) })
                    SevaKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k,
                            onClick = { kindFilter = if (kind == k) null else k.name },
                            label = { Text(tr(k.label)) },
                        )
                    }
                }
            }
            if (items.isEmpty()) {
                item { EmptyState("No Seva requests", "When a Maharaj Ji or Mata Ji on Vihar needs water, aahar or a Vihar sevak, it will appear here.") }
            }
            items(items, key = { it.id }) { r -> SevaCard(r) { onOpen(r.id) } }
        }
    }
}

@Composable
private fun SevaCard(r: SevaRequest, onClick: () -> Unit) {
    val data by Repo.data.collectAsState()
    val monkName = r.monkId?.let { data.monk(it)?.displayName }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(sevaIcon(r.kind), null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(8.dp))
                Text(r.kind.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (r.fulfilled) {
                    Text(tr("Done ✓"), color = VerifiedGreen, style = MaterialTheme.typography.labelLarge)
                } else {
                    StatusChip(r.status)
                }
            }
            if (monkName != null) Text("For $monkName", style = MaterialTheme.typography.bodyMedium)
            Text(
                r.place + if (r.neededBy.isNotBlank()) " · ${r.neededBy}" else "",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "${timeAgo(r.createdAt)} · ${r.pledges.size} ${if (r.pledges.size == 1) "person" else "people"} offered help",
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
        }
    }
}

// ======================= CREATE =======================

@Composable
fun SevaCreateScreen(preMonkId: String?, onBack: () -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var kind by rememberSaveable { mutableStateOf(SevaKind.WATER.name) }
    var monkId by rememberSaveable { mutableStateOf(preMonkId) }
    var menuOpen by remember { mutableStateOf(false) }
    var place by rememberSaveable { mutableStateOf("") }
    var neededBy by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var lat by rememberSaveable { mutableStateOf<Double?>(null) }
    var lng by rememberSaveable { mutableStateOf<Double?>(null) }
    var name by rememberSaveable { mutableStateOf(data.userName) }
    var phone by rememberSaveable { mutableStateOf("") }
    var locating by remember { mutableStateOf(false) }

    fun useMyLocation() {
        locating = true
        scope.launch {
            val loc = currentLocation(context)
            locating = false
            if (loc == null) Toast.makeText(context, "Couldn't get your location", Toast.LENGTH_SHORT).show()
            else { lat = loc.latitude; lng = loc.longitude }
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) useMyLocation()
    }

    val monks = data.visibleMonks().sortedBy { it.displayName }
    val monkLabel = monkId?.let { id -> monks.firstOrNull { it.id == id }?.displayName } ?: "Not for a specific group"

    ScreenScaffold(title = tr("Request Seva"), subtitle = tr("Let devotees help in time"), onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                Text(tr("What is needed?"), style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SevaKind.entries.forEach { k ->
                        FilterChip(
                            selected = kind == k.name,
                            onClick = { kind = k.name },
                            label = { Text(tr(k.label)) },
                            leadingIcon = { Icon(sevaIcon(k), null, Modifier.size(18.dp)) },
                        )
                    }
                }
                ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
                    OutlinedTextField(
                        value = monkLabel, onValueChange = {}, readOnly = true,
                        label = { Text(tr("For which Maharaj Ji / Mata Ji / group?")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text(tr("Not for a specific group")) }, onClick = { monkId = null; menuOpen = false })
                        monks.forEach { m ->
                            DropdownMenuItem(text = { Text(m.displayName) }, onClick = { monkId = m.id; menuOpen = false })
                        }
                    }
                }
            }

            SectionCard {
                Text(tr("Where and when?"), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = place, onValueChange = { place = it },
                    label = { Text(tr("Village / place *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
                OutlinedTextField(
                    value = neededBy, onValueChange = { neededBy = it },
                    label = { Text(tr("When is it needed?")) }, placeholder = { Text(tr("e.g. Tomorrow morning, 12 Dec")) },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
                        if (hasLocationPermission(context)) useMyLocation() else permLauncher.launch(LocationPermissions)
                    }) {
                        Icon(Icons.Filled.MyLocation, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (locating) "Locating…" else "Add my location")
                    }
                    Spacer(Modifier.width(10.dp))
                    val la = lat
                    val ln = lng
                    Text(
                        if (la != null && ln != null) String.format(Locale.US, "%.4f, %.4f", la, ln) else "Optional. Helps nearby people get alerted",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
                OutlinedTextField(
                    value = note, onValueChange = { note = it },
                    label = { Text(tr("Details (optional)")) }, minLines = 2, modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionCard {
                Text(tr("Your contact"), style = MaterialTheme.typography.titleMedium)
                Text(tr("People who can help will call or message you."), style = MaterialTheme.typography.bodySmall, color = Muted)
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(tr("Your name *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                )
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text(tr("Phone number *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
            }

            Button(
                onClick = {
                    val error = when {
                        place.isBlank() -> "Enter the village / place"
                        name.isBlank() -> "Enter your name"
                        phone.filter { it.isDigit() }.length < 8 -> "Enter a valid phone number"
                        else -> null
                    }
                    if (error != null) {
                        Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                    } else {
                        if (data.userName.isBlank()) Repo.setUserName(name)
                        Repo.createSeva(monkId, SevaKind.valueOf(kind), place, lat, lng, neededBy, note, name, phone)
                        Toast.makeText(context, "Thank you! Sent for verification.", Toast.LENGTH_LONG).show()
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("Submit request")) }
            BottomSpace()
        }
    }
}

// ======================= DETAIL =======================

@Composable
fun SevaDetailScreen(sevaId: String, onBack: () -> Unit, onOpenMonk: (String) -> Unit) {
    val data by Repo.data.collectAsState()
    val context = LocalContext.current
    val r = data.sevaRequest(sevaId)
    var showPledge by remember { mutableStateOf(false) }

    if (r == null) {
        ScreenScaffold(title = tr("Not found"), onBack = onBack) { p ->
            EmptyState("Not found", "This request may have been removed.", Modifier.padding(p))
        }
        return
    }
    val monk = r.monkId?.let { data.monk(it) }
    val me = data.userName.trim()
    val isRequester = me.isNotEmpty() && r.requester.equals(me, ignoreCase = true)
    val canSeeContacts = isRequester || data.isAdmin
    val alreadyPledged = me.isNotEmpty() && r.pledges.any { it.name.equals(me, true) }

    val summary = buildString {
        append("🙏 Seva needed: ${r.kind.label}\n")
        if (monk != null) append("For ${monk.displayName}\n")
        append("📍 ${r.place}\n")
        if (r.neededBy.isNotBlank()) append("🕒 ${r.neededBy}\n")
        if (r.note.isNotBlank()) append("${r.note}\n")
        append("Contact: ${r.requester}, ${r.contactPhone}\n")
        val la = r.lat
        val ln = r.lng
        if (la != null && ln != null) append(mapLink(la, ln)).append('\n')
        append("Shared via Jain Vihar app.")
    }

    ScreenScaffold(
        title = r.kind.label,
        subtitle = r.place,
        onBack = onBack,
        actions = { IconButton(onClick = { shareText(context, summary) }) { Icon(Icons.Filled.Share, "Share") } },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(sevaIcon(r.kind), null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text(r.kind.label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (r.fulfilled) Text(tr("Done ✓"), color = VerifiedGreen, style = MaterialTheme.typography.labelLarge)
                    else StatusChip(r.status)
                }
                if (monk != null) {
                    TextButton(onClick = { onOpenMonk(monk.id) }) { Text("For ${monk.displayName}") }
                }
                Text(r.place, style = MaterialTheme.typography.bodyLarge)
                if (r.neededBy.isNotBlank()) Text("Needed: ${r.neededBy}", style = MaterialTheme.typography.bodyMedium)
                if (r.note.isNotBlank()) Text(r.note, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Requested by ${r.requester} · ${timeAgo(r.createdAt)}",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                if (r.status == Status.PENDING) {
                    Text(
                        tr("Waiting for admin verification. Please confirm with the requester before travelling."),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val la = r.lat
                    val ln = r.lng
                    if (la != null && ln != null) {
                        OutlinedButton(onClick = { openDirections(context, la, ln, r.place) }) {
                            Icon(Icons.Filled.Directions, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Directions"))
                        }
                    }
                    OutlinedButton(onClick = { dialNumber(context, r.contactPhone) }) {
                        Icon(Icons.Filled.Call, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Call"))
                    }
                    OutlinedButton(onClick = { openWhatsApp(context, r.contactPhone, "Jai Jinendra ${r.requester}, I saw your Seva request on Jain Vihar (${r.kind.label} at ${r.place}).") }) {
                        Icon(Icons.Filled.Chat, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("WhatsApp"))
                    }
                }
            }

            if (!r.fulfilled) {
                Button(
                    onClick = {
                        if (me.isEmpty()) Toast.makeText(context, "Please add your name in Profile first.", Toast.LENGTH_SHORT).show()
                        else showPledge = true
                    },
                    enabled = !alreadyPledged,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.Filled.VolunteerActivism, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (alreadyPledged) "You offered to help 🙏" else "I can help")
                }
            }

            SectionCard {
                Text("Offers of help (${r.pledges.size})", style = MaterialTheme.typography.titleMedium)
                if (r.pledges.isEmpty()) {
                    Text(tr("No offers yet. Be the first."), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                r.pledges.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (canSeeContacts) "${p.phone} · ${timeAgo(p.at)}" else timeAgo(p.at),
                                style = MaterialTheme.typography.bodySmall, color = Muted,
                            )
                        }
                        if (canSeeContacts) {
                            IconButton(onClick = { dialNumber(context, p.phone) }) { Icon(Icons.Filled.Call, "Call ${p.name}") }
                        }
                    }
                }
                if (!canSeeContacts && r.pledges.isNotEmpty()) {
                    Text(tr("Phone numbers are visible only to the requester."), style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }

            if (isRequester || data.isAdmin) {
                OutlinedButton(onClick = { Repo.setSevaFulfilled(r.id, !r.fulfilled) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CheckCircle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (r.fulfilled) "Mark as still needed" else "Mark Seva as done")
                }
            }
            BottomSpace()
        }
    }

    if (showPledge) {
        var pName by remember { mutableStateOf(data.userName) }
        var pPhone by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPledge = false },
            title = { Text(tr("Offer help")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pName, { pName = it }, label = { Text(tr("Your name")) }, singleLine = true)
                    OutlinedTextField(
                        pPhone, { pPhone = it }, label = { Text(tr("Your phone")) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                    Text("Only ${r.requester} and the admins can see your number.", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = pName.isNotBlank() && pPhone.filter { it.isDigit() }.length >= 8,
                    onClick = {
                        Repo.pledgeSeva(r.id, pName, pPhone)
                        Toast.makeText(context, "Thank you for your Seva 🙏", Toast.LENGTH_LONG).show()
                        showPledge = false
                    },
                ) { Text(tr("Offer help")) }
            },
            dismissButton = { TextButton(onClick = { showPledge = false }) { Text(tr("Cancel")) } },
        )
    }
}
