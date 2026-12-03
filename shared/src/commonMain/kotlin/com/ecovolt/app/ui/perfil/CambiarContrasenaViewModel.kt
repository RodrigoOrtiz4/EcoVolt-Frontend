package com.ecovolt.app.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.ResultadoGuardado
import com.ecovolt.app.service.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CambiarContrasenaUiState(
    val actual: String = "",
    val nueva: String = "",
    val confirmacion: String = "",
    val mostrarActual: Boolean = false,
    val mostrarNueva: Boolean = false,
    val mostrarConfirmacion: Boolean = false,
    val errorActual: String? = null,
    val errorNueva: String? = null,
    val errorConfirmacion: String? = null,
    val mensaje: String? = null,
    val guardando: Boolean = false
) {
    // Requisitos que se van palomeando mientras se escribe (mismas reglas que la API)
    val tieneLongitud: Boolean get() = Validador.tieneLargoSeguro(nueva)
    val tieneMayusculaYNumero: Boolean get() = Validador.tieneMayuscula(nueva) && Validador.tieneNumero(nueva)
    val tieneEspecial: Boolean get() = Validador.tieneEspecial(nueva)
}

class CambiarContrasenaViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(CambiarContrasenaUiState())
    val estado: StateFlow<CambiarContrasenaUiState> = _estado.asStateFlow()

    fun alCambiarActual(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(actual = valor, errorActual = null, mensaje = null) }
    }

    fun alCambiarNueva(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(nueva = valor, errorNueva = null, errorConfirmacion = null, mensaje = null) }
    }

    fun alCambiarConfirmacion(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(confirmacion = valor, errorConfirmacion = null, mensaje = null) }
    }

    fun alternarActual() = _estado.update { it.copy(mostrarActual = !it.mostrarActual) }
    fun alternarNueva() = _estado.update { it.copy(mostrarNueva = !it.mostrarNueva) }
    fun alternarConfirmacion() = _estado.update { it.copy(mostrarConfirmacion = !it.mostrarConfirmacion) }

    fun limpiar() {
        if (!_estado.value.guardando) _estado.value = CambiarContrasenaUiState()
    }

    // alExito: la API cerró las sesiones de los demás dispositivos; la de este teléfono sigue.
    // alSesionVencida: el token ya no servía (por ejemplo, se cambió desde otro teléfono).
    fun guardar(alExito: (String) -> Unit, alSesionVencida: () -> Unit) {
        val actual = _estado.value
        if (actual.guardando) return

        val errorActual = if (actual.actual.isEmpty()) "Ingresa tu contraseña actual." else null
        val errorNueva = Validador.validarContrasenaSegura(actual.nueva)
            ?: if (actual.nueva == actual.actual) "La nueva contraseña debe ser distinta de la actual." else null
        val errorConfirmacion = when {
            actual.confirmacion.isEmpty() -> "Repite la nueva contraseña."
            actual.confirmacion != actual.nueva -> "Las contraseñas no coinciden."
            else -> null
        }
        if (errorActual != null || errorNueva != null || errorConfirmacion != null) {
            _estado.update { it.copy(errorActual = errorActual, errorNueva = errorNueva, errorConfirmacion = errorConfirmacion) }
            return
        }

        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, mensaje = null) }
            when (val resultado = auth.cambiarContrasena(actual.actual, actual.nueva, actual.confirmacion)) {
                is ResultadoGuardado.Exito -> {
                    _estado.value = CambiarContrasenaUiState()
                    alExito(resultado.mensaje)
                }
                ResultadoGuardado.SesionVencida -> {
                    _estado.value = CambiarContrasenaUiState()
                    alSesionVencida()
                }
                is ResultadoGuardado.Rechazado -> _estado.update {
                    it.copy(
                        guardando = false,
                        actual = if (resultado.campos.containsKey("contrasenaActual")) "" else it.actual,
                        errorActual = resultado.campos["contrasenaActual"],
                        errorNueva = resultado.campos["contrasenaNueva"],
                        errorConfirmacion = resultado.campos["confirmacion"],
                        mensaje = if (resultado.campos.isEmpty()) resultado.mensaje else null
                    )
                }
                is ResultadoGuardado.Error -> _estado.update {
                    it.copy(guardando = false, mensaje = resultado.mensaje)
                }
            }
        }
    }
}
