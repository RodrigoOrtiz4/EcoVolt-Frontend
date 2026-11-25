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
import com.ecovolt.app.ui.adaptativo.margenLateral
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.perfil.Requisito
import com.ecovolt.app.ui.theme.EcoColores

// "¿Olvidaste tu contraseña?" del acceso de alumnos: se recupera con la pregunta de seguridad
// que el alumno eligió al registrarse. Al terminar se va a "¡Contraseña actualizada!".
@Composable
fun RecuperarContrasenaScreen(
    viewModel: RecuperarContrasenaViewModel,
    alVolver: () -> Unit,
    alRecuperada: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val pregunta = estado.pregunta

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Recuperar contraseña",
            subtitulo = if (pregunta == null) "Paso 1 de 2" else "Paso 2 de 2",
            alVolver = alVolver
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = margenLateral(), vertical = 24.dp)
        ) {
            estado.errorGeneral?.let {
                Aviso(TipoAviso.ERROR, "No se pudo continuar", it)
                Spacer(Modifier.height(18.dp))
            }

            if (pregunta == null) {
                // ---- Paso 1: usuario
                Text("¿Cuál es tu usuario?", style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Te mostraremos la pregunta de seguridad que elegiste al crear tu cuenta.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = EcoColores.TextoSuave
                )
                Spacer(Modifier.height(22.dp))
                CampoTexto(
                    valor = estado.usuario,
                    alCambiar = viewModel::alCambiarUsuario,
                    etiqueta = "Usuario",
                    placeholder = "Ej. ana.lopez",
                    icono = EcoIconos.User,
                    error = estado.errorUsuario,
                    accionIme = ImeAction.Go,
                    alAccionIme = viewModel::buscarPregunta,
                    habilitado = !estado.cargando
                )
                Spacer(Modifier.height(26.dp))
                BotonPrincipal(
                    texto = "Continuar",
                    icono = EcoIconos.ChevronRight,
                    cargando = estado.cargando,
                    alPulsar = viewModel::buscarPregunta
                )
            } else {
                // ---- Paso 2: respuesta y contraseña nueva
                Text("Responde tu pregunta", style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Usuario: ${estado.usuario.trim()}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = EcoColores.TextoSuave
                )
                Spacer(Modifier.height(18.dp))
                Tarjeta(fondo = EcoColores.AzulClaro, borde = EcoColores.AzulBorde, relleno = 16.dp) {
                    Text("Tu pregunta de seguridad", style = MaterialTheme.typography.labelMedium, color = EcoColores.Azul)
                    Spacer(Modifier.height(4.dp))
                    Text(pregunta, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                }
                Spacer(Modifier.height(18.dp))
                CampoTexto(
                    valor = estado.respuesta,
                    alCambiar = viewModel::alCambiarRespuesta,
                    etiqueta = "Respuesta",
                    placeholder = "Tu respuesta",
                    icono = EcoIconos.ShieldCheck,
                    error = estado.errorRespuesta,
                    ayuda = "No importan mayúsculas ni acentos.",
                    habilitado = !estado.cargando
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
                    alAccionIme = { viewModel.recuperar(alRecuperada) },
                    habilitado = !estado.cargando
                )
                Spacer(Modifier.height(18.dp))
                val todoBien = estado.tieneLongitud && estado.tieneMayusculaYNumero
                Tarjeta(
                    fondo = if (todoBien) EcoColores.VerdeClaro else EcoColores.Superficie,
                    borde = if (todoBien) EcoColores.VerdeBorde else EcoColores.Borde,
                    relleno = 16.dp
                ) {
                    Requisito("8 caracteres o más", estado.tieneLongitud)
                    Spacer(Modifier.height(10.dp))
                    Requisito("Incluye una mayúscula y un número", estado.tieneMayusculaYNumero)
                }
                Spacer(Modifier.height(26.dp))
                BotonPrincipal(
                    texto = "Guardar nueva contraseña",
                    icono = EcoIconos.KeyRound,
                    cargando = estado.cargando,
                    alPulsar = { viewModel.recuperar(alRecuperada) }
                )
                Spacer(Modifier.height(8.dp))
                BotonTexto("Usar otro usuario", alPulsar = viewModel::cambiarUsuario, habilitado = !estado.cargando)
            }

            Spacer(Modifier.height(18.dp))
            Aviso(
                TipoAviso.INFO,
                "¿No recuerdas la respuesta?",
                "Pide a tu docente o a la dirección que te ayuden a recuperar tu cuenta."
            )
        }
    }
}
