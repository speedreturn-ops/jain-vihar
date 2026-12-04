@file:OptIn(ExperimentalTextApi::class)

package com.jainvihar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jainvihar.app.R

/** Colours of the Jain flag (Pancha Parameshthi). */
object FlagColors {
    val Red = Color(0xFFE31B23)     // Siddha
    val Yellow = Color(0xFFFFD200)  // Acharya
    val White = Color(0xFFFFFFFF)   // Arihant
    val Green = Color(0xFF1E9A3C)   // Upadhyay
    val Blue = Color(0xFF1B3CC4)    // Sadhu
    val all = listOf(Red, Yellow, White, Green, Blue)
}

/**
 * The Jain flag: five stripes, the Jain Prateek emblem, and the mottos
 * "अहिंसा परमो धर्मः" and "परस्परोपग्रहो जीवानाम्".
 * Always drawn at the flag's 3:2 proportion.
 */
@Composable
fun JainFlag(modifier: Modifier = Modifier, showMottos: Boolean = true) {
    val measurer = rememberTextMeasurer()
    Box(modifier.aspectRatio(1.5f)) {
        Image(
            painter = painterResource(R.drawable.jain_flag),
            contentDescription = "Jain flag",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        if (showMottos) {
            Canvas(Modifier.fillMaxSize()) {
                val h = size.height
                val style = TextStyle(
                    fontSize = (h * 0.052f).toSp(),
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Default, // system Devanagari font
                )

                fun motto(text: String, baselineFraction: Float, outlined: Boolean) {
                    val layout = measurer.measure(text, style)
                    val topLeft = Offset(
                        (size.width - layout.size.width) / 2f,
                        h * baselineFraction - layout.firstBaseline,
                    )
                    if (outlined) {
                        drawText(layout, color = Color.White, topLeft = topLeft, drawStyle = Stroke(width = h * 0.011f))
                    }
                    drawText(layout, color = FlagColors.Red, topLeft = topLeft)
                }

                motto("अहिंसा परमो धर्मः", 0.265f, outlined = false)
                motto("परस्परोपग्रहो", 0.725f, outlined = true)
                motto("जीवानाम्", 0.786f, outlined = true)
            }
        }
    }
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
