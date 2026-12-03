package com.ecovolt.app.data.remote

import com.ecovolt.app.model.Usuario
import kotlinx.serialization.Serializable

// ---- Formatos del JSON de acceso y cuenta (guía, secciones 5.3 y 6.1). Nombres en camelCase como la API.

@Serializable
data class LoginPeticion(val correo: String, val contrasena: String, val cliente: String = "movil")

@Serializable
data class LoginDatos(
    val token: String,
    val expiraEn: String,
    val usuario: Usuario
)

@Serializable
data class SesionDatos(val usuario: Usuario)

// Inicio de sesión con Google (migración 012)
@Serializable
data class ConfigGoogle(val habilitado: Boolean = false, val clienteWeb: String? = null)

@Serializable
data class GooglePeticion(val idToken: String, val nonce: String, val cliente: String = "movil")

@Serializable
data class VincularGooglePeticion(val idToken: String, val nonce: String)

@Serializable
data class PerfilPeticion(val nombre: String, val apellido: String, val telefono: String?)

@Serializable
data class PerfilDatos(val usuario: Usuario, val mensaje: String = "")

@Serializable
data class CambioContrasenaPeticion(val contrasenaActual: String, val contrasenaNueva: String, val confirmacion: String)

@Serializable
data class RegistroAlumnoPeticion(
    val nombre: String,
    val apellido: String,
    val telefono: String,
    val correo: String,
    val contrasena: String,
    val confirmacion: String,
    val codigoGrupo: String
)

// Alumno con Google (migración 013): sin correo ni contraseña; responde como /auth/login
@Serializable
data class RegistroAlumnoGooglePeticion(
    val idToken: String,
    val nonce: String,
    val nombre: String,
    val apellido: String,
    val telefono: String,
    val codigoGrupo: String,
    val cliente: String = "movil"
)

@Serializable
data class GrupoResumen(val id: Int, val nombre: String, val grado: String = "")

@Serializable
data class RegistroAlumnoDatos(val usuario: Usuario, val grupo: GrupoResumen? = null, val mensaje: String = "")

@Serializable
data class CorreoPeticion(val correo: String)

// Recuperación con código por correo (también crea la primera contraseña de una cuenta de Google)
@Serializable
data class CodigoPeticion(val correo: String, val codigo: String)

@Serializable
data class RestablecerConCodigoPeticion(val correo: String, val codigo: String, val contrasenaNueva: String, val confirmacion: String)

// La API manda un correo antes de responder en estas rutas (bienvenida, código, Google vinculado).
// Con Gmail puede tardar varios segundos, así que se espera más que el límite normal.
private const val TIEMPO_CON_CORREO_MS = 30_000L

// Rutas de acceso y cuenta. Solo arma las peticiones: interpretar el resultado es del repositorio.
class AuthApi(private val api: ApiClient) {

    suspend fun login(correo: String, contrasena: String): Resultado<LoginDatos> =
        api.post("/auth/login", LoginPeticion(correo, contrasena), conToken = false)

    suspend fun logout(): Resultado<SoloMensaje> = api.post("/auth/logout")

    // ---- Google: la API verifica el ID token y responde igual que /auth/login
    suspend fun configuracionGoogle(): Resultado<ConfigGoogle> = api.get("/auth/google/configuracion", conToken = false)

    suspend fun loginGoogle(idToken: String, nonce: String): Resultado<LoginDatos> =
        api.post("/auth/google", GooglePeticion(idToken, nonce), conToken = false, tiempoMs = TIEMPO_CON_CORREO_MS)

    suspend fun vincularGoogle(idToken: String, nonce: String): Resultado<PerfilDatos> =
        api.post("/auth/google/vincular", VincularGooglePeticion(idToken, nonce), tiempoMs = TIEMPO_CON_CORREO_MS)

    suspend fun desvincularGoogle(): Resultado<PerfilDatos> = api.delete("/auth/google/vincular")

    suspend fun yo(): Resultado<SesionDatos> = api.get("/auth/yo")

    suspend fun actualizarPerfil(peticion: PerfilPeticion): Resultado<PerfilDatos> = api.put("/perfil", peticion)

    suspend fun cambiarContrasena(peticion: CambioContrasenaPeticion): Resultado<SoloMensaje> =
        api.post("/auth/cambiar-contrasena", peticion)

    // ---- Sin sesión: cuenta de alumno y recuperación de contraseña

    suspend fun registrarAlumno(peticion: RegistroAlumnoPeticion): Resultado<RegistroAlumnoDatos> =
        api.post("/cuentas/alumnos", peticion, conToken = false, tiempoMs = TIEMPO_CON_CORREO_MS)

    suspend fun registrarAlumnoGoogle(peticion: RegistroAlumnoGooglePeticion): Resultado<LoginDatos> =
        api.post("/cuentas/google/alumnos", peticion, conToken = false, tiempoMs = TIEMPO_CON_CORREO_MS)

    // Responde igual exista o no la cuenta (no revela qué correos están registrados)
    suspend fun enviarCodigo(correo: String): Resultado<SoloMensaje> =
        api.post("/auth/codigo-recuperacion", CorreoPeticion(correo), conToken = false, tiempoMs = TIEMPO_CON_CORREO_MS)

    suspend fun validarCodigo(correo: String, codigo: String): Resultado<kotlinx.serialization.json.JsonElement> =
        api.post("/auth/codigo-recuperacion/validar", CodigoPeticion(correo, codigo), conToken = false)

    suspend fun restablecerConCodigo(peticion: RestablecerConCodigoPeticion): Resultado<SoloMensaje> =
        api.post("/auth/codigo-recuperacion/restablecer", peticion, conToken = false)
}
