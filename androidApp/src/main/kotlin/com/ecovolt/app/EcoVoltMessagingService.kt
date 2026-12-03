package com.ecovolt.app

import com.ecovolt.app.navigation.DestinoNotificacion
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

// Recibe lo que manda Firebase Cloud Messaging.
//  - onRegistered: Firebase entrega (o cambia) el identificador del teléfono (FID). Se guarda y
//    la app lo manda al backend la próxima vez que se abra con sesión.
//  - onMessageReceived: llega una notificación con la app abierta. Con la app cerrada o en segundo
//    plano, Android la muestra solo; con la app abierta hay que mostrarla aquí.
//    En los dos casos, al tocarla se abre la sección del aviso (AvisosDelTelefono).
class EcoVoltMessagingService : FirebaseMessagingService() {

    override fun onRegistered(installationId: String) {
        IdentificadorPush.guardar(applicationContext, installationId)
    }

    override fun onMessageReceived(mensaje: RemoteMessage) {
        val titulo = mensaje.notification?.title ?: mensaje.data["titulo"] ?: return
        val cuerpo = mensaje.notification?.body ?: mensaje.data["cuerpo"] ?: ""
        val destino = DestinoNotificacion(
            tipo = mensaje.data["tipo"] ?: "",
            enlace = mensaje.data["enlace"]?.takeIf { it.isNotBlank() },
            avisoId = mensaje.data["avisoId"]?.toIntOrNull()
        )
        val id = destino.avisoId ?: (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        AvisosDelTelefono.mostrar(applicationContext, id, titulo, cuerpo, destino)
    }
}
