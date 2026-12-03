package com.ecovolt.app.ui.alumno

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.AprendizajeRepository
import com.ecovolt.app.model.GrupoDocente
import com.ecovolt.app.model.EstadoReto
import com.ecovolt.app.model.Reto
import com.ecovolt.app.service.Foto
import com.ecovolt.app.service.ResultadoFoto
import com.ecovolt.app.service.SelectorFoto
import com.ecovolt.app.model.TablaPosiciones
import com.ecovolt.app.ui.cursos.VIENDO_GUARDADO
import com.ecovolt.app.ui.cursos.mensajeDe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// ================================================================ Retos (RF-026, RF-032)

data class RetosUiState(
    val retos: List<Reto> = emptyList(),
    val puntos: Int = 0,                       // ganados con retos validados
    val tipo: String = "escuela",              // escuela u hogar
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val logro: String? = null                  // "¡Reto enviado! Tu docente lo revisará..."
) {
    // Primero los que puede enviar (pendientes y rechazados), luego en revisión, validados y vencidos
    val visibles: List<Reto> get() = retos.filter { it.tipo == tipo }.sortedBy { orden(it) }
    fun cuantos(tipo: String): Int = retos.count { it.tipo == tipo && it.puedeEnviar }

    private fun orden(r: Reto): Int = when {
        r.puedeEnviar && r.estado == EstadoReto.RECHAZADO -> 0
        r.puedeEnviar -> 1
        r.estado == EstadoReto.POR_VALIDAR -> 2
        r.estado == EstadoReto.VALIDADO -> 3
        else -> 4
    }
}

class RetosViewModel(private val repository: AprendizajeRepository) : ViewModel() {

    private val _estado = MutableStateFlow(
        repository.retosGuardados().let { RetosUiState(retos = it?.retos.orEmpty(), puntos = it?.puntos ?: 0) }
    )
    val estado: StateFlow<RetosUiState> = _estado.asStateFlow()

    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            when (val r = repository.retos()) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, retos = r.datos.retos, puntos = r.datos.puntos) }
                is Resultado.SinConexion -> _estado.update {
                    it.copy(cargando = false, mensaje = if (it.retos.isNotEmpty()) VIENDO_GUARDADO else r.mensaje)
                }
                else -> _estado.update { it.copy(cargando = false, mensaje = mensajeDe(r)) }
            }
        }
    }

    fun elegirTipo(tipo: String) = _estado.update { it.copy(tipo = tipo) }

    private var quitarLogro: Job? = null

    // Lo llama la pantalla de envío al terminar: el reto queda "en revisión".
    // El mensaje de "¡Reto enviado!" se quita solo a los 6 segundos.
    fun alEnviar(reto: Reto, mensaje: String) {
        _estado.update {
            it.copy(retos = it.retos.map { x -> if (x.id == reto.id) reto else x }, tipo = reto.tipo, logro = mensaje)
        }
        quitarLogro?.cancel()
        quitarLogro = viewModelScope.launch {
            delay(SEGUNDOS_LOGRO * 1000L)
            _estado.update { it.copy(logro = null) }
        }
    }

    fun ocultarLogro() {
        quitarLogro?.cancel()
        _estado.update { it.copy(logro = null) }
    }

    private companion object {
        const val SEGUNDOS_LOGRO = 6
    }
}

// ================================================================ Enviar un reto (foto obligatoria)

data class EnviarRetoUiState(
    val reto: Reto? = null,
    val foto: Foto? = null,
    val comentario: String = "",
    val procesandoFoto: Boolean = false,
    val enviando: Boolean = false,
    val errorFoto: String? = null,
    val errorComentario: String? = null,
    val mensaje: String? = null
) {
    val ocupado: Boolean get() = procesandoFoto || enviando
}

