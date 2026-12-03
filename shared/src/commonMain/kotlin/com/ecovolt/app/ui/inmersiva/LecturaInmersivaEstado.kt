package com.ecovolt.app.ui.inmersiva

import com.ecovolt.app.data.repository.LecturaInmersivaRepository
import com.ecovolt.app.model.Fragmento
import com.ecovolt.app.model.PreferenciasLectura
import com.ecovolt.app.model.inicioDePalabra
import com.ecovolt.app.service.EstadoVoz
import com.ecovolt.app.service.LectorVoz
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LecturaInmersivaUiState(
    val voz: EstadoVoz = EstadoVoz.PREPARANDO,
    val leyendo: Boolean = false,
    val actual: Int = 0,              // fragmento que se lee (o donde se quedó)
    val palabra: IntRange? = null,    // palabra resaltada dentro del fragmento actual
    val empezo: Boolean = false,      // ya se leyó algo: se marca el fragmento actual
    val termino: Boolean = false      // llegó al final de la lección
)

// Controla la lectura en voz alta: qué fragmento va, qué palabra se resalta, pausar y seguir.
// Los avisos de la voz llegan desde otro hilo; el estado se actualiza de forma segura.
class LecturaInmersivaEstado(
    val fragmentos: List<Fragmento>,
    private val voz: LectorVoz?,
    private val repositorio: LecturaInmersivaRepository
) {
    private val _estado = MutableStateFlow(
        LecturaInmersivaUiState(
            voz = if (voz == null) EstadoVoz.NO_DISPONIBLE else EstadoVoz.PREPARANDO,
            actual = siguienteQueSeLee(0) ?: 0
        )
    )
    val estado: StateFlow<LecturaInmersivaUiState> = _estado.asStateFlow()
    val preferencias: StateFlow<PreferenciasLectura> get() = repositorio.preferencias

    // Cada lectura tiene su turno: los avisos de una lectura detenida no mueven nada
    private var turno = 0

    // La pantalla lo llama con lo que respondió voz.preparar()
    fun alPreparar(estado: EstadoVoz) {
        _estado.update { it.copy(voz = estado) }
    }

    fun alternar() = if (_estado.value.leyendo) pausar() else reproducir()

    fun reproducir() {
        val e = _estado.value
        if (e.voz != EstadoVoz.LISTA) return
        if (e.termino) {
            leer(siguienteQueSeLee(0) ?: return, 0)
        } else {
            leer(e.actual, e.palabra?.first ?: 0)
        }
    }

    fun pausar() {
        turno++
        voz?.detener()
        _estado.update { it.copy(leyendo = false) }
    }

    // Tocar un fragmento: se lee desde ahí (si la voz no está, solo se marca)
    fun irA(indice: Int) {
        if (indice !in fragmentos.indices) return
        if (_estado.value.voz == EstadoVoz.LISTA && fragmentos[indice].seLee) {
            leer(indice, 0)
        } else {
            turno++
            voz?.detener()
            _estado.update { it.copy(actual = indice, palabra = null, leyendo = false, empezo = true, termino = false) }
        }
    }

    fun siguiente() {
        val i = siguienteQueSeLee(_estado.value.actual + 1) ?: return
        mover(i)
    }

    fun anterior() {
        val e = _estado.value
        // Ya leyó parte del fragmento: vuelve a su inicio; si no, al anterior
        val i = if (e.palabra != null && e.palabra.first > 0) e.actual else anteriorQueSeLee(e.actual - 1) ?: e.actual
        mover(i)
    }

    fun cambiarPreferencias(nuevas: PreferenciasLectura) {
        val velocidadAntes = repositorio.preferencias.value.velocidad
        repositorio.cambiar(nuevas)
        // Con otra velocidad, sigue leyendo desde la palabra en la que iba
        val e = _estado.value
        if (e.leyendo && nuevas.velocidad != velocidadAntes) leer(e.actual, e.palabra?.first ?: 0)
    }

    // Al cerrar la lectura inmersiva o salir de la lección
    fun cerrar() {
        turno++
        voz?.detener()
        _estado.update { it.copy(leyendo = false) }
    }

    fun instalarVoz(): Boolean = voz?.instalarVoz() ?: false

    // ------------------------------------------------------------------ privado

    private fun mover(indice: Int) {
        if (_estado.value.leyendo) {
            leer(indice, 0)
        } else {
            _estado.update { it.copy(actual = indice, palabra = null, empezo = true, termino = false) }
        }
    }

    private fun leer(indice: Int, desdePosicion: Int) {
        val lector = voz ?: return
        val texto = fragmentos[indice].texto
        val desde = inicioDePalabra(texto, desdePosicion).let { if (it >= texto.length) 0 else it }
        val mio = ++turno
        _estado.update { it.copy(actual = indice, leyendo = true, empezo = true, termino = false, palabra = if (desde > 0) desde until desde else null) }
        lector.leer(
            texto = texto.substring(desde),
            velocidad = repositorio.preferencias.value.velocidad.factor,
            alPalabra = { inicio, fin ->
                if (mio == turno) _estado.update { it.copy(palabra = (desde + inicio) until (desde + fin)) }
            },
            alTerminar = {
                if (mio == turno) {
                    val siguiente = siguienteQueSeLee(indice + 1)
                    if (siguiente != null) {
                        leer(siguiente, 0)
                    } else {
                        turno++
                        _estado.update { it.copy(leyendo = false, palabra = null, termino = true) }
                    }
                }
            }
        )
    }

    private fun siguienteQueSeLee(desde: Int): Int? =
        (desde.coerceAtLeast(0) until fragmentos.size).firstOrNull { fragmentos[it].seLee }

    private fun anteriorQueSeLee(desde: Int): Int? =
        (desde downTo 0).firstOrNull { it in fragmentos.indices && fragmentos[it].seLee }
}
