package com.ecovolt.app.ui.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.PreferenciasAccesibilidad
import com.ecovolt.app.model.TamanoLetra
import com.ecovolt.app.model.Tema
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.theme.EcoColores

// Ajustes de accesibilidad (RNF-U-003), como el panel de la web. Se aplican al momento
// y se guardan en el teléfono. Se abre desde Perfil y desde la bienvenida (sin sesión).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccesibilidadScreen(
    preferencias: PreferenciasAccesibilidad,
    alCambiar: (PreferenciasAccesibilidad) -> Unit,
    alVolver: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Accesibilidad", subtitulo = "Se guarda en este teléfono", alVolver = alVolver)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TituloSeccion("Tamaño de letra")
            Tarjeta {
                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TamanoLetra.entries.forEach { letra ->
                        ChipOpcion(
                            texto = letra.etiqueta,
                            seleccionado = preferencias.letra == letra,
                            alPulsar = { alCambiar(preferencias.copy(letra = letra)) },
                            modifier = Modifier.semantics {
                                contentDescription = "Letra ${letra.descripcion.lowercase()}"
                                selected = preferencias.letra == letra
                            }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Así se verá el texto de la app. Se suma al tamaño que tengas en el teléfono.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EcoColores.TextoSuave
                )
            }

            TituloSeccion("Tema")
            Tarjeta {
                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Tema.entries.forEach { tema ->
                        ChipOpcion(
                            texto = tema.etiqueta,
                            seleccionado = preferencias.tema == tema,
                            alPulsar = { alCambiar(preferencias.copy(tema = tema)) },
                            icono = when (tema) {
                                Tema.SISTEMA -> EcoIconos.Smartphone
                                Tema.CLARO -> EcoIconos.Sun
                                Tema.OSCURO -> EcoIconos.Moon
                            },
                            modifier = Modifier.semantics { selected = preferencias.tema == tema }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "\"Como el teléfono\" sigue el modo oscuro de Android.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EcoColores.TextoSuave
                )
            }

            TituloSeccion("Visión y movimiento")
            Tarjeta(relleno = 12.dp) {
                FilaConInterruptor(
                    titulo = "Alto contraste",
                    subtitulo = "Textos, bordes y colores más marcados",
                    activo = preferencias.altoContraste,
                    alCambiar = { alCambiar(preferencias.copy(altoContraste = it)) }
                )
                Separador(Modifier.padding(vertical = 2.dp))
                FilaConInterruptor(
                    titulo = "Reducir animaciones",
                    subtitulo = "El sol, la hoja y los cambios de pantalla se quedan quietos",
                    activo = preferencias.reducirAnimaciones,
                    alCambiar = { alCambiar(preferencias.copy(reducirAnimaciones = it)) }
                )
            }
        }
    }
}

// Toda la fila cambia el interruptor (más fácil de tocar y TalkBack la lee como un interruptor)
@Composable
private fun FilaConInterruptor(titulo: String, subtitulo: String, activo: Boolean, alCambiar: (Boolean) -> Unit) {
    FilaInfo(
        icono = if (titulo == "Alto contraste") EcoIconos.Eye else EcoIconos.Sparkles,
        fondoIcono = EcoColores.VerdeClaro,
        tinteIcono = EcoColores.Verde,
        titulo = titulo,
        subtitulo = subtitulo,
        modifier = Modifier.toggleable(value = activo, role = Role.Switch, onValueChange = alCambiar),
        alFinal = {
            Switch(
                checked = activo,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EcoColores.SobreColor,
                    checkedTrackColor = EcoColores.Verde,
                    uncheckedThumbColor = EcoColores.Gris,
                    uncheckedTrackColor = EcoColores.GrisClaro,
                    uncheckedBorderColor = EcoColores.Borde
                )
            )
        }
    )
}
