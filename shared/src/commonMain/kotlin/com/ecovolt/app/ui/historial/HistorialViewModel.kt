package com.ecovolt.app.ui.historial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.LecturaRepository
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.service.aHoraEscuela
import com.ecovolt.app.service.fechaHoy
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Foto de una lectura abierta desde el historial
class FotoLectura(val lectura: Lectura, val bytes: ByteArray?, val cargando: Boolean, val error: String?)

data class HistorialUiState(
    val lecturas: List<Lectura> = emptyList(),   // de la más reciente a la más antigua
    val tipo: TipoLectura? = null,               // null = inicio y cierre
    val pagina: Int = 0,
    val totalPaginas: Int = 0,
    val total: Int = 0,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val foto: FotoLectura? = null
) {
    val hayMas: Boolean get() = pagina < totalPaginas
}

// Historial de lecturas semanales (GET /lecturas-medidor, paginado de 20 en 20)
class HistorialViewModel(
    private val repository: LecturaRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(HistorialUiState())
    val estado: StateFlow<HistorialUiState> = _estado.asStateFlow()
    private var carga: Job? = null

    // Se llama cada vez que se abre la pantalla: vuelve a pedir la primera página
    fun cargar() = pedir(pagina = 1, reemplazar = true)

    fun cargarMas() {
        val actual = _estado.value
        if (actual.cargando || !actual.hayMas) return
        pedir(actual.pagina + 1, reemplazar = false)
    }

    // Tocar el chip elegido lo quita (vuelven a verse inicio y cierre)
    fun filtrarTipo(tipo: TipoLectura) {
        _estado.update { it.copy(tipo = if (it.tipo == tipo) null else tipo) }
        cargar()
    }

    private fun pedir(pagina: Int, reemplazar: Boolean) {
        carga?.cancel()
        carga = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            when (val r = repository.historial(pagina, _estado.value.tipo)) {
                is Resultado.Exito -> _estado.update {
                    it.copy(
                        cargando = false,
                        lecturas = if (reemplazar) r.datos.elementos else it.lecturas + r.datos.elementos,
                        pagina = r.datos.pagina,
                        totalPaginas = r.datos.totalPaginas,
                        total = r.datos.total
                    )
                }
                is Resultado.Rechazo -> _estado.update { it.copy(cargando = false, mensaje = r.mensaje) }
                is Resultado.SinConexion -> _estado.update { it.copy(cargando = false, mensaje = r.mensaje) }
                is Resultado.NoAutenticado -> _estado.update { it.copy(cargando = false) }
            }
        }
    }

    fun verFoto(lectura: Lectura) {
        if (!lectura.tieneFoto) return
        _estado.update { it.copy(foto = FotoLectura(lectura, null, cargando = true, error = null)) }
        viewModelScope.launch {
            val r = repository.foto(lectura.id)
            _estado.update {
                if (it.foto?.lectura?.id != lectura.id) it
                else it.copy(
                    foto = when (r) {
                        is Resultado.Exito -> FotoLectura(lectura, r.datos, cargando = false, error = null)
                        is Resultado.Rechazo -> FotoLectura(lectura, null, cargando = false, error = r.mensaje)
                        is Resultado.SinConexion -> FotoLectura(lectura, null, cargando = false, error = r.mensaje)
                        is Resultado.NoAutenticado -> null
                    }
                )
            }
        }
    }

    fun cerrarFoto() {
        _estado.update { it.copy(foto = null) }
    }
}
