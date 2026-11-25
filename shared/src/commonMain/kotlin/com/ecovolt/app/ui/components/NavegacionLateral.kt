package com.ecovolt.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.inicio.LogoEcoVolt
import com.ecovolt.app.ui.theme.EcoColores

// Versiones laterales de BarraInferior para pantallas anchas. Reciben los mismos ItemBarra,
// así las tres muestran las mismas pestañas para cada rol.

// Línea vertical en el borde derecho (separa el menú del contenido)
private fun Modifier.lineaDerecha(): Modifier = drawBehind {
    val x = size.width - 0.5.dp.toPx()
    drawLine(EcoColores.Borde, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
}

// Respeta la barra de estado arriba, la de navegación abajo y el recorte de cámara a la izquierda.
// Es función @Composable porque WindowInsets.systemBars solo se puede leer dentro de Compose.
@Composable
private fun margenesSistema(): WindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)

/** Riel lateral angosto: ícono y etiqueta debajo (tablets y celular acostado). */
@Composable
fun RielNavegacion(items: List<ItemBarra>, seleccionado: Int, alElegir: (Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(92.dp)
            .background(EcoColores.Superficie)
            .lineaDerecha()
            .windowInsetsPadding(margenesSistema())
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LogoEcoVolt(tamano = 44.dp)
        Spacer(Modifier.height(14.dp))
        items.forEachIndexed { indice, item ->
            val activo = indice == seleccionado
            val color by animateColorAsState(if (activo) EcoColores.Verde else EcoColores.Gris, tween(Duracion.MEDIA), label = "colorRiel")
            val fondo by animateColorAsState(if (activo) EcoColores.VerdeClaro else Color.Transparent, tween(Duracion.MEDIA), label = "fondoRiel")
            val anchoPildora by animateDpAsState(if (activo) 56.dp else 30.dp, spring(dampingRatio = 0.6f, stiffness = 500f), label = "pildoraRiel")
            Column(
                modifier = Modifier
                    .width(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .pulsable { alElegir(indice) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(width = anchoPildora, height = 34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(fondo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(item.icono, contentDescription = item.etiqueta, tint = color, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = item.etiqueta,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (activo) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}

/** Menú lateral ancho con nombre de la app y de la persona (computadora / navegador). */
@Composable
fun MenuLateral(
    items: List<ItemBarra>,
    seleccionado: Int,
    alElegir: (Int) -> Unit,
    nombreUsuario: String,
    rolUsuario: String
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(252.dp)
            .background(EcoColores.Superficie)
            .lineaDerecha()
            .windowInsetsPadding(margenesSistema())
            .padding(horizontal = 14.dp, vertical = 20.dp)
    ) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            LogoEcoVolt(tamano = 42.dp)
            Spacer(Modifier.width(10.dp))
            Text("EcoVolt", style = MaterialTheme.typography.headlineSmall, color = EcoColores.Texto)
        }
        Spacer(Modifier.height(28.dp))

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEachIndexed { indice, item ->
                val activo = indice == seleccionado
                val color by animateColorAsState(if (activo) EcoColores.Verde else EcoColores.GrisOscuro, tween(Duracion.MEDIA), label = "colorMenu")
                val fondo by animateColorAsState(if (activo) EcoColores.VerdeClaro else Color.Transparent, tween(Duracion.MEDIA), label = "fondoMenu")
                // Rayita verde a la izquierda de la sección activa
                val alturaMarca by animateDpAsState(if (activo) 22.dp else 0.dp, spring(dampingRatio = 0.6f, stiffness = 500f), label = "marcaMenu")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(fondo)
                        .pulsable { alElegir(indice) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(width = 4.dp, height = alturaMarca).clip(RoundedCornerShape(2.dp)).background(EcoColores.Verde))
                    Spacer(Modifier.width(10.dp))
                    Icon(item.icono, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = item.etiqueta,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (activo) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = color,
                        maxLines = 1
                    )
                }
            }
        }

        // Quién tiene la sesión abierta
        Separador(Modifier.padding(vertical = 12.dp))
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(EcoColores.VerdeClaro),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    nombreUsuario.trim().take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = EcoColores.Verde
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    nombreUsuario,
                    style = MaterialTheme.typography.titleSmall,
                    color = EcoColores.Texto,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(rolUsuario, style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave, maxLines = 1)
            }
        }
    }
}
