package com.ecovolt.app.ui.respaldos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.RespaldosApi
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.model.Respaldo
import com.ecovolt.app.model.Respaldos
import com.ecovolt.app.model.confirmacionCorrecta
import com.ecovolt.app.ui.cursos.mensajeDe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RespaldosUiState(
    val datos: Respaldos? = null,
    val cargando: Boolean = false,
    val error: String? = null,
    val elegido: Respaldo? = null,         // el que se va a restaurar (diálogo abierto)
    val confirmacion: String = "",
    val restaurando: Boolean = false,
    val errorRestaurar: String? = null,
    val restaurado: String? = null,        // mensaje de la API: la sesión ya se cerró
    val sesionVencida: Boolean = false
) {
    val institucion: String get() = datos?.institucion.orEmpty()
    val puedeRestaurar: Boolean get() = !restaurando && confirmacionCorrecta(confirmacion, institucion)
}

// Respaldos de la escuela (solo Administrativo): se generan solos cada noche; aquí solo se
// restaura uno, escribiendo el nombre de la escuela. Al restaurar, la API cierra todas las sesiones.
class RespaldosViewModel(private val api: RespaldosApi) : ViewModel() {

    private val _estado = MutableStateFlow(RespaldosUiState())
    val estado: StateFlow<RespaldosUiState> = _estado.asStateFlow()

    fun cargar() {
        if (_estado.value.cargando || _estado.value.restaurando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            when (val r = api.listar()) {
                is Resultado.Exito -> _estado.update { it.copy(cargando = false, datos = r.datos) }
                is Resultado.NoAutenticado -> _estado.update { it.copy(cargando = false, sesionVencida = true) }
                else -> _estado.update { it.copy(cargando = false, error = mensajeDe(r)) }
            }
        }
    }

    // Al salir por una restauración o una sesión vencida: lo siguiente que se vea empieza de cero
    fun reiniciar() {
        _estado.value = RespaldosUiState()
    }

    fun elegir(respaldo: Respaldo) {
        _estado.update { it.copy(elegido = respaldo, confirmacion = "", errorRestaurar = null) }
    }

    fun cancelar() {
        if (_estado.value.restaurando) return
        _estado.update { it.copy(elegido = null, confirmacion = "", errorRestaurar = null) }
    }

    fun escribir(texto: String) {
        _estado.update { it.copy(confirmacion = texto, errorRestaurar = null) }
    }

    fun restaurar() {
        val e = _estado.value
        val respaldo = e.elegido ?: return
        if (!e.puedeRestaurar) return
        viewModelScope.launch {
            _estado.update { it.copy(restaurando = true, errorRestaurar = null) }
            when (val r = api.restaurar(respaldo.id, e.confirmacion)) {
                is Resultado.Exito -> _estado.update {
                    it.copy(restaurando = false, elegido = null, restaurado = r.datos.mensaje.ifBlank {
                        "Listo: los datos se restauraron. Vuelve a iniciar sesión."
                    })
                }
                is Resultado.Rechazo -> _estado.update {
                    it.copy(restaurando = false, errorRestaurar = r.campos["confirmacion"] ?: r.mensaje)
                }
                is Resultado.NoAutenticado -> _estado.update { it.copy(restaurando = false, elegido = null, sesionVencida = true) }
                else -> _estado.update { it.copy(restaurando = false, errorRestaurar = mensajeDe(r)) }
            }
        }
    }
}
