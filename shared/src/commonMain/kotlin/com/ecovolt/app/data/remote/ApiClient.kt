package com.ecovolt.app.data.remote

import com.ecovolt.app.config.ConfigServidor
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.serializer
import kotlin.coroutines.cancellation.CancellationException

// Resultado de una llamada a la API. Las pantallas nunca ven excepciones de red.
sealed interface Resultado<out T> {
    data class Exito<T>(val datos: T) : Resultado<T>

    // El servidor respondió con { ok:false, error }. `mensaje` y `campos` ya vienen redactados
    // por la API con la voz de la guía: se muestran tal cual (campos debajo de cada campo).
    data class Rechazo(
        val estado: Int,
        val codigo: String,
        val mensaje: String,
        val campos: Map<String, String> = emptyMap()
    ) : Resultado<Nothing>

    // El token ya no sirve (venció o se cerró desde otro dispositivo): hay que volver al login
    data class NoAutenticado(val mensaje: String) : Resultado<Nothing>

    // No hubo respuesta: sin internet, servidor apagado o la API central no contesta
    data class SinConexion(val mensaje: String) : Resultado<Nothing>
}

const val MENSAJE_SIN_CONEXION = "No se pudo conectar con el servidor. Revisa tu conexión e intenta de nuevo."
private const val MENSAJE_RESPUESTA_RARA = "El servidor respondió algo inesperado. Intenta de nuevo en unos minutos."

// Único cliente de la API (a través del backend Ktor, que la reenvía a la API PHP).
// Convierte { ok, datos } / { ok:false, error } en un Resultado tipado, pone el token en cada
// llamada y avisa a la app (alSesionVencida) cuando el servidor rechaza el token.
// Nunca registra contraseñas ni tokens.
class ApiClient(
    private val client: HttpClient,
    private val config: ConfigServidor,
    private val token: () -> String?,
    private val alSesionVencida: () -> Unit
) {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    suspend fun <T> pedir(
        metodo: HttpMethod,
        ruta: String,
        serializador: KSerializer<T>,
        cuerpo: JsonElement? = null,
        conToken: Boolean = true,
        tiempoMs: Long? = null
    ): Resultado<T> {
        val tokenActual = if (conToken) token() else null
        val texto: String
        val estado: Int
        try {
            val respuesta = client.request(config.urlApi + ruta) {
                method = metodo
                header(HttpHeaders.Accept, ContentType.Application.Json.toString())
                if (tokenActual != null) header(HttpHeaders.Authorization, "Bearer $tokenActual")
                if (cuerpo != null) {
                    contentType(ContentType.Application.Json)
                    setBody(json.encodeToString(JsonElement.serializer(), cuerpo))
                }
                if (tiempoMs != null) timeout { requestTimeoutMillis = tiempoMs }
            }
            estado = respuesta.status.value
            texto = respuesta.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Resultado.SinConexion(MENSAJE_SIN_CONEXION)
        }
        return interpretar(estado, texto, serializador, tokenActual != null)
    }

    // Descarga un archivo (por ejemplo, la foto de una lectura). Si la API responde un error en JSON
    // se interpreta igual que en `pedir`.
    suspend fun descargar(ruta: String): Resultado<ByteArray> {
        val tokenActual = token()
        try {
            val respuesta = client.request(config.urlApi + ruta) {
                method = HttpMethod.Get
                if (tokenActual != null) header(HttpHeaders.Authorization, "Bearer $tokenActual")
            }
            val tipo = respuesta.headers[HttpHeaders.ContentType].orEmpty()
            if (respuesta.status.value == 200 && !tipo.startsWith("application/json")) {
                return Resultado.Exito(respuesta.readRawBytes())
            }
            return interpretar(respuesta.status.value, respuesta.bodyAsText(), kotlinx.serialization.serializer<ByteArray>(), tokenActual != null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Resultado.SinConexion(MENSAJE_SIN_CONEXION)
        }
    }

    private fun <T> interpretar(estado: Int, texto: String, serializador: KSerializer<T>, conToken: Boolean): Resultado<T> {
        // 204 sin cuerpo (por ejemplo, marcar un aviso como leído): éxito sin datos
        if (estado == 204 || (estado in 200..299 && texto.isBlank())) {
            @Suppress("UNCHECKED_CAST")
            return Resultado.Exito(
                runCatching { json.decodeFromJsonElement(serializador, JsonObject(emptyMap())) }.getOrElse { Unit as T }
            )
        }
        val sobre = try {
            json.parseToJsonElement(texto).jsonObject
        } catch (e: Exception) {
            return Resultado.Rechazo(estado, "RESPUESTA_INVALIDA", MENSAJE_RESPUESTA_RARA)
        }

        if (sobre["ok"]?.jsonPrimitive?.booleanOrNull == true) {
            return try {
                Resultado.Exito(json.decodeFromJsonElement(serializador, sobre["datos"] ?: JsonNull))
            } catch (e: Exception) {
                Resultado.Rechazo(estado, "RESPUESTA_INVALIDA", MENSAJE_RESPUESTA_RARA)
            }
        }

        val error = sobre["error"] as? JsonObject
        val codigo = error?.get("codigo")?.jsonPrimitive?.contentOrNull ?: "ERROR"
        val mensaje = error?.get("mensaje")?.jsonPrimitive?.contentOrNull ?: MENSAJE_RESPUESTA_RARA
        val campos = (error?.get("campos") as? JsonObject)
            ?.mapNotNull { (campo, valor) -> valor.jsonPrimitive.contentOrNull?.let { campo to it } }
            ?.toMap()
            .orEmpty()

        return when {
            codigo == "NO_AUTENTICADO" -> {
                if (conToken) alSesionVencida()
                Resultado.NoAutenticado(mensaje)
            }
            // El backend Ktor no pudo hablar con la API central: para la persona es "sin conexión"
            codigo == "SERVIDOR_NO_DISPONIBLE" -> Resultado.SinConexion(mensaje)
            else -> Resultado.Rechazo(estado, codigo, mensaje, campos)
        }
    }

    // Atajos tipados: api.get<Usuario>("/auth/yo"), api.post<LoginDatos>("/auth/login", peticion)
    suspend inline fun <reified T> get(ruta: String, conToken: Boolean = true): Resultado<T> =
        pedir(HttpMethod.Get, ruta, serializer<T>(), conToken = conToken)

    suspend inline fun <reified T, reified C> post(ruta: String, cuerpo: C, conToken: Boolean = true, tiempoMs: Long? = null): Resultado<T> =
        pedir(HttpMethod.Post, ruta, serializer<T>(), json.encodeToJsonElement(serializer<C>(), cuerpo), conToken, tiempoMs)

    suspend inline fun <reified T> post(ruta: String): Resultado<T> =
        pedir(HttpMethod.Post, ruta, serializer<T>())

    suspend inline fun <reified T, reified C> put(ruta: String, cuerpo: C): Resultado<T> =
        pedir(HttpMethod.Put, ruta, serializer<T>(), json.encodeToJsonElement(serializer<C>(), cuerpo))

    suspend inline fun <reified T> delete(ruta: String): Resultado<T> =
        pedir(HttpMethod.Delete, ruta, serializer<T>())
}

// Respuestas que solo traen un mensaje ({ mensaje: "¡Contraseña actualizada!" })
@kotlinx.serialization.Serializable
data class SoloMensaje(val mensaje: String = "")
