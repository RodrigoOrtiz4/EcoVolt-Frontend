package com.ecovolt.app.ui.historial

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.service.formatoKwh
import com.ecovolt.app.ui.components.aparecer
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.ColoresChip
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.components.VistaMedidor
import com.ecovolt.app.ui.lectura.coloresTipo
import com.ecovolt.app.ui.lectura.fechaHoraCorta
import com.ecovolt.app.ui.theme.EcoColores

@Composable
fun HistorialScreen(viewModel: HistorialViewModel, subtitulo: String) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Historial de lecturas",
            subtitulo = subtitulo
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ChipOpcion("Inicio", estado.tipo == TipoLectura.INICIO, { viewModel.filtrarTipo(TipoLectura.INICIO) }, colores = ColoresChip.Verde)
                ChipOpcion("Cierre", estado.tipo == TipoLectura.CIERRE, { viewModel.filtrarTipo(TipoLectura.CIERRE) }, colores = ColoresChip.Morado)
                if (estado.cargando) {
                    Spacer(Modifier.weight(1f))
                    CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(24.dp))
                }
            }

            estado.mensaje?.let { Aviso(TipoAviso.ADVERTENCIA, null, it) }

            TituloSeccion(if (estado.total > 0) "Lecturas (${estado.total})" else "Lecturas", modifier = Modifier.aparecer(1))

            if (estado.lecturas.isEmpty() && !estado.cargando) {
                Aviso(TipoAviso.INFO, "Sin lecturas", "Aún no hay lecturas registradas con este filtro.")
            } else if (estado.lecturas.isNotEmpty()) {
                Tarjeta(modifier = Modifier.aparecer(2), relleno = 14.dp) {
                    estado.lecturas.forEachIndexed { indice, lectura ->
                        if (indice > 0) Separador(Modifier.padding(vertical = 2.dp))
                        FilaLectura(lectura, alPulsar = if (lectura.tieneFoto) { { viewModel.verFoto(lectura) } } else null)
                    }
                }
                if (estado.hayMas) {
                    BotonSecundario(
                        texto = "Ver más lecturas",
                        icono = EcoIconos.History,
                        habilitado = !estado.cargando,
                        alPulsar = viewModel::cargarMas
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    estado.foto?.let { foto ->
        AlertDialog(
            onDismissRequest = viewModel::cerrarFoto,
            confirmButton = {
                TextButton(onClick = viewModel::cerrarFoto) {
                    Text("Cerrar", style = MaterialTheme.typography.titleMedium, color = EcoColores.Verde)
                }
            },
            title = {
                Text(
                    "${foto.lectura.tipo.etiqueta} · ${formatoKwh(foto.lectura.valorKwh)}",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(fechaHoraCorta(foto.lectura.capturadaEn), style = MaterialTheme.typography.bodyLarge, color = EcoColores.TextoSuave)
                    when {
                        foto.cargando -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = EcoColores.Verde)
                        }
                        foto.error != null -> Aviso(TipoAviso.ERROR, null, foto.error)
                        else -> VistaMedidor(foto = foto.bytes, numero = "")
                    }
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

// Fecha, tipo, valor y etiquetas: captura (Foto = azul, Manual = gris) y atípica (ámbar)
@Composable
private fun FilaLectura(lectura: Lectura, alPulsar: (() -> Unit)?) {
    val (fondo, tinta) = coloresTipo(lectura.tipo)
    Column {
        FilaInfo(
            icono = if (lectura.metodo == MetodoLectura.MANUAL) EcoIconos.Keyboard else EcoIconos.Camera,
            fondoIcono = fondo,
            tinteIcono = tinta,
            titulo = fechaHoraCorta(lectura.capturadaEn),
            subtitulo = lectura.tipo.etiqueta + (lectura.responsable?.let { " · ${it.nombre}" } ?: ""),
            valor = formatoKwh(lectura.valorKwh),
            alPulsar = alPulsar
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 72.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (lectura.metodo == MetodoLectura.OCR) Etiqueta("Foto", EcoColores.AzulClaro, EcoColores.Azul)
            else Etiqueta("Manual", EcoColores.GrisClaro, EcoColores.GrisOscuro)
            if (lectura.esAtipica) Etiqueta("Atípica", EcoColores.AmarilloClaro, EcoColores.Ambar)
        }
    }
}
