package com.ecovolt.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.ecovolt.app.service.NotificacionesPush
import com.google.firebase.FirebaseApp
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging

// Notificaciones push con Firebase Cloud Messaging.
// Usa el identificador de instalación de Firebase (FID), que es la forma actual de registrar
// el teléfono (los "tokens" de FCM ya están en desuso y en este modo ni siquiera funcionan).
// FirebaseMessaging.register() da de alta el teléfono y EcoVoltMessagingService.onRegistered
// recibe el FID; aquí se lee con Firebase Installations para mandarlo al backend.
//
// Si la app no tiene google-services.json, Firebase no se inicia: no hay notificaciones, pero
// la app funciona igual.
class AndroidNotificacionesPush(private val actividad: ComponentActivity) : NotificacionesPush {

    // Debe registrarse al crear la actividad (igual que la cámara)
    private val pedirPermisoLanzador =
        actividad.registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* si dice que no, no se insiste */ }

    private var yaSePidio = false

    override fun pedirPermiso() {
        // Antes de Android 13 no hace falta pedirlo
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        // Se pide aunque no haya Firebase: los recordatorios del teléfono también lo necesitan
        if (yaSePidio) return
        val concedido = ContextCompat.checkSelfPermission(actividad, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (concedido) return
        yaSePidio = true
        actividad.runOnUiThread { pedirPermisoLanzador.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    // Registra el teléfono en Firebase Cloud Messaging (si ya lo estaba, no pasa nada) y devuelve
    // su FID. Así el backend puede mandarle notificaciones con ese identificador.
    override fun obtenerId(alObtener: (String?) -> Unit) {
        if (!firebaseListo(actividad)) return alObtener(null)
        try {
            FirebaseMessaging.getInstance().register()
                .addOnSuccessListener {
                    FirebaseInstallations.getInstance().id
                        .addOnSuccessListener { id ->
                            IdentificadorPush.guardar(actividad, id)
                            alObtener(id)
                        }
                        .addOnFailureListener { alObtener(IdentificadorPush.guardado(actividad)) }
                }
                // Sin Google Play Services (algunos emuladores) no se puede registrar
                .addOnFailureListener { alObtener(null) }
        } catch (e: Exception) {
            alObtener(null)
        }
    }

    companion object {
        fun firebaseListo(context: Context): Boolean =
            try {
                FirebaseApp.getApps(context).isNotEmpty()
            } catch (e: Exception) {
                false
            }
    }
}

// Último FID que entregó Firebase, guardado en el teléfono
object IdentificadorPush {
    private const val ARCHIVO = "ecovolt_push"
    private const val CLAVE = "fid"

    fun guardar(context: Context, fid: String) {
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).edit().putString(CLAVE, fid).apply()
    }

    fun guardado(context: Context): String? =
        context.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE).getString(CLAVE, null)
}
