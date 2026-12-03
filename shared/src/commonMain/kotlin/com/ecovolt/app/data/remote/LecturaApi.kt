package com.ecovolt.app.data.remote

import com.ecovolt.app.model.AlertaGenerada
import com.ecovolt.app.model.ConsumoCalculado
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.Pagina
import com.ecovolt.app.model.Recordatorios
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.model.UltimasLecturas
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

// POST /lecturas-medidor (guía, sección 6.5). `confirmada` solo se manda al reenviar una lectura atípica.
@Serializable
data class NuevaLectura(
    val uuidCliente: String,
    val tipo: TipoLectura,
    val valorKwh: Double,
    val metodo: MetodoLectura,
    val capturadaEn: String,
    val fotoBase64: String? = null,
    val confirmada: Boolean? = null
)

@Serializable
data class LecturaRegistrada(
    val lectura: Lectura,
    val duplicada: Boolean = false,
    val consumos: List<ConsumoCalculado> = emptyList(),
    val alertas: List<AlertaGenerada> = emptyList(),
    val mensaje: String = ""
)

// POST /lecturas-medidor/sincronizar: varias lecturas guardadas sin conexión (máx. 20 por envío).
// La API responde un resultado por lectura; un error no detiene a las demás.
@Serializable
data class LoteLecturas(val lecturas: List<NuevaLectura>)

@Serializable
data class ErrorSincronizacion(val codigo: String = "", val mensaje: String = "", val campos: Map<String, String> = emptyMap()) {
    // Lo que se le muestra a la persona: el primer error de campo o el mensaje general
    val texto: String get() = campos.values.firstOrNull() ?: mensaje
}

@Serializable
data class ResultadoLecturaSincronizada(
    val uuidCliente: String,
    val ok: Boolean,
    val duplicada: Boolean = false,
    val lectura: Lectura? = null,
    val error: ErrorSincronizacion? = null
)

@Serializable
data class LecturasSincronizadas(val resultados: List<ResultadoLecturaSincronizada> = emptyList())

// Las fotos se suben dentro del JSON: se da más tiempo que a una consulta normal
private const val TIEMPO_SUBIDA_MS = 45_000L
internal const val TIEMPO_LOTE_MS = 90_000L

// Rutas de las lecturas semanales del medidor (Responsable de lectura y Administrativo)
class LecturaApi(private val api: ApiClient) {

    suspend fun registrar(lectura: NuevaLectura): Resultado<LecturaRegistrada> =
        api.pedir(
            HttpMethod.Post, "/lecturas-medidor", serializer<LecturaRegistrada>(),
            api.json.encodeToJsonElement(NuevaLectura.serializer(), lectura), tiempoMs = TIEMPO_SUBIDA_MS
        )

    suspend fun sincronizar(lecturas: List<NuevaLectura>): Resultado<LecturasSincronizadas> =
        api.pedir(
            HttpMethod.Post, "/lecturas-medidor/sincronizar", serializer<LecturasSincronizadas>(),
            api.json.encodeToJsonElement(LoteLecturas.serializer(), LoteLecturas(lecturas)), tiempoMs = TIEMPO_LOTE_MS
        )

    suspend fun ultimas(): Resultado<UltimasLecturas> = api.get("/lecturas-medidor/ultima")

    suspend fun recordatorios(): Resultado<Recordatorios> = api.get("/recordatorios/pendientes")

    suspend fun historial(pagina: Int, porPagina: Int, tipo: TipoLectura?): Resultado<Pagina<Lectura>> {
        val filtro = tipo?.let { "&tipo=" + if (it == TipoLectura.INICIO) "inicio" else "cierre" }.orEmpty()
        return api.get("/lecturas-medidor?pagina=$pagina&porPagina=$porPagina$filtro")
    }

    suspend fun foto(id: Int): Resultado<ByteArray> = api.descargar("/lecturas-medidor/$id/foto")
}
