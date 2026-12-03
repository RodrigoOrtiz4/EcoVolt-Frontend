package com.ecovolt.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.ResultadoLogin
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.InicioGoogle
import com.ecovolt.app.service.ResultadoGoogle
import com.ecovolt.app.service.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Error grande que se muestra arriba del formulario ("No pudimos iniciar sesión")
data class ErrorLogin(val titulo: String, val texto: String)

// Todo lo que la pantalla de login necesita mostrar
data class LoginUiState(
    val correo: String = "",
    val contrasena: String = "",
    val mostrarContrasena: Boolean = false,
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val errorGeneral: ErrorLogin? = null,
    val cargando: Boolean = false,
    // Inicio con Google: el botón solo aparece si la API tiene Google configurado
    val clienteGoogle: String? = null,
    val cargandoGoogle: Boolean = false
) {
    val ocupado: Boolean get() = cargando || cargandoGoogle
}

class LoginViewModel(
    private val auth: AuthRepository,
    private val google: InicioGoogle? = null
) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    init {
        if (google != null) {
            viewModelScope.launch {
                val cliente = auth.clienteGoogle()
                _estado.update { it.copy(clienteGoogle = cliente) }
            }
        }
    }

    fun alCambiarCorreo(valor: String) {
        if (valor.length > 50) return
        _estado.update { it.copy(correo = valor, errorCorreo = null, errorGeneral = null) }
    }

    fun alCambiarContrasena(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(contrasena = valor, errorContrasena = null, errorGeneral = null) }
    }

    fun alternarContrasena() {
        _estado.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }
    }

    // Al salir de la pantalla se borra lo escrito (la contraseña no debe quedarse en memoria)
    fun limpiar() {
        _estado.value = LoginUiState(clienteGoogle = _estado.value.clienteGoogle)
    }

    // "Continuar con Google": Google elige la cuenta y la API decide si hay una cuenta de EcoVolt
    fun entrarConGoogle(alExito: (Usuario) -> Unit) {
        val actual = _estado.value
        val cliente = actual.clienteGoogle
        if (actual.ocupado || google == null || cliente == null) return
        viewModelScope.launch {
            _estado.update { it.copy(cargandoGoogle = true, errorGeneral = null) }
            when (val cuenta = google.pedirCuenta(cliente)) {
                ResultadoGoogle.Cancelado -> _estado.update { it.copy(cargandoGoogle = false) }
                is ResultadoGoogle.Error -> _estado.update {
                    it.copy(cargandoGoogle = false, errorGeneral = ErrorLogin("No pudimos entrar con Google", cuenta.mensaje))
                }
                is ResultadoGoogle.Token -> when (val resultado = auth.iniciarSesionGoogle(cuenta.idToken, cuenta.nonce)) {
                    is ResultadoLogin.Exito -> {
                        limpiar()
                        alExito(resultado.usuario)
                    }
                    is ResultadoLogin.Rechazado -> _estado.update {
                        it.copy(cargandoGoogle = false, errorGeneral = ErrorLogin(resultado.titulo, resultado.mensaje))
                    }
                    is ResultadoLogin.Bloqueado -> _estado.update {
                        it.copy(cargandoGoogle = false, errorGeneral = ErrorLogin("Acceso bloqueado por seguridad", resultado.mensaje))
                    }
                    is ResultadoLogin.Error -> _estado.update {
                        it.copy(cargandoGoogle = false, errorGeneral = ErrorLogin("No pudimos iniciar sesión", resultado.mensaje))
                    }
                }
            }
        }
    }

    fun iniciarSesion(alExito: (Usuario) -> Unit) {
        val actual = _estado.value
        if (actual.ocupado) return

        // 1) Validar los campos antes de consultar nada (mismas reglas que la API)
        val errorCorreo = Validador.validarCorreo(actual.correo)
        val errorContrasena = if (actual.contrasena.isEmpty()) "Ingresa tu contraseña." else null
        if (errorCorreo != null || errorContrasena != null) {
            _estado.update { it.copy(errorCorreo = errorCorreo, errorContrasena = errorContrasena) }
            return
        }

        // 2) Verificar las credenciales. El mensaje de error nunca dice cuál dato falló.
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            when (val resultado = auth.iniciarSesion(actual.correo, actual.contrasena)) {
                is ResultadoLogin.Exito -> {
                    limpiar()
                    alExito(resultado.usuario)
                }
                is ResultadoLogin.Rechazado -> _estado.update {
                    it.copy(
                        cargando = false,
                        contrasena = "",
                        errorCorreo = resultado.campos["correo"],
                        errorContrasena = resultado.campos["contrasena"],
                        errorGeneral = ErrorLogin(resultado.titulo, resultado.mensaje)
                    )
                }
                is ResultadoLogin.Bloqueado -> _estado.update {
                    it.copy(
                        cargando = false,
                        contrasena = "",
                        errorGeneral = ErrorLogin("Acceso bloqueado por seguridad", resultado.mensaje)
                    )
                }
                is ResultadoLogin.Error -> _estado.update {
                    it.copy(cargando = false, errorGeneral = ErrorLogin("No pudimos iniciar sesión", resultado.mensaje))
                }
            }
        }
    }
}
