package com.ecovolt.app.di

import com.ecovolt.app.data.local.ColaPendientes
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.ApiClient
import com.ecovolt.app.data.remote.AprendizajeApi
import com.ecovolt.app.data.remote.AuthApi
import com.ecovolt.app.data.remote.AvisoApi
import com.ecovolt.app.data.remote.SolicitudesApi
import com.ecovolt.app.data.remote.RespaldosApi
import com.ecovolt.app.data.repository.LecturaInmersivaRepository
import com.ecovolt.app.data.remote.LecturaApi
import com.ecovolt.app.data.remote.ReporteApi
import com.ecovolt.app.data.remote.createHttpClient
import com.ecovolt.app.data.repository.AprendizajeRepository
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.LecturaRepository
import com.ecovolt.app.data.repository.ReporteRepository
import com.ecovolt.app.data.repository.AccesibilidadRepository
import com.ecovolt.app.data.repository.Sincronizador
import com.ecovolt.app.service.EnvioAutomatico
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.module.Module
import org.koin.dsl.module

// Se enciende cuando la API rechaza el token (venció o se cerró desde otro dispositivo).
// La navegación lo escucha para regresar al login.
class AvisoSesion {
    private val _vencida = MutableStateFlow(false)
    val vencida: StateFlow<Boolean> = _vencida.asStateFlow()

    fun avisar() { _vencida.value = true }
    fun atendido() { _vencida.value = false }
}

// Piezas comunes a todas las plataformas. Cada plataforma agrega su propio módulo con
// los almacenamientos, la base local (EcoVoltDb), el monitor de red y la configuración del servidor (en Android: androidApp/EcoVoltApp.kt).
val moduloCompartido: Module = module {
    single { createHttpClient() }
    single { AvisoSesion() }

    single {
        val sesion = get<SesionStorage>()
        val aviso = get<AvisoSesion>()
        ApiClient(
            client = get(),
            config = get(),
            token = { sesion.obtenerToken() },
            alSesionVencida = { if (sesion.obtenerToken() != null) aviso.avisar() }
        )
    }
    single { AuthApi(get()) }
    single { AuthRepository(get(), get()) }

    // M3: lecturas semanales del medidor
    single { LecturaApi(get()) }
    single { LecturaRepository(get(), get(), get(), get(), get()) }

    // M4: reportes de desperdicio y fallas
    single { ReporteApi(get()) }
    single { ReporteRepository(get(), get(), get(), get(), get()) }

    // M5: cola sin conexión y su envío
    single { ColaPendientes(get()) }
    single { Sincronizador(get(), get(), get(), get(), get(), getOrNull<EnvioAutomatico>() ?: EnvioAutomatico.Ninguno) }

    // M6: recurso pedagógico del alumno, posiciones del docente y recomendaciones
    single { AprendizajeApi(get()) }
    single { AprendizajeRepository(get(), get(), get()) }

    // M7: avisos dentro de la app y teléfonos que reciben notificaciones push
    single { AvisoApi(get()) }

    // Solicitudes de cuenta del personal (Administrativo)
    single { SolicitudesApi(get()) }
    single { RespaldosApi(get()) }

    // Preferencias de la lectura inmersiva de las lecciones
    single { LecturaInmersivaRepository(get()) }

    // Accesibilidad (RNF-U-003)
    single { AccesibilidadRepository(get()) }
}
