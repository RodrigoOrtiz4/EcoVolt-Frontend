package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.AuthApi
import com.ecovolt.app.data.remote.RegistroRequest
import com.ecovolt.app.data.remote.RespuestaAuth
import com.ecovolt.app.data.remote.RespuestaPregunta
import com.ecovolt.app.model.Usuario
import kotlin.coroutines.cancellation.CancellationException

sealed interface ResultadoLogin {
    data class Exito(val usuario: Usuario) : ResultadoLogin
    // intentosRestantes: cuántos intentos quedan antes de que el servidor bloquee el usuario un rato
    data class CredencialesInvalidas(val intentosRestantes: Int?) : ResultadoLogin
    data class Bloqueado(val mensaje: String) : ResultadoLogin
    data class Error(val mensaje: String) : ResultadoLogin
}

sealed interface ResultadoRegistro {
    data class Exito(val usuario: Usuario) : ResultadoRegistro
    data object UsuarioExistente : ResultadoRegistro
    // Errores por campo que mandó el servidor ("codigo_grupo", "respuesta"...)
    data class Rechazado(val mensaje: String, val errores: Map<String, String>) : ResultadoRegistro
    data class Error(val mensaje: String) : ResultadoRegistro
}

sealed interface ResultadoPregunta {
    data class Encontrada(val pregunta: String) : ResultadoPregunta
    data class NoDisponible(val mensaje: String) : ResultadoPregunta   // no existe o no tiene pregunta
    data class Error(val mensaje: String) : ResultadoPregunta
}

sealed interface ResultadoRecuperacion {
    data object Exito : ResultadoRecuperacion
    data class Rechazado(val mensaje: String, val errores: Map<String, String>, val intentosRestantes: Int?) : ResultadoRecuperacion
    data class Bloqueado(val mensaje: String) : ResultadoRecuperacion
    data class Error(val mensaje: String) : ResultadoRecuperacion
}

sealed interface ResultadoCambioContrasena {
    data object Exito : ResultadoCambioContrasena
    // Errores por campo que mandó el servidor ("actual", "nueva")
    data class Rechazado(val mensaje: String, val errores: Map<String, String>) : ResultadoCambioContrasena
    data object SesionVencida : ResultadoCambioContrasena
    data class Error(val mensaje: String) : ResultadoCambioContrasena
}

private const val SIN_SERVIDOR = "No se pudo conectar con el servidor. Revisa tu conexión e intenta de nuevo."

