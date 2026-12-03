package com.ecovolt.app.ui.reportes

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.EstadoPendiente
import com.ecovolt.app.model.EstatusReporte
import com.ecovolt.app.model.Reporte
import com.ecovolt.app.model.TipoReporte
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.ui.components.pulsable
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonAvisos
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.FilaPendiente
import com.ecovolt.app.ui.components.SeccionPendientes
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.ColoresChip
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.lectura.fechaHoraCorta
import com.ecovolt.app.ui.theme.EcoColores

// Colores de cada estatus (guía de estilo): pendiente de envío = morado, recibido = info,
// en atención = ámbar, resuelto = éxito, descartado = gris
fun coloresEstatus(estatus: EstatusReporte): Pair<Color, Color> = when (estatus) {
    EstatusReporte.PENDIENTE_DE_ENVIO -> EcoColores.MoradoClaro to EcoColores.Morado
    EstatusReporte.RECIBIDO -> EcoColores.AzulClaro to EcoColores.Azul
    EstatusReporte.EN_ATENCION -> EcoColores.AmarilloClaro to EcoColores.Ambar
    EstatusReporte.RESUELTO -> EcoColores.VerdeClaro to EcoColores.Verde
    EstatusReporte.DESCARTADO -> EcoColores.GrisClaro to EcoColores.GrisOscuro
}

private fun coloresChipEstatus(estatus: EstatusReporte): ColoresChip = when (estatus) {
    EstatusReporte.PENDIENTE_DE_ENVIO -> ColoresChip.Morado
    EstatusReporte.RECIBIDO -> ColoresChip.Azul
    EstatusReporte.EN_ATENCION -> ColoresChip.Ambar
    EstatusReporte.RESUELTO -> ColoresChip.Verde
    EstatusReporte.DESCARTADO -> ColoresChip.Gris
}

// Ícono del tipo: desperdicio = foco (ámbar), falla = llave (rojo)
fun iconoTipo(tipo: TipoReporte) = if (tipo == TipoReporte.FALLA) {
    Triple(EcoIconos.Wrench, EcoColores.RojoClaro, EcoColores.Rojo)
} else {
    Triple(EcoIconos.Lightbulb, EcoColores.AmarilloClaro, EcoColores.Ambar)
}

