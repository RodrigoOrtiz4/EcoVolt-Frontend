package com.ecovolt.app.ui.consejos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Recomendacion
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.ColoresChip
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.theme.EcoColores

// Recomendaciones de ahorro para la escuela y el hogar (RF-027). Para todos los roles.
// Puede abrirse como pestaña (sin botón de volver) o desde otra pantalla (con `alVolver`).
@Composable
fun ConsejosScreen(viewModel: ConsejosViewModel, alVolver: (() -> Unit)? = null) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Consejos de ahorro",
            subtitulo = "Pequeños hábitos, gran diferencia",
            alVolver = alVolver,
            accion = if (estado.cargando) {
                { CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp)) }
            } else {
                null
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f).then(if (alVolver != null) Modifier.navigationBarsPadding() else Modifier),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChipOpcion(
                        texto = "Escuela",
                        seleccionado = estado.tipo == "escuela",
                        alPulsar = { viewModel.elegirTipo("escuela") },
                        colores = ColoresChip.Verde,
                        icono = EcoIconos.School
                    )
                    ChipOpcion(
                        texto = "Hogar",
                        seleccionado = estado.tipo == "hogar",
                        alPulsar = { viewModel.elegirTipo("hogar") },
                        colores = ColoresChip.Azul,
                        icono = EcoIconos.House
                    )
                }
            }
            estado.mensaje?.let { mensaje -> item { Aviso(TipoAviso.INFO, null, mensaje) } }
            if (estado.visibles.isEmpty() && !estado.cargando && estado.mensaje == null) {
                item { Aviso(TipoAviso.INFO, "Sin consejos", "Todavía no hay consejos para este lugar.") }
            }
            items(estado.visibles, key = { it.tipo + it.titulo }) { TarjetaConsejo(it) }
        }
    }
}

@Composable
private fun TarjetaConsejo(consejo: Recomendacion) {
    val escuela = consejo.tipo == "escuela"
    Tarjeta(relleno = 16.dp) {
        Row(verticalAlignment = Alignment.Top) {
            IconoEnCaja(
                EcoIconos.Lightbulb,
                if (escuela) EcoColores.VerdeClaro else EcoColores.AzulClaro,
                if (escuela) EcoColores.Verde else EcoColores.Azul,
                tamano = 52.dp, tamanoIcono = 26.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(consejo.titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(4.dp))
                Text(consejo.texto, style = MaterialTheme.typography.bodyLarge, color = EcoColores.TextoSuave)
            }
        }
    }
}
