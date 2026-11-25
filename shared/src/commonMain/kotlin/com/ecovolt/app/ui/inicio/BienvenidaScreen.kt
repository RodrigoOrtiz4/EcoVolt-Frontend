package com.ecovolt.app.ui.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.adaptativo.LocalAnchoContenido
import com.ecovolt.app.ui.components.DecoracionVerde
import com.ecovolt.app.ui.components.DegradadoVerde
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.PanelMarca
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TextoPresentacion
import com.ecovolt.app.ui.components.aparecer
import com.ecovolt.app.ui.theme.EcoColores

// Primera pantalla sin sesión: se elige si entra el personal de la escuela o un alumno.
// Los adultos usan la cuenta que les dio la dirección; los alumnos pueden crear la suya.
// En celular el encabezado verde va arriba; en pantallas anchas queda como panel a la izquierda.
@Composable
fun BienvenidaScreen(alEntrarPersonal: () -> Unit, alEntrarAlumno: () -> Unit) {
    if (LocalAnchoContenido.current >= 840.dp) {
        Row(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            PanelMarca(Modifier.weight(1f).fillMaxHeight())
            // Opciones centradas a lo alto; si la ventana es muy baja, se puede desplazar
            BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                val alto = maxHeight
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = alto),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(Modifier.widthIn(max = 460.dp).padding(horizontal = 40.dp, vertical = 40.dp)) {
                        OpcionesDeEntrada(alEntrarPersonal, alEntrarAlumno)
                    }
                }
            }
        }
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(EcoColores.Fondo)
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(DegradadoVerde)
        ) {
            DecoracionVerde(tamanoSol = 84)
            Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 36.dp)) {
                TextoPresentacion(grande = false)
            }
        }

        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 28.dp)) {
            OpcionesDeEntrada(alEntrarPersonal, alEntrarAlumno)
        }
    }
}

@Composable
private fun ColumnScope.OpcionesDeEntrada(alEntrarPersonal: () -> Unit, alEntrarAlumno: () -> Unit) {
    Text("¿Cómo quieres entrar?", style = MaterialTheme.typography.headlineSmall, color = EcoColores.Texto, modifier = Modifier.aparecer(2))
    Spacer(Modifier.height(16.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Tarjeta(modifier = Modifier.aparecer(3), relleno = 12.dp) {
            FilaInfo(
                icono = EcoIconos.School,
                fondoIcono = EcoColores.VerdeClaro,
                tinteIcono = EcoColores.Verde,
                titulo = "Personal de la escuela",
                subtitulo = "Responsable de lecturas, director o docente",
                alPulsar = alEntrarPersonal,
                alFinal = { Icon(EcoIconos.ChevronRight, null, tint = EcoColores.TextoSuave) }
            )
        }
        Tarjeta(modifier = Modifier.aparecer(4), relleno = 12.dp) {
            FilaInfo(
                icono = EcoIconos.GraduationCap,
                fondoIcono = EcoColores.AzulClaro,
                tinteIcono = EcoColores.Azul,
                titulo = "Soy alumno",
                subtitulo = "Inicia sesión o crea tu cuenta",
                alPulsar = alEntrarAlumno,
                alFinal = { Icon(EcoIconos.ChevronRight, null, tint = EcoColores.TextoSuave) }
            )
        }
    }
    Spacer(Modifier.height(24.dp))
    Text(
        "Las cuentas de responsable, director y docente las crea la dirección de la escuela.",
        style = MaterialTheme.typography.bodySmall,
        color = EcoColores.TextoSuave
    )
}