// Lista de reportes. Administrativo y Operativo ven los de toda la escuela y cambian el estatus
// desde el detalle; los demás ven solo los suyos y en qué van.
@Composable
fun ReportesScreen(
    usuario: Usuario,
    viewModel: ReportesViewModel,
    alNuevoReporte: () -> Unit,
    alAbrir: (Int) -> Unit,
    avisosSinLeer: Int = 0,
    alVerAvisos: (() -> Unit)? = null
) {
    val estado by viewModel.estado.collectAsState()
    val gestiona = usuario.rol.atiendeReportes
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = if (gestiona) "Reportes" else "Mis reportes",
            subtitulo = if (gestiona) "De toda la escuela" else "Lo que has reportado",
            accion = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    alVerAvisos?.let { BotonAvisos(avisosSinLeer, it) }
                    if (estado.cargando) {
                        CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                    } else {
                        BotonCircular(EcoIconos.RefreshCw, "Actualizar", viewModel::cargar)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                BotonPrincipal(texto = "Reportar situación", icono = EcoIconos.CircleAlert, alPulsar = alNuevoReporte)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val resumen = estado.resumen
                    ChipOpcion(
                        texto = resumen?.let { "Todos (${it.total})" } ?: "Todos",
                        seleccionado = estado.filtro == null,
                        alPulsar = { viewModel.filtrar(null) },
                        colores = ColoresChip.Gris
                    )
                    ESTATUS_FILTRABLES.forEach { estatus ->
                        ChipOpcion(
                            texto = estatus.etiqueta + (resumen?.let { " (${it.de(estatus)})" } ?: ""),
                            seleccionado = estado.filtro == estatus,
                            alPulsar = { viewModel.filtrar(estatus) },
                            colores = coloresChipEstatus(estatus)
                        )
                    }
                }
            }
            // Modo sin conexión: lo que quedó en el teléfono
            if (estado.pendientes.isNotEmpty()) {
                item {
                    SeccionPendientes(
                        titulo = if (estado.pendientes.size == 1) "1 reporte sin enviar" else "${estado.pendientes.size} reportes sin enviar",
                        porEnviar = estado.pendientes.count { it.estado == EstadoPendiente.PENDIENTE },
                        enviando = estado.enviandoPendientes,
                        mensaje = estado.mensajePendientes,
                        exito = estado.exitoPendientes,
                        alEnviar = viewModel::enviarPendientes
                    ) {
                        estado.pendientes.forEach { p ->
                            FilaPendiente(
                                titulo = "${p.area.nombre} · ${p.tipo.etiqueta}",
                                detalle = fechaHoraCorta(p.capturadoEn) + " · " + p.descripcion,
                                estado = p.estado,
                                mensaje = p.mensaje,
                                acciones = if (p.estado == EstadoPendiente.RECHAZADO) {
                                    { BotonTexto("Descartar", alPulsar = { viewModel.descartarPendiente(p.uuidCliente) }, color = EcoColores.Rojo) }
                                } else null
                            )
                        }
                    }
                }
            }
            estado.mensaje?.let { mensaje ->
                item {
                    Aviso(
                        TipoAviso.ERROR, "No se cargaron los reportes",
                        if (estado.pendientes.isNotEmpty()) "$mensaje Los reportes sin enviar están guardados en el teléfono." else mensaje
                    )
                }
            }
            if (estado.reportes.isEmpty() && !estado.cargando && estado.mensaje == null) {
                item {
                    Aviso(
                        TipoAviso.INFO,
                        "Sin reportes",
                        if (estado.filtro == null) {
                            "Cuando alguien reporte un desperdicio o una falla, aquí verás en qué va."
                        } else {
                            "No hay reportes con este estatus."
                        }
                    )
                }
            }
            items(estado.reportes, key = { it.id }) { reporte ->
                TarjetaReporte(reporte = reporte, gestiona = gestiona, alAbrir = { alAbrir(reporte.id) })
            }
            if (estado.hayMas) {
                item {
                    BotonSecundario(
                        texto = "Ver más reportes",
                        icono = EcoIconos.ClipboardList,
                        habilitado = !estado.cargando,
                        alPulsar = viewModel::cargarMas
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaReporte(reporte: Reporte, gestiona: Boolean, alAbrir: () -> Unit) {
    val (icono, fondo, tinta) = iconoTipo(reporte.tipo)
    val (fondoEstatus, tintaEstatus) = coloresEstatus(reporte.estatus)

    Tarjeta(modifier = Modifier.clip(RoundedCornerShape(24.dp)).pulsable(alPulsar = alAbrir), relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCaja(icono = icono, fondo = fondo, tinte = tinta, tamano = 48.dp, tamanoIcono = 24.dp, radio = 14.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // El estatus va en el mismo renglón que el área
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        reporte.area.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = EcoColores.Texto,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Etiqueta(reporte.estatus.etiqueta, fondoEstatus, tintaEstatus)
                }
                Text(
                    "${reporte.folio} · ${reporte.tipo.etiqueta} · ${fechaHoraCorta(reporte.capturadoEn)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = EcoColores.TextoSuave
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            reporte.descripcion,
            style = MaterialTheme.typography.bodyLarge,
            color = EcoColores.Texto,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (gestiona) "Reportó: ${reporte.reportadoPor.nombre}" else reporte.atiende?.let { "Lo atiende: ${it.nombre}" } ?: "Toca para ver el detalle",
                style = MaterialTheme.typography.bodySmall,
                color = EcoColores.TextoSuave,
                modifier = Modifier.weight(1f)
            )
            Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.TextoSuave)
        }
    }
}
