package com.ecovolt.app

import com.ecovolt.app.model.EstadoPendiente
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.LecturaPendiente
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.service.Validador
import com.ecovolt.app.ui.lectura.LecturaUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Correcciones del 28/11: inicio después de inicio y teléfono obligatorio
class ReglasCapturaTest {

    private fun lectura(tipo: TipoLectura) =
        Lectura(id = 1, tipo = tipo, valorKwh = 156_250.0, capturadaEn = "2026-11-23T13:30:00Z", metodo = MetodoLectura.MANUAL)

    // El inicio es del lunes 23/11 a las 07:30 en la escuela; su cierre vence el viernes 27/11 a las 20:00
    @Test
    fun despuesDeUnInicioSigueElCierreMientrasNoVenza() {
        val estado = LecturaUiState(anterior = lectura(TipoLectura.INICIO), tipo = TipoLectura.INICIO)
        assertEquals("2026-11-27T20:00-06:00", estado.limiteCierre)
        assertTrue(estado.inicioBloqueadoEn("2026-11-26T10:00:00-06:00"))
        assertTrue(estado.inicioBloqueadoEn("2026-11-27T20:00:00-06:00"))
        // Venció el plazo del cierre sin tomarlo: ya se puede tomar otro inicio
        assertFalse(estado.inicioBloqueadoEn("2026-11-27T20:01:00-06:00"))
        assertFalse(estado.inicioBloqueadoEn("2026-11-30T07:30:00-06:00"))

        val despuesDelCierre = LecturaUiState(anterior = lectura(TipoLectura.CIERRE), tipo = TipoLectura.INICIO)
        assertFalse(despuesDelCierre.inicioBloqueadoEn("2026-11-26T10:00:00-06:00"))
        assertEquals(TipoLectura.INICIO, despuesDelCierre.conTipoValido().tipo)
    }

    @Test
    fun cuentaElInicioQueQuedoSinEnviar() {
        val pendiente = LecturaPendiente(
            "u-1", TipoLectura.INICIO, 156_300.0, MetodoLectura.MANUAL, "2026-11-30T13:30:00Z",
            false, EstadoPendiente.PENDIENTE, null
        )
        val estado = LecturaUiState(anterior = lectura(TipoLectura.CIERRE), pendientes = listOf(pendiente))
        assertTrue(estado.inicioBloqueadoEn("2026-12-01T09:00:00-06:00"))
    }

    @Test
    fun elTelefonoEsObligatorio() {
        assertNotNull(Validador.validarTelefono(""))
        assertNotNull(Validador.validarTelefono("77512"))
        assertNull(Validador.validarTelefono("7751234567"))
    }
}
