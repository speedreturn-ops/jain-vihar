package com.jainvihar.app.ui.screens

import com.jainvihar.app.ui.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.jainvihar.app.ui.components.FlagStripe
import com.jainvihar.app.ui.components.JainFlag
import com.jainvihar.app.ui.theme.Muted

/** Opening screen with the Jain flag. Tap anywhere to skip. */
@Composable
fun SplashScreen(onDismiss: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        JainFlag(
            Modifier
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.height(36.dp))
        Text(tr("Jain Vihar"), style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(4.dp))
        Text(tr("Jai Jinendra 🙏"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
        Spacer(Modifier.height(16.dp))
        FlagStripe(Modifier.fillMaxWidth(0.4f), thickness = 4.dp)
        Spacer(Modifier.height(16.dp))
        Text(tr("Vihar Seva · Tirth Yatra"), style = MaterialTheme.typography.bodyMedium, color = Muted)
    }
}
