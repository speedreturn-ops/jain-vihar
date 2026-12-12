package com.jainvihar.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Repo
import com.jainvihar.app.data.distanceKm
import com.jainvihar.app.sos.Sos
import com.jainvihar.app.sos.SosAlert
import com.jainvihar.app.sos.SosCells
import com.jainvihar.app.sos.SosType
import com.jainvihar.app.ui.components.BottomSpace
import com.jainvihar.app.ui.components.LocationPermissions
import com.jainvihar.app.ui.components.ScreenScaffold
import com.jainvihar.app.ui.components.SectionCard
import com.jainvihar.app.ui.components.currentLocation
import com.jainvihar.app.ui.components.dialNumber
import com.jainvihar.app.ui.components.formatKm
import com.jainvihar.app.ui.components.hasLocationPermission
import com.jainvihar.app.ui.components.openDirections
import com.jainvihar.app.ui.components.timeAgo
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SosRed = Color(0xFFC62828)
private const val HOLD_MS = 3000L
private const val COUNTDOWN_S = 10

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SosScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val data by Repo.data.collectAsState()
    val access by Sos.access.collectAsState()
    val alerts by Sos.alerts.collectAsState()
    val scope = rememberCoroutineScope()
    val uid = Sos.myUid()
    var receiving by remember { mutableStateOf(SosCells.receiving(context)) }
    var me by remember { mutableStateOf(SosCells.lastLocation(context)) }

    LaunchedEffect(Unit) {
        if (hasLocationPermission(context)) {
            currentLocation(context)?.let { me = it.latitude to it.longitude }
            SosCells.refresh(context)
        }
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        scope.launch {
            currentLocation(context)?.let { me = it.latitude to it.longitude }
            SosCells.refresh(context)
        }
    }

    val now = System.currentTimeMillis()
    val live = alerts.filter { it.status == "ACTIVE" && now - it.createdAt < 6L * 60 * 60 * 1000 }
        .filter { a -> me == null || distanceKm(me!!.first, me!!.second, a.lat, a.lng) <= 110.0 }
    val mine = alerts.filter { it.senderUid == uid }.maxByOrNull { it.createdAt }

    ScreenScaffold(title = tr("SOS emergency"), subtitle = tr("Ask the community nearby for urgent help"), onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                Text(tr("In danger? Call 112 first."), style = MaterialTheme.typography.titleMedium, color = SosRed)
                Text(
                    tr("This app alerts Jain Vihar users within 100 km. It is not a replacement for the police, an ambulance or other emergency services."),
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                Button(onClick = { dialNumber(context, "112") }, colors = ButtonDefaults.buttonColors(containerColor = SosRed)) { Text(tr("Call 112")) }
            }

            if (live.isNotEmpty()) {
                Text(tr("Active SOS near you"), style = MaterialTheme.typography.titleMedium)
                live.forEach { a -> AlertCard(a, me, a.senderUid == uid) }
            }

            when (val acc = access) {
                null -> SectionCard { Text(tr("Loading…"), color = Muted) }
                else -> when (acc.status) {
                    "APPROVED" -> Sender(me, mine, onNeedLocation = { permLauncher.launch(LocationPermissions) }) { me = it }
                    "PENDING" -> SectionCard {
                        Text(tr("Waiting for approval"), style = MaterialTheme.typography.titleMedium)
                        Text(tr("An admin will check your request, and may call you on the number you gave. You can then send SOS from here."), style = MaterialTheme.typography.bodyMedium)
                    }
                    "REJECTED", "SUSPENDED" -> SectionCard {
                        Text(tr(if (acc.status == "SUSPENDED") "SOS sending is paused for you" else "SOS access was not approved"), style = MaterialTheme.typography.titleMedium, color = SosRed)
                        if (acc.note.isNotBlank()) Text(acc.note, style = MaterialTheme.typography.bodyMedium)
                        Text(tr("Please contact an admin if you think this is a mistake."), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    else -> RequestAccess(defaultName = data.userName)
                }
            }

            SectionCard {
                Text(tr("Receive SOS alerts near me"), style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("You will be notified when someone within 100 km asks for help. Your exact location is never shared; only a rough area of about 50 km is used."),
                        style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = receiving, onCheckedChange = { on ->
                        receiving = on
                        SosCells.setReceiving(context, on)
                        if (on) {
                            if (hasLocationPermission(context)) scope.launch { SosCells.refresh(context) } else permLauncher.launch(LocationPermissions)
                        }
                    })
                }
                if (me == null && receiving) Text(tr("Allow location so the app knows which area you are in."), style = MaterialTheme.typography.bodySmall, color = SosRed)
            }
            BottomSpace()
        }
    }
}

