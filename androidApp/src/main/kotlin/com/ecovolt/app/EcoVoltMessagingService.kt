package com.ecovolt.app

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

// Recibe lo que manda Firebase Cloud Messaging.
//  - onRegistered: Firebase entrega (o cambia) el identificador del teléfono (FID). Se guarda y
//    la app lo manda al backend la próxima vez que se abra con sesión.
//  - onMessageReceived: llega una notificación con la app abierta. Con la app cerrada o en segundo
//    plano, Android la muestra solo; con la app abierta hay que mostrarla aquí.
class EcoVoltMessagingService : FirebaseMessagingService() {

    override fun onRegistered(installationId: String) {
        IdentificadorPush.guardar(applicationContext, installationId)
    }

    override fun onMessageReceived(mensaje: RemoteMessage) {
        val titulo = mensaje.notification?.title ?: mensaje.data["titulo"] ?: return
        val cuerpo = mensaje.notification?.body ?: mensaje.data["cuerpo"] ?: ""
        mostrar(titulo, cuerpo)
    }

    private fun mostrar(titulo: String, cuerpo: String) {
        // Sin permiso (Android 13+) no se puede mostrar nada
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        CanalNotificaciones.crear(applicationContext)
        // Al tocarla se abre la app
        val abrir = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notificacion = NotificationCompat.Builder(this, CanalNotificaciones.ID)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(0xFF167A44.toInt())
            .setContentTitle(titulo)
            .setContentText(cuerpo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cuerpo))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        try {
            NotificationManagerCompat.from(this).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notificacion)
        } catch (e: SecurityException) {
            // Se quitó el permiso mientras llegaba
        }
    }
}
