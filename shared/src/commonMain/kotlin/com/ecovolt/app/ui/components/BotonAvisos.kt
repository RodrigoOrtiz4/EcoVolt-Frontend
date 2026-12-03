package com.ecovolt.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.theme.EcoColores

// Campana de Avisos con el número de avisos sin leer (en rojo, como en la web)
@Composable
fun BotonAvisos(noLeidas: Int, alPulsar: () -> Unit) {
    Box {
        BotonCircular(
            EcoIconos.Bell,
            if (noLeidas > 0) "Avisos, $noLeidas sin leer" else "Avisos",
            alPulsar
        )
        if (noLeidas > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-4).dp)
                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                    .clip(CircleShape)
                    .background(EcoColores.Rojo)
                    .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(if (noLeidas > 9) "9+" else "$noLeidas", style = MaterialTheme.typography.labelSmall, color = EcoColores.Superficie)
            }
        }
    }
}
