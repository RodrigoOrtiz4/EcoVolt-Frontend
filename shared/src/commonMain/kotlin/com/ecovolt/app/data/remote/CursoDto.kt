package com.ecovolt.app.data.remote

import com.ecovolt.app.model.BloqueLeccion
import com.ecovolt.app.model.Curso
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.NivelCurso
import com.ecovolt.app.model.Opcion
import com.ecovolt.app.model.Pregunta
import com.ecovolt.app.model.TipoBloque
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Formato del JSON que devolverá GET /cursos cuando los cursos estén en la base de datos.
// Sigue las tablas de docs/cursos_base_de_datos.sql; el backend arma un curso con sus
// lecciones, bloques, preguntas y opciones en un solo objeto.
@Serializable
data class CursoDto(
    val id: Int,
    val titulo: String,
    val descripcion: String,
    val icono: String,
    val nivel: String,                                   // "basico" o "intermedio"
    @SerialName("duracion_minutos") val duracionMinutos: Int,
    val lecciones: List<LeccionDto>,
    @SerialName("evaluacion_inicial") val evaluacionInicial: List<PreguntaDto>,
    @SerialName("evaluacion_final") val evaluacionFinal: List<PreguntaDto>
)

@Serializable
data class LeccionDto(
    val id: Int,
    val orden: Int,
    val titulo: String,
    val resumen: String,
    @SerialName("duracion_minutos") val duracionMinutos: Int,
    val bloques: List<BloqueDto>
)

@Serializable
data class BloqueDto(
    val tipo: String,                  // "parrafo", "dato", "ejemplo" o "lista"
    val texto: String,
    val titulo: String? = null
)

@Serializable
data class PreguntaDto(
    val id: Int,
    val enunciado: String,
    val opciones: List<OpcionDto>,
    val explicacion: String
)

@Serializable
data class OpcionDto(
    val id: Int,
    val texto: String,
    val correcta: Boolean
)

fun CursoDto.toModel() = Curso(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    icono = icono,
    nivel = when (nivel) {
        "avanzado" -> NivelCurso.AVANZADO
        "intermedio" -> NivelCurso.INTERMEDIO
        else -> NivelCurso.BASICO
    },
    duracionMinutos = duracionMinutos,
    lecciones = lecciones.sortedBy { it.orden }.map { it.toModel() },
    evaluacionInicial = evaluacionInicial.map { it.toModel() },
    evaluacionFinal = evaluacionFinal.map { it.toModel() }
)

fun LeccionDto.toModel() = Leccion(
    id = id,
    orden = orden,
    titulo = titulo,
    resumen = resumen,
    duracionMinutos = duracionMinutos,
    bloques = bloques.map { it.toModel() }
)

fun BloqueDto.toModel() = BloqueLeccion(
    tipo = when (tipo) {
        "dato" -> TipoBloque.DATO
        "ejemplo" -> TipoBloque.EJEMPLO
        "lista" -> TipoBloque.LISTA
        else -> TipoBloque.PARRAFO
    },
    texto = texto,
    titulo = titulo
)

fun PreguntaDto.toModel() = Pregunta(
    id = id,
    enunciado = enunciado,
    opciones = opciones.map { Opcion(it.id, it.texto, it.correcta) },
    explicacion = explicacion
)
