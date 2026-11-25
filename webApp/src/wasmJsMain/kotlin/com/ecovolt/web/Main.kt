package com.ecovolt.web

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.ComposeViewport
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.ecovolt.app.App
import com.ecovolt.app.data.local.LocalStorageConsejoStorage
import com.ecovolt.app.data.local.LocalStorageLecturaStorage
import com.ecovolt.app.data.local.LocalStorageProgresoCursoStorage
import com.ecovolt.app.data.local.LocalStorageSesionStorage
import com.ecovolt.app.service.SinNotificaciones
import com.ecovolt.app.service.WebCompartidor
import com.ecovolt.app.service.WebLectorMedidor
import com.ecovolt.app.service.WebSelectorFoto
import com.ecovolt.web.resources.Res
import kotlinx.browser.document
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.ExperimentalResourceApi

// Punto de entrada de la versión web. Usa la misma App() que Android; solo cambian las piezas
// del navegador: localStorage en lugar de SharedPreferences, la cámara/archivos del navegador,
// OCR con Tesseract.js y descarga del CSV. Las notificaciones push solo existen en Android.
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    println("EcoVolt: iniciando la versión web")
    // Se dibuja en <div id="app"> (index.html); la pantalla de carga queda aparte
    val contenedor = document.getElementById("app") ?: document.body!!
    ComposeViewport(contenedor) {
        LaunchedEffect(Unit) { println("EcoVolt: Compose ya está dibujando") }
        // La app ocupa toda la ventana: ella misma acomoda menú y columnas según el ancho
        // (ver shared/.../ui/adaptativo). Así se ve bien en celular, tablet y computadora.
        ConFuentesDeRespaldo {
            ConViewModelStore {
                App(
                    storage = LocalStorageLecturaStorage(),
                    sesionStorage = LocalStorageSesionStorage(),
                    lector = WebLectorMedidor(),
                    selectorFoto = WebSelectorFoto(),
                    consejoStorage = LocalStorageConsejoStorage(),
                    progresoCursoStorage = LocalStorageProgresoCursoStorage(),
                    compartidor = WebCompartidor(),
                    notificaciones = SinNotificaciones
                )
            }
        }
    }
}

// En el navegador no hay fuentes del sistema: Nunito no trae emojis (⚡ 💡 de los cursos y consejos)
// ni flechas (→). Estas dos fuentes pequeñas se cargan como respaldo antes de mostrar la app.
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun ConFuentesDeRespaldo(contenido: @Composable () -> Unit) {
    val resolver = LocalFontFamilyResolver.current
    var listas by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        println("EcoVolt: cargando fuentes de respaldo…")
        try {
            // Máximo 8 segundos: si las fuentes no llegan, la app abre igual
            val cargadas = withTimeoutOrNull(8000) {
                val emojis = Font("NotoColorEmoji", Res.readBytes("files/noto_color_emoji.ttf"))
                val simbolos = Font("NotoSansMath", Res.readBytes("files/noto_sans_math.ttf"))
                resolver.preload(FontFamily(emojis))
                resolver.preload(FontFamily(simbolos))
                true
            }
            println(if (cargadas == true) "EcoVolt: fuentes listas" else "EcoVolt: las fuentes tardaron demasiado; se abre sin ellas")
        } catch (e: Throwable) {
            // Sin las fuentes la app funciona igual; solo se verían cuadritos en lugar de emojis
            println("EcoVolt: no se pudieron cargar las fuentes: ${e.message}")
        }
        listas = true
    }
    if (listas) {
        contenido()
        // Ya se ve la app: quitar la pantalla de carga de index.html
        LaunchedEffect(Unit) {
            println("EcoVolt: app lista")
            avisarAppLista()
        }
    } else {
        Box(Modifier.fillMaxSize().background(Color(0xFFF6F8F6)))
    }
}

// Los ViewModels de la app necesitan un "dueño". Se da uno propio para no depender de que el
// navegador lo traiga (si no hay, viewModel() falla y la app no arranca).
@Composable
private fun ConViewModelStore(contenido: @Composable () -> Unit) {
    val dueno = remember {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides dueno) {
        contenido()
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun avisarAppLista(): Unit = js("window.ecovoltAppLista && window.ecovoltAppLista()")
