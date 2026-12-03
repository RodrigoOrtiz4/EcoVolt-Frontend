package com.ecovolt.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Recurso pedagógico del alumno (guía, secciones 5.3 y 6.7). Nombres iguales a los de la API.

@Serializable
data class GrupoAlumno(val id: Int, val nombre: String, val grado: String? = null)

// Curso (migración 010): evaluación inicial → lecciones en orden → evaluación final (mismas preguntas).
// Cada paso se abre al terminar el anterior. Al terminar el curso se ganan sus puntos fijos.
object PasoCurso {
    const val INICIAL = "inicial"       // falta la evaluación inicial
    const val LECCIONES = "lecciones"   // leyendo las lecciones
    const val FINAL = "final"           // le toca la evaluación final
    const val TERMINADO = "terminado"
}

object EstadoLeccion {
    const val TERMINADA = "terminada"
    const val DISPONIBLE = "disponible" // la siguiente por leer
    const val BLOQUEADA = "bloqueada"
}

@Serializable
data class Calificacion(val calificacion: Double)

@Serializable
data class LeccionRef(val id: Int, val numero: Int, val titulo: String)

@Serializable
data class LeccionResumen(
    val id: Int,
    val numero: Int,
    val titulo: String,
    val resumen: String? = null,
    val minutos: Int = 1,
    val estado: String = EstadoLeccion.BLOQUEADA
)

@Serializable
data class CursoAlumno(
    val id: Int,
    val titulo: String,
    val descripcion: String = "",
    val puntos: Int = 0,                  // los que da terminarlo
    val preguntas: Int = 0,               // de la evaluación
    val paso: String = PasoCurso.INICIAL,
    val avance: Int = 0,                  // 0 a 100: pasos hechos
    val evaluacionInicial: Calificacion? = null,
    val evaluacionFinal: Calificacion? = null,
    val totalLecciones: Int = 0,
    val leccionesTerminadas: Int = 0,
    val siguienteLeccion: LeccionRef? = null,
    val lecciones: List<LeccionResumen> = emptyList()
) {
    val terminado: Boolean get() = paso == PasoCurso.TERMINADO
}

// GET /mis-cursos: grupo, puntos y cursos publicados en su grupo
@Serializable
data class MisCursos(val grupo: GrupoAlumno, val puntos: Int = 0, val cursos: List<CursoAlumno> = emptyList())

// "correcta" solo llega en la pregunta rápida de una lección (es de repaso, sin calificación)
@Serializable
data class OpcionCuestionario(val id: Int, val texto: String, val correcta: Boolean = false)

@Serializable
data class PreguntaCuestionario(
    val id: Int,
    val enunciado: String,
    val tipo: String = "opcion_multiple",   // opcion_multiple o verdadero_falso
    val orden: Int = 0,
    val opciones: List<OpcionCuestionario> = emptyList()
)

@Serializable
data class CursoRef(val id: Int, val titulo: String)

object MomentoEvaluacion {
    const val INICIAL = "inicial"
    const val FINAL = "final"
    fun titulo(momento: String) = if (momento == FINAL) "Evaluación final" else "Evaluación inicial"
}

// GET /mis-cursos/{id}/evaluacion: preguntas (sin respuestas) del momento que le toca
@Serializable
data class Evaluacion(
    val curso: CursoRef,
    val momento: String,
    val puntos: Int = 0,
    val preguntas: List<PreguntaCuestionario> = emptyList()
)

// Bloque de una lección: texto | nota (tono consejo, dato o aviso) | lista | imagen
@Serializable
data class BloqueLeccion(
    val tipo: String,
    val texto: String = "",
    val titulo: String = "",
    val tono: String = "dato",
    val elementos: List<String> = emptyList(),
    val imagen: String? = null,
    val pie: String = ""
) {
    val parrafos: List<String> get() = texto.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
}

// GET /mis-sesiones/{id}: una lección con sus bloques y su pregunta rápida opcional
@Serializable
data class Leccion(
    val id: Int,
    val numero: Int,
    val titulo: String,
    val resumen: String? = null,
    val minutos: Int = 1,
    val bloques: List<BloqueLeccion> = emptyList(),
    val curso: CursoRef,
    val totalLecciones: Int = 1,
    val terminada: Boolean = false,
    val siguiente: LeccionRef? = null,
    val repaso: PreguntaCuestionario? = null
)

