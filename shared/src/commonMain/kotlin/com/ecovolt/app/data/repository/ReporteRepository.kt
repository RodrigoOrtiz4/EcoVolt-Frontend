package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.data.local.ColaPendientes
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.EstatusCambiado
import com.ecovolt.app.data.remote.NuevoReporte
import com.ecovolt.app.data.remote.ReporteApi
import com.ecovolt.app.data.remote.ReporteRegistrado
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.model.Area
import com.ecovolt.app.model.EstatusReporte
import com.ecovolt.app.model.Pagina
import com.ecovolt.app.model.PersonaReporte
import com.ecovolt.app.model.ReportePendiente
import com.ecovolt.app.model.Reporte
import com.ecovolt.app.model.ResumenReportes
import com.ecovolt.app.model.TipoReporte
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

// Reporte capturado en el teléfono, listo para enviarse. Conserva su uuidCliente para que la API
// no lo duplique si se reenvía.
class CapturaReporte(
    val uuidCliente: String,
    val tipo: TipoReporte,
    val area: Area,
    val descripcion: String,
    val capturadoEn: String,
    val foto: ByteArray
)

sealed interface ResultadoReporte {
    data class Enviado(val registro: ReporteRegistrado) : ResultadoReporte
    data class Rechazado(val mensaje: String, val campos: Map<String, String>) : ResultadoReporte
    data object SesionVencida : ResultadoReporte
    // No hubo respuesta: quedó guardado en el teléfono "pendiente de envío" (se muestra con id 0)
    data class Pendiente(val reporte: Reporte) : ResultadoReporte
}

private const val CLAVE_AREAS = "areas_reportes"

// Reportes de desperdicio y fallas contra la API central.
// Las áreas se guardan en el teléfono para llenar el formulario aunque no haya internet.
// Cada reporte se guarda primero en el teléfono (cola sin conexión, RF-040) y luego se envía;
// si no hay respuesta se queda "pendiente de envío" y el Sincronizador lo manda después.
class ReporteRepository(
    private val api: ReporteApi,
    private val ajustes: AjustesStorage,
    private val cola: ColaPendientes,
    private val sesion: SesionStorage,
    private val sincronizador: Sincronizador
) {

    private val json = Json { ignoreUnknownKeys = true }
    private val serializadorAreas = ListSerializer(Area.serializer())

    // Fotos ya descargadas (id del reporte → bytes) para no pedirlas otra vez. Viven en memoria.
    private val fotos = mutableMapOf<Int, ByteArray>()

    fun areasGuardadas(): List<Area> =
        ajustes.leer(CLAVE_AREAS)?.let { runCatching { json.decodeFromString(serializadorAreas, it) }.getOrNull() }.orEmpty()

    suspend fun areas(): Resultado<List<Area>> {
        val r = api.areas()
        if (r is Resultado.Exito) ajustes.guardar(CLAVE_AREAS, json.encodeToString(serializadorAreas, r.datos))
        return r
    }

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun enviar(captura: CapturaReporte): ResultadoReporte {
        val usuario = sesion.obtener()
        usuario?.let {
            cola.guardarReporte(
                it.id, captura.uuidCliente, captura.tipo, captura.area, captura.descripcion.trim(), captura.capturadoEn, captura.foto
            )
        }
        val peticion = NuevoReporte(
            uuidCliente = captura.uuidCliente,
            tipo = captura.tipo,
            areaId = captura.area.id,
            descripcion = captura.descripcion.trim(),
            capturadoEn = captura.capturadoEn,
            fotoBase64 = Base64.encode(captura.foto)
        )
        return when (val r = api.crear(peticion)) {
            is Resultado.Exito -> {
                cola.borrarReporte(captura.uuidCliente)
                fotos[r.datos.reporte.id] = captura.foto // ya la tenemos: no hace falta descargarla
                sincronizador.enviarEnSegundoPlano()
                ResultadoReporte.Enviado(r.datos)
            }
            // Error del servidor: se queda en la cola para reintentar
            is Resultado.Rechazo -> if (r.estado >= 500 && usuario != null) {
                sincronizador.programarEnvio()
                ResultadoReporte.Pendiente(comoPendiente(captura, usuario.id, usuario.nombreCompleto))
            } else {
                // Dato inválido: sigue en el formulario para corregirlo, no en la cola
                cola.borrarReporte(captura.uuidCliente)
                ResultadoReporte.Rechazado(r.mensaje, r.campos)
            }
            // Se conserva en la cola: se enviará al volver a iniciar sesión
            is Resultado.NoAutenticado -> ResultadoReporte.SesionVencida
            is Resultado.SinConexion -> if (usuario != null) {
                sincronizador.programarEnvio()
                ResultadoReporte.Pendiente(comoPendiente(captura, usuario.id, usuario.nombreCompleto))
            } else {
                ResultadoReporte.SesionVencida
            }
        }
    }

    private fun comoPendiente(captura: CapturaReporte, usuarioId: Int, nombre: String) = Reporte(
        id = 0,
        uuidCliente = captura.uuidCliente,
        tipo = captura.tipo,
        area = captura.area,
        descripcion = captura.descripcion.trim(),
        tieneFoto = true,
        capturadoEn = captura.capturadoEn,
        estatus = EstatusReporte.PENDIENTE_DE_ENVIO,
        reportadoPor = PersonaReporte(usuarioId, nombre)
    )

    // ---------------------------------------------------------------- Pendientes de envío

    fun pendientes(): Flow<List<ReportePendiente>> =
        sesion.obtener()?.id?.let { cola.reportes(it) } ?: flowOf(emptyList())

    suspend fun enviarPendientes(): ResumenEnvio = sincronizador.enviarPendientes()
    // El Sincronizador está enviando la cola (para mostrar "Enviando...")
    val enviando: StateFlow<Boolean> get() = sincronizador.enviando

    fun descartarPendiente(uuidCliente: String) = cola.borrarReporte(uuidCliente)

    suspend fun reportes(pagina: Int, estatus: EstatusReporte?, porPagina: Int = 20): Resultado<Pagina<Reporte>> =
        api.listar(pagina, porPagina, estatus)

    suspend fun resumen(): Resultado<ResumenReportes> = api.resumen()

    suspend fun detalle(id: Int): Resultado<Reporte> = api.detalle(id)

    suspend fun cambiarEstatus(id: Int, estatus: EstatusReporte, comentario: String?): Resultado<EstatusCambiado> =
        api.cambiarEstatus(id, estatus, comentario?.trim()?.ifEmpty { null })

    // Primero busca en las ya descargadas; si no está, la pide a la API y la recuerda
    suspend fun foto(id: Int): Resultado<ByteArray> {
        fotos[id]?.let { return Resultado.Exito(it) }
        val r = api.foto(id)
        if (r is Resultado.Exito) fotos[id] = r.datos
        return r
    }
}
