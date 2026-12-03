package com.ecovolt.app.ui.inicio

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.HojaMeciendose
import com.ecovolt.app.ui.components.SolGirando
import com.ecovolt.app.ui.components.aparecer
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.theme.EcoColores

// Primera pantalla sin sesión. Todos entran por el mismo login (con correo);
// los alumnos también pueden crear su cuenta con el código de su grupo.
@Composable
fun BienvenidaScreen(alIniciarSesion: () -> Unit, alCrearCuenta: () -> Unit, alAccesibilidad: () -> Unit = {}) {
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
                .background(EcoColores.Marca)
        ) {
            SolGirando(
                color = EcoColores.Amarillo,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(end = 20.dp, top = 8.dp).size(84.dp)
            )
            HojaMeciendose(
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 18.dp).size(96.dp)
            )
            Column(Modifier.statusBarsPadding().padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 36.dp)) {
                Row(Modifier.aparecer(0), verticalAlignment = Alignment.CenterVertically) {
                    LogoEcoVolt(tamano = 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("EcoVolt", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                }
                Spacer(Modifier.height(36.dp))
                Text(
                    "Ahorrar energía empieza en tu escuela",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    modifier = Modifier.aparecer(1)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Registra el consumo del medidor, reporta desperdicios y aprende a cuidar la energía.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.aparecer(2)
                )
            }
        }

        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 28.dp)) {
            BotonPrincipal(texto = "Iniciar sesión", icono = EcoIconos.LogIn, alPulsar = alIniciarSesion, modifier = Modifier.aparecer(3))
            Spacer(Modifier.height(12.dp))
            Tarjeta(modifier = Modifier.aparecer(4), relleno = 12.dp) {
                FilaInfo(
                    icono = EcoIconos.GraduationCap,
                    fondoIcono = EcoColores.AzulClaro,
                    tinteIcono = EcoColores.Azul,
                    titulo = "Soy alumno y no tengo cuenta",
                    subtitulo = "Créala con el código de tu grupo",
                    alPulsar = alCrearCuenta,
                    alFinal = { Icon(EcoIconos.ChevronRight, null, tint = EcoColores.TextoSuave) }
                )
                Separador(Modifier.padding(vertical = 2.dp))
                FilaInfo(
                    icono = EcoIconos.Accesibilidad,
                    fondoIcono = EcoColores.VerdeClaro,
                    tinteIcono = EcoColores.Verde,
                    titulo = "Accesibilidad",
                    subtitulo = "Tamaño de letra, modo oscuro y contraste",
                    alPulsar = alAccesibilidad,
                    alFinal = { Icon(EcoIconos.ChevronRight, null, tint = EcoColores.TextoSuave) }
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "El personal de la escuela solicita su cuenta en la página web de EcoVolt con la clave de la institución.",
                style = MaterialTheme.typography.bodySmall,
                color = EcoColores.TextoSuave
            )
        }
    }
}
