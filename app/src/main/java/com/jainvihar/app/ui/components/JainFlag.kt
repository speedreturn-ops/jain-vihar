package com.jainvihar.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jainvihar.app.R

/** Stripe colours sampled from the Jain flag image. */
object FlagColors {
    val Red = Color(0xFFE4080B)
    val Yellow = Color(0xFFF7D80C)
    val White = Color(0xFFE3E3E4)
    val Green = Color(0xFF025D0C)
    val Blue = Color(0xFF0118A8)
    val all = listOf(Red, Yellow, White, Green, Blue)
}

/** The Jain flag, shown exactly as supplied (res/drawable-nodpi/jain_flag.webp). */
@Composable
fun JainFlag(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.jain_flag),
        contentDescription = "Jain flag",
        contentScale = ContentScale.FillBounds,
        modifier = modifier.aspectRatio(925f / 589f),
    )
}

/** Thin five-colour band used as a subtle accent under screen titles. */
@Composable
fun FlagStripe(modifier: Modifier = Modifier, thickness: Dp = 3.dp) {
    Row(modifier.fillMaxWidth().height(thickness)) {
        FlagColors.all.forEach { c ->
            Box(Modifier.weight(1f).fillMaxHeight().background(c))
        }
    }
}
