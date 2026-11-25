package com.ecovolt.app

import com.ecovolt.app.service.ElementoOcr
import com.ecovolt.app.service.ExtractorLectura
import com.ecovolt.app.service.LineaOcr
import com.ecovolt.app.service.PasadaOcr
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

// Casos reales de lo que el OCR lee mal en la pantalla de un medidor digital
class ExtractorLecturaTest {

    // Renglón con un solo pedazo de texto en (x, y) con letras de `alto` píxeles
    private fun linea(texto: String, x: Int, y: Int, alto: Int) =
        LineaOcr(texto, listOf(ElementoOcr(texto, x, y, texto.length * alto * 6 / 10, alto)))

    // Foto completa de un medidor: pantalla grande y textos chicos alrededor
    private fun fotoMedidor(pantalla: List<ElementoOcr>, textoPantalla: String) = PasadaOcr(
        "original",
        listOf(
            linea("CFE", 40, 20, 24),
            linea("MEDIDOR DIGITAL", 40, 60, 18),
            LineaOcr(textoPantalla, pantalla),
            linea("kWh", 700, 260, 22),
            linea("No. SERIE 4417203398", 40, 420, 16),
            linea("1000 imp/kWh", 40, 450, 16),
            linea("120 V 60 Hz 15(100) A", 40, 480, 16)
        )
    )

    private fun pantalla(texto: String) = listOf(ElementoOcr(texto, 120, 200, texto.length * 48, 80))

    @Test
    fun eligeElNumeroDeLaPantallaYNoLaSerieNiLasImpresiones() {
        val r = ExtractorLectura.candidatos(listOf(fotoMedidor(pantalla("01997.3"), "01997.3")))
        assertEquals("1997.3", r.first())
        assertFalse("4417203398" in r)
    }

    @Test
    fun corrigeLetrasDeSieteSegmentos() {
        assertEquals("1997.3", ExtractorLectura.candidatos(listOf(fotoMedidor(pantalla("OI997.3"), "OI997.3")), 1938.1).first())
        assertEquals("1938.1", ExtractorLectura.candidatos(listOf(fotoMedidor(pantalla("Ol93B.l"), "Ol93B.l")), 1925.7).first())
        assertEquals("5268.9", ExtractorLectura.candidatos(listOf(fotoMedidor(pantalla("0S2b8.g"), "0S2b8.g")), 5200.0).first())
    }

    @Test
    fun uneDigitosSeparadosYElDecimalEnOtroRecuadro() {
        // "0 1 9 9 7" con huecos chicos y el "3" del decimal más separado
        val alto = 80
        val digitos = "01997".mapIndexed { i, c -> ElementoOcr(c.toString(), 100 + i * 56, 200, 44, alto) }
        val decimal = ElementoOcr("3", 100 + 5 * 56 + 60, 205, 40, 70)
        val r = ExtractorLectura.candidatos(listOf(fotoMedidor(digitos + decimal, "0 1 9 9 7 3")), anterior = 1938.1)
        assertEquals("1997.3", r.first())
    }

    @Test
    fun decimalEnSuRecuadroSinLecturaAnterior() {
        // Primera lectura del sistema: no hay anterior, se decide solo por la separación
        val digitos = "01520".mapIndexed { i, c -> ElementoOcr(c.toString(), 100 + i * 56, 200, 44, 80) }
        val decimal = ElementoOcr("4", 100 + 5 * 56 + 70, 210, 38, 66)
        assertEquals("1520.4", ExtractorLectura.candidatos(listOf(fotoMedidor(digitos + decimal, "0 1 5 2 0 4"))).first())
    }

    @Test
    fun agregaElPuntoDecimalQueNoSeVioSiLaLecturaAnteriorLoConfirma() {
        val r = ExtractorLectura.candidatos(listOf(fotoMedidor(pantalla("019973"), "019973")), anterior = 1938.1)
        assertEquals("1997.3", r.first())
        assertTrue("19973" in r) // también se ofrece tal cual, por si acaso
    }

    @Test
    fun aceptaComaDecimalYSeparadorDeMiles() {
        assertEquals("8742.6", ExtractorLectura.candidatos("8742,6").first())
        assertEquals("1997.3", ExtractorLectura.candidatos("1,997.3").first())
    }

    @Test
    fun loQueSaleEnVariasPasadasGana() {
        val p1 = fotoMedidor(pantalla("01987.3"), "01987.3")            // el OCR confundió un 9 con 8
        val p2 = PasadaOcr("contraste", listOf(LineaOcr("01997.3", pantalla("01997.3"))))
        val p3 = PasadaOcr("segmentos", listOf(LineaOcr("01997.3", pantalla("01997.3"))))
        assertEquals("1997.3", ExtractorLectura.candidatos(listOf(p1, p2, p3), anterior = 1938.1).first())
    }

    @Test
    fun conLaLecturaAnteriorDescartaNumerosQueNoPuedenSer() {
        // La pantalla salió borrosa y el número más grande es la serie; el que puede seguir a 1938.1 gana
        val pasada = PasadaOcr(
            "original",
            listOf(
                LineaOcr("441720", listOf(ElementoOcr("441720", 50, 300, 300, 60))),
                LineaOcr("01997.3", listOf(ElementoOcr("01997.3", 60, 200, 330, 55)))
            )
        )
        assertEquals("1997.3", ExtractorLectura.candidatos(listOf(pasada), anterior = 1938.1).first())
    }

    @Test
    fun soloTextoComoAntes() {
        assertEquals(listOf("1520.4"), ExtractorLectura.candidatos("Lectura 1520.4 kWh").take(1))
        assertTrue(ExtractorLectura.candidatos("CFE MEDIDOR DIGITAL").isEmpty())
    }

    @Test
    fun ignoraPalabrasConLetrasConfundibles() {
        assertTrue(ExtractorLectura.candidatos("SOLO DIGITAL BIG").isEmpty())
    }
}
