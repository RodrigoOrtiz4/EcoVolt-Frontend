package com.ecovolt.app.ui.reportes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.EstatusReporte
import com.ecovolt.app.service.aImagen
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.CargandoPantalla
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.lectura.fechaHoraCorta
import com.ecovolt.app.ui.theme.EcoColores

// Detalle del reporte: foto, datos, historial de estatus y, para quien gestiona, los cambios posibles
@Composable
fun ReporteDetalleScreen(viewModel: ReporteDetalleViewModel, alVolver: () -> Unit, alCambiar: () -> Unit) {
    val estado by viewModel.estado.collectAsState()
    val reporte = estado.reporte

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = reporte?.let { "Reporte ${it.folio}" } ?: "Reporte",
            subtitulo = reporte?.area?.nombre,
            alVolver = alVolver
        )
        if (reporte == null) {
            if (estado.cargando) {
                CargandoPantalla("Cargando el reporte...")
            } else {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Aviso(TipoAviso.ERROR, "No se cargó el reporte", estado.error ?: "Intenta de nuevo.")
                    BotonSecundario("Intentar de nuevo", alPulsar = viewModel::cargar, icono = EcoIconos.RefreshCw)
                }
            }
            return@Column
        }

        val (_, fondoTipo, tintaTipo) = iconoTipo(reporte.tipo)
        val (fondoEstatus, tintaEstatus) = coloresEstatus(reporte.estatus)
        val imagen = remember(estado.foto) { estado.foto?.aImagen() }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            estado.mensaje?.let {
                Aviso(if (estado.exito) TipoAviso.EXITO else TipoAviso.ADVERTENCIA, null, it)
            }

            if (imagen != null) {
                Image(
                    bitmap = imagen,
                    contentDescription = "Foto del reporte ${reporte.folio}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(24.dp))
                )
            } else if (estado.cargandoFoto) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EcoColores.Verde)
                }
            }

            Tarjeta {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Etiqueta(reporte.tipo.etiqueta, fondoTipo, tintaTipo)
                    Spacer(Modifier.width(8.dp))
                    Etiqueta(reporte.estatus.etiqueta, fondoEstatus, tintaEstatus)
                }
                Spacer(Modifier.height(12.dp))
                Text(reporte.descripcion, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
            }

            Tarjeta(relleno = 12.dp) {
                FilaInfo(EcoIconos.MapPin, EcoColores.AzulClaro, EcoColores.Azul, "Área", valor = reporte.area.nombre)
                FilaInfo(EcoIconos.Clock, EcoColores.GrisClaro, EcoColores.GrisOscuro, "Enviado", valor = fechaHoraCorta(reporte.capturadoEn))
                FilaInfo(
                    EcoIconos.User, EcoColores.AzulClaro, EcoColores.Azul, "Reportó",
                    subtitulo = reporte.reportadoPor.rolEtiqueta, valor = reporte.reportadoPor.nombre
                )
                FilaInfo(
                    EcoIconos.Wrench, EcoColores.AmarilloClaro, EcoColores.Ambar, "Lo atiende",
                    valor = reporte.atiende?.nombre ?: "Nadie todavía"
                )
            }

            if (reporte.siguientes.isNotEmpty()) {
                TituloSeccion("Actualizar estatus")
                reporte.siguientes.forEach { siguiente ->
                    if (siguiente == EstatusReporte.DESCARTADO) {
                        BotonSecundario(
                            texto = siguiente.accion,
                            icono = EcoIconos.CircleX,
                            alPulsar = { viewModel.proponerCambio(siguiente) }
                        )
                    } else {
                        BotonPrincipal(
                            texto = siguiente.accion,
                            icono = if (siguiente == EstatusReporte.RESUELTO) EcoIconos.CircleCheck else EcoIconos.Wrench,
                            alPulsar = { viewModel.proponerCambio(siguiente) }
                        )
                    }
                }
            } else if (reporte.estatus.final) {
                Aviso(TipoAviso.INFO, null, "Este reporte ya está ${reporte.estatus.etiqueta.lowercase()} y no se puede reabrir.")
            }

            if (reporte.historial.isNotEmpty()) {
                TituloSeccion("Historial")
                Tarjeta(relleno = 16.dp) {
                    reporte.historial.forEachIndexed { indice, cambio ->
                        if (indice > 0) Spacer(Modifier.height(12.dp))
                        Row {
                            val (_, tinta) = coloresEstatus(cambio.estatus)
                            Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(tinta))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(cambio.estatus.etiqueta, style = MaterialTheme.typography.titleSmall, color = EcoColores.Texto)
                                Text(
                                    "${fechaHoraCorta(cambio.fecha)} · ${cambio.usuario.nombre}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EcoColores.TextoSuave
                                )
                                cambio.comentario?.let {
                                    Text("“$it”", style = MaterialTheme.typography.bodyMedium, color = EcoColores.Texto)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    estado.cambio?.let { cambio ->
        val descartar = cambio == EstatusReporte.DESCARTADO
        AlertDialog(
            onDismissRequest = viewModel::cancelarCambio,
            title = { Text(if (descartar) "¿Descartar el reporte?" else "Cambiar a ${cambio.etiqueta.lowercase()}", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (cambio.final) "Después ya no se podrá reabrir." else "Quedarás como quien lo atiende.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    CampoTexto(
                        valor = estado.comentario,
                        alCambiar = viewModel::alCambiarComentario,
                        etiqueta = "Comentario (opcional)",
                        placeholder = if (descartar) "Ej. Era un reporte repetido." else "Ej. Se cambió el apagador.",
                        error = estado.errorComentario,
                        ayuda = "${estado.comentario.length}/255",
                        capitalizacion = KeyboardCapitalization.Sentences,
                        accionIme = ImeAction.Default,
                        lineas = 2,
                        habilitado = !estado.guardando
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmarCambio(alCambiar) }, enabled = !estado.guardando) {
                    Text(
                        if (estado.guardando) "Guardando..." else if (descartar) "Sí, descartar" else "Guardar cambio",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (descartar) EcoColores.Rojo else EcoColores.Verde
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelarCambio, enabled = !estado.guardando) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.TextoSuave)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}
