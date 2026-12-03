package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.model.PreferenciasAccesibilidad
import com.ecovolt.app.model.TamanoLetra
import com.ecovolt.app.model.Tema
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Guarda las preferencias de accesibilidad en el teléfono (valen para cualquier persona que lo use)
class AccesibilidadRepository(private val ajustes: AjustesStorage) {

    private val _preferencias = MutableStateFlow(leer())
    val preferencias: StateFlow<PreferenciasAccesibilidad> = _preferencias.asStateFlow()

    fun cambiar(nuevas: PreferenciasAccesibilidad) {
        ajustes.guardar(LETRA, nuevas.letra.clave)
        ajustes.guardar(TEMA, nuevas.tema.clave)
        ajustes.guardar(CONTRASTE, nuevas.altoContraste.toString())
        ajustes.guardar(ANIMACIONES, nuevas.reducirAnimaciones.toString())
        _preferencias.value = nuevas
    }

    private fun leer() = PreferenciasAccesibilidad(
        letra = TamanoLetra.de(ajustes.leer(LETRA)),
        tema = Tema.de(ajustes.leer(TEMA)),
        altoContraste = ajustes.leer(CONTRASTE) == "true",
        reducirAnimaciones = ajustes.leer(ANIMACIONES) == "true"
    )

    private companion object {
        const val LETRA = "accesibilidad_letra"
        const val TEMA = "accesibilidad_tema"
        const val CONTRASTE = "accesibilidad_contraste"
        const val ANIMACIONES = "accesibilidad_animaciones"
    }
}
