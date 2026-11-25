package com.ecovolt.app.ui.registro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.ResultadoRegistro
import com.ecovolt.app.model.LARGO_CODIGO_GRUPO
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Todo lo que la pantalla de registro necesita mostrar.
// Solo se registran alumnos: con el código de su grupo y una pregunta de seguridad.
data class RegistroUiState(
    val codigoGrupo: String = "",
    val nombre: String = "",
    val usuario: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val pregunta: String? = null,
    val respuesta: String = "",
    val mostrarContrasena: Boolean = false,
    val errorCodigo: String? = null,
    val errorNombre: String? = null,
    val errorUsuario: String? = null,
    val errorContrasena: String? = null,
    val errorConfirmacion: String? = null,
    val errorPregunta: String? = null,
    val errorRespuesta: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false
)

class RegistroViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    // El código se escribe siempre en mayúsculas y solo admite A-Z y 0-9 (máximo 6)
    fun alCambiarCodigo(valor: String) {
        val limpio = valor.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(LARGO_CODIGO_GRUPO)
        _estado.update { it.copy(codigoGrupo = limpio, errorCodigo = null, errorGeneral = null) }
    }

    fun alCambiarNombre(valor: String) {
        if (valor.length > 40) return
        _estado.update { it.copy(nombre = valor, errorNombre = null, errorGeneral = null) }
    }

    fun alCambiarUsuario(valor: String) {
        if (valor.length > 20) return
        _estado.update { it.copy(usuario = valor, errorUsuario = null, errorGeneral = null) }
    }

    fun alCambiarContrasena(valor: String) {
        if (valor.length > 32) return
        _estado.update { it.copy(contrasena = valor, errorContrasena = null, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alCambiarConfirmacion(valor: String) {
        if (valor.length > 32) return
        _estado.update { it.copy(confirmacion = valor, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alElegirPregunta(valor: String) {
        _estado.update { it.copy(pregunta = valor, errorPregunta = null, errorGeneral = null) }
    }

    fun alCambiarRespuesta(valor: String) {
        if (valor.length > 40) return
        _estado.update { it.copy(respuesta = valor, errorRespuesta = null, errorGeneral = null) }
    }

    fun alternarContrasena() {
        _estado.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }
    }

    // Borra el formulario (por ejemplo al regresar al login)
    fun limpiar() {
        _estado.value = RegistroUiState()
    }

    fun registrar(alExito: (Usuario) -> Unit) {
        val actual = _estado.value
        if (actual.cargando) return

        // 1) Validar los campos antes de enviar nada
        val errores = actual.copy(
            errorCodigo = Validador.validarCodigoGrupo(actual.codigoGrupo),
            errorNombre = Validador.validarNombre(actual.nombre),
            errorUsuario = Validador.validarUsuario(actual.usuario),
            errorContrasena = Validador.validarContrasena(actual.contrasena),
            errorConfirmacion = Validador.validarConfirmacion(actual.contrasena, actual.confirmacion),
            errorPregunta = Validador.validarPregunta(actual.pregunta),
            errorRespuesta = Validador.validarRespuesta(actual.respuesta)
        )
        if (errores.tieneErrores()) {
            _estado.value = errores
            return
        }

        // 2) Crear la cuenta (el servidor revisa que el código de grupo exista y esté abierto)
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            val resultado = auth.registrar(
                nombre = actual.nombre,
                usuario = actual.usuario,
                contrasena = actual.contrasena,
                codigoGrupo = actual.codigoGrupo,
                pregunta = actual.pregunta!!,
                respuesta = actual.respuesta
            )
            when (resultado) {
                is ResultadoRegistro.Exito -> {
                    _estado.value = RegistroUiState() // limpia los datos de la memoria
                    alExito(resultado.usuario)
                }
                ResultadoRegistro.UsuarioExistente -> _estado.update {
                    it.copy(cargando = false, errorUsuario = "Ese usuario ya está registrado")
                }
                // Errores por campo del servidor; si no trae ninguno conocido, se muestra el general
                is ResultadoRegistro.Rechazado -> _estado.update {
                    val e = resultado.errores
                    val conCampos = it.copy(
                        cargando = false,
                        errorCodigo = e["codigo_grupo"],
                        errorNombre = e["nombre"],
                        errorUsuario = e["usuario"],
                        errorContrasena = e["contrasena"],
                        errorPregunta = e["pregunta"],
                        errorRespuesta = e["respuesta"]
                    )
                    if (conCampos.tieneErrores()) conCampos else conCampos.copy(errorGeneral = resultado.mensaje)
                }
                is ResultadoRegistro.Error -> _estado.update {
                    it.copy(cargando = false, errorGeneral = resultado.mensaje)
                }
            }
        }
    }
}

private fun RegistroUiState.tieneErrores(): Boolean =
    listOf(errorCodigo, errorNombre, errorUsuario, errorContrasena, errorConfirmacion, errorPregunta, errorRespuesta)
        .any { it != null }
