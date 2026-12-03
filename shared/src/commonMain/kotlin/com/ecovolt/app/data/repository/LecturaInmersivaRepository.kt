package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.model.FondoLectura
import com.ecovolt.app.model.PreferenciasLectura
import com.ecovolt.app.model.TamanoLectura
import com.ecovolt.app.model.VelocidadLectura
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Cómo le gusta leer a quien usa el teléfono: tamaño, espaciado, fondo, enfoque y velocidad de la voz.
class LecturaInmersivaRepository(private val ajustes: AjustesStorage) {

    private val _preferencias = MutableStateFlow(leer())
    val preferencias: StateFlow<PreferenciasLectura> = _preferencias.asStateFlow()

    fun cambiar(nuevas: PreferenciasLectura) {
        ajustes.guardar(TAMANO, nuevas.tamano.clave)
        ajustes.guardar(ESPACIADO, nuevas.espaciado.toString())
        ajustes.guardar(FONDO, nuevas.fondo.clave)
        ajustes.guardar(ENFOQUE, nuevas.enfoque.toString())
        ajustes.guardar(VELOCIDAD, nuevas.velocidad.clave)
        _preferencias.value = nuevas
    }

    private fun leer() = PreferenciasLectura(
        tamano = TamanoLectura.de(ajustes.leer(TAMANO)),
        espaciado = ajustes.leer(ESPACIADO) == "true",
        fondo = FondoLectura.de(ajustes.leer(FONDO)),
        enfoque = ajustes.leer(ENFOQUE) != "false",
        velocidad = VelocidadLectura.de(ajustes.leer(VELOCIDAD))
    )

    private companion object {
        const val TAMANO = "lectura_tamano"
        const val ESPACIADO = "lectura_espaciado"
        const val FONDO = "lectura_fondo"
        const val ENFOQUE = "lectura_enfoque"
        const val VELOCIDAD = "lectura_velocidad"
    }
}
