package com.ecovolt.app.ui.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.ReporteRepository
import com.ecovolt.app.model.EstatusReporte
import com.ecovolt.app.model.Reporte
import com.ecovolt.app.model.ReportePendiente
import com.ecovolt.app.model.ResumenReportes
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Todo lo que la lista de reportes necesita mostrar
data class ReportesUiState(
    val reportes: List<Reporte> = emptyList(),
    val filtro: EstatusReporte? = null,        // null = todos
    val pagina: Int = 0,
    val totalPaginas: Int = 0,
    val total: Int = 0,
    val resumen: ResumenReportes? = null,      // solo Administrativo y Operativo
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val pendientes: List<ReportePendiente> = emptyList(),   // cola sin conexión de esta persona
    val enviandoPendientes: Boolean = false,
    val mensajePendientes: String? = null,
    val exitoPendientes: Boolean = false
) {
    val hayMas: Boolean get() = pagina < totalPaginas
}

// Estatus que se pueden filtrar (pendiente de envío solo existe en el teléfono: se muestra aparte)
val ESTATUS_FILTRABLES = listOf(
    EstatusReporte.RECIBIDO, EstatusReporte.EN_ATENCION, EstatusReporte.RESUELTO, EstatusReporte.DESCARTADO
)

// Lista de reportes (GET /reportes, paginada). `gestiona` = Administrativo u Operativo: ve los de
// toda la escuela y el resumen por estatus; los demás ven solo los suyos.
class ReportesViewModel(
    private val repository: ReporteRepository,
    private val gestiona: Boolean
) : ViewModel() {

    private val _estado = MutableStateFlow(ReportesUiState())
    val estado: StateFlow<ReportesUiState> = _estado.asStateFlow()
    private var carga: Job? = null

    init {
        // Cola sin conexión: se actualiza sola. Si se envió alguno, se recarga la lista.
        viewModelScope.launch {
            repository.pendientes().collect { lista ->
                val antes = _estado.value.pendientes.size
                _estado.update { it.copy(pendientes = lista) }
                if (lista.size < antes) cargar()
            }
        }
        viewModelScope.launch {
            repository.enviando.collect { enviando -> _estado.update { it.copy(enviandoPendientes = enviando) } }
        }
    }

    // Botón "Enviar pendientes"
    fun enviarPendientes() {
        if (_estado.value.enviandoPendientes) return
        viewModelScope.launch {
            _estado.update { it.copy(mensajePendientes = null) }
            val r = repository.enviarPendientes()
            _estado.update { it.copy(mensajePendientes = r.mensaje, exitoPendientes = r.exito) }
        }
    }

    fun descartarPendiente(uuidCliente: String) {
        repository.descartarPendiente(uuidCliente)
        _estado.update { it.copy(mensajePendientes = null) }
    }

    // Se llama cada vez que se abre la pantalla, así aparece lo último que cambió
    fun cargar() {
        pedir(pagina = 1, reemplazar = true)
        if (gestiona) {
            viewModelScope.launch {
                (repository.resumen() as? Resultado.Exito)?.let { r -> _estado.update { it.copy(resumen = r.datos) } }
            }
        }
    }

    fun cargarMas() {
        val actual = _estado.value
        if (actual.cargando || !actual.hayMas) return
        pedir(actual.pagina + 1, reemplazar = false)
    }

    // Tocar el chip elegido lo quita (vuelven a verse todos)
    fun filtrar(estatus: EstatusReporte?) {
        _estado.update { it.copy(filtro = if (it.filtro == estatus) null else estatus) }
        pedir(pagina = 1, reemplazar = true)
    }

    private fun pedir(pagina: Int, reemplazar: Boolean) {
        carga?.cancel()
        carga = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }
            when (val r = repository.reportes(pagina, _estado.value.filtro)) {
                is Resultado.Exito -> _estado.update {
                    it.copy(
                        cargando = false,
                        reportes = if (reemplazar) r.datos.elementos else it.reportes + r.datos.elementos,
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
}