// Lógica del login, del registro y del cambio de contraseña. No valida contraseñas ni guarda
// usuarios: eso lo hace el backend. Aquí solo se envían los datos, se interpreta la respuesta
// y se recuerda la sesión.
class AuthRepository(
    private val api: AuthApi,
    private val sesion: SesionStorage
) {

    suspend fun iniciarSesion(usuario: String, contrasena: String): ResultadoLogin {
        val respuesta = try {
            api.login(usuario.trim(), contrasena)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return ResultadoLogin.Error(SIN_SERVIDOR)
        }

        return when (respuesta) {
            is RespuestaAuth.Aceptada -> {
                sesion.guardar(respuesta.datos.usuario, respuesta.datos.token)
                ResultadoLogin.Exito(respuesta.datos.usuario)
            }
            is RespuestaAuth.Rechazada -> when (respuesta.codigo) {
                401 -> ResultadoLogin.CredencialesInvalidas(respuesta.intentosRestantes)
                429 -> ResultadoLogin.Bloqueado(respuesta.mensaje)
                else -> ResultadoLogin.Error(respuesta.mensaje)
            }
        }
    }

    // Registro de alumnos con el código de su grupo. El rol lo decide el servidor (siempre ALUMNO).
    suspend fun registrar(
        nombre: String,
        usuario: String,
        contrasena: String,
        codigoGrupo: String,
        pregunta: String,
        respuesta: String
    ): ResultadoRegistro {
        val datos = RegistroRequest(
            nombre = nombre.trim(),
            usuario = usuario.trim(),
            contrasena = contrasena,
            codigoGrupo = codigoGrupo.trim().uppercase(),
            pregunta = pregunta,
            respuesta = respuesta.trim()
        )
        val respuestaServidor = try {
            api.registrar(datos)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return ResultadoRegistro.Error(SIN_SERVIDOR)
        }

        return when (respuestaServidor) {
            is RespuestaAuth.Aceptada -> {
                // Al terminar el registro la persona entra directo, sin volver a escribir sus datos
                sesion.guardar(respuestaServidor.datos.usuario, respuestaServidor.datos.token)
                ResultadoRegistro.Exito(respuestaServidor.datos.usuario)
            }
            is RespuestaAuth.Rechazada -> when (respuestaServidor.codigo) {
                409 -> ResultadoRegistro.UsuarioExistente
                400 -> ResultadoRegistro.Rechazado(respuestaServidor.mensaje, respuestaServidor.errores)
                else -> ResultadoRegistro.Error(respuestaServidor.mensaje)
            }
        }
    }

    // Recuperar contraseña, paso 1: obtener la pregunta de seguridad del alumno
    suspend fun preguntaSeguridad(usuario: String): ResultadoPregunta {
        val respuesta = try {
            api.preguntaSeguridad(usuario.trim())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return ResultadoPregunta.Error(SIN_SERVIDOR)
        }
        return when (respuesta) {
            is RespuestaPregunta.Encontrada -> ResultadoPregunta.Encontrada(respuesta.pregunta)
            is RespuestaPregunta.Rechazada ->
                if (respuesta.rechazo.codigo == 404) ResultadoPregunta.NoDisponible(respuesta.rechazo.mensaje)
                else ResultadoPregunta.Error(respuesta.rechazo.mensaje)
        }
    }

    // Recuperar contraseña, paso 2: respuesta correcta → contraseña nueva (cierra las sesiones abiertas)
    suspend fun recuperarContrasena(usuario: String, respuesta: String, nueva: String): ResultadoRecuperacion {
        val rechazo = try {
            api.recuperarContrasena(usuario.trim(), respuesta.trim(), nueva)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return ResultadoRecuperacion.Error(SIN_SERVIDOR)
        }
        return when {
            rechazo == null -> ResultadoRecuperacion.Exito
            rechazo.codigo == 429 -> ResultadoRecuperacion.Bloqueado(rechazo.mensaje)
            rechazo.codigo == 400 || rechazo.codigo == 401 ->
                ResultadoRecuperacion.Rechazado(rechazo.mensaje, rechazo.errores, rechazo.intentosRestantes)
            else -> ResultadoRecuperacion.Error(rechazo.mensaje)
        }
    }

    // Si el servidor acepta, cierra la sesión en todos los dispositivos (también en este):
    // hay que volver a entrar con la contraseña nueva.
    suspend fun cambiarContrasena(actual: String, nueva: String): ResultadoCambioContrasena {
        val token = sesion.obtenerToken() ?: return ResultadoCambioContrasena.SesionVencida
        val rechazo = try {
            api.cambiarContrasena(token, actual, nueva)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return ResultadoCambioContrasena.Error(SIN_SERVIDOR)
        }
        return when {
            rechazo == null -> {
                sesion.cerrar()
                ResultadoCambioContrasena.Exito
            }
            rechazo.codigo == 401 -> ResultadoCambioContrasena.SesionVencida
            rechazo.codigo == 400 -> ResultadoCambioContrasena.Rechazado(rechazo.mensaje, rechazo.errores)
            else -> ResultadoCambioContrasena.Error(rechazo.mensaje)
        }
    }

    // Una sesión sin token (guardada por una versión anterior de la app) no sirve con el backend:
    // se trata como si no hubiera sesión y se pide iniciar de nuevo.
    fun sesionActual(): Usuario? =
        if (sesion.obtenerToken() == null) null else sesion.obtener()

    fun cerrarSesion() = sesion.cerrar()
}
