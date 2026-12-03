package com.ecovolt.app

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ecovolt.app.navigation.DestinoNotificacion

// Muestra las notificaciones de la app (push con la app abierta, recordatorios y envío de pendientes).
// Al tocarlas se abre MainActivity con el tipo, el enlace y el id del aviso, y la app va a su sección.
// Las que llegan por push con la app cerrada las arma Firebase y trae los mismos datos como extras.
object AvisosDelTelefono {
    const val EXTRA_TIPO = "tipo"
    const val EXTRA_ENLACE = "enlace"
    const val EXTRA_AVISO = "avisoId"

    fun puedeNotificar(contexto: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun mostrar(contexto: Context, id: Int, titulo: String, texto: String, destino: DestinoNotificacion) {
        if (!puedeNotificar(contexto)) return
        CanalNotificaciones.crear(contexto)
        val intent = Intent(contexto, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_TIPO, destino.tipo)
            .putExtra(EXTRA_ENLACE, destino.enlace.orEmpty())
            .putExtra(EXTRA_AVISO, destino.avisoId?.toString().orEmpty())
        // Un requestCode por notificación: si no, todas compartirían los extras de la última
        val abrir = PendingIntent.getActivity(contexto, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notificacion = NotificationCompat.Builder(contexto, CanalNotificaciones.ID)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(0xFF167A44.toInt())
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .build()
        try {
            NotificationManagerCompat.from(contexto).notify(id, notificacion)
        } catch (e: SecurityException) {
            // Se quitó el permiso mientras tanto
        }
    }

    // Lo que trae el intent con que se abrió la app (null si no viene de una notificación)
    fun destinoDe(intent: Intent?): DestinoNotificacion? {
        val extras = intent?.extras ?: return null
        val tipo = extras.getString(EXTRA_TIPO)?.takeIf { it.isNotBlank() } ?: return null
        return DestinoNotificacion(
            tipo = tipo,
            enlace = extras.getString(EXTRA_ENLACE)?.takeIf { it.isNotBlank() },
            avisoId = extras.getString(EXTRA_AVISO)?.toIntOrNull()
        )
    }
}
