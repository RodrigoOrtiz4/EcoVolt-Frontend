package com.ecovolt.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.theme.EcoColores

private val FormaCampo = RoundedCornerShape(16.dp)

// Campo de solo elegir (como un combo): muestra la opción elegida y, al tocarlo, abre la lista.
// Se usa cuando el valor debe ser uno de una lista fija, por ejemplo la pregunta de seguridad.
@Composable
fun CampoSeleccion(
    valor: String?,
    opciones: List<String>,
    alElegir: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    placeholder: String = "Elige una opción",
    icono: ImageVector? = null,
    error: String? = null,
    ayuda: String? = null,
    habilitado: Boolean = true
) {
    var abierto by remember { mutableStateOf(false) }

    Column(modifier.fillMaxWidth()) {
        Text(etiqueta, style = MaterialTheme.typography.titleSmall, color = EcoColores.Texto)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(FormaCampo)
                .background(if (habilitado) EcoColores.Superficie else EcoColores.GrisClaro)
                .border(1.dp, if (error != null) EcoColores.Rojo else EcoColores.Borde, FormaCampo)
                .cursorMano()
                .clickable(enabled = habilitado) { abierto = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icono != null) {
                Icon(icono, contentDescription = null, tint = EcoColores.TextoSuave, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
            }
            Text(
                valor ?: placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = if (valor != null) EcoColores.Texto else EcoColores.TextoSuave,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(EcoIconos.ChevronRight, contentDescription = "Elegir", tint = EcoColores.TextoSuave, modifier = Modifier.size(20.dp))
        }
        if (error != null) {
            Spacer(Modifier.height(6.dp))
            Text(error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = EcoColores.Rojo)
        } else if (ayuda != null) {
            Spacer(Modifier.height(6.dp))
            Text(ayuda, style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave)
        }
    }

    if (abierto) {
        AlertDialog(
            onDismissRequest = { abierto = false },
            confirmButton = {
                TextButton(onClick = { abierto = false }) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.Verde)
                }
            },
            title = { Text(etiqueta, style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    opciones.forEach { opcion ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .cursorMano()
                                .clickable {
                                    alElegir(opcion)
                                    abierto = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = opcion == valor,
                                onClick = {
                                    alElegir(opcion)
                                    abierto = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = EcoColores.Verde)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(opcion, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
                        }
                    }
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}
