package com.ecovolt.app.ui.avisos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Notificacion
import com.ecovolt.app.ui.components.pulsable
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.lectura.fechaHoraCorta
import com.ecovolt.app.ui.theme.EcoColores

// Ícono y colores de cada tipo de aviso
private fun estiloDe(tipo: String): Triple<ImageVector, Color, Color> = when (tipo) {
    "reporte_nuevo" -> Triple(EcoIconos.CircleAlert, EcoColores.RojoClaro, EcoColores.Rojo)
    "alerta_consumo" -> Triple(EcoIconos.TriangleAlert, EcoColores.AmarilloClaro, EcoColores.Ambar)
    "lectura_faltante" -> Triple(EcoIconos.Gauge, EcoColores.VerdeClaro, EcoColores.Verde)
    "solicitud_cuenta" -> Triple(EcoIconos.UserPlus, EcoColores.MoradoClaro, EcoColores.Morado)
    "curso_publicado" -> Triple(EcoIconos.GraduationCap, EcoColores.VerdeClaro, EcoColores.Verde)
    "reto_publicado" -> Triple(EcoIconos.ListChecks, EcoColores.VerdeClaro, EcoColores.Verde)
    "reto_validado" -> Triple(EcoIconos.BadgeCheck, EcoColores.VerdeClaro, EcoColores.Verde)
    "reto_rechazado" -> Triple(EcoIconos.CircleX, EcoColores.RojoClaro, EcoColores.Rojo)
    "retos_por_validar" -> Triple(EcoIconos.ClipboardCheck, EcoColores.AmarilloClaro, EcoColores.Ambar)
    "lectura_registrada" -> Triple(EcoIconos.Zap, EcoColores.AzulClaro, EcoColores.Azul)
    "respaldo_error" -> Triple(EcoIconos.TriangleAlert, EcoColores.RojoClaro, EcoColores.Rojo)
    "respaldo_restaurado" -> Triple(EcoIconos.History, EcoColores.AzulClaro, EcoColores.Azul)
    else -> Triple(EcoIconos.Bell, EcoColores.AzulClaro, EcoColores.Azul)
}

@Composable
fun AvisosScreen(
    viewModel: AvisosViewModel,
    alVolver: () -> Unit,
    alAbrirReporte: (Int) -> Unit,
    alAbrirCurso: (Int) -> Unit,
    alAbrirRetos: () -> Unit = {},
    alAbrirSolicitudes: (() -> Unit)? = null
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Avisos",
            subtitulo = if (estado.noLeidas == 0) "Estás al día" else if (estado.noLeidas == 1) "1 sin leer" else "${estado.noLeidas} sin leer",
            alVolver = alVolver,
            accion = {
                when {
                    estado.cargando -> CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                    estado.noLeidas > 0 -> TextButton(onClick = viewModel::leerTodos) {
                        Text("Leer todos", style = MaterialTheme.typography.titleSmall, color = EcoColores.Verde)
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            estado.mensaje?.let { item { Aviso(TipoAviso.ERROR, "No se cargaron los avisos", it) } }
            if (estado.cargado && estado.avisos.isEmpty()) {
                item { Aviso(TipoAviso.INFO, "Sin avisos", "Aquí verás los reportes nuevos, los cursos y retos publicados, las lecturas y lo que necesite tu atención.", icono = EcoIconos.Bell) }
            }
            items(estado.avisos, key = { it.id }) { aviso ->
                TarjetaAviso(aviso, alPulsar = {
                    viewModel.abrir(aviso)
                    aviso.reporteId?.let(alAbrirReporte)
                    aviso.cursoId?.let(alAbrirCurso)
                    if (aviso.retoId != null) alAbrirRetos()
                    if (aviso.esSolicitud) alAbrirSolicitudes?.invoke()
                })
            }
        }
    }
}

@Composable
private fun TarjetaAviso(aviso: Notificacion, alPulsar: () -> Unit) {
    val (icono, fondo, tinta) = estiloDe(aviso.tipo)
    Tarjeta(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .pulsable(alPulsar = alPulsar)
            .semantics { contentDescription = (if (aviso.leida) "" else "Sin leer. ") + aviso.titulo + ". " + aviso.mensaje },
        fondo = if (aviso.leida) EcoColores.Superficie else EcoColores.VerdeClaro.copy(alpha = 0.5f),
        relleno = 14.dp
    ) {
        Row(verticalAlignment = Alignment.Top) {
            IconoEnCaja(icono, fondo, tinta, tamano = 44.dp, tamanoIcono = 22.dp, radio = 14.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    aviso.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (aviso.leida) FontWeight.SemiBold else FontWeight.ExtraBold,
                    color = EcoColores.Texto
                )
                if (aviso.mensaje.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(aviso.mensaje, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                }
                Spacer(Modifier.height(4.dp))
                Text(fechaHoraCorta(aviso.creadaEn), style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave)
            }
            if (!aviso.leida) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.size(12.dp).clip(CircleShape).background(EcoColores.Verde))
            }
        }
    }
}
