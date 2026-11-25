package com.ecovolt.app.ui.cursos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.repository.CursoRepository
import com.ecovolt.app.model.Curso
import com.ecovolt.app.model.MomentoEvaluacion
import com.ecovolt.app.model.ProgresoCurso
import com.ecovolt.app.model.aciertos
import com.ecovolt.app.model.calificar
import com.ecovolt.app.service.fechaHoy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Evaluación que la persona está contestando en este momento
data class EvaluacionEnCurso(
    val cursoId: Int,
    val momento: MomentoEvaluacion,
    val indice: Int = 0,                         // pregunta que se ve
    val respuestas: Map<Int, Int> = emptyMap()   // pregunta -> opción elegida
)

// Resultado de la última evaluación terminada, para la pantalla de resultados
data class ResultadoEvaluacion(
    val cursoId: Int,
    val momento: MomentoEvaluacion,
    val aciertos: Int,
    val total: Int,
    val calificacion: Int,                       // 0 a 100
    val calificacionInicial: Int?,               // para comparar en la evaluación final
    val respuestas: Map<Int, Int>
)

data class CursosUiState(
    val cursos: List<Curso> = emptyList(),
    val progreso: Map<Int, ProgresoCurso> = emptyMap(),   // por id de curso
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val evaluacion: EvaluacionEnCurso? = null,
    val resultado: ResultadoEvaluacion? = null
) {
    fun curso(id: Int): Curso? = cursos.firstOrNull { it.id == id }
}

