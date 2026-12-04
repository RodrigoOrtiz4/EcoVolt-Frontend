package com.ecovolt.app.ui.respaldos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.EventoRespaldo
import com.ecovolt.app.model.Respaldo
import com.ecovolt.app.service.aHoraEscuela
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.lectura.fechaHoraCorta
import com.ecovolt.app.ui.theme.EcoColores

private val MESES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

// "3 de diciembre de 2026, 17:07 h" en la hora de la escuela
private fun fechaLarga(iso: String): String {
    val f = aHoraEscuela(iso) ?: return iso
    val partes = f.fecha.split("-")
    if (partes.size != 3) return iso
    val mes = MESES.getOrNull((partes[1].toIntOrNull() ?: 0) - 1) ?: return iso
    return "${partes[2].toIntOrNull() ?: partes[2]} de $mes de ${partes[0]}, ${f.hora} h"
}

private fun tamano(kb: Int): String =
    if (kb >= 1024) "${(kb * 10 / 1024) / 10.0} MB" else "$kb KB"

// Respaldos de la escuela (Administrativo): lo mismo que Administración → Respaldos en la web.
// Se generan solos cada noche; aquí solo se restaura uno, escribiendo el nombre de la escuela.
@Composable
fun RespaldosScreen(
    viewModel: RespaldosViewModel,
    alVolver: () -> Unit,
    alRestaurado: (String) -> Unit,      // la API ya cerró todas las sesiones: hay que volver al login
    alSesionVencida: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    // Se "consume" antes de salir: si la misma persona vuelve a entrar, el ViewModel empieza limpio
    LaunchedEffect(estado.restaurado) { estado.restaurado?.let { viewModel.reiniciar(); alRestaurado(it) } }
    LaunchedEffect(estado.sesionVencida) { if (estado.sesionVencida) { viewModel.reiniciar(); alSesionVencida() } }

    val lista = estado.datos?.respaldos.orEmpty()
    val ultimo = lista.firstOrNull { !it.previo }
    val otros = lista.filter { it != ultimo }
    // Si el último respaldo automático falló (y no hubo uno bueno después), se avisa arriba
    val falla = estado.datos?.eventos?.firstOrNull { it.evento == "generado" || it.evento == "error_generar" }
        ?.takeIf { it.evento == "error_generar" }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Respaldos",
            subtitulo = "Copias de cada noche",
            alVolver = alVolver,
            accion = {
                if (estado.cargando) {
                    CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                } else {
                    BotonCircular(EcoIconos.RefreshCw, "Actualizar", { viewModel.cargar() })
                }
            }
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "nota") {
                Text(
                    "Cada noche a las 12:00 a. m. se guarda una copia de los datos de tu escuela y se conservan las últimas 7.",
                    style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                )
            }
            estado.error?.let { item(key = "error") { Aviso(TipoAviso.ERROR, "No se pudo cargar", it) } }
            falla?.let { f ->
                item(key = "falla") {
                    Aviso(
                        TipoAviso.ERROR, "Falló el respaldo automático",
                        "${fechaHoraCorta(f.fecha)}: ${f.detalle.orEmpty()} Los respaldos anteriores siguen disponibles; esta noche se intentará de nuevo."
                    )
                }
            }
            if (estado.datos != null && lista.isEmpty()) {
                item(key = "vacio") {
                    Aviso(
                        TipoAviso.INFO, "Aún no hay respaldos",
                        "El primero se generará esta noche a las 12:00 a. m. No tienes que hacer nada.",
                        icono = EcoIconos.History
                    )
                }
            }
            ultimo?.let { r ->
                item(key = "ultimo") {
                    Tarjeta(relleno = 16.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconoEnCaja(EcoIconos.ShieldCheck, EcoColores.VerdeClaro, EcoColores.Verde, tamano = 48.dp, tamanoIcono = 24.dp, radio = 14.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Último respaldo", style = MaterialTheme.typography.labelLarge, color = EcoColores.TextoSuave)
                                Text(fechaLarga(r.generadoEn), style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Si lo restauras, todo lo registrado después de esa fecha se eliminará.",
                            style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                        )
                        Spacer(Modifier.height(14.dp))
                        BotonPrincipal(
                            texto = "Restaurar", icono = EcoIconos.History, color = EcoColores.Rojo,
                            alPulsar = { viewModel.elegir(r) }
                        )
                    }
                }
            }
            if (otros.isNotEmpty()) {
                item(key = "otros-titulo") { TituloSeccion("Otros respaldos") }
                item(key = "otros-nota") {
                    Text(
                        "«Antes de restaurar» es la copia que se guarda sola justo antes de cada restauración: sirve para deshacerla.",
                        style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                    )
                }
                items(otros, key = { it.id }) { r -> FilaRespaldo(r, alRestaurar = { viewModel.elegir(r) }) }
            }
            val eventos = estado.datos?.eventos.orEmpty()
            if (eventos.isNotEmpty()) {
                item(key = "historial-titulo") { TituloSeccion("Historial") }
                item(key = "historial") {
                    Tarjeta(relleno = 16.dp) {
                        eventos.forEachIndexed { i, e ->
                            if (i > 0) { Spacer(Modifier.height(10.dp)); Separador(); Spacer(Modifier.height(10.dp)) }
                            FilaEvento(e)
                        }
                    }
                }
            }
        }
    }

    estado.elegido?.let { r ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelar() },
            title = { Text("Restaurar respaldo", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Aviso(
                        TipoAviso.ERROR, null,
                        "Los datos volverán a como estaban el ${fechaLarga(r.generadoEn)}. Todo lo registrado después " +
                            "(lecturas, reportes, cuentas, avances…) se eliminará de forma permanente y todas las sesiones " +
                            "de tu escuela se cerrarán, también esta.",
                        icono = EcoIconos.TriangleAlert
                    )
                    Text(
                        "Antes se guarda una copia del estado actual por si necesitas deshacerlo.",
                        style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                    )
                    CampoTexto(
                        valor = estado.confirmacion,
                        alCambiar = viewModel::escribir,
                        etiqueta = "Escribe el nombre de tu escuela para confirmar",
                        icono = EcoIconos.School,
                        error = estado.errorRestaurar,
                        ayuda = if (estado.errorRestaurar == null) "Tal como aparece: ${estado.institucion}" else null,
                        accionIme = ImeAction.Done,
                        alAccionIme = { viewModel.restaurar() },
                        habilitado = !estado.restaurando
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.restaurar() }, enabled = estado.puedeRestaurar) {
                    if (estado.restaurando) {
                        CircularProgressIndicator(color = EcoColores.Rojo, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Restaurando…", style = MaterialTheme.typography.titleMedium, color = EcoColores.TextoSuave)
                    } else {
                        Text(
                            "Restaurar", style = MaterialTheme.typography.titleMedium,
                            color = if (estado.puedeRestaurar) EcoColores.Rojo else EcoColores.TextoSuave
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelar() }, enabled = !estado.restaurando) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.TextoSuave)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

@Composable
private fun FilaRespaldo(r: Respaldo, alRestaurar: () -> Unit) {
    Tarjeta(relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(fechaLarga(r.generadoEn), style = MaterialTheme.typography.titleSmall, color = EcoColores.Texto)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (r.previo) Etiqueta("Antes de restaurar", EcoColores.AzulClaro, EcoColores.Azul)
                    else Etiqueta("Automático", EcoColores.GrisClaro, EcoColores.TextoSuave)
                    Spacer(Modifier.width(8.dp))
                    Text(tamano(r.tamanoKb), style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave)
                }
            }
            Spacer(Modifier.width(10.dp))
            TextButton(onClick = alRestaurar) {
                Text("Restaurar", style = MaterialTheme.typography.titleSmall, color = EcoColores.Rojo)
            }
        }
    }
}

