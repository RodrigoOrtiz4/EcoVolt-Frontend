package com.ecovolt.app

import android.app.Application
import com.ecovolt.app.config.ConfigServidor
import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.local.SharedPrefsAjustesStorage
import com.ecovolt.app.data.local.SharedPrefsSesionStorage
import com.ecovolt.app.data.local.moduloSinConexionAndroid
import com.ecovolt.app.di.moduloCompartido
import com.ecovolt.app.service.EnvioAutomatico
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

// Arranca Koin una sola vez, al abrir la app
class EcoVoltApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@EcoVoltApp)
            modules(moduloAndroid, moduloSinConexionAndroid, moduloCompartido)
        }
        // Recordatorios de lectura y de cursos, aunque la app esté cerrada
        RecordatoriosWorker.programar(this)
    }
}

// Lo que depende de Android: almacenamientos y la dirección del servidor según la versión (debug o release)
private val moduloAndroid = module {
    single<SesionStorage> { SharedPrefsSesionStorage(get()) }
    single<AjustesStorage> { SharedPrefsAjustesStorage(get()) }
    single { ConfigServidor(BuildConfig.URL_SERVIDOR) }
    // Envío de pendientes en cuanto vuelve la red, aunque la app esté cerrada
    single<EnvioAutomatico> { AndroidEnvioAutomatico(get()) }
}
