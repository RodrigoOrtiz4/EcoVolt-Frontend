package com.ecovolt.app.model

import kotlinx.serialization.Serializable

// Aviso dentro de la app (tabla notificaciones de la API). También llega como notificación push.
// Tipos: lectura_faltante, solicitud_cuenta, alerta_consumo, reporte_nuevo, curso_publicado, lectura_registrada,
// reto_publicado, reto_validado, reto_rechazado (alumno) y retos_por_validar (docente).
@Serializable
data class Notificacion(
    val id: Int,
    val tipo: String,
    val titulo: String,
    val mensaje: String = "",
    val enlace: String? = null,      // ruta de la web, p. ej. /reportes/42
    val leida: Boolean = false,
    val creadaEn: String = ""
) {
    // Si el aviso es de un reporte, su id (para abrir el detalle en la app)
    val reporteId: Int? get() = enlace?.let { Regex("^/reportes/(\\d+)$").find(it)?.groupValues?.get(1)?.toIntOrNull() }

    // Si el aviso es de un curso publicado, su id (para abrir el curso en la app del alumno)
    val cursoId: Int? get() = enlace?.let { Regex("^/mis-cursos/(\\d+)$").find(it)?.groupValues?.get(1)?.toIntOrNull() }

    // Si el aviso es de un reto (nuevo, validado o rechazado), su id (abre la pestaña Retos del alumno)
    val retoId: Int? get() = enlace?.let { Regex("^/mis-retos/(\\d+)$").find(it)?.groupValues?.get(1)?.toIntOrNull() }

    // Nueva solicitud de cuenta (abre la pestaña Cuentas del Administrativo)
    val esSolicitud: Boolean get() = tipo == "solicitud_cuenta" || enlace == "/usuarios/solicitudes"
}

// GET /notificaciones
@Serializable
data class Notificaciones(val noLeidas: Int = 0, val elementos: List<Notificacion> = emptyList())