class EnviarRetoViewModel(
    private val selector: SelectorFoto,
    private val repository: AprendizajeRepository,
    retoId: Int
) : ViewModel() {

    private val _estado = MutableStateFlow(EnviarRetoUiState(reto = repository.retoGuardado(retoId)))
    val estado: StateFlow<EnviarRetoUiState> = _estado.asStateFlow()

    fun alCambiarComentario(valor: String) {
        if (valor.length > 300) return
        _estado.update { it.copy(comentario = valor, errorComentario = null) }
    }

    fun tomarFoto() = pedirFoto { selector.tomarFoto(it) }

    fun elegirDeGaleria() = pedirFoto { selector.elegirDeGaleria(it) }

    fun quitarFoto() = _estado.update { it.copy(foto = null, errorFoto = null) }

    private fun pedirFoto(abrir: ((ResultadoFoto) -> Unit) -> Unit) {
        if (_estado.value.ocupado) return
        _estado.update { it.copy(procesandoFoto = true, mensaje = null) }
        abrir { resultado ->
            when (resultado) {
                is ResultadoFoto.Obtenida -> _estado.update { it.copy(procesandoFoto = false, foto = resultado.foto, errorFoto = null) }
                ResultadoFoto.Cancelada -> _estado.update { it.copy(procesandoFoto = false) }
                is ResultadoFoto.Error -> _estado.update { it.copy(procesandoFoto = false, mensaje = resultado.mensaje) }
            }
        }
    }

    fun enviar(alEnviar: (Reto, String) -> Unit) {
        val actual = _estado.value
        val reto = actual.reto ?: return
        if (actual.ocupado) return
        if (actual.foto == null) {
            _estado.update { it.copy(errorFoto = "Toma una foto de lo que hiciste para enviar el reto.") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, mensaje = null) }
            when (val r = repository.enviarReto(reto.id, actual.foto?.bytes, actual.comentario)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(enviando = false) }
                    alEnviar(r.datos.reto, r.datos.mensaje.ifBlank { "¡Reto enviado! Tu docente lo revisará." })
                }
                is Resultado.Rechazo -> _estado.update {
                    it.copy(
                        enviando = false,
                        errorFoto = r.campos["fotoBase64"],
                        errorComentario = r.campos["comentario"],
                        mensaje = if (r.campos.isEmpty()) r.mensaje else null
                    )
                }
                else -> _estado.update { it.copy(enviando = false, mensaje = mensajeDe(r)) }
            }
        }
    }
}

// ================================================================ Tabla de posiciones (RF-028, RF-029)

data class PosicionesUiState(
    val tabla: TablaPosiciones? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null
)

// grupoId = null: la del grupo del alumno; con id: la de un grupo del docente
class PosicionesViewModel(private val repository: AprendizajeRepository, private val grupoId: Int?) : ViewModel() {

    private val _estado = MutableStateFlow(PosicionesUiState(tabla = repository.posicionesGuardadas(grupoId)))
    val estado: StateFlow<PosicionesUiState> = _estado.asStateFlow()

    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            when (val r = repository.posiciones(grupoId)) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, tabla = r.datos) }
                is Resultado.SinConexion -> _estado.update {
                    it.copy(cargando = false, mensaje = if (it.tabla != null) VIENDO_GUARDADO else r.mensaje)
                }
                else -> _estado.update { it.copy(cargando = false, mensaje = mensajeDe(r)) }
            }
        }
    }
}

// ================================================================ Grupos del docente

data class GruposDocenteUiState(
    val grupos: List<GrupoDocente> = emptyList(),
    val cargando: Boolean = false,
    val mensaje: String? = null
)

class GruposDocenteViewModel(private val repository: AprendizajeRepository) : ViewModel() {

    private val _estado = MutableStateFlow(GruposDocenteUiState(grupos = repository.gruposGuardados().orEmpty()))
    val estado: StateFlow<GruposDocenteUiState> = _estado.asStateFlow()

    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            when (val r = repository.gruposDocente()) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, grupos = r.datos.filter { g -> g.activo }) }
                is Resultado.SinConexion -> _estado.update {
                    it.copy(cargando = false, mensaje = if (it.grupos.isNotEmpty()) VIENDO_GUARDADO else r.mensaje)
                }
                else -> _estado.update { it.copy(cargando = false, mensaje = mensajeDe(r)) }
            }
        }
    }
}

// ================================================================ Unirse a otro grupo (RF-025)

data class UnirseGrupoUiState(
    val codigo: String = "",
    val error: String? = null,
    val enviando: Boolean = false
)

class UnirseGrupoViewModel(private val repository: AprendizajeRepository) : ViewModel() {

    private val _estado = MutableStateFlow(UnirseGrupoUiState())
    val estado: StateFlow<UnirseGrupoUiState> = _estado.asStateFlow()

    // No se transforma lo que se escribe (cambiarlo al vuelo hace que el teclado pierda letras);
    // se pasa a mayúsculas y sin espacios al enviarlo
    fun alCambiarCodigo(valor: String) {
        if (valor.length <= 12) _estado.update { it.copy(codigo = valor, error = null) }
    }

    fun limpiar() = _estado.update { UnirseGrupoUiState() }

    // Cambia de grupo y conserva sus puntos
    fun unirse(alUnirse: (String) -> Unit) {
        val actual = _estado.value
        if (actual.enviando) return
        if (actual.codigo.trim().length < 4) {
            _estado.update { it.copy(error = "Escribe el código que te dio tu docente.") }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, error = null) }
            when (val r = repository.unirse(actual.codigo)) {
                is Resultado.Exito -> {
                    _estado.update { UnirseGrupoUiState() }
                    alUnirse(r.datos.mensaje.ifBlank { "¡Ya eres parte del grupo!" } + " Grupo ${r.datos.grupo.nombre}.")
                }
                is Resultado.Rechazo -> _estado.update { it.copy(enviando = false, error = r.campos["codigoGrupo"] ?: r.mensaje) }
                is Resultado.SinConexion -> _estado.update { it.copy(enviando = false, error = r.mensaje) }
                is Resultado.NoAutenticado -> _estado.update { it.copy(enviando = false) }
            }
        }
    }
}
