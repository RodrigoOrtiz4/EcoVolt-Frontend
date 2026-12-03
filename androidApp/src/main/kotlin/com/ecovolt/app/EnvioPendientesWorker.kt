package com.ecovolt.app

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ecovolt.app.data.repository.ResumenEnvio
import com.ecovolt.app.data.repository.Sincronizador
import com.ecovolt.app.navigation.DestinoNotificacion
import com.ecovolt.app.navigation.TipoLocal
import com.ecovolt.app.service.EnvioAutomatico
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

// Envía las lecturas y reportes que quedaron en el teléfono sin conexión en cuanto vuelve la red,
// aunque la app esté cerrada. Android lo despierta cuando hay red (condición CONNECTED).
class EnvioPendientesWorker(contexto: Context, parametros: WorkerParameters) :
    CoroutineWorker(contexto, parametros), KoinComponent {

    private val sincronizador: Sincronizador by inject()

    override suspend fun doWork(): Result {
        val resumen = sincronizador.enviarPendientes(avisar = true)
        // Hay red pero el servidor no respondió: Android lo reintenta más tarde
        return if (resumen.sinConexion) Result.retry() else Result.success()
    }
}

class AndroidEnvioAutomatico(private val contexto: Context) : EnvioAutomatico {

    override fun programar() {
        val solicitud = OneTimeWorkRequestBuilder<EnvioPendientesWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
            .build()
        // Si ya hay uno esperando la red, se deja ese
        WorkManager.getInstance(contexto).enqueueUniqueWork(NOMBRE, ExistingWorkPolicy.KEEP, solicitud)
    }

    override fun avisar(resumen: ResumenEnvio) {
        val (titulo, texto) = resumen.avisoAutomatico ?: return
        // Solo se enviaron reportes: al tocarla se abren los reportes; si no, la lectura
        val enlace = if (resumen.lecturas == 0 && resumen.porConfirmar == 0 && resumen.reportes > 0) "reportes" else null
        AvisosDelTelefono.mostrar(contexto, ID_NOTIFICACION, titulo, texto, DestinoNotificacion(TipoLocal.ENVIO_PENDIENTES, enlace))
    }

    private companion object {
        const val NOMBRE = "envio_pendientes"
        const val ID_NOTIFICACION = 7_001
    }
}
