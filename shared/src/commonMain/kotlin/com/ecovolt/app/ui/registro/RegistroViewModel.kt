package com.ecovolt.app.ui.registro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.RegistroAlumnoPeticion
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.ResultadoGuardado
import com.ecovolt.app.data.repository.ResultadoLogin
import com.ecovolt.app.data.repository.ResultadoRegistro
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.InicioGoogle
import com.ecovolt.app.service.ResultadoGoogle
import com.ecovolt.app.service.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Cuenta de Google elegida para registrarse (migración 013): con ella no se escribe correo ni contraseña
// nombreDeGoogle: Google dio nombre y apellido; se usan esos y no se editan (la API también los toma de Google)
data class CuentaGoogleRegistro(val idToken: String, val nonce: String, val correo: String, val nombreDeGoogle: Boolean = false)

// Todo lo que la pantalla de registro necesita mostrar.
// Solo se registran alumnos, con el código de su grupo: con su correo y una contraseña, o con Google.
data class RegistroUiState(
    val codigoGrupo: String = "",
    val nombre: String = "",
    val apellido: String = "",
    val telefono: String = "",
    val correo: String = "",
    val contrasena: String = "",
    val confirmacion: String = "",
    val mostrarContrasena: Boolean = false,
    val errorCodigo: String? = null,
    val errorNombre: String? = null,
    val errorApellido: String? = null,
    val errorTelefono: String? = null,
    val errorCorreo: String? = null,
    val errorContrasena: String? = null,
    val errorConfirmacion: String? = null,
    val errorGeneral: String? = null,
    val cargando: Boolean = false,
    // Google: el botón solo aparece si la API lo tiene configurado
    val clienteGoogle: String? = null,
    val cargandoGoogle: Boolean = false,
    val google: CuentaGoogleRegistro? = null
) {
    val ocupado: Boolean get() = cargando || cargandoGoogle
    val tieneLongitud: Boolean get() = Validador.tieneLargoSeguro(contrasena)
    val tieneMayusculaYNumero: Boolean get() = Validador.tieneMayuscula(contrasena) && Validador.tieneNumero(contrasena)
    val tieneEspecial: Boolean get() = Validador.tieneEspecial(contrasena)
}

