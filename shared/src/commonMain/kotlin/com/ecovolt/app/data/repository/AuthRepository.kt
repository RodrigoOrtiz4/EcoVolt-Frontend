package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.AuthApi
import com.ecovolt.app.data.remote.CambioContrasenaPeticion
import com.ecovolt.app.data.remote.PerfilPeticion
import com.ecovolt.app.data.remote.RegistroAlumnoGooglePeticion
import com.ecovolt.app.data.remote.RegistroAlumnoPeticion
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.model.Usuario
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

sealed interface ResultadoLogin {
    data class Exito(val usuario: Usuario) : ResultadoLogin
    // Correo o contraseña incorrectos, o cuenta en revisión, rechazada o desactivada (mensaje de la API)
    data class Rechazado(val titulo: String, val mensaje: String, val campos: Map<String, String>, val codigo: String = "") : ResultadoLogin
    data class Bloqueado(val mensaje: String) : ResultadoLogin
    data class Error(val mensaje: String) : ResultadoLogin
}

// Al abrir la app con una sesión guardada
sealed interface EstadoSesion {
    data object SinSesion : EstadoSesion
    data class Valida(val usuario: Usuario) : EstadoSesion
    // Sin conexión no se puede confirmar con el servidor: se sigue con los datos guardados
    data class SinConfirmar(val usuario: Usuario) : EstadoSesion
}

// Resultado de guardar algo de la cuenta (perfil, contraseña, Google)
sealed interface ResultadoGuardado<out T> {
    data class Exito<T>(val datos: T, val mensaje: String) : ResultadoGuardado<T>
    // Errores por campo con los nombres de la API ("contrasenaActual", "telefono"...)
    data class Rechazado(val mensaje: String, val campos: Map<String, String>) : ResultadoGuardado<Nothing>
    data object SesionVencida : ResultadoGuardado<Nothing>
    data class Error(val mensaje: String) : ResultadoGuardado<Nothing>
}

// Títulos del aviso del login según el código de la API
private fun tituloRechazoLogin(codigo: String): String = when (codigo) {
    "SOLICITUD_EN_REVISION" -> "Tu cuenta está en revisión"
    "SOLICITUD_RECHAZADA" -> "Tu solicitud fue rechazada"
    "CUENTA_DESACTIVADA" -> "Tu cuenta está desactivada"
    "CUENTA_GOOGLE_NO_ENCONTRADA" -> "No encontramos tu cuenta"
    "CUENTA_CON_GOOGLE" -> "Tu cuenta entra con Google"
    "GOOGLE_OTRA_CUENTA", "GOOGLE_TOKEN_INVALIDO", "GOOGLE_CORREO_SIN_VERIFICAR",
    "GOOGLE_NO_CONFIGURADO", "GOOGLE_NO_DISPONIBLE" -> "No pudimos entrar con Google"
    "APLICACION_NO_PERMITIDA" -> "Esta app no es para tu cuenta"
    else -> "No pudimos iniciar sesión"
}

