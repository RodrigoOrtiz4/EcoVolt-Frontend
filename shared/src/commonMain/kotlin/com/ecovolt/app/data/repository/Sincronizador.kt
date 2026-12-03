package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.ColaPendientes
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.ErrorSincronizacion
import com.ecovolt.app.data.remote.LecturaApi
import com.ecovolt.app.data.remote.NuevaLectura
import com.ecovolt.app.data.remote.NuevoReporte
import com.ecovolt.app.data.remote.ReporteApi
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.db.Lectura_pendiente
import com.ecovolt.app.db.Reporte_pendiente
import com.ecovolt.app.model.EstadoPendiente
import com.ecovolt.app.model.metodoLecturaDe
import com.ecovolt.app.model.tipoLecturaDe
import com.ecovolt.app.model.tipoReporteDe
import com.ecovolt.app.service.EnvioAutomatico
import com.ecovolt.app.service.MonitorRed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

// Resultado de un envío de pendientes
data class ResumenEnvio(
    val enviados: Int = 0,
    val porConfirmar: Int = 0,
    val rechazados: Int = 0,
    val sinConexion: Boolean = false,  // quedó algo sin enviar porque no hubo respuesta
    val nada: Boolean = false,         // no había nada por enviar
    val lecturas: Int = 0,             // de los enviados, cuántos eran lecturas
    val reportes: Int = 0              // y cuántos reportes
) {
    val mensaje: String get() = when {
        nada -> "No hay pendientes por enviar."
        sinConexion && enviados == 0 -> "Sin conexión. Tus pendientes siguen guardados y se enviarán después."
        sinConexion -> "${seEnviaron()} Los demás se enviarán cuando vuelva la conexión."
        porConfirmar + rechazados > 0 -> (if (enviados > 0) "${seEnviaron()} " else "") + "Revisa los que necesitan tu atención."
        else -> "¡Pendientes enviados!"
    }
    private fun seEnviaron() = if (enviados == 1) "Se envió 1." else "Se enviaron $enviados."
    val exito: Boolean get() = !sinConexion && porConfirmar + rechazados == 0 && !nada

    // Título y texto de la notificación cuando se enviaron solos al volver la conexión (null: nada que avisar)
    val avisoAutomatico: Pair<String, String>? get() {
        if (nada || enviados + porConfirmar + rechazados == 0) return null
        val partes = listOfNotNull(
            cuantos(lecturas, "1 lectura", "lecturas"),
            cuantos(reportes, "1 reporte", "reportes")
        )
        val titulo = if (porConfirmar + rechazados > 0) "Revisa tus pendientes" else "Se enviaron tus pendientes"
        val texto = buildList {
            if (partes.isNotEmpty()) add(partes.joinToString(" y ") + (if (enviados == 1) " se envió" else " se enviaron") + " al volver la conexión.")
            if (porConfirmar == 1) add("1 lectura necesita tu confirmación.")
            if (porConfirmar > 1) add("$porConfirmar lecturas necesitan tu confirmación.")
            if (rechazados == 1) add("1 no se pudo enviar.")
            if (rechazados > 1) add("$rechazados no se pudieron enviar.")
            if (sinConexion) add("Los demás se enviarán después.")
        }.joinToString(" ")
        return titulo to texto
    }

    private fun cuantos(n: Int, uno: String, varios: String): String? = when (n) {
        0 -> null
        1 -> uno
        else -> "$n $varios"
    }
}

// Límites de la API por envío (guía 5.1 y 6.5): 20 lecturas o 10 reportes, y el cuerpo no pasa de 4 MB.
// Se deja margen: cada lote lleva como máximo 3 MB de fotos en Base64.
private const val MAX_LECTURAS = 20
private const val MAX_REPORTES = 10
private const val MAX_BYTES_LOTE = 3_000_000

