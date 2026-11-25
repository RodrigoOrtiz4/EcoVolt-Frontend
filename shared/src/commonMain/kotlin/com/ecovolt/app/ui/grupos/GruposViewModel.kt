package com.ecovolt.app.ui.grupos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.ServidorRechazoException
import com.ecovolt.app.data.remote.SesionExpiradaException
import com.ecovolt.app.data.repository.GrupoRepository
import com.ecovolt.app.model.Grupo
import com.ecovolt.app.service.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GruposUiState(
    val grupos: List<Grupo> = emptyList(),
    val cargando: Boolean = false,
    val errorCarga: String? = null,
    val nombreNuevo: String = "",
    val errorNombre: String? = null,
    val creando: Boolean = false,
    val recienCreado: Grupo? = null,        // para mostrar su código destacado
    val cambiando: Set<Int> = emptySet(),   // grupos cuyo interruptor se está guardando
    val mensaje: String? = null
)

private fun mensajeDe(e: Throwable, porDefecto: String): String = when (e) {
    is SesionExpiradaException -> "Tu sesión expiró. Vuelve a iniciar sesión."
    is ServidorRechazoException -> e.message ?: porDefecto
    else -> "No se pudo conectar con el servidor. Revisa tu conexión e intenta de nuevo."
}

class GruposViewModel(private val repositorio: GrupoRepository) : ViewModel() {

    private val _estado = MutableStateFlow(GruposUiState())
    val estado: StateFlow<GruposUiState> = _estado.asStateFlow()

    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorCarga = null) }
            repositorio.grupos()
                .onSuccess { lista -> _estado.update { it.copy(cargando = false, grupos = lista) } }
                .onFailure { e -> _estado.update { it.copy(cargando = false, errorCarga = mensajeDe(e, "No se pudieron cargar los grupos.")) } }
        }
    }

    fun alCambiarNombre(valor: String) {
        if (valor.length > 30) return
        _estado.update { it.copy(nombreNuevo = valor, errorNombre = null, mensaje = null) }
    }

    fun crear() {
        val actual = _estado.value
        if (actual.creando) return
        Validador.validarNombreGrupo(actual.nombreNuevo)?.let { error ->
            _estado.update { it.copy(errorNombre = error) }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(creando = true, mensaje = null) }
            repositorio.crear(actual.nombreNuevo)
                .onSuccess { grupo ->
                    _estado.update {
                        it.copy(creando = false, nombreNuevo = "", recienCreado = grupo, grupos = listOf(grupo) + it.grupos)
                    }
                }
                .onFailure { e ->
                    val rechazo = e as? ServidorRechazoException
                    _estado.update {
                        it.copy(
                            creando = false,
                            errorNombre = rechazo?.errores?.get("nombre"),
                            mensaje = if (rechazo?.errores?.get("nombre") != null) null else mensajeDe(e, "No se pudo crear el grupo.")
                        )
                    }
                }
        }
    }

    // Abre o cierra el código para registros nuevos
    fun cambiarActivo(grupo: Grupo, activo: Boolean) {
        if (grupo.id in _estado.value.cambiando) return
        viewModelScope.launch {
            _estado.update { it.copy(cambiando = it.cambiando + grupo.id, mensaje = null) }
            repositorio.cambiarActivo(grupo.id, activo)
                .onSuccess { nuevo ->
                    _estado.update { e ->
                        e.copy(
                            cambiando = e.cambiando - grupo.id,
                            grupos = e.grupos.map { if (it.id == nuevo.id) nuevo else it },
                            recienCreado = e.recienCreado?.let { r -> if (r.id == nuevo.id) nuevo else r }
                        )
                    }
                }
                .onFailure { e ->
                    _estado.update { it.copy(cambiando = it.cambiando - grupo.id, mensaje = mensajeDe(e, "No se pudo cambiar el grupo.")) }
                }
        }
    }

    fun ocultarRecienCreado() = _estado.update { it.copy(recienCreado = null) }
}