class RegistroViewModel(
    private val auth: AuthRepository,
    private val inicioGoogle: InicioGoogle? = null
) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    init {
        if (inicioGoogle != null) {
            viewModelScope.launch {
                val cliente = auth.clienteGoogle()
                _estado.update { it.copy(clienteGoogle = cliente) }
            }
        }
    }

    // Los códigos son letras y números en mayúsculas (de 4 a 10; los que genera la web son de 6)
    fun alCambiarCodigo(valor: String) {
        val limpio = valor.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(10)
        _estado.update { it.copy(codigoGrupo = limpio, errorCodigo = null, errorGeneral = null) }
    }

    private val nombreBloqueado: Boolean get() = _estado.value.google?.nombreDeGoogle == true

    fun alCambiarNombre(valor: String) {
        if (valor.length > 30 || nombreBloqueado) return
        _estado.update { it.copy(nombre = valor, errorNombre = null, errorGeneral = null) }
    }

    fun alCambiarApellido(valor: String) {
        if (valor.length > 30 || nombreBloqueado) return
        _estado.update { it.copy(apellido = valor, errorApellido = null, errorGeneral = null) }
    }

    // Solo dígitos, máximo 10
    fun alCambiarTelefono(valor: String) {
        val limpio = valor.filter { it.isDigit() }.take(10)
        _estado.update { it.copy(telefono = limpio, errorTelefono = null, errorGeneral = null) }
    }

    fun alCambiarCorreo(valor: String) {
        if (valor.length > 50) return
        _estado.update { it.copy(correo = valor, errorCorreo = null, errorGeneral = null) }
    }

    fun alCambiarContrasena(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(contrasena = valor, errorContrasena = null, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alCambiarConfirmacion(valor: String) {
        if (valor.length > 72) return
        _estado.update { it.copy(confirmacion = valor, errorConfirmacion = null, errorGeneral = null) }
    }

    fun alternarContrasena() {
        _estado.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }
    }

    // Borra el formulario (por ejemplo al regresar)
    fun limpiar() {
        _estado.update { RegistroUiState(clienteGoogle = it.clienteGoogle) }
    }

    // "Usar correo y contraseña": olvida la cuenta de Google elegida
    fun quitarGoogle() {
        if (_estado.value.ocupado) return
        // El nombre que vino de Google se borra para escribir el propio
        _estado.update {
            if (it.google?.nombreDeGoogle == true) it.copy(google = null, nombre = "", apellido = "", errorGeneral = null)
            else it.copy(google = null, errorGeneral = null)
        }
    }

    // "Registrarme con Google". Si esa cuenta de Google ya tiene cuenta en EcoVolt, simplemente
    // entra; si no, se queda elegida y el formulario ya no pide correo ni contraseña.
    fun elegirGoogle(alEntrar: (Usuario) -> Unit) {
        val actual = _estado.value
        val cliente = actual.clienteGoogle
        if (actual.ocupado || inicioGoogle == null || cliente == null) return
        viewModelScope.launch {
            _estado.update { it.copy(cargandoGoogle = true, errorGeneral = null) }
            when (val cuenta = inicioGoogle.pedirCuenta(cliente)) {
                ResultadoGoogle.Cancelado -> _estado.update { it.copy(cargandoGoogle = false) }
                is ResultadoGoogle.Error -> _estado.update { it.copy(cargandoGoogle = false, errorGeneral = cuenta.mensaje) }
                is ResultadoGoogle.Token -> when (val r = auth.iniciarSesionGoogle(cuenta.idToken, cuenta.nonce)) {
                    is ResultadoLogin.Exito -> {
                        limpiar()
                        alEntrar(r.usuario)
                    }
                    is ResultadoLogin.Rechazado if r.codigo == "CUENTA_GOOGLE_NO_ENCONTRADA" -> _estado.update {
                        val nombreG = cuenta.nombre.trim().take(30).trim()
                        val apellidoG = cuenta.apellido.trim().take(30).trim()
                        val deGoogle = nombreG.isNotEmpty() && apellidoG.isNotEmpty()
                        it.copy(
                            cargandoGoogle = false,
                            google = CuentaGoogleRegistro(cuenta.idToken, cuenta.nonce, cuenta.correo, deGoogle),
                            // Si Google da nombre y apellido, son esos y no se editan; si no, se escriben
                            nombre = if (deGoogle) nombreG else it.nombre.ifBlank { nombreG },
                            apellido = if (deGoogle) apellidoG else it.apellido.ifBlank { apellidoG },
                            errorNombre = null, errorApellido = null,
                            errorCorreo = null, errorContrasena = null, errorConfirmacion = null
                        )
                    }
                    is ResultadoLogin.Rechazado -> _estado.update { it.copy(cargandoGoogle = false, errorGeneral = r.mensaje) }
                    is ResultadoLogin.Bloqueado -> _estado.update { it.copy(cargandoGoogle = false, errorGeneral = r.mensaje) }
                    is ResultadoLogin.Error -> _estado.update { it.copy(cargandoGoogle = false, errorGeneral = r.mensaje) }
                }
            }
        }
    }

    // alExito: la cuenta se creó y ya hay sesión. alCreadaSinSesion: se creó, pero hay que entrar a mano.
    fun registrar(alExito: (Usuario) -> Unit, alCreadaSinSesion: () -> Unit) {
        val actual = _estado.value
        if (actual.ocupado) return
        val google = actual.google

        // 1) Validar los campos antes de enviar nada (mismas reglas que la API)
        val codigo = actual.codigoGrupo.trim()
        val errores = actual.copy(
            errorCodigo = when {
                codigo.isEmpty() -> "Escribe el código de tu grupo."
                codigo.length < 4 -> "El código tiene al menos 4 caracteres."
                else -> null
            },
            errorNombre = Validador.validarNombrePersona(actual.nombre),
            errorApellido = Validador.validarNombrePersona(actual.apellido, "tu apellido"),
            errorTelefono = Validador.validarTelefono(actual.telefono),
            // Con Google no hay correo ni contraseña que escribir
            errorCorreo = if (google != null) null else Validador.validarCorreo(actual.correo),
            errorContrasena = if (google != null) null else Validador.validarContrasenaSegura(actual.contrasena),
            errorConfirmacion = when {
                google != null -> null
                actual.confirmacion.isEmpty() -> "Repite tu contraseña."
                actual.confirmacion != actual.contrasena -> "Las contraseñas no coinciden."
                else -> null
            }
        )
        if (errores.tieneErrores()) {
            _estado.value = errores
            return
        }

        // 2) Crear la cuenta (la API revisa que el código de grupo exista y el correo esté libre)
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorGeneral = null) }
            val resultado = if (google != null) {
                auth.registrarAlumnoGoogle(google.idToken, google.nonce, actual.nombre, actual.apellido, actual.telefono, codigo)
            } else {
                auth.registrarAlumno(
                    RegistroAlumnoPeticion(
                        nombre = actual.nombre,
                        apellido = actual.apellido,
                        telefono = actual.telefono,
                        correo = actual.correo,
                        contrasena = actual.contrasena,
                        confirmacion = actual.confirmacion,
                        codigoGrupo = codigo
                    )
                )
            }
            when (resultado) {
                is ResultadoRegistro.Exito -> {
                    limpiar()   // borra la contraseña de la memoria
                    alExito(resultado.usuario)
                }
                ResultadoRegistro.CreadaSinSesion -> {
                    limpiar()
                    alCreadaSinSesion()
                }
                // El comprobante de Google dura una hora: si venció, se vuelve a elegir la cuenta
                is ResultadoRegistro.Fallo if resultado.codigo == "GOOGLE_TOKEN_INVALIDO" -> _estado.update {
                    it.copy(cargando = false, google = null, errorGeneral = "Pasó demasiado tiempo. Vuelve a tocar «Registrarme con Google».")
                }
                is ResultadoRegistro.Fallo -> _estado.update { mostrarFallo(it, resultado.motivo) }
            }
        }
    }

    // Errores por campo de la API debajo de cada campo; si no trae ninguno conocido, el general
    private fun mostrarFallo(estado: RegistroUiState, motivo: ResultadoGuardado<Nothing>): RegistroUiState = when (motivo) {
        is ResultadoGuardado.Rechazado -> {
            val e = motivo.campos
            val conCampos = estado.copy(
                cargando = false,
                errorCodigo = e["codigoGrupo"],
                errorNombre = e["nombre"],
                errorApellido = e["apellido"],
                errorTelefono = e["telefono"],
                errorCorreo = e["correo"],
                errorContrasena = e["contrasena"],
                errorConfirmacion = e["confirmacion"]
            )
            if (conCampos.tieneErrores()) conCampos else conCampos.copy(errorGeneral = motivo.mensaje)
        }
        is ResultadoGuardado.Error -> estado.copy(cargando = false, errorGeneral = motivo.mensaje)
        else -> estado.copy(cargando = false)
    }
}

private fun RegistroUiState.tieneErrores(): Boolean =
    listOf(errorCodigo, errorNombre, errorApellido, errorTelefono, errorCorreo, errorContrasena, errorConfirmacion).any { it != null }
