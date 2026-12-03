package com.ecovolt.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ecovolt.app.navigation.AbrirNotificacion

class MainActivity : ComponentActivity() {
    // Lectura en voz alta de las lecciones (se enciende al usarla por primera vez)
    private var voz: AndroidLectorVoz? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Deben crearse aquí, antes de que la actividad arranque, porque registran el resultado de la cámara
        val lector = AndroidLectorMedidor(this)
        val selectorFoto = AndroidSelectorFoto(this)   // fotos de los reportes (cámara o galería)
        val notificaciones = AndroidNotificacionesPush(this) // permiso y FID de Firebase
        CanalNotificaciones.crear(applicationContext)
        val lectorVoz = AndroidLectorVoz(this).also { voz = it }
        // Se abrió tocando una notificación: la app irá a su sección
        if (savedInstanceState == null) AvisosDelTelefono.destinoDe(intent)?.let(AbrirNotificacion::abrir)

        setContent {
            App(
                lector = lector,
                selectorFoto = selectorFoto,
                notificaciones = notificaciones,
                google = AndroidInicioGoogle(this),       // "Continuar con Google" (Credential Manager)
                voz = lectorVoz,                          // lectura inmersiva de las lecciones
                // Con el modo oscuro de la app (aunque el teléfono esté en claro), íconos claros en las barras
                alCambiarTemaOscuro = { oscuro ->
                    val estilo = if (oscuro) SystemBarStyle.dark(Color.TRANSPARENT)
                    else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
                }
            )
        }
    }

    override fun onDestroy() {
        voz?.apagar()
        super.onDestroy()
    }

    // Con la app ya abierta (launchMode singleTask), tocar otra notificación llega aquí
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AvisosDelTelefono.destinoDe(intent)?.let(AbrirNotificacion::abrir)
    }
}
