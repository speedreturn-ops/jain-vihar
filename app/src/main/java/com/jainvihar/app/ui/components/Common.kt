package com.jainvihar.app.ui.components

import com.jainvihar.app.ui.tr
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.RiceBowl
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Accessible
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jainvihar.app.data.Facility
import com.jainvihar.app.data.Status
import com.jainvihar.app.ui.theme.GoldSoft
import com.jainvihar.app.ui.theme.Muted
import com.jainvihar.app.ui.theme.PendingGrey
import com.jainvihar.app.ui.theme.PendingSoft
import com.jainvihar.app.ui.theme.RejectRed
import com.jainvihar.app.ui.theme.VerifiedGreen
import com.jainvihar.app.ui.theme.VerifiedSoft

@Composable
fun StatusChip(status: Status, modifier: Modifier = Modifier) {
    val label: String
    val bg: Color
    val fg: Color
    val icon: ImageVector
    when (status) {
        Status.VERIFIED -> { label = tr("Verified"); bg = VerifiedSoft; fg = VerifiedGreen; icon = Icons.Filled.Verified }
        Status.PENDING -> { label = tr("Pending"); bg = PendingSoft; fg = PendingGrey; icon = Icons.Filled.HourglassTop }
        Status.REJECTED -> { label = tr("Rejected"); bg = Color(0xFFF6DED8); fg = RejectRed; icon = Icons.Filled.Block }
    }
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = fg, style = MaterialTheme.typography.labelSmall)
    }
}

fun facilityIcon(f: Facility): ImageVector = when (f) {
    Facility.BHOJANSHALA -> Icons.Filled.Restaurant
    Facility.DHARMSHALA -> Icons.Filled.Hotel
    Facility.UPASHRAY -> Icons.Filled.SelfImprovement
    Facility.CHAUKA -> Icons.Filled.RiceBowl
    Facility.MEDICAL -> Icons.Filled.LocalHospital
    Facility.LIBRARY -> Icons.Filled.LocalLibrary
    Facility.AYAMBIL -> Icons.Filled.RiceBowl
    Facility.PARKING -> Icons.Filled.LocalParking
    Facility.WATER -> Icons.Filled.WaterDrop
    Facility.ACCESSIBLE -> Icons.Filled.Accessible
}

@Composable
fun FacilityBadge(f: Facility, size: Int = 30) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(GoldSoft),
        contentAlignment = Alignment.Center,
    ) {
        Icon(facilityIcon(f), f.label, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size((size * 0.58f).dp))
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun EmptyState(title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.size(6.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = Muted, textAlign = TextAlign.Center)
    }
}

fun timeAgo(ms: Long): String =
    DateUtils.getRelativeTimeSpanString(ms, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()

fun formatKm(km: Double): String = if (km < 10) String.format("%.1f km", km) else "${km.toInt()} km"

// ---------- Intents ----------

/** Opens the user's preferred map app with directions to the point. */
fun openDirections(context: Context, lat: Double, lng: Double, label: String) {
    val geo = Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, geo))
    } catch (e: ActivityNotFoundException) {
        val web = Uri.parse("https://www.openstreetmap.org/directions?route=%3B$lat%2C$lng#map=14/$lat/$lng")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, web))
        } catch (e2: ActivityNotFoundException) {
            Toast.makeText(context, "No map app found", Toast.LENGTH_SHORT).show()
        }
    }
}

fun dialNumber(context: Context, phone: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No phone app found", Toast.LENGTH_SHORT).show()
    }
}

fun sendSms(context: Context, phone: String, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}")).putExtra("sms_body", body)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        shareText(context, body)
    }
}

fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(intent, "Send via"))
}
