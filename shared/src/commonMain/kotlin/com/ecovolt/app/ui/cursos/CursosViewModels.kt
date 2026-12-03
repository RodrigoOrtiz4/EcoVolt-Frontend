package com.ecovolt.app.ui.cursos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.AprendizajeRepository
import com.ecovolt.app.data.repository.BorradorCuestionario
import com.ecovolt.app.model.ConsumoEscuela
import com.ecovolt.app.model.Evaluacion
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.LeccionRef
import com.ecovolt.app.model.LeccionTerminada
import com.ecovolt.app.model.MisCursos
import com.ecovolt.app.model.Posicion
import com.ecovolt.app.model.ResultadoEvaluacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Se muestra cuando no hay internet pero sí hay datos guardados
const val VIENDO_GUARDADO = "Sin conexión. Ves lo último que se cargó."

// Mensaje de un error de la API para la pantalla, o null si no hay nada que decir
internal fun mensajeDe(r: Resultado<*>): String? = when (r) {
    is Resultado.Exito, is Resultado.NoAutenticado -> null
    is Resultado.Rechazo -> r.mensaje
    is Resultado.SinConexion -> r.mensaje
}

// ================================================================ Mis cursos (inicio, pestaña Cursos y detalle)

data class MisCursosUiState(
    val datos: MisCursos? = null,
    val miPosicion: Posicion? = null,
    val companeros: Int = 0,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val sinGrupo: Boolean = false,       // 409 SIN_GRUPO: debe unirse con el código de su docente
    val consumo: ConsumoEscuela? = null  // consumo de la escuela para las equivalencias del inicio
)

// GET /mis-cursos (grupo, puntos y cursos con sus pasos) y su lugar en GET /posiciones
class MisCursosViewModel(private val repository: AprendizajeRepository) : ViewModel() {

    private val _estado = MutableStateFlow(MisCursosUiState(datos = repository.misCursosGuardados(), consumo = repository.consumoEscuelaGuardado()))
    val estado: StateFlow<MisCursosUiState> = _estado.asStateFlow()

    /** ¿Dejó la evaluación a medias en este teléfono? Así el botón dice "Continuar" y no "Empezar". */
    fun evaluacionAMedias(cursoId: Int, momento: String): Boolean =
        !repository.borrador(cursoId, momento)?.respuestas.isNullOrEmpty()

    // Se llama cada vez que se abre la pantalla: así se ven los pasos y puntos recién ganados
    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            val r = repository.misCursos()
            when (r) {
                is Resultado.Exito -> _estado.update { it.copy(datos = r.datos, sinGrupo = false) }
                is Resultado.Rechazo -> _estado.update {
                    if (r.codigo == "SIN_GRUPO") it.copy(sinGrupo = true, datos = null, mensaje = r.mensaje) else it.copy(mensaje = r.mensaje)
                }
                is Resultado.SinConexion -> _estado.update {
                    it.copy(datos = it.datos ?: repository.misCursosGuardados(), mensaje = if (it.datos != null) VIENDO_GUARDADO else r.mensaje)
                }
                is Resultado.NoAutenticado -> Unit
            }
            if (!_estado.value.sinGrupo) {
                val tabla = (repository.posiciones(null) as? Resultado.Exito)?.datos ?: repository.posicionesGuardadas(null)
                _estado.update { it.copy(miPosicion = tabla?.posiciones?.firstOrNull { p -> p.esTu }, companeros = tabla?.posiciones?.size ?: 0) }
            }
            // El consumo de la escuela no depende del grupo
            (repository.consumoEscuela() as? Resultado.Exito)?.let { c -> _estado.update { it.copy(consumo = c.datos) } }
            _estado.update { it.copy(cargando = false) }
        }
    }
}

// ================================================================ Evaluación (inicial o final)

data class EvaluacionUiState(
    val evaluacion: Evaluacion? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,                   // p. ej. bloqueada: dice por qué y en qué paso va
    val indice: Int = 0,
    val respuestas: Map<Int, Int> = emptyMap(),   // preguntaId → opcionId
    val retomado: Boolean = false,                 // se abrió con respuestas guardadas de antes
    val enviando: Boolean = false,
    val errorEnvio: String? = null,
    val resultado: ResultadoEvaluacion? = null,
    val siguienteLeccion: LeccionRef? = null      // la que se abre con "Empezar lecciones"
)

// GET /mis-cursos/{id}/evaluacion: una pregunta por pantalla. Las respuestas elegidas se guardan
// en el teléfono mientras se contesta, para retomarla si se interrumpe (RNF-F-002).
class EvaluacionViewModel(private val repository: AprendizajeRepository, private val cursoId: Int) : ViewModel() {

