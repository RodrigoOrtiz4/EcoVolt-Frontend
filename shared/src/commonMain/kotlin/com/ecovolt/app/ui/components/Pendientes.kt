package com.ecovolt.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.EstadoPendiente
import com.ecovolt.app.ui.theme.EcoColores

// Modo sin conexión (M5). Pendiente de envío = morado (guía de estilo).

fun coloresPendiente(estado: EstadoPendiente) = when (estado) {
    EstadoPendiente.PENDIENTE -> Triple("Pendiente de envío", EcoColores.MoradoClaro, EcoColores.Morado)
    EstadoPendiente.POR_CONFIRMAR -> Triple("Por confirmar", EcoColores.AmarilloClaro, EcoColores.Ambar)
    EstadoPendiente.RECHAZADO -> Triple("No se pudo enviar", EcoColores.RojoClaro, EcoColores.Rojo)
}

// Recuadro con lo que quedó guardado en el teléfono y el botón "Enviar pendientes"
@Composable
fun SeccionPendientes(
    titulo: String,
    porEnviar: Int,
    enviando: Boolean,
    mensaje: String?,
    exito: Boolean,
    alEnviar: () -> Unit,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Tarjeta(fondo = EcoColores.MoradoClaro, borde = EcoColores.Morado.copy(alpha = 0.35f), relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCaja(EcoIconos.Clock, EcoColores.Superficie, EcoColores.Morado, tamano = 44.dp, tamanoIcono = 24.dp, radio = 14.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Text(
                    when {
                        porEnviar == 1 -> "Quedó en el teléfono y se enviará cuando vuelva la conexión."
                        porEnviar > 1 -> "Quedaron en el teléfono y se enviarán cuando vuelva la conexión."
                        else -> "Revisa los que necesitan tu atención."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = EcoColores.TextoSuave
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Spacer(Modifier.width(1.dp))
            contenido()
            if (porEnviar > 0) {
                BotonSecundario(
                    texto = if (enviando) "Enviando..." else "Enviar pendientes",
                    icono = EcoIconos.Send,
                    habilitado = !enviando,
                    color = EcoColores.Morado,
                    alPulsar = alEnviar
                )
            }
            mensaje?.let { Aviso(if (exito) TipoAviso.EXITO else TipoAviso.ADVERTENCIA, null, it) }
        }
    }
}

// Un registro de la cola: qué es, cuándo se capturó, en qué va y, si hace falta, qué hacer
@Composable
fun FilaPendiente(
    titulo: String,
    detalle: String,
    estado: EstadoPendiente,
    mensaje: String?,
    acciones: (@Composable RowScope.() -> Unit)? = null
) {
    val (etiqueta, fondo, tinta) = coloresPendiente(estado)
    Tarjeta(relleno = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Text(
                    detalle, style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Etiqueta(etiqueta, fondo, tinta)
        }
        if (!mensaje.isNullOrBlank()) {
            Text(mensaje, style = MaterialTheme.typography.bodyMedium, color = tinta)
        }
        acciones?.let { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { it() } }
    }
}