// Envía la cola sin conexión con POST /lecturas-medidor/sincronizar y /reportes/sincronizar.
// Se dispara solo al volver la red, al abrir la app o iniciar sesión, y con el botón "Enviar pendientes".
// Si no hay conexión, deja programado el envío con la plataforma (EnvioAutomatico): se hace en cuanto
// vuelva la red aunque la app esté cerrada, y avisa con una notificación.
// Reintentar es seguro: la API reconoce el uuidCliente y responde duplicada/duplicado.
class Sincronizador(
    private val cola: ColaPendientes,
    private val lecturaApi: LecturaApi,
    private val reporteApi: ReporteApi,
    private val sesion: SesionStorage,
    private val red: MonitorRed,
    private val envioAutomatico: EnvioAutomatico = EnvioAutomatico.Ninguno
) {
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val candado = Mutex()
    private var iniciado = false

    private val _enviando = MutableStateFlow(false)
    val enviando: StateFlow<Boolean> = _enviando.asStateFlow()

    // Se llama una vez al abrir la app: cada vez que vuelve la red, se intenta enviar
    fun iniciar() {
        if (iniciado) return
        iniciado = true
        alcance.launch {
            red.conectado.collect { conectado -> if (conectado) enviarPendientes(avisar = true) }
        }
    }

    fun enviarEnSegundoPlano() {
        alcance.launch { enviarPendientes(avisar = true) }
    }

    // Una captura quedó en la cola sin poder enviarse: se enviará en cuanto vuelva la red
    fun programarEnvio() = envioAutomatico.programar()

    // avisar = true cuando se envía solo (no con el botón): avisa con una notificación lo que se envió
    suspend fun enviarPendientes(avisar: Boolean = false): ResumenEnvio {
        val resumen = enviarCola()
        if (resumen.sinConexion) envioAutomatico.programar()
        if (avisar && resumen.avisoAutomatico != null) envioAutomatico.avisar(resumen)
        return resumen
    }

    private suspend fun enviarCola(): ResumenEnvio {
        val usuarioId = sesion.obtener()?.id ?: return ResumenEnvio(nada = true)
        if (sesion.obtenerToken() == null) return ResumenEnvio(nada = true)
        return candado.withLock {
            _enviando.value = true
            try {
                val lecturas = cola.lecturasPorEnviar(usuarioId)
                val reportes = cola.reportesPorEnviar(usuarioId)
                if (lecturas.isEmpty() && reportes.isEmpty()) return@withLock ResumenEnvio(nada = true)
                var resumen = ResumenEnvio()
                // Primero las lecturas, en orden de captura (así se calculan bien los consumos)
                for (lote in lotes(lecturas, MAX_LECTURAS) { it.foto?.size ?: 0 }) {
                    resumen = enviarLecturas(lote, resumen)
                    if (resumen.sinConexion) break
                }
                if (!resumen.sinConexion) {
                    for (lote in lotes(reportes, MAX_REPORTES) { it.foto.size }) {
                        resumen = enviarReportes(lote, resumen)
                        if (resumen.sinConexion) break
                    }
                }
                resumen
            } finally {
                _enviando.value = false
            }
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun enviarLecturas(lote: List<Lectura_pendiente>, previo: ResumenEnvio): ResumenEnvio {
        val peticiones = lote.map {
            NuevaLectura(
                uuidCliente = it.uuid_cliente,
                tipo = tipoLecturaDe(it.tipo),
                valorKwh = it.valor_kwh,
                metodo = metodoLecturaDe(it.metodo),
                capturadaEn = it.capturada_en,
                fotoBase64 = it.foto?.let { foto -> Base64.encode(foto) },
                confirmada = if (it.confirmada == 1L) true else null
            )
        }
        return when (val r = lecturaApi.sincronizar(peticiones)) {
            is Resultado.Exito -> {
                var resumen = previo
                r.datos.resultados.forEach { res ->
                    resumen = when {
                        res.ok -> { cola.borrarLectura(res.uuidCliente); resumen.copy(enviados = resumen.enviados + 1, lecturas = resumen.lecturas + 1) }
                        res.error?.codigo == "LECTURA_ATIPICA" -> {
                            cola.marcarLectura(res.uuidCliente, EstadoPendiente.POR_CONFIRMAR, res.error.mensaje)
                            resumen.copy(porConfirmar = resumen.porConfirmar + 1)
                        }
                        else -> {
                            cola.marcarLectura(res.uuidCliente, EstadoPendiente.RECHAZADO, textoDe(res.error))
                            resumen.copy(rechazados = resumen.rechazados + 1)
                        }
                    }
                }
                resumen
            }
            is Resultado.Rechazo -> if (r.estado >= 500) previo.copy(sinConexion = true) else {
                lote.forEach { cola.marcarLectura(it.uuid_cliente, EstadoPendiente.RECHAZADO, r.campos.values.firstOrNull() ?: r.mensaje) }
                previo.copy(rechazados = previo.rechazados + lote.size)
            }
            // Sin sesión o sin respuesta: todo se queda en la cola para la próxima vez
            is Resultado.SinConexion, is Resultado.NoAutenticado -> previo.copy(sinConexion = true)
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    private suspend fun enviarReportes(lote: List<Reporte_pendiente>, previo: ResumenEnvio): ResumenEnvio {
        val peticiones = lote.map {
            NuevoReporte(
                uuidCliente = it.uuid_cliente,
                tipo = tipoReporteDe(it.tipo),
                areaId = it.area_id.toInt(),
                descripcion = it.descripcion,
                capturadoEn = it.capturado_en,
                fotoBase64 = Base64.encode(it.foto)
            )
        }
        return when (val r = reporteApi.sincronizar(peticiones)) {
            is Resultado.Exito -> {
                var resumen = previo
                r.datos.resultados.forEach { res ->
                    resumen = if (res.ok) {
                        cola.borrarReporte(res.uuidCliente)
                        resumen.copy(enviados = resumen.enviados + 1, reportes = resumen.reportes + 1)
                    } else {
                        cola.marcarReporte(res.uuidCliente, EstadoPendiente.RECHAZADO, textoDe(res.error))
                        resumen.copy(rechazados = resumen.rechazados + 1)
                    }
                }
                resumen
            }
            is Resultado.Rechazo -> if (r.estado >= 500) previo.copy(sinConexion = true) else {
                lote.forEach { cola.marcarReporte(it.uuid_cliente, EstadoPendiente.RECHAZADO, r.campos.values.firstOrNull() ?: r.mensaje) }
                previo.copy(rechazados = previo.rechazados + lote.size)
            }
            is Resultado.SinConexion, is Resultado.NoAutenticado -> previo.copy(sinConexion = true)
        }
    }

    private fun textoDe(error: ErrorSincronizacion?): String = error?.texto ?: "No se pudo enviar."
}

// Parte la cola en lotes que respetan el máximo de elementos y de bytes (Base64 pesa 4/3 de la foto)
internal fun <T> lotes(elementos: List<T>, maximo: Int, bytes: (T) -> Int): List<List<T>> {
    val resultado = mutableListOf<List<T>>()
    var actual = mutableListOf<T>()
    var tamano = 0
    for (e in elementos) {
        val peso = bytes(e) * 4 / 3 + 1_000
        if (actual.isNotEmpty() && (actual.size >= maximo || tamano + peso > MAX_BYTES_LOTE)) {
            resultado += actual
            actual = mutableListOf()
            tamano = 0
        }
        actual += e
        tamano += peso
    }
    if (actual.isNotEmpty()) resultado += actual
    return resultado
}
