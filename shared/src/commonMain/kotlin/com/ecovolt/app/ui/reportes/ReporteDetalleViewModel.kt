package com.ecovolt.app.ui.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.ReporteRepository
import com.ecovolt.app.model.EstatusReporte
import com.ecovolt.app.model.Reporte
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReporteDetalleUiState(
    val reporte: Reporte? = null,
    val foto: ByteArray? = null,
    val cargando: Boolean = true,
    val cargandoFoto: Boolean = false,
    val error: String? = null,
    val cambio: EstatusReporte? = null,     // cambio de estatus que se está confirmando (diálogo)
    val comentario: String = "",
    val errorComentario: String? = null,
    val guardando: Boolean = false,
    val mensaje: String? = null,            // confirmación o error del último cambio
    val exito: Boolean = false              // el mensaje es una confirmación
)

// Detalle de un reporte (GET /reportes/{id}) con su foto e historial.
// Administrativo y Operativo cambian el estatus (PUT /reportes/{id}/estatus) con un comentario opcional.
class ReporteDetalleViewModel(
    private val repository: ReporteRepository,
    private val id: Int
) : ViewModel() {

    private val _estado = MutableStateFlow(ReporteDetalleUiState())
    val estado: StateFlow<ReporteDetalleUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            when (val r = repository.detalle(id)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(cargando = false, reporte = r.datos) }
                    if (r.datos.tieneFoto && _estado.value.foto == null) cargarFoto()
                }
                is Resultado.Rechazo -> _estado.update { it.copy(cargando = false, error = r.mensaje) }
                is Resultado.SinConexion -> _estado.update { it.copy(cargando = false, error = r.mensaje) }
                is Resultado.NoAutenticado -> _estado.update { it.copy(cargando = false) }
            }
        }
    }

    private fun cargarFoto() {
        viewModelScope.launch {
            _estado.update { it.copy(cargandoFoto = true) }
            val r = repository.foto(id)
            _estado.update { it.copy(cargandoFoto = false, foto = (r as? Resultado.Exito)?.datos) }
        }
    }

    fun proponerCambio(estatus: EstatusReporte) {
        _estado.update { it.copy(cambio = estatus, comentario = "", errorComentario = null, mensaje = null, exito = false) }
    }

    fun cancelarCambio() {
        if (!_estado.value.guardando) _estado.update { it.copy(cambio = null) }
    }

    fun alCambiarComentario(valor: String) {
        if (valor.length > 255) return
        _estado.update { it.copy(comentario = valor, errorComentario = null) }
    }

    fun confirmarCambio(alCambiar: () -> Unit) {
        val actual = _estado.value
        val estatus = actual.cambio ?: return
        if (actual.guardando) return
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true) }
            when (val r = repository.cambiarEstatus(id, estatus, actual.comentario)) {
                is Resultado.Exito -> {
                    _estado.update {
                        it.copy(
                            guardando = false, cambio = null, reporte = r.datos.reporte,
                            mensaje = r.datos.mensaje.ifBlank { "¡Estatus actualizado!" }, exito = true
                        )
                    }
                    alCambiar()
                }
                is Resultado.Rechazo -> _estado.update {
                    if (r.campos.containsKey("comentario")) {
                        it.copy(guardando = false, errorComentario = r.campos["comentario"])
                    } else {
                        // Por ejemplo, otra persona ya lo cambió: se cierra el diálogo y se recarga
                        it.copy(guardando = false, cambio = null, mensaje = r.mensaje)
                    }
                }
                is Resultado.SinConexion -> _estado.update { it.copy(guardando = false, cambio = null, mensaje = r.mensaje) }
                is Resultado.NoAutenticado -> _estado.update { it.copy(guardando = false, cambio = null) }
            }
            if (_estado.value.reporte?.estatus != estatus) cargar()
        }
    }
}
