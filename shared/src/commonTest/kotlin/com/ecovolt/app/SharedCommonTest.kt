package com.ecovolt.app

import com.ecovolt.app.config.ConfigServidor
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.Recordatorio
import com.ecovolt.app.model.Recordatorios
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.service.Fechas
import com.ecovolt.app.service.Validador
import com.ecovolt.app.service.formatoNumero
import com.ecovolt.app.service.numeroDeTexto
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Pruebas de la lógica que no depende de la pantalla: formatos, fechas, recordatorios,
// JSON de la API y validaciones. Se ejecutan con: ./gradlew :shared:testAndroidHostTest
class SharedCommonTest {

    private fun recordatorio(tipo: TipoLectura, estado: String) =
        Recordatorio("2026-11-23", "23–27 nov", tipo, "2026-11-24T12:00:00-06:00", estado)

    @Test
    fun formatoDeNumeros() {
        assertEquals("8,742.6", formatoNumero(8742.6))
        assertEquals("+128.4", formatoNumero(128.4, conSigno = true))
        assertEquals("-100.0", formatoNumero(-100.0))
        assertEquals("535", formatoNumero(535.0, 0))
    }

    @Test
    fun leerNumerosEscritos() {
        assertEquals(8742.6, numeroDeTexto("8,742.6"))
        assertEquals(8742.6, numeroDeTexto("8742,6"))
        assertEquals(8742.0, numeroDeTexto("8,742"))
        assertNull(numeroDeTexto("1.2.3"))
        assertNull(numeroDeTexto(""))
    }

    @Test
    fun fechasEnEspanol() {
        assertEquals("25 sep", Fechas.diaMes("2026-09-25"))
        assertEquals("2027-01-02", Fechas.sumarDias("2026-12-30", 3))
        assertEquals("2024-02-29", Fechas.sumarDias("2024-03-01", -1))
    }

    @Test
    fun recordatorioSiguientePrefiereLaVencida() {
        val semana = Recordatorios(
            inicio = recordatorio(TipoLectura.INICIO, "vencida"),
            cierre = recordatorio(TipoLectura.CIERRE, "pendiente")
        )
        assertEquals(TipoLectura.INICIO, semana.siguiente?.tipo)
    }

    @Test
    fun recordatorioSiguienteEsLaQueFalta() {
        val semana = Recordatorios(
            inicio = recordatorio(TipoLectura.INICIO, "hecha"),
            cierre = recordatorio(TipoLectura.CIERRE, "pendiente")
        )
        assertEquals(TipoLectura.CIERRE, semana.siguiente?.tipo)
    }

    @Test
    fun semanaCompletaNoPideLectura() {
        val semana = Recordatorios(
            inicio = recordatorio(TipoLectura.INICIO, "hecha"),
            cierre = recordatorio(TipoLectura.CIERRE, "hecha")
        )
        assertNull(semana.siguiente)
    }

    @Test
    fun leerLecturaDeLaApi() {
        val json = Json { ignoreUnknownKeys = true }
        val texto = """{"id":463,"uuidCliente":"2ef32fb1-781e-4e5f-99b9-204b96438a56","tipo":"inicio","valorKwh":156250.0,
            "capturadaEn":"2026-11-23T13:30:00Z","metodo":"ocr","estado":"usada_en_calculo","esAtipica":false,
            "tieneFoto":true,"responsable":{"id":4,"nombre":"Responsable Lectura"}}"""
        val lectura = json.decodeFromString<Lectura>(texto)
        assertEquals(TipoLectura.INICIO, lectura.tipo)
        assertEquals(MetodoLectura.OCR, lectura.metodo)
        assertEquals(156250.0, lectura.valorKwh)
        assertEquals("Responsable Lectura", lectura.responsable?.nombre)
    }

    @Test
    fun direccionDelServidor() {
        assertEquals("https://movil.escuela.edu.mx/api/v1", ConfigServidor(" https://movil.escuela.edu.mx/ ").urlApi)
    }

    @Test
    fun reglasDeContrasenaYCorreo() {
        assertNull(Validador.validarContrasenaSegura("EcoVolt#2026"))
        assertNotNull(Validador.validarContrasenaSegura("ecovolt2026"))   // sin mayúscula ni especial
        assertNotNull(Validador.validarContrasenaSegura("Eco#1"))         // muy corta
        assertNull(Validador.validarCorreo("ana@escuela.edu.mx"))
        assertNotNull(Validador.validarCorreo("ana@escuela"))
    }
}
