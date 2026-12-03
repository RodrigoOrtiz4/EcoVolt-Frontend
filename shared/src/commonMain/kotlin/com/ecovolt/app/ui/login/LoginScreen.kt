package com.ecovolt.app.ui.login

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonGoogle
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.SeparadorO
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.inicio.LogoEcoVolt
import com.ecovolt.app.ui.theme.EcoColores


// Inicio de sesión único, con correo, para todos los roles. El rol lo decide la API
// y la app muestra el menú que le toca. Los alumnos pueden crear su cuenta con el código de su grupo.
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    aviso: String?,
    alVolver: (() -> Unit)?,
    alIrARegistro: () -> Unit,
    alRecuperar: () -> Unit,
    alEntrar: (Usuario) -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val entrar = { viewModel.iniciarSesion(alEntrar) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoColores.Fondo)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoEcoVolt(tamano = 44.dp)
            Spacer(Modifier.width(10.dp))
            Text("EcoVolt", style = MaterialTheme.typography.headlineMedium, color = EcoColores.Texto)
        }

        Spacer(Modifier.height(28.dp))
        Text("Inicia sesión", style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
        Spacer(Modifier.height(6.dp))
        Text(
            "Ingresa con el correo y la contraseña de tu cuenta de EcoVolt.",
            style = MaterialTheme.typography.bodyLarge,
            color = EcoColores.TextoSuave
        )

        if (aviso != null && estado.errorGeneral == null) {
            Spacer(Modifier.height(18.dp))
            Aviso(TipoAviso.INFO, "Vuelve a iniciar sesión", aviso)
        }
        estado.errorGeneral?.let { error ->
            Spacer(Modifier.height(18.dp))
            Aviso(TipoAviso.ERROR, error.titulo, error.texto)
        }

        Spacer(Modifier.height(22.dp))
        CampoTexto(
            valor = estado.correo,
            alCambiar = viewModel::alCambiarCorreo,
            etiqueta = "Correo",
            placeholder = "nombre@escuela.edu.mx",
            icono = EcoIconos.User,
            error = estado.errorCorreo,
            teclado = KeyboardType.Email,
            habilitado = !estado.ocupado
        )
        Spacer(Modifier.height(18.dp))
        CampoTexto(
            valor = estado.contrasena,
            alCambiar = viewModel::alCambiarContrasena,
            etiqueta = "Contraseña",
            placeholder = "Tu contraseña",
            icono = EcoIconos.Lock,
            error = estado.errorContrasena,
            esContrasena = true,
            mostrarContrasena = estado.mostrarContrasena,
            alAlternarContrasena = viewModel::alternarContrasena,
            teclado = KeyboardType.Password,
            accionIme = ImeAction.Done,
            alAccionIme = entrar,
            habilitado = !estado.ocupado
        )

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = alRecuperar, enabled = !estado.ocupado) {
                Text("¿Olvidaste tu contraseña?", style = MaterialTheme.typography.titleSmall, color = EcoColores.Verde)
            }
        }
        Spacer(Modifier.height(12.dp))
        BotonPrincipal(
            texto = "Iniciar sesión",
            icono = EcoIconos.LogIn,
            cargando = estado.cargando,
            alPulsar = entrar
        )
        if (estado.clienteGoogle != null) {
            SeparadorO(Modifier.padding(vertical = 14.dp))
            BotonGoogle(
                alPulsar = { viewModel.entrarConGoogle(alEntrar) },
                cargando = estado.cargandoGoogle,
                habilitado = !estado.cargando
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("¿Eres alumno y no tienes cuenta?", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
            TextButton(onClick = alIrARegistro, enabled = !estado.ocupado) {
                Text("Crear cuenta", style = MaterialTheme.typography.titleSmall, color = EcoColores.Verde)
            }
        }
        if (alVolver != null) {
            Spacer(Modifier.height(4.dp))
            BotonTexto("Volver", alPulsar = alVolver, habilitado = !estado.ocupado)
        }
    }
}
