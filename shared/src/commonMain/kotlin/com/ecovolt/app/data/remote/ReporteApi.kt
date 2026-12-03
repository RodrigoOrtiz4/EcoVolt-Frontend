package com.ecovolt.app.data.remote

import com.ecovolt.app.model.Area
import com.ecovolt.app.model.EstatusReporte
import com.ecovolt.app.model.Pagina
import com.ecovolt.app.model.Reporte
import com.ecovolt.app.model.ResumenReportes
import com.ecovolt.app.model.TipoReporte
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

// POST /reportes (guía, sección 6.6). La foto es obligatoria y viaja en Base64 dentro del JSON.
@Serializable
data class NuevoReporte(
    val uuidCliente: String,
    val tipo: TipoReporte,
    val areaId: Int,
    val descripcion: String,
    val capturadoEn: String,
    val fotoBase64: String
)

@Serializable
data class ReporteRegistrado(val reporte: Reporte, val duplicado: Boolean = false, val mensaje: String = "")

// Respuesta de PUT /reportes/{id}/estatus: el detalle actualizado y "¡Estatus actualizado!"
@Serializable
data class EstatusCambiado(val reporte: Reporte, val mensaje: String = "")

// POST /reportes/sincronizar: reportes guardados sin conexión (máx. 10 por envío)
@Serializable
data class LoteReportes(val reportes: List<NuevoReporte>)

@Serializable
data class ResultadoReporteSincronizado(
    val uuidCliente: String,
    val ok: Boolean,
    val duplicado: Boolean = false,
    val reporte: Reporte? = null,
    val error: ErrorSincronizacion? = null
)

@Serializable
data class ReportesSincronizados(val resultados: List<ResultadoReporteSincronizado> = emptyList())

@Serializable
data class CambioEstatusPeticion(val estatus: EstatusReporte, val comentario: String? = null)

private const val TIEMPO_SUBIDA_MS = 45_000L

// Rutas de los reportes de desperdicio y fallas
class ReporteApi(private val api: ApiClient) {

    suspend fun areas(): Resultado<List<Area>> = api.get("/areas")

    suspend fun crear(reporte: NuevoReporte): Resultado<ReporteRegistrado> =
        api.pedir(
            HttpMethod.Post, "/reportes", serializer<ReporteRegistrado>(),
            api.json.encodeToJsonElement(NuevoReporte.serializer(), reporte), tiempoMs = TIEMPO_SUBIDA_MS
        )

    suspend fun sincronizar(reportes: List<NuevoReporte>): Resultado<ReportesSincronizados> =
        api.pedir(
            HttpMethod.Post, "/reportes/sincronizar", serializer<ReportesSincronizados>(),
            api.json.encodeToJsonElement(LoteReportes.serializer(), LoteReportes(reportes)), tiempoMs = TIEMPO_LOTE_MS
        )

    // Administrativo y Operativo reciben todos; los demás, solo los suyos (lo decide la API)
    suspend fun listar(pagina: Int, porPagina: Int, estatus: EstatusReporte?): Resultado<Pagina<Reporte>> {
        val filtro = estatus?.let { "&estatus=" + api.json.encodeToJsonElement(EstatusReporte.serializer(), it).toString().trim('"') }.orEmpty()
        return api.get("/reportes?pagina=$pagina&porPagina=$porPagina$filtro")
    }

    suspend fun resumen(): Resultado<ResumenReportes> = api.get("/reportes/resumen")

    suspend fun detalle(id: Int): Resultado<Reporte> = api.get("/reportes/$id")

    suspend fun foto(id: Int): Resultado<ByteArray> = api.descargar("/reportes/$id/foto")

    // Responde el detalle ya actualizado, con su historial
    suspend fun cambiarEstatus(id: Int, estatus: EstatusReporte, comentario: String?): Resultado<EstatusCambiado> =
        api.put("/reportes/$id/estatus", CambioEstatusPeticion(estatus, comentario))
}
