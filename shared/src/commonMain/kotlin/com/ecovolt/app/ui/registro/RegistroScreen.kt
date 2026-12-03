package com.ecovolt.app.ui.registro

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonGoogle
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.LogoGoogle
import com.ecovolt.app.ui.components.SeparadorO
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.perfil.Requisito
import com.ecovolt.app.ui.theme.EcoColores
import com.ecovolt.app.ui.theme.LocalReducirAnimaciones

// Registro de alumnos (POST /cuentas/alumnos, o /cuentas/google/alumnos con Google). Toda cuenta
// nueva es de ALUMNO y necesita el código de su grupo, que da el docente. Con Google no se escribe
// correo ni contraseña. El personal solicita su cuenta en la web con la clave de la institución.
@Composable
fun RegistroScreen(
    viewModel: RegistroViewModel,
    alVolverALogin: () -> Unit,
    alRegistrar: (Usuario) -> Unit,
    alCreadaSinSesion: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val registrar = { viewModel.registrar(alRegistrar, alCreadaSinSesion) }
    val desplazamiento = rememberScrollState()
    val reducirAnimaciones = LocalReducirAnimaciones.current

    // Si la API rechaza algo de la parte de arriba (código, nombre, correo...), se sube para que se vea
    val errorArriba = estado.errorGeneral != null || estado.errorCodigo != null || estado.errorNombre != null ||
        estado.errorApellido != null || estado.errorTelefono != null || estado.errorCorreo != null
    LaunchedEffect(errorArriba) {
        if (errorArriba) {
            if (reducirAnimaciones) desplazamiento.scrollTo(0) else desplazamiento.animateScrollTo(0)
        }
    }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Crear cuenta", subtitulo = "Cuenta de alumno", alVolver = alVolverALogin)

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(desplazamiento)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Text("Únete a EcoVolt", style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
            Spacer(Modifier.height(6.dp))
            Text(
                "Aprende a ahorrar energía, cumple retos y reporta desperdicios en tu escuela.",
                style = MaterialTheme.typography.bodyLarge,
                color = EcoColores.TextoSuave
            )

            estado.errorGeneral?.let {
                Spacer(Modifier.height(18.dp))
                Aviso(TipoAviso.ERROR, "No pudimos crear tu cuenta", it)
            }

            Spacer(Modifier.height(18.dp))
            Aviso(
                TipoAviso.INFO,
                "Necesitas el código de tu grupo",
                "Son 6 letras o números, por ejemplo K7M2QP. Pídeselo a tu docente."
            )

            val google = estado.google
            if (estado.clienteGoogle != null && google == null) {
                Spacer(Modifier.height(18.dp))
                BotonGoogle(
                    alPulsar = { viewModel.elegirGoogle(alRegistrar) },
                    texto = "Registrarme con Google",
                    cargando = estado.cargandoGoogle,
                    habilitado = !estado.ocupado
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Entrarás con tu cuenta de Google, sin crear una contraseña.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EcoColores.TextoSuave
                )
                SeparadorO(Modifier.padding(vertical = 6.dp))
            }
            if (google != null) {
                Spacer(Modifier.height(18.dp))
                Tarjeta(relleno = 14.dp) {
                    FilaInfo(
                        icono = LogoGoogle,
                        fondoIcono = EcoColores.Superficie,
                        tinteIcono = Color.Unspecified,
                        titulo = "Con tu cuenta de Google",
                        subtitulo = google.correo.ifBlank { "Cuenta elegida" }
                    )
                }
                BotonTexto("Usar correo y contraseña", alPulsar = viewModel::quitarGoogle, habilitado = !estado.ocupado, color = EcoColores.Verde)
            }

            Spacer(Modifier.height(22.dp))
            CampoTexto(
                valor = estado.codigoGrupo,
                alCambiar = viewModel::alCambiarCodigo,
                etiqueta = "Código de grupo",
                placeholder = "Ej. K7M2QP",
                icono = EcoIconos.Hash,
                error = estado.errorCodigo,
                capitalizacion = KeyboardCapitalization.Characters,
                teclado = KeyboardType.Ascii,
                habilitado = !estado.ocupado
            )
            Spacer(Modifier.height(18.dp))
            CampoTexto(
                valor = estado.nombre,
                alCambiar = viewModel::alCambiarNombre,
                etiqueta = "Nombre",
                placeholder = "Ej. Ana",
                icono = EcoIconos.User,
                error = estado.errorNombre,
                ayuda = if (google?.nombreDeGoogle == true) "Se toma de tu cuenta de Google." else null,
                capitalizacion = KeyboardCapitalization.Words,
                habilitado = !estado.ocupado,
                soloLectura = google?.nombreDeGoogle == true
            )
            Spacer(Modifier.height(18.dp))
            CampoTexto(
                valor = estado.apellido,
                alCambiar = viewModel::alCambiarApellido,
                etiqueta = "Apellido",
                icono = EcoIconos.User,
                placeholder = "Ej. López",
                error = estado.errorApellido,
                ayuda = if (google?.nombreDeGoogle == true) "Se toma de tu cuenta de Google." else null,
                capitalizacion = KeyboardCapitalization.Words,
                habilitado = !estado.ocupado,
                soloLectura = google?.nombreDeGoogle == true
            )
            Spacer(Modifier.height(18.dp))
            CampoTexto(
                valor = estado.telefono,
                alCambiar = viewModel::alCambiarTelefono,
                etiqueta = "Teléfono",
                icono = EcoIconos.Smartphone,
                placeholder = "10 dígitos",
                error = estado.errorTelefono,
                teclado = KeyboardType.Phone,
                habilitado = !estado.ocupado
            )
            if (google == null) {
                Spacer(Modifier.height(18.dp))
                CampoTexto(
                    valor = estado.correo,
                    alCambiar = viewModel::alCambiarCorreo,
                    etiqueta = "Correo",
                    placeholder = "nombre@escuela.edu.mx",
                    icono = EcoIconos.UserPlus,
                    error = estado.errorCorreo,
                    ayuda = "Con él vas a iniciar sesión.",
                    teclado = KeyboardType.Email,
                    habilitado = !estado.ocupado
                )
                Spacer(Modifier.height(18.dp))
                CampoTexto(
                    valor = estado.contrasena,
                    alCambiar = viewModel::alCambiarContrasena,
                    etiqueta = "Contraseña",
                    placeholder = "Mínimo 8 caracteres",
                    icono = EcoIconos.Lock,
                    error = estado.errorContrasena,
                    esContrasena = true,
                    mostrarContrasena = estado.mostrarContrasena,
                    alAlternarContrasena = viewModel::alternarContrasena,
                    teclado = KeyboardType.Password,
                    habilitado = !estado.ocupado
                )
                Spacer(Modifier.height(18.dp))
                CampoTexto(
                    valor = estado.confirmacion,
                    alCambiar = viewModel::alCambiarConfirmacion,
                    etiqueta = "Confirmar contraseña",
                    placeholder = "Repite tu contraseña",
                    icono = EcoIconos.Lock,
                    error = estado.errorConfirmacion,
                    esContrasena = true,
                    mostrarContrasena = estado.mostrarContrasena,
                    alAlternarContrasena = viewModel::alternarContrasena,
                    teclado = KeyboardType.Password,
                    accionIme = ImeAction.Done,
                    alAccionIme = registrar,
                    habilitado = !estado.ocupado
                )
                Spacer(Modifier.height(14.dp))
                RequisitosContrasena(estado.tieneLongitud, estado.tieneMayusculaYNumero, estado.tieneEspecial)

            }
            Spacer(Modifier.height(26.dp))
            BotonPrincipal(
                texto = "Crear cuenta",
                icono = EcoIconos.UserPlus,
                cargando = estado.cargando,
                habilitado = !estado.cargandoGoogle,
                alPulsar = registrar
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("¿Ya tienes cuenta?", style = MaterialTheme.typography.bodyLarge, color = EcoColores.TextoSuave)
                TextButton(onClick = alVolverALogin, enabled = !estado.ocupado) {
                    Text("Inicia sesión", style = MaterialTheme.typography.titleMedium, color = EcoColores.Verde)
                }
            }
        }
    }
}

// Requisitos de la contraseña que se van palomeando mientras se escribe (reglas de la API)
@Composable
fun RequisitosContrasena(largo: Boolean, mayusculaYNumero: Boolean, especial: Boolean) {
    val todoBien = largo && mayusculaYNumero && especial
    Tarjeta(
        fondo = if (todoBien) EcoColores.VerdeClaro else EcoColores.Superficie,
        borde = if (todoBien) EcoColores.VerdeBorde else EcoColores.Borde,
        relleno = 16.dp
    ) {
        Requisito("8 caracteres o más", largo)
        Spacer(Modifier.height(10.dp))
        Requisito("Incluye una mayúscula y un número", mayusculaYNumero)
        Spacer(Modifier.height(10.dp))
        Requisito("Incluye un carácter especial (! @ # \$ % ...)", especial)
    }
}
