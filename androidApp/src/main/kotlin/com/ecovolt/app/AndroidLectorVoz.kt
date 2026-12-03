package com.ecovolt.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.ecovolt.app.service.EstadoVoz
import com.ecovolt.app.service.LectorVoz
import kotlinx.coroutines.CompletableDeferred
import java.util.Locale

// Lectura en voz alta con el motor de voz del teléfono (TextToSpeech de Android).
// Prefiere la voz de español de México; si no está, cualquier español. El motor se enciende la
// primera vez que se abre la lectura inmersiva y se apaga al cerrar la app (apagar()).
class AndroidLectorVoz(context: Context) : LectorVoz {

    private val contexto = context.applicationContext
    private var motor: TextToSpeech? = null
    private var listo: CompletableDeferred<EstadoVoz>? = null
    private var estado: EstadoVoz? = null

    // Cada lectura lleva un id; los avisos de una lectura que ya se detuvo no cuentan
    private var turno = 0
    private var alPalabra: ((Int, Int) -> Unit)? = null
    private var alTerminar: (() -> Unit)? = null

    override suspend fun preparar(): EstadoVoz {
        if (estado == EstadoVoz.LISTA) return EstadoVoz.LISTA
        listo?.let { if (!it.isCompleted) return it.await() }
        // Primera vez, o la vez pasada faltaba la voz (pudo descargarla después): se revisa de nuevo
        val nuevo = CompletableDeferred<EstadoVoz>()
        listo = nuevo
        if (motor == null) {
            motor = TextToSpeech(contexto) { estado ->
                nuevo.complete(if (estado == TextToSpeech.SUCCESS) elegirVoz() else EstadoVoz.NO_DISPONIBLE)
            }.also { it.setOnUtteranceProgressListener(oyente) }
        } else {
            nuevo.complete(elegirVoz())
        }
        return nuevo.await().also { estado = it }
    }

    private fun elegirVoz(): EstadoVoz {
        val tts = motor ?: return EstadoVoz.NO_DISPONIBLE
        for (idioma in listOf(Locale("es", "MX"), Locale("es", "US"), Locale("es", "ES"), Locale("es"))) {
            val r = tts.setLanguage(idioma)
            if (r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED) return EstadoVoz.LISTA
        }
        return EstadoVoz.SIN_VOZ_ESPANOL
    }

    override fun leer(texto: String, velocidad: Float, alPalabra: (inicio: Int, fin: Int) -> Unit, alTerminar: () -> Unit) {
        val tts = motor ?: return
        val id = synchronized(this) {
            turno++
            this.alPalabra = alPalabra
            this.alTerminar = alTerminar
            "ecovolt-$turno"
        }
        tts.setSpeechRate(velocidad)
        tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    override fun detener() {
        synchronized(this) {
            turno++
            alPalabra = null
            alTerminar = null
        }
        motor?.stop()
    }

    override fun instalarVoz(): Boolean = try {
        contexto.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    // Al cerrar la app
    fun apagar() {
        detener()
        motor?.shutdown()
        motor = null
        listo = null
        estado = null
    }

    private fun esActual(id: String?): Boolean = id == "ecovolt-$turno"

    private val oyente = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {}

        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
            val llamar = synchronized(this@AndroidLectorVoz) { if (esActual(utteranceId)) alPalabra else null }
            llamar?.invoke(start, end)
        }

        override fun onDone(utteranceId: String?) {
            val llamar = synchronized(this@AndroidLectorVoz) {
                if (esActual(utteranceId)) alTerminar.also { alTerminar = null; alPalabra = null } else null
            }
            llamar?.invoke()
        }

        @Deprecated("Requerido por versiones anteriores de Android")
        override fun onError(utteranceId: String?) {
            onDone(utteranceId)
        }
    }
}
