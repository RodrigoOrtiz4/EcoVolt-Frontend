package com.ecovolt.app

import com.ecovolt.app.service.Equivalencias
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EquivalenciasTest {

    @Test
    fun unKwhSonCeroPuntoCuatroCuatroCuatroKgDeCo2() {
        assertEquals(0.444, Equivalencias.co2Kg(1.0), 1e-9)
        assertEquals(235.764, Equivalencias.co2Kg(531.0), 1e-9)
    }

    @Test
    fun equivalenciasDeUnaSemana() {
        val e = Equivalencias.de(531.0).associateBy { it.tipo }
        assertEquals("235.8 kg de CO₂", e.getValue(Equivalencias.Tipo.CO2).titulo)
        assertTrue(e.getValue(Equivalencias.Tipo.CO2).detalle.contains("0.444 kg de CO₂"))
        assertEquals("11 árboles", e.getValue(Equivalencias.Tipo.ARBOLES).titulo)      // 235.8 / 22 = 10.7 → 11
        assertEquals("443 focos LED", e.getValue(Equivalencias.Tipo.FOCOS).titulo)      // 531 / 1.2 = 442.5
        assertEquals("5,310 horas de tele", e.getValue(Equivalencias.Tipo.TELE).titulo)
        assertEquals("35,400 cargas de celular", e.getValue(Equivalencias.Tipo.CELULAR).titulo)
    }

    @Test
    fun singularYSinConsumo() {
        val e = Equivalencias.de(1.0).associateBy { it.tipo }
        assertEquals("1 árbol", e.getValue(Equivalencias.Tipo.ARBOLES).titulo)
        assertEquals("1 foco LED", e.getValue(Equivalencias.Tipo.FOCOS).titulo)
        assertTrue(Equivalencias.de(0.0).isEmpty())
    }

    @Test
    fun cambioContraLaSemanaAnterior() {
        assertEquals(-30.2, Equivalencias.cambioPorcentaje(531.0, 761.0)!!, 0.05)
        assertNull(Equivalencias.cambioPorcentaje(531.0, null))
        assertNull(Equivalencias.cambioPorcentaje(531.0, 0.0))
    }
}
