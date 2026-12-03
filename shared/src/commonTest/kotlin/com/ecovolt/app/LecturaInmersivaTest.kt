package com.ecovolt.app

import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.data.repository.LecturaInmersivaRepository
import com.ecovolt.app.model.BloqueLeccion
import com.ecovolt.app.model.CursoRef
import com.ecovolt.app.model.FondoLectura
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.TamanoLectura
import com.ecovolt.app.model.TipoFragmento
import com.ecovolt.app.model.VelocidadLectura
import com.ecovolt.app.model.fragmentosDe
import com.ecovolt.app.model.inicioDePalabra
import com.ecovolt.app.service.EstadoVoz
import com.ecovolt.app.service.LectorVoz
import com.ecovolt.app.ui.inmersiva.LecturaInmersivaEstado
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Lectura inmersiva de las lecciones: qué se lee, en qué orden, pausar y seguir
class LecturaInmersivaTest {

    private class AjustesEnMemoria : AjustesStorage {
        val datos = mutableMapOf<String, String>()
        override fun leer(clave: String) = datos[clave]
        override fun guardar(clave: String, valor: String?) {
            if (valor == null) datos.remove(clave) else datos[clave] = valor
        }
    }

    // Voz de prueba: guarda lo que se le pidió leer y deja avisar palabras o el final a mano
    private class VozFalsa : LectorVoz {
        val leidos = mutableListOf<Pair<String, Float>>()
        var alPalabra: ((Int, Int) -> Unit)? = null
        var alTerminar: (() -> Unit)? = null
        var detenida = 0
        override suspend fun preparar() = EstadoVoz.LISTA
        override fun leer(texto: String, velocidad: Float, alPalabra: (Int, Int) -> Unit, alTerminar: () -> Unit) {
            leidos += texto to velocidad
            this.alPalabra = alPalabra
            this.alTerminar = alTerminar
        }
        override fun detener() { detenida++ }
        override fun instalarVoz() = true
        fun terminar() = alTerminar!!.invoke()
    }

    private val leccion = Leccion(
        id = 1, numero = 1, titulo = "Cazadores de energía", curso = CursoRef(1, "Brigada"),
        bloques = listOf(
            BloqueLeccion("texto", texto = "Primer párrafo.\n\nSegundo párrafo con más palabras."),
            BloqueLeccion("imagen", imagen = "foco.png"),   // sin pie: se ve, no se lee
            BloqueLeccion("nota", titulo = "Dato:", texto = "Un foco LED gasta menos", tono = "dato"),
            BloqueLeccion("lista", titulo = "Qué hacer", elementos = listOf("Apagar luces", " ", "Desconectar"))
        )
    )

    @Test
    fun fragmentosEnOrden() {
        val f = fragmentosDe(leccion)
        assertEquals(
            listOf(TipoFragmento.TITULO, TipoFragmento.PARRAFO, TipoFragmento.PARRAFO, TipoFragmento.IMAGEN,
                TipoFragmento.NOTA, TipoFragmento.SUBTITULO, TipoFragmento.ELEMENTO, TipoFragmento.ELEMENTO),
            f.map { it.tipo }
        )
        assertEquals("Dato. Un foco LED gasta menos.", f[4].texto)
        assertFalse(f[3].seLee)
        assertEquals("foco.png", f[3].imagen)
    }

    @Test
    fun inicioDeLaPalabra() {
        val t = "Segundo párrafo con más"
        assertEquals(8, inicioDePalabra(t, 11))
        assertEquals(8, inicioDePalabra(t, 8))
        assertEquals(0, inicioDePalabra(t, 3))
    }

    private fun nuevo(voz: LectorVoz? = VozFalsa()): Pair<LecturaInmersivaEstado, LecturaInmersivaRepository> {
        val repo = LecturaInmersivaRepository(AjustesEnMemoria())
        return LecturaInmersivaEstado(fragmentosDe(leccion), voz, repo) to repo
    }

