package com.ecovolt.app.navigation

import com.ecovolt.app.model.Rol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Lo que trae una notificación (push de la API o aviso del propio teléfono) para abrir su sección.
//  tipo: el de la API (reporte_nuevo, curso_publicado, lectura_registrada...) o uno local
//        (recordatorio_lectura, sesion_a_medias, envio_pendientes).
//  avisoId: el id del aviso en la API, para marcarlo como leído al abrirlo.
data class DestinoNotificacion(val tipo: String, val enlace: String? = null, val avisoId: Int? = null)

// Tipos de las notificaciones que arma el teléfono
object TipoLocal {
    const val RECORDATORIO_LECTURA = "recordatorio_lectura"
    const val SESION_A_MEDIAS = "sesion_a_medias"
    const val ENVIO_PENDIENTES = "envio_pendientes"
}

// La actividad deja aquí la notificación que se tocó; AppNavHost la abre en cuanto hay sesión.
object AbrirNotificacion {
    private val _destino = MutableStateFlow<DestinoNotificacion?>(null)
    val destino: StateFlow<DestinoNotificacion?> = _destino.asStateFlow()

    fun abrir(destino: DestinoNotificacion) {
        _destino.value = destino
    }

    fun atendido() {
        _destino.value = null
    }
}

// Pila de pantallas para un aviso: la pestaña de su sección y, si aplica, el detalle encima
// (así "atrás" regresa a la lista). Si la sección no es de ese rol, se abre la lista de avisos.
fun pantallasPara(destino: DestinoNotificacion, rol: Rol): List<Screen> {
    val pestanas = pestanasDe(rol)
    val inicio = Screen.Principal(pestanas.first())
    fun en(pestana: Pestana, vararg encima: Screen): List<Screen> =
        if (pestana in pestanas) listOf(Screen.Principal(pestana)) + encima else listOf(inicio, Screen.Avisos)

    val id = destino.enlace?.substringAfterLast('/')?.toIntOrNull()
    val enlace = destino.enlace.orEmpty()
    return when {
        enlace.startsWith("/reportes/") && id != null -> en(Pestana.REPORTES, Screen.ReporteDetalle(id))
        enlace.startsWith("/mis-cursos/") && id != null -> en(Pestana.CURSOS, Screen.CursoDetalle(id))
        enlace.startsWith("/mis-retos/") -> en(Pestana.RETOS)
        destino.tipo == "lectura_faltante" || destino.tipo == TipoLocal.RECORDATORIO_LECTURA -> en(Pestana.LECTURA)
        destino.tipo == "lectura_registrada" -> en(Pestana.HISTORIAL)
        destino.tipo == "solicitud_cuenta" || enlace == "/usuarios/solicitudes" -> en(Pestana.CUENTAS)
        destino.tipo == TipoLocal.SESION_A_MEDIAS -> en(Pestana.CURSOS)
        destino.tipo == TipoLocal.ENVIO_PENDIENTES ->
            if (Pestana.LECTURA in pestanas && enlace != "reportes") en(Pestana.LECTURA) else en(Pestana.REPORTES)
        // Alertas de consumo y lo demás: la lista de avisos
        else -> listOf(inicio, Screen.Avisos)
    }
}