@Composable
private fun FilaEvento(e: EventoRespaldo) {
    val (icono, fondo, tinta, titulo) = when (e.evento) {
        "generado" -> Cuatro(EcoIconos.CircleCheck, EcoColores.VerdeClaro, EcoColores.Verde, "Respaldo automático generado")
        "restaurado" -> Cuatro(EcoIconos.History, EcoColores.AzulClaro, EcoColores.Azul, "Se restauró un respaldo")
        "error_generar" -> Cuatro(EcoIconos.TriangleAlert, EcoColores.RojoClaro, EcoColores.Rojo, "Falló el respaldo automático")
        else -> Cuatro(EcoIconos.CircleX, EcoColores.RojoClaro, EcoColores.Rojo, "No se pudo restaurar")
    }
    val detalle = buildList {
        add(fechaHoraCorta(e.fecha))
        if (e.evento == "restaurado" || e.evento == "error_restaurar") e.usuario?.let { add(it) }
        if (e.evento != "restaurado") e.detalle?.takeIf { it.isNotBlank() }?.let { add(it) }
    }.joinToString(" · ")
    Row(verticalAlignment = Alignment.Top) {
        IconoEnCaja(icono, fondo, tinta, tamano = 36.dp, tamanoIcono = 18.dp, radio = 10.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = EcoColores.Texto)
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave)
        }
    }
}

private data class Cuatro<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