    @Test
    fun leeTodoSeguidoSaltandoLaImagenSinPie() {
        val voz = VozFalsa()
        val (c, _) = nuevo(voz)
        c.reproducir()
        assertTrue(voz.leidos.isEmpty(), "Sin preparar la voz no lee")
        c.alPreparar(EstadoVoz.LISTA)
        c.reproducir()
        assertEquals("Cazadores de energía", voz.leidos.last().first)
        assertTrue(c.estado.value.leyendo)
        voz.alPalabra!!(10, 12)
        assertEquals(10 until 12, c.estado.value.palabra)
        voz.terminar(); voz.terminar()
        assertEquals("Segundo párrafo con más palabras.", voz.leidos.last().first)
        voz.terminar()
        assertEquals(4, c.estado.value.actual, "Se salta la imagen sin pie")
        repeat(4) { voz.terminar() }
        assertEquals(listOf("Apagar luces", "Desconectar"), voz.leidos.takeLast(2).map { it.first })
        voz.terminar()
        assertFalse(c.estado.value.leyendo)
        assertTrue(c.estado.value.termino)
        c.reproducir()
        assertEquals("Cazadores de energía", voz.leidos.last().first, "Al terminar, vuelve a empezar")
    }

    @Test
    fun pausarYSeguirDesdeLaPalabra() {
        val voz = VozFalsa()
        val (c, _) = nuevo(voz)
        c.alPreparar(EstadoVoz.LISTA)
        c.irA(2)
        assertEquals("Segundo párrafo con más palabras.", voz.leidos.last().first)
        voz.alPalabra!!(16, 19)   // "con"
        val avisoViejo = voz.alTerminar!!
        c.pausar()
        assertFalse(c.estado.value.leyendo)
        avisoViejo()
        assertEquals(2, c.estado.value.actual, "El aviso de una lectura detenida no avanza")
        c.reproducir()
        assertEquals("con más palabras.", voz.leidos.last().first)
        voz.alPalabra!!(4, 7)     // "más" dentro de lo que se volvió a leer
        assertEquals(20 until 23, c.estado.value.palabra)
    }

    @Test
    fun cambiarVelocidadSigueDondeIba() {
        val voz = VozFalsa()
        val (c, repo) = nuevo(voz)
        c.alPreparar(EstadoVoz.LISTA)
        c.irA(1)
        assertEquals(1.0f, voz.leidos.last().second)
        c.cambiarPreferencias(repo.preferencias.value.copy(velocidad = VelocidadLectura.LENTA))
        assertEquals(0.75f, voz.leidos.last().second)
        assertEquals("Primer párrafo.", voz.leidos.last().first)
    }

    @Test
    fun sinVozSoloMarcaElParrafo() {
        val (c, _) = nuevo(voz = null)
        assertEquals(EstadoVoz.NO_DISPONIBLE, c.estado.value.voz)
        c.irA(4)
        assertEquals(4, c.estado.value.actual)
        assertFalse(c.estado.value.leyendo)
        c.siguiente()
        assertEquals(5, c.estado.value.actual)
        c.anterior()
        assertEquals(4, c.estado.value.actual)
        assertNull(c.estado.value.palabra)
    }

    @Test
    fun preferenciasSeGuardan() {
        val ajustes = AjustesEnMemoria()
        val repo = LecturaInmersivaRepository(ajustes)
        assertEquals(FondoLectura.CREMA, repo.preferencias.value.fondo)
        assertTrue(repo.preferencias.value.enfoque)
        repo.cambiar(repo.preferencias.value.copy(tamano = TamanoLectura.ENORME, fondo = FondoLectura.OSCURO, enfoque = false, espaciado = true))
        val otra = LecturaInmersivaRepository(ajustes).preferencias.value
        assertEquals(TamanoLectura.ENORME, otra.tamano)
        assertEquals(FondoLectura.OSCURO, otra.fondo)
        assertFalse(otra.enfoque)
        assertTrue(otra.espaciado)
    }
}
