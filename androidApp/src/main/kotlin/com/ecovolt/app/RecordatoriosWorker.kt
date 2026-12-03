package com.ecovolt.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.AprendizajeRepository
import com.ecovolt.app.data.repository.LecturaRepository
import com.ecovolt.app.data.repository.Sincronizador
import com.ecovolt.app.model.Rol
import com.ecovolt.app.model.clave
import com.ecovolt.app.navigation.DestinoNotificacion
import com.ecovolt.app.service.AvisoLocal
import com.ecovolt.app.service.RecordatoriosLocales
import com.ecovolt.app.service.fechaHoy
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

// Recordatorios programados en el teléfono (RF-011 y RF-031), sin Firebase ni internet.
// Cada 3 horas y al abrir la app, con la sesión guardada:
//  - Responsable de lectura y Administrativo: la lectura que vence hoy o que ya venció.
//  - Alumno: una sesión del curso que dejó a medias (una vez al día).
//  - Todos: intenta enviar lo que quedó pendiente de envío (modo sin conexión).
// Usa los datos de la API y, si no hay internet, los últimos guardados.
class RecordatoriosWorker(contexto: Context, parametros: WorkerParameters) :
    CoroutineWorker(contexto, parametros), KoinComponent {

    private val sesion: SesionStorage by inject()
    private val ajustes: AjustesStorage by inject()
    private val lecturas: LecturaRepository by inject()
    private val aprendizaje: AprendizajeRepository by inject()
    private val sincronizador: Sincronizador by inject()

    override suspend fun doWork(): Result {
        val usuario = sesion.obtener() ?: return Result.success()
        if (sesion.obtenerToken() == null) return Result.success()

        sincronizador.enviarPendientes(avisar = true)

        val hoy = fechaHoy()
        val avisos: List<AvisoLocal> = when {
            usuario.rol.capturaLecturas -> {
                val recordatorios = (lecturas.recordatorios() as? Resultado.Exito)?.datos ?: lecturas.recordatoriosGuardados()
                val sinEnviar = lecturas.pendientes().first().map { it.tipo.clave }.toSet()
                recordatorios?.let { RecordatoriosLocales.deLecturas(it, hoy, sinEnviar) }.orEmpty()
            }
            usuario.rol == Rol.ALUMNO -> {
                val cursos = (aprendizaje.misCursos() as? Resultado.Exito)?.datos ?: aprendizaje.misCursosGuardados()
                cursos?.let { RecordatoriosLocales.deCursos(it, hoy) }.orEmpty()
            }
            else -> emptyList()
        }
        mostrarNuevos(usuario.id, avisos)
        return Result.success()
    }

    // Cada aviso se muestra una sola vez (se recuerdan las últimas claves mostradas)
    private fun mostrarNuevos(usuarioId: Int, avisos: List<AvisoLocal>) {
        val claveGuardado = "recordatorios_mostrados_$usuarioId"
        val mostrados = ajustes.leer(claveGuardado)?.split('\n')?.filter { it.isNotBlank() }.orEmpty()
        val nuevos = avisos.filter { it.clave !in mostrados }
        if (nuevos.isEmpty() || !puedeNotificar()) return
        nuevos.forEach { mostrar(it) }
        ajustes.guardar(claveGuardado, (mostrados + nuevos.map { it.clave }).takeLast(50).joinToString("\n"))
    }

    private fun puedeNotificar(): Boolean = AvisosDelTelefono.puedeNotificar(applicationContext)

    private fun mostrar(aviso: AvisoLocal) {
        AvisosDelTelefono.mostrar(applicationContext, aviso.clave.hashCode(), aviso.titulo, aviso.texto, DestinoNotificacion(aviso.tipo, aviso.enlace))
    }

    companion object {
        private const val NOMBRE = "recordatorios_ecovolt"

        // Se programa al abrir la app (si ya estaba programado, se deja como está) y además se
        // revisa una vez en ese momento; lo que ya se mostró no se repite.
        fun programar(contexto: Context) {
            val workManager = WorkManager.getInstance(contexto)
            val periodica = PeriodicWorkRequestBuilder<RecordatoriosWorker>(3, TimeUnit.HOURS).build()
            workManager.enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, periodica)
            workManager.enqueueUniqueWork("${NOMBRE}_al_abrir", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<RecordatoriosWorker>().build())
        }
    }
}
