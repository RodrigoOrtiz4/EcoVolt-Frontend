package com.ecovolt.app.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.registro.RequisitosContrasena
import com.ecovolt.app.ui.theme.EcoColores

// "¿Olvidaste tu contraseña?": correo → código por correo → contraseña nueva.
// Al terminar se va a "¡Contraseña actualizada!" y se entra con la contraseña nueva.
@Composable
fun RecuperarContrasenaScreen(
    viewModel: RecuperarContrasenaViewModel,
    alVolver: () -> Unit,
    alRecuperada: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val restablecer = { viewModel.restablecer(alRecuperada) }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Recuperar contraseña",
            subtitulo = "Paso ${estado.paso.numero} de 3",
            alVolver = alVolver
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            estado.errorGeneral?.let {
                Aviso(TipoAviso.ERROR, "No se pudo continuar", it)
                Spacer(Modifier.height(18.dp))
            }
            estado.aviso?.let {
                Aviso(TipoAviso.INFO, null, it)
                Spacer(Modifier.height(18.dp))
            }

            when (estado.paso) {
                PasoRecuperacion.CORREO -> {
                    Text("¿Cuál es tu correo?", style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Te enviaremos un código para crear una contraseña nueva.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = EcoColores.TextoSuave
                    )
                    Spacer(Modifier.height(22.dp))
                    CampoTexto(
                        valor = estado.correo,
                        alCambiar = viewModel::alCambiarCorreo,
                        etiqueta = "Correo",
                        placeholder = "nombre@escuela.edu.mx",
                        icono = EcoIconos.User,
                        error = estado.errorCorreo,
                        teclado = KeyboardType.Email,
                        accionIme = ImeAction.Go,
                        alAccionIme = viewModel::enviarCodigo,
                        habilitado = !estado.cargando
                    )
                    Spacer(Modifier.height(26.dp))
                    BotonPrincipal(
                        texto = "Enviarme el código",
                        icono = EcoIconos.ChevronRight,
                        cargando = estado.cargando,
                        alPulsar = viewModel::enviarCodigo
                    )
                }

                PasoRecuperacion.CODIGO -> {
                    Text("Revisa tu correo", style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Si ${estado.correo.trim()} tiene una cuenta, le enviamos un código de 6 dígitos. Vence en 15 minutos; si no lo ves, revisa la carpeta de spam.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = EcoColores.TextoSuave
                    )
                    Spacer(Modifier.height(22.dp))
                    CampoTexto(
                        valor = estado.codigo,
                        alCambiar = viewModel::alCambiarCodigo,
                        etiqueta = "Código",
                        placeholder = "000000",
                        icono = EcoIconos.KeyRound,
                        error = estado.errorCodigo,
                        teclado = KeyboardType.NumberPassword,
                        accionIme = ImeAction.Go,
                        alAccionIme = viewModel::validarCodigo,
                        habilitado = !estado.cargando
                    )
                    Spacer(Modifier.height(26.dp))
                    BotonPrincipal(
                        texto = "Continuar",
                        icono = EcoIconos.ChevronRight,
                        cargando = estado.cargando,
                        alPulsar = viewModel::validarCodigo
                    )
                    Spacer(Modifier.height(8.dp))
                    BotonTexto("Enviar otro código", alPulsar = viewModel::reenviarCodigo, habilitado = !estado.cargando, color = EcoColores.Verde)
                    BotonTexto("Usar otro correo", alPulsar = viewModel::cambiarCorreo, habilitado = !estado.cargando)
                }

                PasoRecuperacion.NUEVA -> {
                    Text("Crea tu nueva contraseña", style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tienes 15 minutos para terminar. Al guardarla se cerrará tu sesión en todos tus dispositivos.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = EcoColores.TextoSuave
                    )
                    Spacer(Modifier.height(18.dp))
                    CampoTexto(
                        valor = estado.nueva,
                        alCambiar = viewModel::alCambiarNueva,
                        etiqueta = "Nueva contraseña",
                        icono = EcoIconos.Lock,
                        error = estado.errorNueva,
                        esContrasena = true,
                        mostrarContrasena = estado.mostrarContrasena,
                        alAlternarContrasena = viewModel::alternarContrasena,
                        teclado = KeyboardType.Password,
                        habilitado = !estado.cargando
                    )
                    Spacer(Modifier.height(18.dp))
                    CampoTexto(
                        valor = estado.confirmacion,
                        alCambiar = viewModel::alCambiarConfirmacion,
                        etiqueta = "Confirmar contraseña",
                        icono = EcoIconos.Lock,
                        error = estado.errorConfirmacion,
                        esContrasena = true,
                        mostrarContrasena = estado.mostrarContrasena,
                        alAlternarContrasena = viewModel::alternarContrasena,
                        teclado = KeyboardType.Password,
                        accionIme = ImeAction.Done,
                        alAccionIme = restablecer,
                        habilitado = !estado.cargando
                    )
                    Spacer(Modifier.height(18.dp))
                    RequisitosContrasena(estado.tieneLongitud, estado.tieneMayusculaYNumero, estado.tieneEspecial)
                    Spacer(Modifier.height(26.dp))
                    BotonPrincipal(
                        texto = "Guardar nueva contraseña",
                        icono = EcoIconos.KeyRound,
                        cargando = estado.cargando,
                        alPulsar = restablecer
                    )
                    if (estado.errorGeneral != null) {
                        Spacer(Modifier.height(8.dp))
                        BotonTexto("Empezar de nuevo", alPulsar = viewModel::cambiarCorreo, habilitado = !estado.cargando)
                    }
                }
            }

        }
    }
}