// POST /mis-sesiones/{id}/terminar
@Serializable
data class LeccionTerminada(
    val leccionesTerminadas: Int = 0,
    val totalLecciones: Int = 0,
    val siguiente: LeccionRef? = null,
    val paso: String = PasoCurso.LECCIONES
)

@Serializable
data class RespuestaElegida(val preguntaId: Int, val opcionId: Int)

@Serializable
data class DetalleRespuesta(val preguntaId: Int, val opcionElegida: Int? = null, val opcionCorrecta: Int? = null, val acerto: Boolean = false)

// POST /mis-cursos/{id}/evaluacion/{momento}. En la inicial no llega el detalle (son las mismas
// preguntas de la final); en la final llega con la comparación y los puntos ganados.
@Serializable
data class ResultadoEvaluacion(
    val momento: String,
    val calificacion: Double,
    val correctas: Int,
    val total: Int,
    val detalle: List<DetalleRespuesta> = emptyList(),
    val calificacionInicial: Double? = null,
    val mejora: Double? = null,
    val cursoTerminado: Boolean = false,
    val puntosGanados: Int = 0,
    val puntosTotales: Int = 0
)

// Reto que publicó el docente en el grupo del alumno (GET /mis-retos).
// estado: pendiente (no lo ha enviado), por_validar, validado o rechazado (con su motivo).
// Los puntos se ganan cuando el docente lo valida; uno rechazado se puede volver a enviar.
@Serializable
data class Reto(
    val id: Int,
    val titulo: String,
    val descripcion: String = "",
    val tipo: String = "escuela",        // escuela u hogar
    val puntos: Int = 0,
    val fechaLimite: String? = null,     // AAAA-MM-DD, último día para enviarlo
    val vencido: Boolean = false,
    val docente: String = "",
    val estado: String = EstadoReto.PENDIENTE,
    val motivo: String? = null,
    val comentario: String? = null,
    val enviadoEn: String? = null,
    val revisadoEn: String? = null,
    val puedeEnviar: Boolean = false
)

object EstadoReto {
    const val PENDIENTE = "pendiente"
    const val POR_VALIDAR = "por_validar"
    const val VALIDADO = "validado"
    const val RECHAZADO = "rechazado"
}

@Serializable
data class MisRetos(val retos: List<Reto> = emptyList(), val puntos: Int = 0)

// POST /mis-retos/{id}/envios
@Serializable
data class EnvioReto(val comentario: String? = null, val fotoBase64: String? = null)

@Serializable
data class RetoEnviado(val reto: Reto, val mensaje: String = "")

@Serializable
data class PersonaRef(val id: Int, val nombre: String)

@Serializable
data class Posicion(val lugar: Int, val alumno: PersonaRef, val puntos: Int = 0, val esTu: Boolean = false)

// GET /posiciones: por puntos; empate = mismo lugar
@Serializable
data class TablaPosiciones(val grupo: GrupoAlumno, val posiciones: List<Posicion> = emptyList())

// GET /recomendaciones?tipo=escuela|hogar
@Serializable
data class Recomendacion(val tipo: String, val titulo: String, val texto: String)

// GET /grupos (docente): sus grupos, para ver las posiciones de cada uno
@Serializable
data class GrupoDocente(
    val id: Int,
    val nombre: String,
    val grado: String? = null,
    val codigo: String? = null,
    val activo: Boolean = true,
    val alumnos: Int = 0
)

@Serializable
data class GrupoUnido(val grupo: GrupoAlumno, val mensaje: String = "")

// GET /mi-escuela/consumo: la última semana de clases con dato y la anterior, para las equivalencias del alumno
@Serializable
data class SemanaConsumo(val semana: String, val etiqueta: String, val kwh: Double, val co2Kg: Double)

@Serializable
data class ConsumoEscuela(val ultima: SemanaConsumo? = null, val anterior: SemanaConsumo? = null, val kgCo2PorKwh: Double = 0.444)
