package com.ecovolt.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.inicio.LogoEcoVolt
import com.ecovolt.app.ui.theme.EcoColores

// Panel verde con la identidad de EcoVolt. En celular es el encabezado de la bienvenida;
// en computadora es la mitad izquierda de la bienvenida y de las pantallas de acceso.

/** Degradado verde de EcoVolt (de claro arriba a oscuro abajo). */
val DegradadoVerde: Brush = Brush.linearGradient(listOf(EcoColores.Verde, EcoColores.VerdeOscuro))

/** Panel lateral completo (pantallas anchas). */
@Composable
fun PanelMarca(modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(topEnd = 40.dp, bottomEnd = 40.dp))
            .background(DegradadoVerde)
    ) {
        DecoracionVerde(tamanoSol = 120)
        Column(
            Modifier.align(Alignment.CenterStart).widthIn(max = 560.dp).padding(horizontal = 56.dp, vertical = 40.dp)
        ) {
            TextoPresentacion(grande = true)
            Spacer(Modifier.height(36.dp))
            PuntoMarca("Registra las lecturas del medidor", 3)
            PuntoMarca("Reporta luces y equipos encendidos", 4)
            PuntoMarca("Aprende a ahorrar con cursos cortos", 5)
        }
    }
}

@Composable
private fun PuntoMarca(texto: String, indice: Int) {
    Row(
        modifier = Modifier.aparecer(indice).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(EcoIconos.CircleCheck, contentDescription = null, tint = EcoColores.Amarillo, modifier = Modifier.size(18.dp))
        }
        Text(texto, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}

/** Sol que gira muy despacio y hoja de fondo del panel verde. */
@Composable
fun BoxScope.DecoracionVerde(tamanoSol: Int) {
    val giro = rememberInfiniteTransition(label = "sol")
    val angulo by giro.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart),
        label = "anguloSol"
    )
    val flotar by giro.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(3_000), RepeatMode.Reverse),
        label = "hoja"
    )
    Icon(
        EcoIconos.SunDelgado,
        contentDescription = null,
        tint = EcoColores.Amarillo,
        modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 20.dp, top = 8.dp).size(tamanoSol.dp).rotate(angulo)
    )
    Icon(
        EcoIconos.LeafDelgado,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.18f),
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 18.dp).size((tamanoSol + 12).dp).rotate(flotar)
    )
}

/** Logo, nombre y frase de EcoVolt sobre el verde. */
@Composable
fun ColumnScope.TextoPresentacion(grande: Boolean) {
    Row(Modifier.aparecer(0), verticalAlignment = Alignment.CenterVertically) {
        LogoEcoVolt(tamano = if (grande) 60.dp else 52.dp)
        Spacer(Modifier.width(12.dp))
        Text("EcoVolt", style = MaterialTheme.typography.headlineLarge, color = Color.White)
    }
    Spacer(Modifier.height(if (grande) 44.dp else 36.dp))
    Text(
        "Ahorrar energía empieza en tu escuela",
        style = if (grande) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
        color = Color.White,
        modifier = Modifier.aparecer(1)
    )
    Spacer(Modifier.height(10.dp))
    Text(
        "Registra el consumo del medidor, reporta desperdicios y aprende a cuidar la energía.",
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.88f),
        modifier = Modifier.aparecer(2)
    )
}