// Un solo ViewModel para todo el apartado de cursos: lista, detalle, lecciones y evaluaciones.
// Así las pantallas comparten el avance sin volver a leerlo del teléfono.
class CursosViewModel(
    private val repositorio: CursoRepository,
    private val usuarioId: Int
) : ViewModel() {

    private val _estado = MutableStateFlow(CursosUiState(progreso = repositorio.progresoDe(usuarioId)))
    val estado: StateFlow<CursosUiState> = _estado.asStateFlow()

    // Se llama al abrir el apartado. Los cursos se piden una vez; el avance siempre está a la mano.
    fun cargar() {
        if (_estado.value.cargando || _estado.value.cursos.isNotEmpty()) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            repositorio.cursos()
                .onSuccess { cursos -> _estado.update { it.copy(cursos = cursos, cargando = false) } }
                .onFailure {
                    _estado.update {
                        it.copy(cargando = false, mensaje = "No pudimos cargar los cursos. Revisa tu conexión e intenta de nuevo.")
                    }
                }
        }
    }

    fun reintentar() {
        _estado.update { it.copy(cursos = emptyList()) }
        cargar()
    }

    // ---------------------------------------------------------------- Evaluaciones

    fun iniciarEvaluacion(cursoId: Int, momento: MomentoEvaluacion) {
        val actual = _estado.value.evaluacion
        // Si regresa a la misma evaluación (por ejemplo, tras girar la pantalla) no se pierden las respuestas
        if (actual != null && actual.cursoId == cursoId && actual.momento == momento) return
        _estado.update { it.copy(evaluacion = EvaluacionEnCurso(cursoId, momento)) }
    }

    fun elegirRespuesta(preguntaId: Int, opcionId: Int) {
        _estado.update { e ->
            val ev = e.evaluacion ?: return@update e
            e.copy(evaluacion = ev.copy(respuestas = ev.respuestas + (preguntaId to opcionId)))
        }
    }

    fun siguientePregunta() {
        _estado.update { e ->
            val ev = e.evaluacion ?: return@update e
            val total = e.curso(ev.cursoId)?.preguntas(ev.momento)?.size ?: 0
            e.copy(evaluacion = ev.copy(indice = (ev.indice + 1).coerceAtMost((total - 1).coerceAtLeast(0))))
        }
    }

    fun preguntaAnterior() {
        _estado.update { e ->
            val ev = e.evaluacion ?: return@update e
            e.copy(evaluacion = ev.copy(indice = (ev.indice - 1).coerceAtLeast(0)))
        }
    }

    fun abandonarEvaluacion() {
        _estado.update { it.copy(evaluacion = null) }
    }

    // Califica, guarda el avance y deja el resultado listo para mostrarse.
    // Devuelve false si faltan preguntas por contestar.
    fun terminarEvaluacion(): Boolean {
        val e = _estado.value
        val ev = e.evaluacion ?: return false
        val curso = e.curso(ev.cursoId) ?: return false
        val preguntas = curso.preguntas(ev.momento)
        if (preguntas.any { it.id !in ev.respuestas }) return false

        val calificacion = calificar(preguntas, ev.respuestas)
        val anterior = e.progreso[curso.id] ?: ProgresoCurso(usuarioId = usuarioId, cursoId = curso.id)
        val nuevo = when (ev.momento) {
            MomentoEvaluacion.INICIAL -> anterior.copy(
                calificacionInicial = calificacion,
                fechaInicio = anterior.fechaInicio ?: fechaHoy()
            )
            MomentoEvaluacion.FINAL -> anterior.copy(
                calificacionFinal = calificacion,
                respuestasFinales = ev.respuestas,
                fechaFin = fechaHoy()
            )
        }
        repositorio.guardarProgreso(nuevo)

        _estado.update {
            it.copy(
                progreso = it.progreso + (curso.id to nuevo),
                evaluacion = null,
                resultado = ResultadoEvaluacion(
                    cursoId = curso.id,
                    momento = ev.momento,
                    aciertos = aciertos(preguntas, ev.respuestas),
                    total = preguntas.size,
                    calificacion = calificacion,
                    calificacionInicial = nuevo.calificacionInicial,
                    respuestas = ev.respuestas
                )
            )
        }
        return true
    }

    // Resultado para la pantalla de resultados. Si la app se cerró después de terminar,
    // se reconstruye con el avance guardado (solo la evaluación final guarda las respuestas).
    fun resultadoDe(cursoId: Int, momento: MomentoEvaluacion): ResultadoEvaluacion? {
        val e = _estado.value
        e.resultado?.let { if (it.cursoId == cursoId && it.momento == momento) return it }
        val curso = e.curso(cursoId) ?: return null
        val progreso = e.progreso[cursoId] ?: return null
        val preguntas = curso.preguntas(momento)
        return when (momento) {
            MomentoEvaluacion.INICIAL -> progreso.calificacionInicial?.let { cal ->
                ResultadoEvaluacion(cursoId, momento, (cal * preguntas.size + 50) / 100, preguntas.size, cal, cal, emptyMap())
            }
            MomentoEvaluacion.FINAL -> progreso.calificacionFinal?.let { cal ->
                ResultadoEvaluacion(
                    cursoId, momento, aciertos(preguntas, progreso.respuestasFinales), preguntas.size, cal,
                    progreso.calificacionInicial, progreso.respuestasFinales
                )
            }
        }
    }

    // ---------------------------------------------------------------- Lecciones

    fun completarLeccion(cursoId: Int, leccionId: Int) {
        val anterior = _estado.value.progreso[cursoId] ?: ProgresoCurso(usuarioId = usuarioId, cursoId = cursoId)
        if (leccionId in anterior.leccionesCompletadas) return
        val nuevo = anterior.copy(leccionesCompletadas = anterior.leccionesCompletadas + leccionId)
        repositorio.guardarProgreso(nuevo)
        _estado.update { it.copy(progreso = it.progreso + (cursoId to nuevo)) }
    }

    // Borra el avance para volver a tomar el curso desde la evaluación inicial
    fun reiniciarCurso(cursoId: Int) {
        val nuevo = ProgresoCurso(usuarioId = usuarioId, cursoId = cursoId)
        repositorio.guardarProgreso(nuevo)
        _estado.update { it.copy(progreso = it.progreso + (cursoId to nuevo), resultado = null) }
    }
}
