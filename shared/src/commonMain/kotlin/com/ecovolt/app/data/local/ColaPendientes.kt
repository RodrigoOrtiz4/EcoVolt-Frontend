package com.ecovolt.app.data.local

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.ecovolt.app.db.EcoVoltDb
import com.ecovolt.app.db.Lectura_pendiente
import com.ecovolt.app.db.Reporte_pendiente
import com.ecovolt.app.model.Area
import com.ecovolt.app.model.EstadoPendiente
import com.ecovolt.app.model.LecturaPendiente
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.ReportePendiente
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.model.TipoReporte
import com.ecovolt.app.model.clave
import com.ecovolt.app.model.metodoLecturaDe
import com.ecovolt.app.model.tipoLecturaDe
import com.ecovolt.app.model.tipoReporteDe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

// Cola sin conexión en la base local del teléfono (SQLDelight, tablas en sqldelight/.../Pendientes.sq).
// Cada registro queda con el id de quien lo capturó: solo se envía con su sesión.
class ColaPendientes(private val db: EcoVoltDb) {

    private val q get() = db.pendientesQueries

    // ================================================================ Lecturas

    fun guardarLectura(
        usuarioId: Int, uuidCliente: String, tipo: TipoLectura, valorKwh: Double, metodo: MetodoLectura,
        capturadaEn: String, foto: ByteArray?, confirmada: Boolean
    ) = q.guardarLectura(
        uuidCliente, usuarioId.toLong(), tipo.clave, valorKwh, metodo.clave, capturadaEn, foto, if (confirmada) 1L else 0L
    )

    // Se actualiza sola cuando cambia la cola (para la pantalla)
    fun lecturas(usuarioId: Int): Flow<List<LecturaPendiente>> =
        q.lecturasDe(usuarioId.toLong()) { uuid, tipo, valor, metodo, capturadaEn, confirmada, estado, mensaje ->
            LecturaPendiente(
                uuid, tipoLecturaDe(tipo), valor, metodoLecturaDe(metodo), capturadaEn,
                confirmada == 1L, EstadoPendiente.de(estado), mensaje
            )
        }.asFlow().mapToList(Dispatchers.Default)

    fun lecturasPorEnviar(usuarioId: Int): List<Lectura_pendiente> = q.lecturasPorEnviar(usuarioId.toLong()).executeAsList()

    fun marcarLectura(uuidCliente: String, estado: EstadoPendiente, mensaje: String?) =
        q.marcarLectura(estado.clave, mensaje, uuidCliente)

    // "Sí, es correcta" en una lectura atípica que estaba en la cola: se reenvía confirmada
    fun confirmarLectura(uuidCliente: String) = q.confirmarLectura(uuidCliente)

    fun borrarLectura(uuidCliente: String) = q.borrarLectura(uuidCliente)

    // ================================================================ Reportes

    fun guardarReporte(
        usuarioId: Int, uuidCliente: String, tipo: TipoReporte, area: Area, descripcion: String,
        capturadoEn: String, foto: ByteArray
    ) = q.guardarReporte(uuidCliente, usuarioId.toLong(), tipo.clave, area.id.toLong(), area.nombre, descripcion, capturadoEn, foto)

    fun reportes(usuarioId: Int): Flow<List<ReportePendiente>> =
        q.reportesDe(usuarioId.toLong()) { uuid, tipo, areaId, areaNombre, descripcion, capturadoEn, estado, mensaje ->
            ReportePendiente(
                uuid, tipoReporteDe(tipo), Area(areaId.toInt(), areaNombre), descripcion, capturadoEn,
                EstadoPendiente.de(estado), mensaje
            )
        }.asFlow().mapToList(Dispatchers.Default)

    fun reportesPorEnviar(usuarioId: Int): List<Reporte_pendiente> = q.reportesPorEnviar(usuarioId.toLong()).executeAsList()

    fun marcarReporte(uuidCliente: String, estado: EstadoPendiente, mensaje: String?) =
        q.marcarReporte(estado.clave, mensaje, uuidCliente)

    fun borrarReporte(uuidCliente: String) = q.borrarReporte(uuidCliente)
}
