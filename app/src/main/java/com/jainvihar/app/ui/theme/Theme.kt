package com.jainvihar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.jainvihar.app.R

// "Satvik Spiritual" palette
val Saffron = Color(0xFFFF9933)
val SaffronDeep = Color(0xFFD9731A)
val SaffronSoft = Color(0xFFFFE6CC)
val Cream = Color(0xFFFAF9F6)
val Gold = Color(0xFFC9A227)
val GoldSoft = Color(0xFFF4E7BE)
val Earth = Color(0xFF6D4C41)
val EarthDeep = Color(0xFF3B2A20)
val Muted = Color(0xFF7A6A5C)
val PendingGrey = Color(0xFF8D8478)
val PendingSoft = Color(0xFFECE7E0)
val VerifiedGreen = Color(0xFF3F7A3A)
val VerifiedSoft = Color(0xFFE2EFD9)
val RejectRed = Color(0xFFB3412E)

val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

private val SatvikColors = lightColorScheme(
    primary = Saffron,
    onPrimary = EarthDeep,
    primaryContainer = SaffronSoft,
    onPrimaryContainer = EarthDeep,
    secondary = Gold,
    onSecondary = EarthDeep,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = EarthDeep,
    tertiary = Earth,
    onTertiary = Color.White,
    background = Cream,
    onBackground = EarthDeep,
    surface = Cream,
    onSurface = EarthDeep,
    surfaceVariant = Color(0xFFF1EBE0),
    onSurfaceVariant = Muted,
    outline = Color(0xFFD5C7B3),
    outlineVariant = Color(0xFFE8DED0),
    error = RejectRed,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDFAF4),
    surfaceContainer = Color(0xFFF8F2E8),
    surfaceContainerHigh = Color(0xFFF3ECDF),
    surfaceContainerHighest = Color(0xFFEEE5D6),
)

private fun TextStyle.m() = copy(fontFamily = Manrope)

private val base = Typography()
private val SatvikType = Typography(
    displayLarge = base.displayLarge.m(),
    displayMedium = base.displayMedium.m(),
    displaySmall = base.displaySmall.m(),
    headlineLarge = base.headlineLarge.m().copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.m().copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.m().copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.m().copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.m().copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.m().copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.m(),
    bodyMedium = base.bodyMedium.m(),
    bodySmall = base.bodySmall.m(),
    labelLarge = base.labelLarge.m().copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.m().copy(fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.m().copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun JainViharTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SatvikColors, typography = SatvikType, content = content)
}
