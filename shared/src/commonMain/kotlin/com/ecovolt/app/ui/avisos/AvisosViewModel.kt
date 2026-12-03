package com.ecovolt.app.ui.avisos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.AvisoApi
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.model.Notificacion
import com.ecovolt.app.ui.cursos.mensajeDe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AvisosUiState(
    val avisos: List<Notificacion> = emptyList(),
    val noLeidas: Int = 0,
    val cargando: Boolean = false,
    val cargado: Boolean = false,
    val mensaje: String? = null
)

// Avisos dentro de la app (GET /notificaciones): reportes nuevos, alertas de consumo, lecturas
// que faltan y solicitudes de cuenta. Son los mismos que llegan como notificación push.
class AvisosViewModel(private val api: AvisoApi) : ViewModel() {

    private val _estado = MutableStateFlow(AvisosUiState())
    val estado: StateFlow<AvisosUiState> = _estado.asStateFlow()

    fun cargar() {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            when (val r = api.avisos()) {
                is Resultado.Exito -> _estado.update {
                    it.copy(cargando = false, cargado = true, avisos = r.datos.elementos, noLeidas = r.datos.noLeidas)
                }
                else -> _estado.update { it.copy(cargando = false, mensaje = mensajeDe(r)) }
            }
        }
    }

    // Al tocar un aviso se marca como leído (sin esperar a la API para que se vea al instante)
    fun abrir(aviso: Notificacion) {
        if (aviso.leida) return
        _estado.update {
            it.copy(
                avisos = it.avisos.map { a -> if (a.id == aviso.id) a.copy(leida = true) else a },
                noLeidas = (it.noLeidas - 1).coerceAtLeast(0)
            )
        }
        viewModelScope.launch { api.marcarLeido(aviso.id) }
    }

    fun leerTodos() {
        if (_estado.value.noLeidas == 0) return
        viewModelScope.launch {
            if (api.leerTodos() is Resultado.Exito) {
                _estado.update { it.copy(avisos = it.avisos.map { a -> a.copy(leida = true) }, noLeidas = 0) }
            }
        }
    }
}
