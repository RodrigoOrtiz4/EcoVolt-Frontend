package com.ecovolt.app.model

import kotlinx.serialization.Serializable

// Cursos de ahorro de energía.
// Cada clase corresponde a una tabla de la base de datos (ver docs/cursos_base_de_datos.sql):
//   Curso -> cursos, Leccion -> lecciones, BloqueLeccion -> leccion_bloques,
//   Pregunta -> preguntas, Opcion -> opciones, ProgresoCurso -> progreso_cursos.
// Por ahora los cursos vienen de CursosLocales; después llegarán del backend con el mismo formato.

data class Curso(
    val id: Int,
    val titulo: String,
    val descripcion: String,
    val icono: String,                       // emoji de la tarjeta
    val nivel: NivelCurso,
    val duracionMinutos: Int,                // tiempo aproximado de todo el curso
    val lecciones: List<Leccion>,            // ordenadas por `orden`
    val evaluacionInicial: List<Pregunta>,   // para saber cuánto sabe antes de empezar
    val evaluacionFinal: List<Pregunta>      // para saber cuánto aprendió
) {
    fun leccion(id: Int): Leccion? = lecciones.firstOrNull { it.id == id }

    fun preguntas(momento: MomentoEvaluacion): List<Pregunta> =
        if (momento == MomentoEvaluacion.INICIAL) evaluacionInicial else evaluacionFinal
}

enum class NivelCurso(val etiqueta: String) {
    BASICO("Básico"),
    INTERMEDIO("Intermedio"),
    AVANZADO("Avanzado")
}

data class Leccion(
    val id: Int,
    val orden: Int,
    val titulo: String,
    val resumen: String,
    val duracionMinutos: Int,
    val bloques: List<BloqueLeccion>
)

// El contenido de una lección se arma con bloques, así se guarda fácil en una tabla
// (una fila por bloque) y la app decide cómo pintar cada tipo.
data class BloqueLeccion(
    val tipo: TipoBloque,
    val texto: String,             // en LISTA, un renglón por elemento (separados con \n)
    val titulo: String? = null     // opcional en DATO y EJEMPLO
)

enum class TipoBloque {
    PARRAFO,     // texto normal
    DATO,        // dato clave, se resalta en verde
    EJEMPLO,     // ejemplo de la vida diaria, se resalta en azul
    LISTA        // viñetas
}

data class Pregunta(
    val id: Int,
    val enunciado: String,
    val opciones: List<Opcion>,
    val explicacion: String        // se muestra al revisar la evaluación final
) {
    val opcionCorrecta: Opcion? get() = opciones.firstOrNull { it.correcta }
}

data class Opcion(
    val id: Int,
    val texto: String,
    val correcta: Boolean
)

enum class MomentoEvaluacion(val titulo: String) {
    INICIAL("Evaluación inicial"),
    FINAL("Evaluación final")
}

// Avance de una persona en un curso. Se guarda en el teléfono por usuario;
// cuando exista el backend se enviará a la tabla progreso_cursos.
@Serializable
data class ProgresoCurso(
    val usuarioId: Int,
    val cursoId: Int,
    val calificacionInicial: Int? = null,          // 0 a 100; null = aún no presenta la evaluación inicial
    val leccionesCompletadas: Set<Int> = emptySet(),
    val calificacionFinal: Int? = null,            // 0 a 100; null = aún no presenta la evaluación final
    val respuestasFinales: Map<Int, Int> = emptyMap(),  // pregunta -> opción elegida, para la revisión
    val fechaInicio: String? = null,               // AAAA-MM-DD
    val fechaFin: String? = null                   // AAAA-MM-DD
) {
    val inicialPresentada: Boolean get() = calificacionInicial != null
    val terminado: Boolean get() = calificacionFinal != null
}

// En qué parte del curso va la persona; decide qué botón se muestra en el detalle del curso
enum class EtapaCurso { SIN_EMPEZAR, LECCIONES, EVALUACION_FINAL, TERMINADO }

fun etapaDe(curso: Curso, progreso: ProgresoCurso?): EtapaCurso = when {
    progreso == null || !progreso.inicialPresentada -> EtapaCurso.SIN_EMPEZAR
    progreso.terminado -> EtapaCurso.TERMINADO
    curso.lecciones.all { it.id in progreso.leccionesCompletadas } -> EtapaCurso.EVALUACION_FINAL
    else -> EtapaCurso.LECCIONES
}

// Avance de 0 a 1: evaluación inicial, cada lección y la evaluación final cuentan como un paso
fun avanceDe(curso: Curso, progreso: ProgresoCurso?): Float {
    if (progreso == null) return 0f
    val pasos = curso.lecciones.size + 2
    var hechos = 0
    if (progreso.inicialPresentada) hechos++
    hechos += curso.lecciones.count { it.id in progreso.leccionesCompletadas }
    if (progreso.terminado) hechos++
    return hechos.toFloat() / pasos
}

// Calificación de 0 a 100 redondeada: aciertos * 100 / total
fun calificar(preguntas: List<Pregunta>, respuestas: Map<Int, Int>): Int {
    if (preguntas.isEmpty()) return 0
    return (aciertos(preguntas, respuestas) * 100 + preguntas.size / 2) / preguntas.size
}

fun aciertos(preguntas: List<Pregunta>, respuestas: Map<Int, Int>): Int =
    preguntas.count { p -> p.opcionCorrecta != null && respuestas[p.id] == p.opcionCorrecta?.id }
