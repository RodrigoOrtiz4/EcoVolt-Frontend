package com.ecovolt.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.theme.EcoColores

// Logo oficial de Google ("G" de cuatro colores), como piden sus lineamientos de marca.
// Se dibuja con Icon(tint = Color.Unspecified) o Image para conservar sus colores.
val LogoGoogle: ImageVector by lazy {
    val trazos = listOf(
        0xFFEA4335 to "M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z",
        0xFF4285F4 to "M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z",
        0xFFFBBC05 to "M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z",
        0xFF34A853 to "M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
    )
    ImageVector.Builder("LogoGoogle", 24.dp, 24.dp, 48f, 48f).apply {
        trazos.forEach { (color, d) ->
            addPath(PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color(color)))
        }
    }.build()
}

// "o" entre el inicio de sesión con contraseña y el de Google
@Composable
fun SeparadorO(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f), color = EcoColores.Borde)
        Text("o", modifier = Modifier.padding(horizontal = 14.dp), style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
        HorizontalDivider(Modifier.weight(1f), color = EcoColores.Borde)
    }
}

// "Continuar con Google": botón claro con el logo a color
@Composable
fun BotonGoogle(
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    texto: String = "Continuar con Google",
    cargando: Boolean = false,
    habilitado: Boolean = true
) {
    OutlinedButton(
        onClick = alPulsar,
        enabled = habilitado && !cargando,
        modifier = modifier.fillMaxWidth().height(58.dp),
        shape = FormaBoton,
        border = BorderStroke(1.5.dp, EcoColores.Borde),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = EcoColores.Superficie,
            contentColor = EcoColores.Texto,
            disabledContainerColor = EcoColores.Superficie,
            disabledContentColor = EcoColores.Gris
        )
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(22.dp), color = EcoColores.Verde, strokeWidth = 2.5.dp)
        } else {
            Image(LogoGoogle, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(texto, style = MaterialTheme.typography.titleLarge)
    }
}
