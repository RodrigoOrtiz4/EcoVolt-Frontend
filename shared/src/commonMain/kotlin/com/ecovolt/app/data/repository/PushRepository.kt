package com.ecovolt.app.data.repository

import com.ecovolt.app.data.remote.AvisoApi
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.service.NotificacionesPush
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val ESPERA_FIREBASE_MS = 5_000L

// Da de alta este teléfono en la API central (POST /dispositivos) para recibir como notificación
// push los avisos de la persona que inició sesión, y lo da de baja al cerrar sesión
// (DELETE /dispositivos/{fid}). La API guarda el teléfono y el backend Ktor hace el envío con
// Firebase (guía 7.9). Si algo falla no se molesta al usuario: la app funciona igual y los
// avisos se ven en la pantalla Avisos.
class PushRepository(
    private val api: AvisoApi,
    private val notificaciones: NotificacionesPush
) {
    // Se llama al iniciar sesión y cada vez que se abre la app con sesión: así la API siempre
    // tiene el identificador más reciente (Firebase puede cambiarlo).
    suspend fun registrar(): Boolean {
        notificaciones.pedirPermiso()
        val fid = obtenerId() ?: return false
        return api.registrarDispositivo(fid) is Resultado.Exito
    }

    // Al cerrar sesión, antes de borrar el token: este teléfono deja de recibir los avisos de esa persona
    suspend fun darDeBaja() {
        val fid = obtenerId() ?: return
        api.eliminarDispositivo(fid)
    }

    // null si Firebase no está configurado en la app (falta google-services.json) o no respondió
    private suspend fun obtenerId(): String? = withTimeoutOrNull(ESPERA_FIREBASE_MS) {
        suspendCancellableCoroutine { continuacion ->
            notificaciones.obtenerId { id -> if (continuacion.isActive) continuacion.resume(id) }
        }
    }
}
