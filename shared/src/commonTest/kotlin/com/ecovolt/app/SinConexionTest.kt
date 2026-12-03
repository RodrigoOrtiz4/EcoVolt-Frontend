package com.ecovolt.app

import com.ecovolt.app.data.remote.LecturasSincronizadas
import com.ecovolt.app.data.remote.ReportesSincronizados
import com.ecovolt.app.data.repository.ResumenEnvio
import com.ecovolt.app.data.repository.lotes
import com.ecovolt.app.model.EstadoPendiente
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Modo sin conexión (M5): lotes de envío, respuesta de /sincronizar y mensajes para la persona
class SinConexionTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun losLotesRespetanElMaximoDeElementos() {
        val partes = lotes((1..45).toList(), maximo = 20) { 0 }
        assertEquals(listOf(20, 20, 5), partes.map { it.size })
        assertEquals((1..45).toList(), partes.flatten()) // mismo orden de captura
    }

    @Test
    fun losLotesNoPasanDeTresMegasDeFotos() {
        // 20 fotos de 195 KB pesan 5.2 MB en Base64: no caben en un solo envío de 4 MB
        val partes = lotes(List(20) { it }, maximo = 20) { 195_000 }
        assertTrue(partes.size >= 2)
        partes.forEach { lote -> assertTrue(lote.size * (195_000 * 4 / 3 + 1_000) <= 3_000_000) }
        // Una sola foto enorme igual sale en su propio lote (la API decidirá)
        assertEquals(1, lotes(listOf(1), maximo = 20) { 5_000_000 }.size)
        assertEquals(0, lotes(emptyList<Int>(), maximo = 20) { 0 }.size)
    }

    @Test
    fun respuestaDeSincronizarLecturas() {
        val texto = """{"resultados":[
            {"uuidCliente":"a","ok":true,"duplicada":true,"lectura":{"id":5,"tipo":"inicio","valorKwh":10.5,"capturadaEn":"2026-11-23T13:30:00Z","metodo":"manual"},"alertas":[]},
            {"uuidCliente":"b","ok":false,"error":{"codigo":"LECTURA_ATIPICA","mensaje":"La lectura es menor que la anterior."}},
            {"uuidCliente":"c","ok":false,"error":{"codigo":"VALIDACION","mensaje":"Revisa los datos.","campos":{"valorKwh":"Escribe el valor del medidor en kWh."}}}
        ]}"""
        val r = json.decodeFromString(LecturasSincronizadas.serializer(), texto).resultados
        assertEquals(3, r.size)
        assertTrue(r[0].ok && r[0].duplicada)
        assertEquals(5, r[0].lectura?.id)
        assertEquals("LECTURA_ATIPICA", r[1].error?.codigo)
        assertEquals("Escribe el valor del medidor en kWh.", r[2].error?.texto) // primero el error del campo
    }

    @Test
    fun respuestaDeSincronizarReportes() {
        val texto = """{"resultados":[{"uuidCliente":"x","ok":false,"error":{"codigo":"VALIDACION","mensaje":"Elige un área válida."}}]}"""
        val r = json.decodeFromString(ReportesSincronizados.serializer(), texto).resultados.single()
        assertFalse(r.ok)
        assertEquals("Elige un área válida.", r.error?.texto)
    }

    @Test
    fun mensajesDelEnvio() {
        assertEquals("¡Pendientes enviados!", ResumenEnvio(enviados = 3).mensaje)
        assertTrue(ResumenEnvio(enviados = 3).exito)
        assertEquals("Sin conexión. Tus pendientes siguen guardados y se enviarán después.", ResumenEnvio(sinConexion = true).mensaje)
        assertEquals("Se enviaron 2. Los demás se enviarán cuando vuelva la conexión.", ResumenEnvio(enviados = 2, sinConexion = true).mensaje)
        assertEquals("Se envió 1. Revisa los que necesitan tu atención.", ResumenEnvio(enviados = 1, porConfirmar = 1).mensaje)
        assertEquals("Revisa los que necesitan tu atención.", ResumenEnvio(rechazados = 1).mensaje)
        assertFalse(ResumenEnvio(nada = true).exito)
    }

    @Test
    fun estadosDeLaCola() {
        assertEquals(EstadoPendiente.POR_CONFIRMAR, EstadoPendiente.de("por_confirmar"))
        assertEquals(EstadoPendiente.RECHAZADO, EstadoPendiente.de("rechazada"))
        assertEquals(EstadoPendiente.PENDIENTE, EstadoPendiente.de("otro"))
    }
}
