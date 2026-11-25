package com.ecovolt.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.ResultadoPregunta
import com.ecovolt.app.data.repository.ResultadoRecuperacion
import com.ecovolt.app.service.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Recuperar contraseña de un alumno en dos pasos:
//   1) escribe su usuario y la app trae su pregunta de seguridad;
//   2) responde la pregunta y crea una contraseña nueva.
data class RecuperarUiState(
    val usuario: String = "",
    val pregunta: String? = null,          // null = todavía en el paso 1
    val respuesta: String = "",
    val nueva: String = "",
    val confirmacion: String = "",
    val mostrarContrasena: Boolean = false,
    val errorUsuario: String? = null,
    val errorRespuesta: String? = null,
    val errorNueva: String? = null,
    val errorConfirmacion: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false
) {
    val tieneLongitud: Boolean get() = nueva.length >= 8
    val tieneMayusculaYNumero: Boolean get() = nueva.any { it.isUpperCase() } && nueva.any { it.isDigit() }
}

class RecuperarContrasenaViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun alCambiarUsuario(valor: String) {
        if (valor.length > 20) return
        _estado.update { it.copy(usuario = valor, errorUsuario = null, errorGeneral = null) }
    }

    fun alCambiarRespuesta(valor: String) {
        if (valor.length > 40) return
        _estado.update { it.copy(respuesta = valor, errorRespuesta = null, errorGeneral = null) }
    }

    fun alCambiarNueva(valor: String) {
        if (valor.length > 32) return
        _estado.update { it.copy(nueva = valor, errorNueva = null, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alCambiarConfirmacion(valor: String) {
        if (valor.length > 32) return
        _estado.update { it.copy(confirmacion = valor, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alternarContrasena() = _estado.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }

    // Regresa al paso 1 (por ejemplo, si se equivocó de usuario)
    fun cambiarUsuario() {
        if (_estado.value.cargando) return
        _estado.update { RecuperarUiState(usuario = it.usuario) }
    }

    fun limpiar() {
        _estado.value = RecuperarUiState()
    }

    // Paso 1
    fun buscarPregunta() {
        val actual = _estado.value
        if (actual.cargando) return
        Validador.validarUsuario(actual.usuario)?.let { error ->
            _estado.update { it.copy(errorUsuario = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            when (val resultado = auth.preguntaSeguridad(actual.usuario)) {
                is ResultadoPregunta.Encontrada -> _estado.update { it.copy(cargando = false, pregunta = resultado.pregunta) }
                is ResultadoPregunta.NoDisponible -> _estado.update { it.copy(cargando = false, errorUsuario = resultado.mensaje) }
                is ResultadoPregunta.Error -> _estado.update { it.copy(cargando = false, errorGeneral = resultado.mensaje) }
            }
        }
    }

    // Paso 2
    fun recuperar(alExito: () -> Unit) {
        val actual = _estado.value
        if (actual.cargando || actual.pregunta == null) return
        val errorRespuesta = if (actual.respuesta.isBlank()) "Escribe tu respuesta" else null
        val errorNueva = Validador.validarContrasenaNueva(actual.nueva)
        val errorConfirmacion = Validador.validarConfirmacion(actual.nueva, actual.confirmacion)
        if (errorRespuesta != null || errorNueva != null || errorConfirmacion != null) {
            _estado.update { it.copy(errorRespuesta = errorRespuesta, errorNueva = errorNueva, errorConfirmacion = errorConfirmacion) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            when (val resultado = auth.recuperarContrasena(actual.usuario, actual.respuesta, actual.nueva)) {
                ResultadoRecuperacion.Exito -> {
                    _estado.value = RecuperarUiState() // borra la respuesta y la contraseña de la memoria
                    alExito()
                }
                is ResultadoRecuperacion.Rechazado -> _estado.update {
                    val restantes = resultado.intentosRestantes
                    val errorResp = resultado.errores["respuesta"]?.let { msg ->
                        if (restantes != null && restantes > 0) {
                            "$msg. Te ${if (restantes == 1) "queda 1 intento" else "quedan $restantes intentos"}."
                        } else {
                            msg
                        }
                    }
                    val conCampos = it.copy(
                        cargando = false,
                        errorRespuesta = errorResp,
                        errorNueva = resultado.errores["nueva"],
                        errorUsuario = resultado.errores["usuario"]
                    )
                    if (errorResp != null || conCampos.errorNueva != null || conCampos.errorUsuario != null) conCampos
                    else conCampos.copy(errorGeneral = resultado.mensaje)
                }
                is ResultadoRecuperacion.Bloqueado -> _estado.update { it.copy(cargando = false, errorGeneral = resultado.mensaje) }
                is ResultadoRecuperacion.Error -> _estado.update { it.copy(cargando = false, errorGeneral = resultado.mensaje) }
            }
        }
    }
}
