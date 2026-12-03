package com.ecovolt.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Reportes de desperdicio y fallas (guía, secciones 5.3 y 6.6). Nombres iguales a los de la API.

@Serializable
enum class TipoReporte(val etiqueta: String, val ayuda: String) {
    @SerialName("desperdicio") DESPERDICIO("Desperdicio", "Luces, ventiladores o equipos encendidos sin que nadie los use."),
    @SerialName("falla") FALLA("Falla", "Algo descompuesto: contacto quemado, lámpara fundida, cable suelto...")
}

// En qué va el reporte. "Pendiente de envío" solo existe en el teléfono, antes de sincronizar (M5).
// Recibido → En atención → Resuelto; Descartado desde recibido o en atención. No se reabren.
@Serializable
enum class EstatusReporte(val etiqueta: String, val accion: String) {
    @SerialName("pendiente_de_envio") PENDIENTE_DE_ENVIO("Pendiente de envío", ""),
    @SerialName("recibido") RECIBIDO("Recibido", ""),
    @SerialName("en_atencion") EN_ATENCION("En atención", "Atender reporte"),
    @SerialName("resuelto") RESUELTO("Resuelto", "Marcar resuelto"),
    @SerialName("descartado") DESCARTADO("Descartado", "Descartar reporte");

    val final: Boolean get() = this == RESUELTO || this == DESCARTADO
}

@Serializable
data class Area(val id: Int, val nombre: String)

@Serializable
data class PersonaReporte(val id: Int, val nombre: String, val rolEtiqueta: String? = null)

@Serializable
data class CambioEstatus(
    val estatusAnterior: EstatusReporte? = null,
    val estatus: EstatusReporte,
    val comentario: String? = null,
    val fecha: String,
    val usuario: PersonaReporte
)

@Serializable
data class Reporte(
    val id: Int,
    val uuidCliente: String = "",
    val tipo: TipoReporte,
    val area: Area,
    val descripcion: String,
    val tieneFoto: Boolean = false,
    val capturadoEn: String,
    val recibidoEn: String? = null,
    val estatus: EstatusReporte,
    val reportadoPor: PersonaReporte,
    val atiende: PersonaReporte? = null,
    val siguientes: List<EstatusReporte> = emptyList(),   // cambios que puede hacer quien consulta
    val historial: List<CambioEstatus> = emptyList()      // solo en el detalle (GET /reportes/{id})
) {
    // Folio que se le muestra a quien reporta: ECO-042
    val folio: String get() = "ECO-" + id.toString().padStart(3, '0')
}

// GET /reportes/resumen: cuántos hay en cada estatus (Administrativo y Operativo)
@Serializable
data class ResumenReportes(
    val recibido: Int = 0,
    @SerialName("en_atencion") val enAtencion: Int = 0,
    val resuelto: Int = 0,
    val descartado: Int = 0
) {
    fun de(estatus: EstatusReporte): Int = when (estatus) {
        EstatusReporte.RECIBIDO -> recibido
        EstatusReporte.EN_ATENCION -> enAtencion
        EstatusReporte.RESUELTO -> resuelto
        EstatusReporte.DESCARTADO -> descartado
        EstatusReporte.PENDIENTE_DE_ENVIO -> 0
    }

    val total: Int get() = recibido + enAtencion + resuelto + descartado
}
