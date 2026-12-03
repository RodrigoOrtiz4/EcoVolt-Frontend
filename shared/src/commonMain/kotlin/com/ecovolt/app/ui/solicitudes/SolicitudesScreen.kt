package com.ecovolt.app.ui.solicitudes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.ROLES_ASIGNABLES
import com.ecovolt.app.model.SolicitudCuenta
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonAvisos
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.lectura.fechaHoraCorta
import com.ecovolt.app.ui.theme.EcoColores

// Pestaña "Cuentas" del Administrativo: solicitudes del personal por aceptar o rechazar.
// Es lo mismo que Administración → Solicitudes en la web.
@Composable
fun SolicitudesScreen(
    viewModel: SolicitudesViewModel,
    avisosSinLeer: Int = 0,
    alVerAvisos: (() -> Unit)? = null
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    var porRechazar by remember { mutableStateOf<SolicitudCuenta?>(null) }
    val n = estado.solicitudes.size

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Solicitudes de cuenta",
            subtitulo = when {
                !estado.cargado -> "Personal que pidió acceso"
                n == 0 -> "Nada por revisar"
                n == 1 -> "1 por revisar"
                else -> "$n por revisar"
            },
            accion = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    alVerAvisos?.let { BotonAvisos(avisosSinLeer, it) }
                    if (estado.cargando) {
                        CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                    } else {
                        BotonCircular(EcoIconos.RefreshCw, "Actualizar", { viewModel.cargar() })
                    }
                }
            }
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            estado.exito?.let { item(key = "exito") { Aviso(TipoAviso.EXITO, null, it) } }
            estado.error?.let { item(key = "error") { Aviso(TipoAviso.ERROR, "No se pudo completar", it) } }
            if (estado.cargado && n == 0) {
                item(key = "vacio") {
                    Aviso(
                        TipoAviso.INFO, "No hay solicitudes por revisar",
                        "Cuando alguien del personal pida una cuenta desde la web, te llegará un aviso y aparecerá aquí.",
                        icono = EcoIconos.UserPlus
                    )
                }
            } else if (n > 0) {
                item(key = "nota") {
                    Text(
                        "Revisa que conozcas a la persona antes de aceptar. Le llegará un correo con la respuesta.",
                        style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                    )
                }
            }
            items(estado.solicitudes, key = { it.id }) { s ->
                TarjetaSolicitud(
                    s = s,
                    estado = estado,
                    alElegirRol = { viewModel.elegirRol(s, it) },
                    alAceptar = { viewModel.aceptar(s) },
                    alRechazar = { porRechazar = s }
                )
            }
        }
    }

    porRechazar?.let { s ->
        AlertDialog(
            onDismissRequest = { porRechazar = null },
            title = { Text("¿Rechazar la solicitud de ${s.nombreCompleto}?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "No podrá iniciar sesión con esta cuenta. Si fue un error, tendrá que enviar una solicitud nueva con otro correo.",
                    style = MaterialTheme.typography.bodyLarge, color = EcoColores.TextoSuave
                )
            },
            confirmButton = {
                TextButton(onClick = { porRechazar = null; viewModel.rechazar(s) }) {
                    Text("Sí, rechazar", style = MaterialTheme.typography.titleMedium, color = EcoColores.Rojo)
                }
            },
            dismissButton = {
                TextButton(onClick = { porRechazar = null }) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.TextoSuave)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaSolicitud(
    s: SolicitudCuenta,
    estado: SolicitudesUiState,
    alElegirRol: (com.ecovolt.app.model.Rol) -> Unit,
    alAceptar: () -> Unit,
    alRechazar: () -> Unit
) {
    val ocupada = estado.procesando == s.id
    val otraOcupada = estado.procesando != null && !ocupada
    val rolElegido = estado.rolDe(s)
    Tarjeta(relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCaja(EcoIconos.UserPlus, EcoColores.MoradoClaro, EcoColores.Morado, tamano = 48.dp, tamanoIcono = 24.dp, radio = 14.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.nombreCompleto, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Text(s.correo, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Etiqueta("Pendiente", EcoColores.AmarilloClaro, EcoColores.Ambar)
        }
        Spacer(Modifier.height(12.dp))
        Separador()
        Spacer(Modifier.height(8.dp))
        Dato("Rol solicitado", s.rolEtiqueta ?: s.rol.etiqueta)
        Dato("Teléfono", s.telefono ?: "—")
        Dato("Enviada", s.creadoEn?.let(::fechaHoraCorta) ?: "—")
        Dato("Cómo entrará", if (s.tieneContrasena) "Correo y contraseña" else "Con Google")
        Spacer(Modifier.height(12.dp))
        Text("Rol que tendrá", style = MaterialTheme.typography.titleSmall, color = EcoColores.Texto)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            modifier = Modifier.selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ROLES_ASIGNABLES.forEach { rol ->
                ChipOpcion(
                    texto = rol.etiqueta,
                    seleccionado = rol == rolElegido,
                    alPulsar = { alElegirRol(rol) },
                    habilitado = !ocupada,
                    modifier = Modifier.semantics { contentDescription = "Rol ${rol.etiqueta}" + if (rol == rolElegido) ", elegido" else "" }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotonSecundario(
                texto = "Rechazar", icono = EcoIconos.X, alPulsar = alRechazar,
                habilitado = !ocupada && !otraOcupada, color = EcoColores.Rojo, modifier = Modifier.weight(1f)
            )
            BotonPrincipal(
                texto = "Aceptar", icono = EcoIconos.Check, alPulsar = alAceptar,
                cargando = ocupada, habilitado = !otraOcupada, modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Dato(etiqueta: String, valor: String) {
    Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave, modifier = Modifier.width(120.dp))
        Text(valor, style = MaterialTheme.typography.bodyMedium, color = EcoColores.Texto, modifier = Modifier.weight(1f))
    }
    Spacer(Modifier.height(4.dp))
}
