package com.ecovolt.app.ui.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.theme.EcoColores

@Composable
fun EditarPerfilScreen(
    viewModel: EditarPerfilViewModel,
    usuario: Usuario,
    alVolver: () -> Unit,
    alGuardado: (Usuario, String) -> Unit,
    alSesionVencida: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val guardar = { viewModel.guardar(alGuardado, alSesionVencida) }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Mis datos", subtitulo = usuario.correo, alVolver = alVolver)
        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            estado.mensaje?.let { Aviso(TipoAviso.ERROR, "No se guardaron tus datos", it) }
            CampoTexto(
                valor = estado.nombre,
                alCambiar = viewModel::alCambiarNombre,
                etiqueta = "Nombre",
                icono = EcoIconos.User,
                error = estado.errorNombre,
                ayuda = if (estado.nombreDeGoogle) "Se toma de tu cuenta de Google." else null,
                capitalizacion = KeyboardCapitalization.Words,
                habilitado = !estado.guardando,
                soloLectura = estado.nombreDeGoogle
            )
            CampoTexto(
                valor = estado.apellido,
                alCambiar = viewModel::alCambiarApellido,
                etiqueta = "Apellido",
                icono = EcoIconos.User,
                error = estado.errorApellido,
                ayuda = if (estado.nombreDeGoogle) "Se toma de tu cuenta de Google." else null,
                capitalizacion = KeyboardCapitalization.Words,
                habilitado = !estado.guardando,
                soloLectura = estado.nombreDeGoogle
            )
            CampoTexto(
                valor = estado.telefono,
                alCambiar = viewModel::alCambiarTelefono,
                etiqueta = "Teléfono",
                icono = EcoIconos.Smartphone,
                placeholder = "10 dígitos",
                error = estado.errorTelefono,
                teclado = KeyboardType.Phone,
                accionIme = ImeAction.Done,
                alAccionIme = guardar,
                habilitado = !estado.guardando
            )
            BotonPrincipal(texto = "Guardar cambios", icono = EcoIconos.Check, cargando = estado.guardando, alPulsar = guardar)
            BotonTexto("Volver", alPulsar = alVolver, habilitado = !estado.guardando)
        }
    }
}
