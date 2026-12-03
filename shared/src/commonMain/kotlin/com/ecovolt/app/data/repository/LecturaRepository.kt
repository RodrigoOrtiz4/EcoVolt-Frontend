package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.data.local.ColaPendientes
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.LecturaApi
import com.ecovolt.app.data.remote.LecturaRegistrada
import com.ecovolt.app.data.remote.NuevaLectura
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.model.EstadoPendiente
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.LecturaPendiente
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.Pagina
import com.ecovolt.app.model.Recordatorios
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.model.UltimasLecturas
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

// Lectura capturada en el teléfono, lista para enviarse. Conserva su uuidCliente: si se reenvía
// (por ejemplo, al confirmar una lectura atípica) la API la reconoce y no la duplica.
class CapturaLectura(
    val uuidCliente: String,
    val tipo: TipoLectura,
    val valorKwh: Double,
    val metodo: MetodoLectura,
    val capturadaEn: String,      // ISO 8601 con zona
    val foto: ByteArray?          // JPG de 200 KB o menos
)

sealed interface ResultadoLectura {
    data class Guardada(val registro: LecturaRegistrada) : ResultadoLectura
    // 409 LECTURA_ATIPICA: menor que la anterior, mayor que una posterior o fuera de lo normal
    data class Atipica(val motivo: String) : ResultadoLectura
    data class Rechazada(val mensaje: String, val campos: Map<String, String>) : ResultadoLectura
    data object SesionVencida : ResultadoLectura
    // No hubo respuesta: la lectura quedó en el teléfono y se enviará después
    data object Pendiente : ResultadoLectura
}

private const val CLAVE_RECORDATORIOS = "recordatorios_lecturas"
private const val CLAVE_ULTIMAS = "ultimas_lecturas"

// Lecturas semanales del medidor contra la API central (a través del backend Ktor).
// Cada lectura se guarda primero en el teléfono (cola sin conexión) y luego se envía; si no hay
// respuesta se queda "pendiente de envío" y el Sincronizador la manda al volver la red.
// Los recordatorios y la última lectura se guardan para poder tomar la lectura sin internet.
class LecturaRepository(
    private val api: LecturaApi,
    private val cola: ColaPendientes,
    private val sesion: SesionStorage,
    private val ajustes: AjustesStorage,
    private val sincronizador: Sincronizador
) {
    private val json = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun registrar(captura: CapturaLectura, confirmada: Boolean = false): ResultadoLectura {
        val usuarioId = sesion.obtener()?.id
        usuarioId?.let {
            cola.guardarLectura(
                it, captura.uuidCliente, captura.tipo, captura.valorKwh, captura.metodo, captura.capturadaEn, captura.foto, confirmada
            )
        }
        val peticion = NuevaLectura(
            uuidCliente = captura.uuidCliente,
            tipo = captura.tipo,
            valorKwh = captura.valorKwh,
            metodo = captura.metodo,
            capturadaEn = captura.capturadaEn,
            fotoBase64 = captura.foto?.let { Base64.encode(it) },
            confirmada = if (confirmada) true else null
        )
        return when (val r = api.registrar(peticion)) {
            is Resultado.Exito -> {
                cola.borrarLectura(captura.uuidCliente)
                // Hay red: de paso se envía lo que hubiera quedado pendiente
                sincronizador.enviarEnSegundoPlano()
                ResultadoLectura.Guardada(r.datos)
            }
            is Resultado.Rechazo -> when {
                // Se queda en la cola "por confirmar" hasta que la persona decida
                r.codigo == "LECTURA_ATIPICA" -> {
                    cola.marcarLectura(captura.uuidCliente, EstadoPendiente.POR_CONFIRMAR, r.mensaje)
                    ResultadoLectura.Atipica(r.mensaje)
                }
                // Error del servidor: se reintenta después
                r.estado >= 500 -> {
                    sincronizador.programarEnvio()
                    ResultadoLectura.Pendiente
                }
                // Dato inválido: sigue en pantalla para corregirlo, no en la cola
                else -> {
                    cola.borrarLectura(captura.uuidCliente)
                    ResultadoLectura.Rechazada(r.mensaje, r.campos)
                }
            }
            // Se conserva en la cola: se enviará al volver a iniciar sesión
            is Resultado.NoAutenticado -> ResultadoLectura.SesionVencida
            is Resultado.SinConexion -> if (usuarioId != null) {
                sincronizador.programarEnvio()
                ResultadoLectura.Pendiente
            } else {
                ResultadoLectura.SesionVencida
            }
        }
    }

    // ---------------------------------------------------------------- Pendientes de envío

    fun pendientes(): Flow<List<LecturaPendiente>> =
        sesion.obtener()?.id?.let { cola.lecturas(it) } ?: flowOf(emptyList())

    // El Sincronizador está enviando la cola (para mostrar "Enviando...")
    val enviando: StateFlow<Boolean> get() = sincronizador.enviando

    suspend fun enviarPendientes(): ResumenEnvio = sincronizador.enviarPendientes()

    // "Sí, es correcta" desde la lista de pendientes: se marca confirmada y se envía
    suspend fun confirmarPendiente(uuidCliente: String): ResumenEnvio {
        cola.confirmarLectura(uuidCliente)
        return sincronizador.enviarPendientes()
    }

    fun descartarPendiente(uuidCliente: String) = cola.borrarLectura(uuidCliente)

    // ---------------------------------------------------------------- Consultas (con caché)

    suspend fun ultimas(): Resultado<UltimasLecturas> {
        val r = api.ultimas()
        if (r is Resultado.Exito) ajustes.guardar(CLAVE_ULTIMAS, json.encodeToString(UltimasLecturas.serializer(), r.datos))
        return r
    }

    suspend fun recordatorios(): Resultado<Recordatorios> {
        val r = api.recordatorios()
        if (r is Resultado.Exito) ajustes.guardar(CLAVE_RECORDATORIOS, json.encodeToString(Recordatorios.serializer(), r.datos))
        return r
    }

    // Lo último que se supo (para trabajar sin internet)
    fun ultimasGuardadas(): UltimasLecturas? =
        ajustes.leer(CLAVE_ULTIMAS)?.let { runCatching { json.decodeFromString(UltimasLecturas.serializer(), it) }.getOrNull() }

    fun recordatoriosGuardados(): Recordatorios? =
        ajustes.leer(CLAVE_RECORDATORIOS)?.let { runCatching { json.decodeFromString(Recordatorios.serializer(), it) }.getOrNull() }

    suspend fun historial(pagina: Int, tipo: TipoLectura?, porPagina: Int = 20): Resultado<Pagina<Lectura>> =
        api.historial(pagina, porPagina, tipo)

    suspend fun foto(id: Int): Resultado<ByteArray> = api.foto(id)
}
