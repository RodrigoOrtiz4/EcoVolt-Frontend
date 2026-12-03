package com.ecovolt.app

import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.data.repository.AccesibilidadRepository
import com.ecovolt.app.model.PreferenciasAccesibilidad
import com.ecovolt.app.model.TamanoLetra
import com.ecovolt.app.model.Tema
import com.ecovolt.app.ui.theme.Paletas
import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// M8: accesibilidad (RNF-U-003)
class AccesibilidadTest {

    private class AjustesEnMemoria : AjustesStorage {
        val datos = mutableMapOf<String, String>()
        override fun leer(clave: String) = datos[clave]
        override fun guardar(clave: String, valor: String?) {
            if (valor == null) datos.remove(clave) else datos[clave] = valor
        }
    }

    @Test
    fun lasPreferenciasSeGuardanEnElTelefono() {
        val ajustes = AjustesEnMemoria()
        assertEquals(PreferenciasAccesibilidad(), AccesibilidadRepository(ajustes).preferencias.value)

        val elegidas = PreferenciasAccesibilidad(TamanoLetra.MUY_GRANDE, Tema.OSCURO, altoContraste = true, reducirAnimaciones = true)
        AccesibilidadRepository(ajustes).cambiar(elegidas)
        // Al volver a abrir la app se leen las mismas
        assertEquals(elegidas, AccesibilidadRepository(ajustes).preferencias.value)
        assertEquals("muy-grande", ajustes.datos["accesibilidad_letra"])
    }

    @Test
    fun valoresDesconocidosUsanLoNormal() {
        assertEquals(TamanoLetra.NORMAL, TamanoLetra.de("gigante"))
        assertEquals(Tema.SISTEMA, Tema.de(null))
        assertEquals(1.25f, TamanoLetra.MUY_GRANDE.escala)
    }

    @Test
    fun cadaCombinacionTieneSuPaleta() {
        assertEquals(Paletas.Claro, Paletas.de(oscuro = false, altoContraste = false))
        assertEquals(Paletas.OscuroContraste, Paletas.de(oscuro = true, altoContraste = true))
        // Guía 10.2
        assertEquals(Color(0xFF0E1411), Paletas.Oscuro.fondo)
        assertEquals(Color.Black, Paletas.OscuroContraste.fondo)
        assertEquals(Color(0xFFD1D5DB), Paletas.OscuroContraste.textoSuave)
    }

    // Contraste WCAG: el texto normal y el suave se leen en las cuatro paletas (mínimo 4.5:1),
    // y el texto de los botones sobre el verde también (botones de letra grande y negrita: mínimo 3:1)
    @Test
    fun losTextosTienenSuficienteContraste() {
        listOf(Paletas.Claro, Paletas.Oscuro, Paletas.ClaroContraste, Paletas.OscuroContraste).forEach { p ->
            assertTrue(contraste(p.texto, p.superficie) >= 7.0, "texto en $p")
            assertTrue(contraste(p.textoSuave, p.superficie) >= 4.5, "texto suave en $p")
            assertTrue(contraste(p.sobreColor, p.verde) >= 3.0, "botón en $p")
            assertTrue(contraste(p.verde, p.superficie) >= 3.0, "verde como texto en $p")
        }
        // Alto contraste mejora al normal
        assertTrue(contraste(Paletas.ClaroContraste.textoSuave, Color.White) > contraste(Paletas.Claro.textoSuave, Color.White))
    }

    private fun luminancia(c: Color): Double {
        fun canal(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * canal(c.red) + 0.7152 * canal(c.green) + 0.0722 * canal(c.blue)
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = luminancia(a)
        val lb = luminancia(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }
}
