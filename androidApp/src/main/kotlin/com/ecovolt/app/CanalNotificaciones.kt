package com.ecovolt.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

// Canal de notificaciones de EcoVolt (Android 8 o más nuevo). Se crea al abrir la app, antes de
// que llegue cualquier notificación. El backend manda sus avisos a este mismo canal.
object CanalNotificaciones {
    const val ID = "ecovolt_avisos"

    fun crear(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val canal = NotificationChannel(ID, "Avisos de EcoVolt", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Reportes nuevos, cambios de estatus, consumo fantasma y recordatorios de lectura"
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(canal)
    }
}
