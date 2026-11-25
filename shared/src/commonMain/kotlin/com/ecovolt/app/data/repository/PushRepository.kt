package com.ecovolt.app.data.repository

import com.ecovolt.app.data.remote.EcoVoltApi
import com.ecovolt.app.service.NotificacionesPush
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

// Da de alta este teléfono en el backend para recibir notificaciones push de la persona que
// inició sesión, y lo da de baja al cerrar sesión. Si algo falla no se molesta al usuario:
// la app funciona igual, solo que sin notificaciones.
class PushRepository(
    private val api: EcoVoltApi,
    private val notificaciones: NotificacionesPush,
    private val tokenSesion: () -> String?
) {
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Se llama al iniciar sesión y cada vez que se abre la app con sesión: así el backend
    // siempre tiene el identificador más reciente (Firebase puede cambiarlo).
    suspend fun registrar(): Boolean {
        notificaciones.pedirPermiso()
        val fid = obtenerId() ?: return false
        return try {
            api.registrarDispositivo(fid)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            false
        }
    }

    // Al cerrar sesión: el token se toma AHORA (antes de que se borre la sesión) y la baja se
    // manda en segundo plano para no hacer esperar a la persona.
    fun darDeBaja() {
        val token = tokenSesion() ?: return
        alcance.launch {
            val fid = obtenerId() ?: return@launch
            try {
                api.eliminarDispositivo(fid, token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                // Sin internet o sesión vencida: el backend lo limpiará cuando otra persona
                // inicie sesión en este teléfono o cuando Firebase avise que ya no existe
            }
        }
    }

    private suspend fun obtenerId(): String? = suspendCancellableCoroutine { continuacion ->
        notificaciones.obtenerId { id -> if (continuacion.isActive) continuacion.resume(id) }
    }
}
