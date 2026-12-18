package com.fivestar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fivestar.app.ui.theme.DeepOlive
import com.fivestar.app.ui.theme.NeonLime

/** Mala oznaka na vrhu ekrana da se jasno vidi da su podaci izmišljeni. */
@Composable
fun DemoBadge() {
    Box(Modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Text(
            "DEMO",
            Modifier.clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(NeonLime).padding(horizontal = 12.dp, vertical = 2.dp),
            color = DeepOlive, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
        )
    }
}
