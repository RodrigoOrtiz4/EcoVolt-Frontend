package com.ecovolt.app.ui.reportes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.repository.CapturaReporte
import com.ecovolt.app.data.repository.ReporteRepository
import com.ecovolt.app.data.repository.ResultadoReporte
import com.ecovolt.app.model.Area
import com.ecovolt.app.model.Reporte
import com.ecovolt.app.model.TipoReporte
import com.ecovolt.app.service.Foto
import com.ecovolt.app.service.ResultadoFoto
import com.ecovolt.app.service.SelectorFoto
import com.ecovolt.app.service.Validador
import com.ecovolt.app.service.ahoraIso
import com.ecovolt.app.service.nuevoUuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Todo lo que el formulario de reporte necesita mostrar (RF-021: tipo, foto, área y descripción)
data class NuevoReporteUiState(
    val areas: List<Area> = emptyList(),
    val cargandoAreas: Boolean = false,
    val tipo: TipoReporte = TipoReporte.DESPERDICIO,
    val area: Area? = null,
    val descripcion: String = "",
    val foto: Foto? = null,
    val capturadoEn: String = "",          // cuándo se tomó la foto
    val uuidCliente: String = "",
    val procesandoFoto: Boolean = false,   // la cámara o la galería están abiertas, o se está reduciendo la foto
    val enviando: Boolean = false,
    val errorArea: String? = null,
    val errorDescripcion: String? = null,
    val errorFoto: String? = null,
    val mensaje: String? = null
) {
    // Mientras pasa algo de esto no se permite tocar los botones (evita dobles envíos)
    val ocupado: Boolean get() = procesandoFoto || enviando
}

class NuevoReporteViewModel(
    private val selector: SelectorFoto,
    private val repository: ReporteRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(NuevoReporteUiState(areas = repository.areasGuardadas(), uuidCliente = nuevoUuid()))
    val estado: StateFlow<NuevoReporteUiState> = _estado.asStateFlow()

    init {
        cargarAreas()
    }

    // Áreas de la escuela (GET /areas). Si no hay internet se usan las guardadas.
    fun cargarAreas() {
        if (_estado.value.cargandoAreas) return
        viewModelScope.launch {
            _estado.update { it.copy(cargandoAreas = true) }
            when (val r = repository.areas()) {
                is Resultado.Exito -> _estado.update { it.copy(cargandoAreas = false, areas = r.datos) }
                is Resultado.SinConexion -> _estado.update {
                    it.copy(cargandoAreas = false, mensaje = if (it.areas.isEmpty()) r.mensaje else null)
                }
                is Resultado.Rechazo -> _estado.update { it.copy(cargandoAreas = false, mensaje = r.mensaje) }
                is Resultado.NoAutenticado -> _estado.update { it.copy(cargandoAreas = false) }
            }
        }
    }

    fun elegirTipo(tipo: TipoReporte) {
        _estado.update { it.copy(tipo = tipo) }
    }

    fun elegirArea(nombre: String) {
        val area = _estado.value.areas.firstOrNull { it.nombre == nombre } ?: return
        _estado.update { it.copy(area = area, errorArea = null) }
    }

    fun alCambiarDescripcion(valor: String) {
        if (valor.length > 500) return
        _estado.update { it.copy(descripcion = valor, errorDescripcion = null) }
    }

    fun tomarFoto() = pedirFoto { alTerminar -> selector.tomarFoto(alTerminar) }

    fun elegirDeGaleria() = pedirFoto { alTerminar -> selector.elegirDeGaleria(alTerminar) }

    fun quitarFoto() {
        _estado.update { it.copy(foto = null) }
    }

    // Las dos formas de conseguir la foto terminan igual; solo cambia qué se abre.
    private fun pedirFoto(abrir: ((ResultadoFoto) -> Unit) -> Unit) {
        if (_estado.value.ocupado) return
        _estado.update { it.copy(procesandoFoto = true, mensaje = null) }

        abrir { resultado ->
            when (resultado) {
                is ResultadoFoto.Obtenida -> _estado.update {
                    it.copy(procesandoFoto = false, foto = resultado.foto, capturadoEn = ahoraIso(), errorFoto = null)
                }
                ResultadoFoto.Cancelada -> _estado.update { it.copy(procesandoFoto = false) }
                is ResultadoFoto.Error -> _estado.update { it.copy(procesandoFoto = false, mensaje = resultado.mensaje) }
            }
        }
    }

    // Se llama al salir del formulario sin enviar: no se guarda un borrador a medias
    fun limpiar() {
        if (!_estado.value.ocupado) {
            _estado.update { NuevoReporteUiState(areas = it.areas, uuidCliente = nuevoUuid()) }
        }
    }

    fun enviar(alEnviar: (Reporte) -> Unit) {
        val actual = _estado.value
        if (actual.ocupado) return

        // 1) Validar todo antes de enviar (la API lo vuelve a revisar)
        val errorArea = if (actual.area == null) "Elige el área donde viste el problema." else null
        val errorDescripcion = Validador.validarDescripcion(actual.descripcion)
        val errorFoto = if (actual.foto == null) "Agrega una foto del problema." else null
        if (errorArea != null || errorDescripcion != null || errorFoto != null) {
            _estado.update { it.copy(errorArea = errorArea, errorDescripcion = errorDescripcion, errorFoto = errorFoto) }
            return
        }
        val captura = CapturaReporte(
            uuidCliente = actual.uuidCliente,
            tipo = actual.tipo,
            area = actual.area!!,
            descripcion = actual.descripcion,
            capturadoEn = actual.capturadoEn.ifEmpty { ahoraIso() },
            foto = actual.foto!!.bytes
        )

        // 2) Se guarda en el teléfono y se envía. Si la API lo acepta, o si no hubo conexión (queda
        //    pendiente de envío), se limpia el formulario; si lo rechaza, se conserva para corregirlo.
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, mensaje = null) }
            when (val r = repository.enviar(captura)) {
                is ResultadoReporte.Enviado -> {
                    _estado.update { NuevoReporteUiState(areas = it.areas, uuidCliente = nuevoUuid()) }
                    alEnviar(r.registro.reporte)
                }
                is ResultadoReporte.Rechazado -> _estado.update {
                    it.copy(
                        enviando = false,
                        errorArea = r.campos["areaId"],
                        errorDescripcion = r.campos["descripcion"],
                        errorFoto = r.campos["fotoBase64"],
                        mensaje = r.campos["tipo"] ?: r.campos["capturadoEn"] ?: if (r.campos.isEmpty()) r.mensaje else null
                    )
                }
                ResultadoReporte.SesionVencida -> _estado.update { it.copy(enviando = false) }
                is ResultadoReporte.Pendiente -> {
                    _estado.update { NuevoReporteUiState(areas = it.areas, uuidCliente = nuevoUuid()) }
                    alEnviar(r.reporte)
                }
            }
        }
    }
}
