package com.ecovolt.app.ui.grupos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecovolt.app.model.Grupo
import com.ecovolt.app.ui.adaptativo.margenLateral
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.theme.EcoColores

// Grupos y códigos de registro (docente y director). El docente crea el grupo, la app muestra su
// código de 6 caracteres y se lo dicta o escribe en el pizarrón a sus alumnos. Con el interruptor
// se cierra el código cuando ya se registraron todos.
@Composable
fun GruposScreen(
    viewModel: GruposViewModel,
    mostrarDocente: Boolean,      // el director ve los grupos de todos los docentes
    alVolver: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Grupos y códigos", subtitulo = "Registro de alumnos", alVolver = alVolver)

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = margenLateral(), vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Aviso(
                TipoAviso.INFO,
                "¿Cómo se registran tus alumnos?",
                "En la app eligen \"Soy alumno\" → \"Crear cuenta\" y escriben el código de su grupo."
            )

            estado.recienCreado?.let { grupo ->
                Tarjeta(fondo = EcoColores.VerdeClaro, borde = EcoColores.VerdeBorde) {
                    Text("Grupo creado: ${grupo.nombre}", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                    Spacer(Modifier.height(6.dp))
                    Text("Comparte este código con tus alumnos:", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                    Spacer(Modifier.height(8.dp))
                    CodigoGrande(grupo.codigo)
                    Spacer(Modifier.height(4.dp))
                    BotonTexto("Listo", alPulsar = viewModel::ocultarRecienCreado)
                }
            }

            estado.mensaje?.let { Aviso(TipoAviso.ERROR, "Algo salió mal", it) }

            // ---- Nuevo grupo
            Tarjeta {
                Text("Nuevo grupo", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(12.dp))
                CampoTexto(
                    valor = estado.nombreNuevo,
                    alCambiar = viewModel::alCambiarNombre,
                    etiqueta = "Nombre del grupo",
                    placeholder = "Ej. 3° A matutino",
                    icono = EcoIconos.School,
                    error = estado.errorNombre,
                    capitalizacion = KeyboardCapitalization.Sentences,
                    accionIme = ImeAction.Done,
                    alAccionIme = viewModel::crear,
                    habilitado = !estado.creando
                )
                Spacer(Modifier.height(14.dp))
                BotonPrincipal(
                    texto = "Crear grupo y código",
                    icono = EcoIconos.Plus,
                    cargando = estado.creando,
                    alPulsar = viewModel::crear
                )
            }

            // ---- Lista
            TituloSeccion(if (mostrarDocente) "Grupos de la escuela" else "Mis grupos")
            when {
                estado.cargando && estado.grupos.isEmpty() ->
                    Text("Cargando grupos...", style = MaterialTheme.typography.bodyLarge, color = EcoColores.TextoSuave)
                estado.errorCarga != null -> {
                    Aviso(TipoAviso.ERROR, "No se pudieron cargar", estado.errorCarga!!)
                    BotonTexto("Reintentar", alPulsar = viewModel::cargar)
                }
                estado.grupos.isEmpty() ->
                    Text(
                        "Todavía no hay grupos. Crea el primero para obtener su código.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = EcoColores.TextoSuave
                    )
                else -> estado.grupos.forEach { grupo ->
                    TarjetaGrupo(
                        grupo = grupo,
                        mostrarDocente = mostrarDocente,
                        guardando = grupo.id in estado.cambiando,
                        alCambiarActivo = { viewModel.cambiarActivo(grupo, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CodigoGrande(codigo: String) {
    Text(
        codigo.toCharArray().joinToString(" "),
        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace, letterSpacing = 2.sp),
        fontWeight = FontWeight.Bold,
        color = EcoColores.VerdeOscuro
    )
}

@Composable
private fun TarjetaGrupo(
    grupo: Grupo,
    mostrarDocente: Boolean,
    guardando: Boolean,
    alCambiarActivo: (Boolean) -> Unit
) {
    Tarjeta(relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(grupo.nombre, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                val detalle = buildString {
                    append(if (grupo.alumnos == 1) "1 alumno" else "${grupo.alumnos} alumnos")
                    if (mostrarDocente && grupo.docente != null) append(" · ${grupo.docente}")
                }
                Text(detalle, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
            }
            Spacer(Modifier.width(8.dp))
            if (grupo.activo) {
                Etiqueta("Abierto", EcoColores.VerdeClaro, EcoColores.Verde)
            } else {
                Etiqueta("Cerrado", EcoColores.GrisClaro, EcoColores.GrisOscuro)
            }
        }
        Spacer(Modifier.height(10.dp))
        CodigoGrande(grupo.codigo)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (grupo.activo) "Acepta registros nuevos" else "No acepta registros nuevos",
                style = MaterialTheme.typography.bodyMedium,
                color = EcoColores.TextoSuave,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = grupo.activo,
                onCheckedChange = alCambiarActivo,
                enabled = !guardando,
                colors = SwitchDefaults.colors(checkedTrackColor = EcoColores.Verde)
            )
        }
    }
}
