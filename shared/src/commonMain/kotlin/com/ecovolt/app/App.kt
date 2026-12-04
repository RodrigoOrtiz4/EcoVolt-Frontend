package com.ecovolt.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.repository.AccesibilidadRepository
import com.ecovolt.app.data.repository.PushRepository
import com.ecovolt.app.data.repository.Sincronizador
import com.ecovolt.app.di.AvisoSesion
import com.ecovolt.app.navigation.AppNavHost
import com.ecovolt.app.navigation.Dependencias
import com.ecovolt.app.service.LectorMedidor
import com.ecovolt.app.service.NotificacionesPush
import com.ecovolt.app.service.InicioGoogle
import com.ecovolt.app.service.LectorVoz
import com.ecovolt.app.service.SelectorFoto
import com.ecovolt.app.ui.theme.EcoVoltTheme
import com.ecovolt.app.ui.theme.esOscuro
import org.koin.compose.getKoin

// Raíz de la UI compartida. Repositorios y almacenamientos llegan de Koin (di/Modulos.kt).
// La cámara del medidor, el selector de fotos y las notificaciones llegan desde
// la actividad porque dependen de ella (registran el resultado de la cámara).
@Composable
fun App(
    lector: LectorMedidor,
    selectorFoto: SelectorFoto,
    notificaciones: NotificacionesPush,
    google: InicioGoogle? = null,
    voz: LectorVoz? = null,                       // lectura en voz alta (lectura inmersiva)
    alCambiarTemaOscuro: (Boolean) -> Unit = {}   // la actividad ajusta los íconos de la barra de estado
) {
    val koin = getKoin()
    val accesibilidad = remember { koin.get<AccesibilidadRepository>() }
    val preferencias by accesibilidad.preferencias.collectAsState()
    val oscuro = esOscuro(preferencias)
    LaunchedEffect(oscuro) { alCambiarTemaOscuro(oscuro) }
    EcoVoltTheme(preferencias) {
        val dependencias = remember {
            val sesion = koin.get<SesionStorage>()
            Dependencias(
                lecturas = koin.get(),
                auth = koin.get(),
                reportes = koin.get(),
                aprendizaje = koin.get(),
                avisos = koin.get(),
                solicitudes = koin.get(),
                respaldos = koin.get(),
                push = PushRepository(koin.get(), notificaciones),
                lector = lector,
                selectorFoto = selectorFoto,
                google = google,
                sincronizador = koin.get<Sincronizador>().also { it.iniciar() },
                accesibilidad = accesibilidad,
                voz = voz,
                lecturaInmersiva = koin.get()
            )
        }
        val avisoSesion = remember { koin.get<AvisoSesion>() }
        AppNavHost(
            d = dependencias,
            sesionVencida = avisoSesion.vencida,
            alAtenderSesionVencida = avisoSesion::atendido
        )
    }
}
