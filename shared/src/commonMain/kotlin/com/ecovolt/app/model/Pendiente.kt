package com.ecovolt.app.model

// Registros que se guardaron en el teléfono y todavía no llegan a la API (guía 7.8, M5).
// pendiente = se enviará solo al volver la conexión o con "Enviar pendientes";
// por confirmar = la API dijo que la lectura es atípica y falta que la persona la confirme;
// rechazado = la API no lo aceptó (por ejemplo, un dato inválido) y solo se puede descartar.
enum class EstadoPendiente(val clave: String) {
    PENDIENTE("pendiente"),
    POR_CONFIRMAR("por_confirmar"),
    RECHAZADO("rechazada");

    companion object {
        fun de(clave: String): EstadoPendiente = entries.firstOrNull { it.clave == clave } ?: PENDIENTE
    }
}

data class LecturaPendiente(
    val uuidCliente: String,
    val tipo: TipoLectura,
    val valorKwh: Double,
    val metodo: MetodoLectura,
    val capturadaEn: String,
    val confirmada: Boolean,
    val estado: EstadoPendiente,
    val mensaje: String?
)

data class ReportePendiente(
    val uuidCliente: String,
    val tipo: TipoReporte,
    val area: Area,
    val descripcion: String,
    val capturadoEn: String,
    val estado: EstadoPendiente,
    val mensaje: String?
)

// Claves de texto que se guardan en la base local (las mismas que usa la API)
val TipoLectura.clave: String get() = if (this == TipoLectura.INICIO) "inicio" else "cierre"
val MetodoLectura.clave: String get() = if (this == MetodoLectura.OCR) "ocr" else "manual"
val TipoReporte.clave: String get() = if (this == TipoReporte.FALLA) "falla" else "desperdicio"

fun tipoLecturaDe(clave: String) = if (clave == "cierre") TipoLectura.CIERRE else TipoLectura.INICIO
fun metodoLecturaDe(clave: String) = if (clave == "ocr") MetodoLectura.OCR else MetodoLectura.MANUAL
fun tipoReporteDe(clave: String) = if (clave == "falla") TipoReporte.FALLA else TipoReporte.DESPERDICIO