    private val _estado = MutableStateFlow(EvaluacionUiState())
    val estado: StateFlow<EvaluacionUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            val r = repository.evaluacion(cursoId)
            val evaluacion = when (r) {
                is Resultado.Exito -> r.datos
                // Sin internet: la copia guardada, si es la que le toca
                is Resultado.SinConexion -> repository.evaluacionGuardada(cursoId)
                else -> null
            }
            if (evaluacion == null) {
                _estado.update { it.copy(cargando = false, evaluacion = null, mensaje = mensajeDe(r)) }
                return@launch
            }
            val borrador = repository.borrador(cursoId, evaluacion.momento)
            _estado.update {
                it.copy(
                    cargando = false,
                    evaluacion = evaluacion,
                    indice = (borrador?.indice ?: 0).coerceIn(0, (evaluacion.preguntas.size - 1).coerceAtLeast(0)),
                    respuestas = borrador?.respuestas.orEmpty(),
                    retomado = !borrador?.respuestas.isNullOrEmpty()
                )
            }
        }
    }

    private fun preguntas() = _estado.value.evaluacion?.preguntas.orEmpty().sortedBy { it.orden }

    fun elegir(preguntaId: Int, opcionId: Int) {
        _estado.update { it.copy(respuestas = it.respuestas + (preguntaId to opcionId), errorEnvio = null) }
        guardarBorrador()
    }

    fun siguiente() = moverA(_estado.value.indice + 1)
    fun anterior() = moverA(_estado.value.indice - 1)

    private fun moverA(indice: Int) {
        if (indice !in preguntas().indices) return
        _estado.update { it.copy(indice = indice, retomado = false) }
        guardarBorrador()
    }

    private fun guardarBorrador() {
        val actual = _estado.value
        val momento = actual.evaluacion?.momento ?: return
        repository.guardarBorrador(cursoId, momento, BorradorCuestionario(actual.indice, actual.respuestas))
    }

    // "Enviar respuestas": la API califica al instante
    fun enviar(alTerminar: () -> Unit) {
        val actual = _estado.value
        if (actual.enviando) return
        val evaluacion = actual.evaluacion ?: return
        if (evaluacion.preguntas.any { it.id !in actual.respuestas }) {
            _estado.update { it.copy(errorEnvio = "Contesta todas las preguntas antes de enviar.") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, errorEnvio = null) }
            when (val r = repository.responder(cursoId, evaluacion.momento, actual.respuestas)) {
                is Resultado.Exito -> {
                    // Tras la inicial se abre la primera lección; se pide el curso para saber cuál es
                    val siguiente = (repository.curso(cursoId) as? Resultado.Exito)?.datos?.siguienteLeccion
                    _estado.update { it.copy(enviando = false, resultado = r.datos, siguienteLeccion = siguiente) }
                    alTerminar()
                }
                is Resultado.SinConexion -> _estado.update {
                    it.copy(enviando = false, errorEnvio = "Sin conexión. Tus respuestas quedaron guardadas en el teléfono; envíalas cuando tengas internet.")
                }
                is Resultado.Rechazo -> {
                    _estado.update { it.copy(enviando = false, errorEnvio = r.campos.values.firstOrNull() ?: r.mensaje) }
                    if (r.codigo == "YA_CONTESTADO") cargar()
                }
                is Resultado.NoAutenticado -> _estado.update { it.copy(enviando = false) }
            }
        }
    }
}

// ================================================================ Lección

data class LeccionUiState(
    val leccion: Leccion? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,                   // 409 LECCION_BLOQUEADA: por qué no se abre
    val bloqueada: Boolean = false,
    val repasoElegida: Int? = null,                // opción elegida en la pregunta rápida
    val terminando: Boolean = false,
    val errorTerminar: String? = null,
    val imagenes: Map<String, ByteArray> = emptyMap()
)

// GET /mis-sesiones/{id}: bloques de la lección y su pregunta rápida (de repaso, sin calificación).
// "Terminé" la marca como leída (POST /mis-sesiones/{id}/terminar) y dice qué sigue.
class LeccionViewModel(private val repository: AprendizajeRepository, private val leccionId: Int) : ViewModel() {

    private val _estado = MutableStateFlow(LeccionUiState(leccion = repository.leccionGuardada(leccionId)))
    val estado: StateFlow<LeccionUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            when (val r = repository.leccion(leccionId)) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, leccion = r.datos, bloqueada = false) }
                is Resultado.Rechazo -> _estado.update {
                    it.copy(cargando = false, leccion = null, bloqueada = r.codigo == "LECCION_BLOQUEADA", mensaje = r.mensaje)
                }
                is Resultado.SinConexion -> _estado.update {
                    it.copy(cargando = false, mensaje = if (it.leccion != null) VIENDO_GUARDADO else r.mensaje)
                }
                is Resultado.NoAutenticado -> _estado.update { it.copy(cargando = false) }
            }
            _estado.value.leccion?.bloques?.mapNotNull { it.imagen }?.forEach { cargarImagen(it) }
        }
    }

    private fun cargarImagen(nombre: String) {
        if (nombre in _estado.value.imagenes) return
        viewModelScope.launch {
            repository.imagenLeccion(nombre)?.let { bytes -> _estado.update { it.copy(imagenes = it.imagenes + (nombre to bytes)) } }
        }
    }

    fun elegirRepaso(opcionId: Int) {
        if (_estado.value.repasoElegida == null) _estado.update { it.copy(repasoElegida = opcionId) }
    }

    fun terminar(alTerminar: (LeccionTerminada) -> Unit) {
        if (_estado.value.terminando) return
        viewModelScope.launch {
            _estado.update { it.copy(terminando = true, errorTerminar = null) }
            when (val r = repository.terminarLeccion(leccionId)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(terminando = false, leccion = it.leccion?.copy(terminada = true)) }
                    alTerminar(r.datos)
                }
                else -> _estado.update { it.copy(terminando = false, errorTerminar = mensajeDe(r) ?: "No se pudo guardar. Intenta de nuevo.") }
            }
        }
    }
}
