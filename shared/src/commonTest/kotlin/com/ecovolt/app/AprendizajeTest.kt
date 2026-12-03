package com.ecovolt.app

import com.ecovolt.app.data.repository.BorradorCuestionario
import com.ecovolt.app.model.EstadoLeccion
import com.ecovolt.app.model.Evaluacion
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.MisCursos
import com.ecovolt.app.model.MomentoEvaluacion
import com.ecovolt.app.model.PasoCurso
import com.ecovolt.app.model.ResultadoEvaluacion
import com.ecovolt.app.model.TablaPosiciones
import com.ecovolt.app.ui.cursos.lasLecciones
import com.ecovolt.app.ui.cursos.motivoBloqueo
import com.ecovolt.app.ui.cursos.porcentaje
import com.ecovolt.app.ui.cursos.textoPaso
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Recurso pedagógico del alumno (migración 010): JSON real de la API y reglas de las pantallas.
// Curso = evaluación inicial → lecciones en orden → evaluación final (mismas preguntas).
class AprendizajeTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun misCursosConSusPasosYLaLeccionQueSigue() {
        val texto = """{"grupo":{"id":1,"nombre":"1° A","grado":"1°"},"puntos":30,"cursos":[{"id":1,"titulo":"Brigada Energética",
            "descripcion":"Aprende...","puntos":25,"preguntas":5,"paso":"lecciones","avance":40,
            "evaluacionInicial":{"calificacion":40.0},"evaluacionFinal":null,"totalLecciones":3,"leccionesTerminadas":1,
            "siguienteLeccion":{"id":27,"numero":2,"titulo":"Cazadores de consumo fantasma"},"lecciones":[
            {"id":26,"numero":1,"titulo":"¿Qué es la electricidad?","resumen":"La energía...","minutos":1,"estado":"terminada"},
            {"id":27,"numero":2,"titulo":"Cazadores de consumo fantasma","minutos":2,"estado":"disponible"},
            {"id":28,"numero":3,"titulo":"Iluminación eficiente","minutos":1,"estado":"bloqueada"}]}]}"""
        val datos = json.decodeFromString(MisCursos.serializer(), texto)
        assertEquals(30, datos.puntos)
        val curso = datos.cursos.single()
        assertEquals(PasoCurso.LECCIONES, curso.paso)
        assertFalse(curso.terminado)
        assertEquals(27, curso.siguienteLeccion?.id)
        assertEquals(listOf(EstadoLeccion.TERMINADA, EstadoLeccion.DISPONIBLE, EstadoLeccion.BLOQUEADA), curso.lecciones.map { it.estado })
        assertEquals("Lección 2 de 3", textoPaso(curso))
        // Por qué la lección 3 no se abre: dice cuál falta terminar
        assertEquals("Primero termina la lección 2: Cazadores de consumo fantasma.", motivoBloqueo(curso))
        // Sin evaluación inicial, todo espera a la inicial
        val nuevo = curso.copy(paso = PasoCurso.INICIAL, evaluacionInicial = null)
        assertEquals("Empieza con la evaluación inicial", textoPaso(nuevo))
        assertTrue(motivoBloqueo(nuevo).startsWith("Primero contesta la evaluación inicial"))
        assertEquals("Terminado · ganaste 25 puntos", textoPaso(curso.copy(paso = PasoCurso.TERMINADO)))
    }

    @Test
    fun lasLeccionesEnSingularYPlural() {
        assertEquals("la lección", lasLecciones(1))
        assertEquals("las 3 lecciones", lasLecciones(3))
    }

    @Test
    fun leccionConBloquesYPreguntaRapida() {
        val texto = """{"id":28,"numero":3,"titulo":"Iluminación eficiente","resumen":"Incandescente, fluorescente y LED.","minutos":1,
            "bloques":[{"tipo":"texto","texto":"Primer párrafo.\n\nSegundo párrafo.\n\n"},
              {"tipo":"nota","tono":"consejo","titulo":"LED","texto":"Usa 75 % menos."},
              {"tipo":"lista","titulo":"Ideas","elementos":["Apaga","Limpia"]},
              {"tipo":"imagen","imagen":"0123456789abcdef0123456789abcdef.jpg","pie":"Una lámpara"}],
            "curso":{"id":1,"titulo":"Brigada"},"totalLecciones":3,"terminada":false,"siguiente":null,
            "repaso":{"id":9,"enunciado":"¿Qué conviene?","tipo":"opcion_multiple","orden":1,
              "opciones":[{"id":1,"texto":"Apagar","correcta":true},{"id":2,"texto":"Prender","correcta":false}]}}"""
        val leccion = json.decodeFromString(Leccion.serializer(), texto)
        assertEquals(listOf("Primer párrafo.", "Segundo párrafo."), leccion.bloques[0].parrafos)
        assertEquals("consejo", leccion.bloques[1].tono)
        assertEquals(listOf("Apaga", "Limpia"), leccion.bloques[2].elementos)
        assertEquals("0123456789abcdef0123456789abcdef.jpg", leccion.bloques[3].imagen)
        assertNull(leccion.siguiente)                               // la última: sigue la evaluación final
        assertEquals(1, leccion.repaso?.opciones?.single { it.correcta }?.id)
    }

    @Test
    fun evaluacionSinRespuestasYResultadoFinalConMejora() {
        val evaluacion = json.decodeFromString(Evaluacion.serializer(), """{"curso":{"id":1,"titulo":"Brigada"},"momento":"final","puntos":25,
            "preguntas":[{"id":3,"enunciado":"¿Unidad?","tipo":"opcion_multiple","orden":1,"opciones":[{"id":7,"texto":"Litros"},{"id":8,"texto":"kWh"}]}]}""")
        assertEquals("Evaluación final", MomentoEvaluacion.titulo(evaluacion.momento))
        assertFalse(evaluacion.preguntas.single().opciones.any { it.correcta })   // la API no manda la correcta

        val r = json.decodeFromString(ResultadoEvaluacion.serializer(), """{"momento":"final","calificacion":66.67,"correctas":2,"total":3,"detalle":[
            {"preguntaId":3,"opcionElegida":7,"opcionCorrecta":8,"acerto":false}],"calificacionInicial":33.33,"mejora":33.34,
            "cursoTerminado":true,"puntosGanados":25,"puntosTotales":40}""")
        assertTrue(r.cursoTerminado)
        assertEquals(8, r.detalle.single().opcionCorrecta)
        assertEquals("67 %", porcentaje(r.calificacion))
        assertEquals("33 %", porcentaje(r.calificacionInicial))
        assertEquals("—", porcentaje(null))
        assertEquals(25, r.puntosGanados)
    }

    @Test
    fun laEvaluacionInicialNoTraeElDetalle() {
        val r = json.decodeFromString(ResultadoEvaluacion.serializer(),
            """{"momento":"inicial","calificacion":40,"correctas":2,"total":5,"detalle":[],"calificacionInicial":null,"mejora":null,"cursoTerminado":false,"puntosGanados":0,"puntosTotales":15}""")
        assertTrue(r.detalle.isEmpty())
        assertNull(r.mejora)
        assertFalse(r.cursoTerminado)
    }

    @Test
    fun elBorradorDeLaEvaluacionSeGuardaYSeRecupera() {
        val borrador = BorradorCuestionario(indice = 2, respuestas = mapOf(1 to 1, 2 to 5))
        val texto = json.encodeToString(BorradorCuestionario.serializer(), borrador)
        assertEquals(borrador, json.decodeFromString(BorradorCuestionario.serializer(), texto))
    }

    @Test
    fun posicionesConEmpateYLaFilaPropia() {
        val texto = """{"grupo":{"id":1,"nombre":"1° A"},"posiciones":[
            {"lugar":1,"alumno":{"id":870,"nombre":"Valeria"},"puntos":90,"esTu":false},
            {"lugar":2,"alumno":{"id":875,"nombre":"Emiliano"},"puntos":40,"esTu":true},
            {"lugar":2,"alumno":{"id":877,"nombre":"Leonardo"},"puntos":40,"esTu":false}]}"""
        val t = json.decodeFromString(TablaPosiciones.serializer(), texto)
        assertEquals(875, t.posiciones.single { it.esTu }.alumno.id)
        assertEquals(2, t.posiciones.count { it.lugar == 2 })
        assertNull(t.grupo.grado)
    }
}