@Composable
private fun RequestAccess(defaultName: String) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf(defaultName) }
    var phone by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    SectionCard {
        Text(tr("Send SOS"), style = MaterialTheme.typography.titleMedium)
        Text(
            tr("To prevent misuse, only approved members can send SOS. Give your real name and phone number. An admin may call to confirm."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
        OutlinedTextField(name, { name = it }, label = { Text(tr("Your full name *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(
            phone, { phone = it }, label = { Text(tr("Phone number *")) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
        OutlinedTextField(reason, { reason = it }, label = { Text(tr("Who are you? (for example: Vihar sevak, Sangh member, local resident)")) }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Button(enabled = !busy, onClick = {
            if (name.isBlank() || phone.filter { it.isDigit() }.length < 8) {
                Toast.makeText(context, tr("Enter your name and a valid phone number"), Toast.LENGTH_SHORT).show()
                return@Button
            }
            busy = true
            Sos.requestAccess(name.trim(), phone.trim(), reason.trim()) { err ->
                busy = false
                Toast.makeText(context, err ?: tr("Request sent. An admin will review it."), Toast.LENGTH_LONG).show()
            }
        }) { Text(tr("Request SOS access")) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sender(me: Pair<Double, Double>?, mine: SosAlert?, onNeedLocation: () -> Unit, onLocation: (Pair<Double, Double>) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var type by rememberSaveable { mutableStateOf(SosType.MEDICAL) }
    var confirm by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun held() {
        if (busy) return
        if (!hasLocationPermission(context)) { onNeedLocation(); return }
        busy = true
        scope.launch {
            val loc = currentLocation(context)
            busy = false
            if (loc == null) {
                Toast.makeText(context, tr("Could not get your GPS location. Move to open sky and try again."), Toast.LENGTH_LONG).show()
            } else {
                onLocation(loc.latitude to loc.longitude)
                confirm = loc.latitude to loc.longitude
            }
        }
    }

    SectionCard {
        Text(tr("Send SOS"), style = MaterialTheme.typography.titleMedium, color = SosRed)
        Text(tr("What is the problem?"), style = MaterialTheme.typography.labelLarge, color = Muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SosType.values().forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(tr(t.label)) }) }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { HoldButton(enabled = !busy, onHeld = ::held) }
        Text(
            tr("Press and hold for 3 seconds. You will get 10 seconds to cancel before it is sent."),
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
        if (mine != null) {
            val msg = when (mine.status) {
                "PENDING" -> "Sending…"
                "ACTIVE" -> "Your SOS is active. Mark it resolved when you are safe."
                "REJECTED" -> "Not sent: " + mine.reason.ifBlank { "limit reached" }
                "FALSE_ALARM" -> "Your last SOS was marked a false alarm by others."
                else -> "Your last SOS was resolved."
            }
            Text(tr("Last SOS") + " (${timeAgo(mine.createdAt)}): " + tr(msg), style = MaterialTheme.typography.bodyMedium)
        }
    }

    val c = confirm
    if (c != null) {
        var left by remember { mutableIntStateOf(COUNTDOWN_S) }
        fun send() {
            confirm = null
            Sos.send(type, c.first, c.second) { err ->
                Toast.makeText(context, err ?: tr("SOS sent"), Toast.LENGTH_LONG).show()
            }
        }
        LaunchedEffect(Unit) {
            while (left > 0) { delay(1000); left-- }
            send()
        }
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(tr("Sending SOS in $left…"), color = SosRed) },
            text = {
                Text(
                    tr("This alerts every Jain Vihar user within 100 km with your name, your phone number and your live location. Send only for a real emergency. Misuse can end your SOS access."),
                )
            },
            confirmButton = { Button(onClick = { send() }, colors = ButtonDefaults.buttonColors(containerColor = SosRed)) { Text(tr("Send now")) } },
            dismissButton = { OutlinedButton(onClick = { confirm = null }) { Text(tr("Cancel")) } },
        )
    }
}

@Composable
private fun HoldButton(enabled: Boolean, onHeld: () -> Unit) {
    var progress by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()
    Box(
        Modifier.size(176.dp).pointerInput(enabled) {
            detectTapGestures(onPress = {
                if (!enabled) return@detectTapGestures
                val job = scope.launch {
                    val start = System.currentTimeMillis()
                    while (true) {
                        val p = (System.currentTimeMillis() - start) / HOLD_MS.toFloat()
                        progress = p.coerceAtMost(1f)
                        if (p >= 1f) { onHeld(); break }
                        delay(30)
                    }
                }
                tryAwaitRelease()
                job.cancel()
                progress = 0f
            })
        },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { progress }, modifier = Modifier.fillMaxSize(), strokeWidth = 10.dp,
            color = SosRed, trackColor = SosRed.copy(alpha = 0.15f),
        )
        Box(Modifier.size(140.dp).clip(CircleShape).background(if (enabled) SosRed else Color.Gray), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SOS", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Text(tr("Hold 3 s"), color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AlertCard(a: SosAlert, me: Pair<Double, Double>?, isMine: Boolean) {
    val context = LocalContext.current
    var flagged by rememberSaveable(a.id) { mutableStateOf<String?>(null) }
    var confirmFalse by remember { mutableStateOf(false) }
    val label = runCatching { SosType.valueOf(a.type) }.getOrNull()?.label ?: a.type
    val km = me?.let { distanceKm(it.first, it.second, a.lat, a.lng) }
    SectionCard {
        Text("🆘 " + tr(label), style = MaterialTheme.typography.titleMedium, color = SosRed)
        Text(
            "${a.name.ifBlank { "Someone" }} · ${timeAgo(a.createdAt)}" + (km?.let { " · ${formatKm(it)} away" } ?: ""),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (a.responding > 0) Text("${a.responding} " + tr("responding"), style = MaterialTheme.typography.bodySmall, color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (a.phone.isNotBlank()) Button(onClick = { dialNumber(context, a.phone) }) { Text(tr("Call")) }
            OutlinedButton(onClick = { openDirections(context, a.lat, a.lng, "SOS") }) { Text(tr("Directions")) }
        }
        if (isMine) {
            OutlinedButton(onClick = { Sos.resolve(a.id) }) { Text(tr("I am safe – mark resolved")) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = flagged == null, onClick = { flagged = "RESPONDING"; Sos.flag(a.id, "RESPONDING") }) {
                    Text(tr(if (flagged == "RESPONDING") "You are responding" else "I am responding"))
                }
                TextButton(enabled = flagged == null, onClick = { confirmFalse = true }) { Text(tr("False alarm")) }
            }
        }
    }
    if (confirmFalse) {
        AlertDialog(
            onDismissRequest = { confirmFalse = false },
            title = { Text(tr("Report as false alarm?")) },
            text = { Text(tr("Only report this if you are sure there is no emergency. Three reports pause the sender's SOS access.")) },
            confirmButton = { TextButton(onClick = { confirmFalse = false; flagged = "FALSE_ALARM"; Sos.flag(a.id, "FALSE_ALARM") }) { Text(tr("Report")) } },
            dismissButton = { TextButton(onClick = { confirmFalse = false }) { Text(tr("Cancel")) } },
        )
    }
}
