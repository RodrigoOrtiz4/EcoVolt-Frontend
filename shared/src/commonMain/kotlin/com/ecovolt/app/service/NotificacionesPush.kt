package com.ecovolt.app.service

// Notificaciones push (Firebase Cloud Messaging en Android). El código compartido solo conoce
// esta interfaz; cómo se pide el permiso y se obtiene el identificador depende de la plataforma.
interface NotificacionesPush {
    // Pide el permiso de mostrar notificaciones (Android 13 o más nuevo). Si ya lo tiene, no hace nada.
    fun pedirPermiso()

    // Identificador de este teléfono para Firebase (FID). Llama a `alObtener` con null si Firebase
    // no está configurado en la app (falta google-services.json) o si no se pudo obtener.
    fun obtenerId(alObtener: (String?) -> Unit)
}

// Para plataformas o pruebas sin notificaciones
object SinNotificaciones : NotificacionesPush {
    override fun pedirPermiso() = Unit
    override fun obtenerId(alObtener: (String?) -> Unit) = alObtener(null)
}
