package com.ecovolt.app.ui.consejos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.AprendizajeRepository
import com.ecovolt.app.model.Recomendacion
import com.ecovolt.app.ui.cursos.VIENDO_GUARDADO
import com.ecovolt.app.ui.cursos.mensajeDe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Recomendaciones de ahorro para la escuela y el hogar (GET /recomendaciones?tipo=), para todos los roles
data class ConsejosUiState(
    val tipo: String = "escuela",
    val porTipo: Map<String, List<Recomendacion>> = emptyMap(),
    val cargando: Boolean = false,
    val mensaje: String? = null
) {
    val visibles: List<Recomendacion> get() = porTipo[tipo].orEmpty()
}

class ConsejosViewModel(private val repository: AprendizajeRepository) : ViewModel() {

    private val _estado = MutableStateFlow(
        ConsejosUiState(porTipo = TIPOS.associateWith { repository.recomendacionesGuardadas(it).orEmpty() })
    )
    val estado: StateFlow<ConsejosUiState> = _estado.asStateFlow()

    fun elegirTipo(tipo: String) = _estado.update { it.copy(tipo = tipo) }

    // Se llama cada vez que se abre la pantalla. Primero se ve lo guardado y luego lo del servidor.
    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            var mensaje: String? = null
            for (tipo in TIPOS) {
                when (val r = repository.recomendaciones(tipo)) {
                    is Resultado.Exito -> _estado.update { it.copy(porTipo = it.porTipo + (tipo to r.datos)) }
                    else -> mensaje = mensaje ?: mensajeDe(r)
                }
            }
            val hayGuardados = _estado.value.porTipo.values.any { it.isNotEmpty() }
            _estado.update {
                it.copy(cargando = false, mensaje = if (mensaje != null && hayGuardados) VIENDO_GUARDADO else mensaje)
            }
        }
    }

    companion object {
        val TIPOS = listOf("escuela", "hogar")
    }
}
