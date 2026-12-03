package com.ecovolt.app.ui.login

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

// Recuperar la contraseña en tres pasos (cualquier rol). También es como una cuenta creada con
// Google crea su primera contraseña:
//   1) escribe su correo y la API le envía un código de 6 dígitos (vence en 15 minutos);
//   2) escribe el código;
//   3) crea una contraseña nueva.
// La API responde igual aunque el correo no exista (no revela qué cuentas hay).
enum class PasoRecuperacion(val numero: Int) { CORREO(1), CODIGO(2), NUEVA(3) }

data class RecuperarUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.CORREO,
    val correo: String = "",
    val codigo: String = "",
    val nueva: String = "",
    val confirmacion: String = "",
    val mostrarContrasena: Boolean = false,
    val errorCorreo: String? = null,
    val errorCodigo: String? = null,
    val aviso: String? = null,               // "Te enviamos un código nuevo" 
    val errorNueva: String? = null,
    val errorConfirmacion: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false
) {
    val tieneLongitud: Boolean get() = Validador.tieneLargoSeguro(nueva)
    val tieneMayusculaYNumero: Boolean get() = Validador.tieneMayuscula(nueva) && Validador.tieneNumero(nueva)
    val tieneEspecial: Boolean get() = Validador.tieneEspecial(nueva)
}

class RecuperarContrasenaViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun alCambiarCorreo(valor: String) {
        if (valor.length > 50) return
        _estado.update { it.copy(correo = valor, errorCorreo = null, errorGeneral = null) }
    }

    fun alCambiarCodigo(valor: String) {
        val limpio = valor.filter { it.isDigit() }.take(6)
        _estado.update { it.copy(codigo = limpio, errorCodigo = null, errorGeneral = null) }
    }

    fun alCambiarNueva(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(nueva = valor, errorNueva = null, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alCambiarConfirmacion(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(confirmacion = valor, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alternarContrasena() = _estado.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }

    // Regresa al paso 1 conservando el correo (por ejemplo, si se equivocó al escribirlo)
    fun cambiarCorreo() {
        if (_estado.value.cargando) return
        _estado.update { RecuperarUiState(correo = it.correo) }
    }

    fun limpiar() {
        _estado.value = RecuperarUiState()
    }

    // Paso 1: envía el código al correo
    fun enviarCodigo() {
        val actual = _estado.value
        if (actual.cargando) return
        Validador.validarCorreo(actual.correo)?.let { error ->
            _estado.update { it.copy(errorCorreo = error) }
            return
        }
        pedirCodigo(aviso = null)
    }

    // "Enviar otro código"
    fun reenviarCodigo() {
        if (_estado.value.cargando) return
        pedirCodigo(aviso = "Te enviamos un código nuevo. El anterior ya no sirve.")
    }

    private fun pedirCodigo(aviso: String?) {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null, aviso = null) }
            when (val r = auth.enviarCodigo(_estado.value.correo)) {
                is ResultadoGuardado.Exito -> _estado.update {
                    it.copy(cargando = false, paso = PasoRecuperacion.CODIGO, codigo = "", errorCodigo = null, aviso = aviso)
                }
                // Demasiados envíos seguidos (429) o correo inválido
                is ResultadoGuardado.Rechazado -> _estado.update {
                    it.copy(cargando = false, errorCorreo = r.campos["correo"], errorGeneral = r.mensaje.takeIf { _ -> r.campos.isEmpty() })
                }
                is ResultadoGuardado.Error -> _estado.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
                ResultadoGuardado.SesionVencida -> _estado.update { it.copy(cargando = false) }
            }
        }
    }

    // Paso 2 con el código
    fun validarCodigo() {
        val actual = _estado.value
        if (actual.cargando) return
        if (actual.codigo.length != 6) {
            _estado.update { it.copy(errorCodigo = "Escribe los 6 dígitos del código.") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null, aviso = null) }
            when (val r = auth.validarCodigo(actual.correo, actual.codigo)) {
                is ResultadoGuardado.Exito -> _estado.update {
                    it.copy(cargando = false, paso = PasoRecuperacion.NUEVA)
                }
                is ResultadoGuardado.Rechazado -> _estado.update {
                    it.copy(
                        cargando = false,
                        errorCodigo = r.campos["codigo"],
                        errorGeneral = r.mensaje.takeIf { _ -> r.campos["codigo"] == null }
                    )
                }
                is ResultadoGuardado.Error -> _estado.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
                ResultadoGuardado.SesionVencida -> _estado.update { it.copy(cargando = false) }
            }
        }
    }

    // Paso 3
    fun restablecer(alRestablecida: () -> Unit) {
        val actual = _estado.value
        if (actual.cargando) return
        val errorNueva = Validador.validarContrasenaSegura(actual.nueva)
        val errorConfirmacion = when {
            actual.confirmacion.isEmpty() -> "Repite la nueva contraseña."
            actual.confirmacion != actual.nueva -> "Las contraseñas no coinciden."
            else -> null
        }
        if (errorNueva != null || errorConfirmacion != null) {
            _estado.update { it.copy(errorNueva = errorNueva, errorConfirmacion = errorConfirmacion) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            when (val r = auth.restablecerConCodigo(actual.correo, actual.codigo, actual.nueva, actual.confirmacion)) {
                is ResultadoGuardado.Exito -> {
                    limpiar()
                    alRestablecida()
                }
                // El código venció o se gastó mientras escribía: se regresa a pedir uno nuevo
                is ResultadoGuardado.Rechazado if r.campos["codigo"] != null -> _estado.update {
                    it.copy(
                        cargando = false, paso = PasoRecuperacion.CODIGO, codigo = "",
                        errorCodigo = r.campos["codigo"] + " Pide un código nuevo."
                    )
                }
                is ResultadoGuardado.Rechazado -> _estado.update {
                    val conCampos = it.copy(
                        cargando = false,
                        errorNueva = r.campos["contrasenaNueva"],
                        errorConfirmacion = r.campos["confirmacion"]
                    )
                    // Otro rechazo sin campos (p. ej. demasiados intentos): se explica arriba
                    if (conCampos.errorNueva == null && conCampos.errorConfirmacion == null) {
                        conCampos.copy(errorGeneral = r.mensaje)
                    } else conCampos
                }
                is ResultadoGuardado.Error -> _estado.update { it.copy(cargando = false, errorGeneral = r.mensaje) }
                ResultadoGuardado.SesionVencida -> _estado.update { it.copy(cargando = false) }
            }
        }
    }
}