// Sesión y cuenta contra la API central. Las reglas (contraseñas, bloqueos, estados de cuenta)
// las aplica la API; aquí se envían los datos, se interpreta la respuesta y se recuerda la sesión.
class AuthRepository(
    private val api: AuthApi,
    private val sesion: SesionStorage
) {

    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoLogin =
        resultadoLogin(api.login(correo.trim().lowercase(), contrasena))

    // ---- Google (migraciones 012 y 013). Entrar busca una cuenta que ya existe; el alumno
    // también puede crear la suya con Google (registrarAlumnoGoogle).

    private var clienteGoogle: String? = null

    // ID de cliente web para Credential Manager; null si la API no tiene Google configurado.
    // Solo se recuerda cuando la API responde (sin conexión se vuelve a preguntar).
    suspend fun clienteGoogle(): String? {
        clienteGoogle?.let { return it }
        val r = api.configuracionGoogle()
        return if (r is Resultado.Exito && r.datos.habilitado) r.datos.clienteWeb.also { clienteGoogle = it } else null
    }

    suspend fun iniciarSesionGoogle(idToken: String, nonce: String): ResultadoLogin =
        resultadoLogin(api.loginGoogle(idToken, nonce))

    suspend fun vincularGoogle(idToken: String, nonce: String): ResultadoGuardado<Usuario> =
        when (val r = api.vincularGoogle(idToken, nonce)) {
            is Resultado.Exito -> {
                sesion.actualizarUsuario(r.datos.usuario)
                ResultadoGuardado.Exito(r.datos.usuario, r.datos.mensaje)
            }
            else -> fallo(r)
        }

    suspend fun desvincularGoogle(): ResultadoGuardado<Usuario> =
        when (val r = api.desvincularGoogle()) {
            is Resultado.Exito -> {
                sesion.actualizarUsuario(r.datos.usuario)
                ResultadoGuardado.Exito(r.datos.usuario, r.datos.mensaje)
            }
            else -> fallo(r)
        }

    // Con contraseña o con Google la API responde lo mismo
    private fun resultadoLogin(r: Resultado<com.ecovolt.app.data.remote.LoginDatos>): ResultadoLogin =
        when (r) {
            is Resultado.Exito -> {
                sesion.guardar(r.datos.usuario, r.datos.token, r.datos.expiraEn)
                ResultadoLogin.Exito(r.datos.usuario)
            }
            is Resultado.Rechazo ->
                if (r.estado == 429) ResultadoLogin.Bloqueado(r.mensaje)
                else ResultadoLogin.Rechazado(tituloRechazoLogin(r.codigo), r.mensaje, r.campos, r.codigo)
            is Resultado.NoAutenticado -> ResultadoLogin.Rechazado(tituloRechazoLogin(""), r.mensaje, emptyMap())
            is Resultado.SinConexion -> ResultadoLogin.Error(r.mensaje)
        }

    // Usuario guardado, si su token no ha vencido (el token dura 12 horas)
    @OptIn(ExperimentalTime::class)
    fun sesionActual(): Usuario? {
        if (sesion.obtenerToken() == null) return null
        val vence = sesion.obtenerExpiracion()?.let { runCatching { Instant.parse(it) }.getOrNull() }
        if (vence != null && vence <= Clock.System.now()) {
            sesion.cerrar()
            return null
        }
        return sesion.obtener()
    }

    // Al abrir la app: confirma la sesión con GET /auth/yo y actualiza los datos del usuario
    suspend fun validarSesion(): EstadoSesion {
        val guardado = sesionActual() ?: return EstadoSesion.SinSesion
        return when (val r = api.yo()) {
            is Resultado.Exito -> {
                sesion.actualizarUsuario(r.datos.usuario)
                EstadoSesion.Valida(r.datos.usuario)
            }
            is Resultado.NoAutenticado -> {
                sesion.cerrar()
                EstadoSesion.SinSesion
            }
            // Sin conexión o error del servidor: no se saca a la persona, se usa lo guardado
            is Resultado.SinConexion, is Resultado.Rechazo -> EstadoSesion.SinConfirmar(guardado)
        }
    }

    // Avisa a la API para que el token deje de servir y borra la sesión del teléfono.
    // Aunque no haya conexión, la sesión local se borra igual.
    suspend fun cerrarSesion() {
        if (sesion.obtenerToken() != null) api.logout()
        sesion.cerrar()
    }

    // Cuando la API rechazó el token: solo se borra lo local
    fun olvidarSesion() = sesion.cerrar()

    suspend fun actualizarPerfil(nombre: String, apellido: String, telefono: String): ResultadoGuardado<Usuario> {
        val peticion = PerfilPeticion(nombre.trim(), apellido.trim(), telefono.trim())
        return when (val r = api.actualizarPerfil(peticion)) {
            is Resultado.Exito -> {
                sesion.actualizarUsuario(r.datos.usuario)
                ResultadoGuardado.Exito(r.datos.usuario, r.datos.mensaje)
            }
            else -> fallo(r)
        }
    }

    // La API cierra las demás sesiones abiertas; la de este teléfono sigue activa
    suspend fun cambiarContrasena(actual: String, nueva: String, confirmacion: String): ResultadoGuardado<Unit> =
        when (val r = api.cambiarContrasena(CambioContrasenaPeticion(actual, nueva, confirmacion))) {
            is Resultado.Exito -> ResultadoGuardado.Exito(Unit, r.datos.mensaje)
            else -> fallo(r)
        }

    private fun fallo(r: Resultado<*>): ResultadoGuardado<Nothing> = when (r) {
        is Resultado.Rechazo -> ResultadoGuardado.Rechazado(r.mensaje, r.campos)
        is Resultado.NoAutenticado -> ResultadoGuardado.SesionVencida
        is Resultado.SinConexion -> ResultadoGuardado.Error(r.mensaje)
        is Resultado.Exito -> ResultadoGuardado.Error("")
    }

    // ---- Cuenta de alumno (POST /cuentas/alumnos). La cuenta queda ACTIVA y dentro del grupo.
    // La API no entrega token al registrar, así que después se inicia sesión con los mismos datos.
    suspend fun registrarAlumno(peticion: RegistroAlumnoPeticion): ResultadoRegistro {
        val limpia = peticion.copy(
            nombre = peticion.nombre.trim(),
            apellido = peticion.apellido.trim(),
            telefono = peticion.telefono.trim(),
            correo = peticion.correo.trim().lowercase(),
            codigoGrupo = peticion.codigoGrupo.trim().uppercase()
        )
        when (val r = api.registrarAlumno(limpia)) {
            is Resultado.Exito -> Unit
            else -> return ResultadoRegistro.Fallo(fallo(r))
        }
        return when (val login = iniciarSesion(limpia.correo, limpia.contrasena)) {
            is ResultadoLogin.Exito -> ResultadoRegistro.Exito(login.usuario)
            // La cuenta sí se creó; solo falló la entrada automática
            else -> ResultadoRegistro.CreadaSinSesion
        }
    }

    // Alumno con Google: la API crea la cuenta (sin contraseña) y abre la sesión en el mismo paso
    suspend fun registrarAlumnoGoogle(
        idToken: String, nonce: String, nombre: String, apellido: String, telefono: String, codigoGrupo: String
    ): ResultadoRegistro {
        val peticion = RegistroAlumnoGooglePeticion(
            idToken, nonce, nombre.trim(), apellido.trim(), telefono.trim(), codigoGrupo.trim().uppercase()
        )
        return when (val r = api.registrarAlumnoGoogle(peticion)) {
            is Resultado.Exito -> {
                sesion.guardar(r.datos.usuario, r.datos.token, r.datos.expiraEn)
                ResultadoRegistro.Exito(r.datos.usuario)
            }
            is Resultado.Rechazo -> ResultadoRegistro.Fallo(ResultadoGuardado.Rechazado(r.mensaje, r.campos), r.codigo)
            else -> ResultadoRegistro.Fallo(fallo(r))
        }
    }

    // ---- Recuperar contraseña en tres pasos: correo → código → contraseña nueva

    suspend fun enviarCodigo(correo: String): ResultadoGuardado<Unit> =
        when (val r = api.enviarCodigo(correo.trim().lowercase())) {
            is Resultado.Exito -> ResultadoGuardado.Exito(Unit, r.datos.mensaje)
            else -> fallo(r)
        }

    suspend fun validarCodigo(correo: String, codigo: String): ResultadoGuardado<Unit> =
        when (val r = api.validarCodigo(correo.trim().lowercase(), codigo)) {
            is Resultado.Exito -> ResultadoGuardado.Exito(Unit, "")
            else -> fallo(r)
        }

    suspend fun restablecerConCodigo(correo: String, codigo: String, nueva: String, confirmacion: String): ResultadoGuardado<Unit> =
        when (val r = api.restablecerConCodigo(
            com.ecovolt.app.data.remote.RestablecerConCodigoPeticion(correo.trim().lowercase(), codigo, nueva, confirmacion)
        )) {
            is Resultado.Exito -> ResultadoGuardado.Exito(Unit, r.datos.mensaje)
            else -> fallo(r)
        }

}

sealed interface ResultadoRegistro {
    data class Exito(val usuario: Usuario) : ResultadoRegistro
    data object CreadaSinSesion : ResultadoRegistro
    // codigo: el de la API (p. ej. CUENTA_EXISTENTE o GOOGLE_TOKEN_INVALIDO), si lo hubo
    data class Fallo(val motivo: ResultadoGuardado<Nothing>, val codigo: String = "") : ResultadoRegistro
}
