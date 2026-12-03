package com.ecovolt.app.ui.solicitudes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.data.remote.SoloMensaje
import com.ecovolt.app.data.remote.SolicitudesApi
import com.ecovolt.app.model.Rol
import com.ecovolt.app.model.SolicitudCuenta
import com.ecovolt.app.ui.cursos.mensajeDe
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SolicitudesUiState(
    val solicitudes: List<SolicitudCuenta> = emptyList(),
    val roles: Map<Int, Rol> = emptyMap(),     // rol que tendrá cada una (al inicio, el que pidió)
    val cargando: Boolean = false,
    val cargado: Boolean = false,
    val procesando: Int? = null,               // id de la solicitud que se está aceptando o rechazando
    val error: String? = null,
    val exito: String? = null
) {
    fun rolDe(s: SolicitudCuenta): Rol = roles[s.id] ?: s.rol
}

// Solicitudes de cuenta del personal (solo Administrativo). Al aceptar o rechazar, la API le
// manda un correo a la persona; el aviso de "Nueva solicitud" llega también por push.
class SolicitudesViewModel(private val api: SolicitudesApi) : ViewModel() {

    private val _estado = MutableStateFlow(SolicitudesUiState())
    val estado: StateFlow<SolicitudesUiState> = _estado.asStateFlow()

    fun cargar(limpiarMensajes: Boolean = true) {
        if (_estado.value.cargando) return
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = if (limpiarMensajes) null else it.error, exito = if (limpiarMensajes) null else it.exito) }
            when (val r = api.pendientes()) {
                is Resultado.Exito -> _estado.update { e ->
                    val ids = r.datos.elementos.map { it.id }.toSet()
                    e.copy(cargando = false, cargado = true, solicitudes = r.datos.elementos, roles = e.roles.filterKeys { it in ids })
                }
                else -> _estado.update { it.copy(cargando = false, error = mensajeDe(r)) }
            }
        }
    }

    fun elegirRol(s: SolicitudCuenta, rol: Rol) {
        _estado.update { it.copy(roles = it.roles + (s.id to rol)) }
    }

    fun aceptar(s: SolicitudCuenta) {
        val rol = _estado.value.rolDe(s)
        atender(s, "¡Solicitud aceptada! ${s.nombre} ya puede iniciar sesión como ${rol.etiqueta}.") { api.aceptar(s.id, rol) }
    }

    fun rechazar(s: SolicitudCuenta) = atender(s, "Solicitud de ${s.nombreCompleto} rechazada.") { api.rechazar(s.id) }

    private fun atender(s: SolicitudCuenta, mensaje: String, llamada: suspend () -> Resultado<SoloMensaje>) {
        if (_estado.value.procesando != null) return
        viewModelScope.launch {
            _estado.update { it.copy(procesando = s.id, error = null, exito = null) }
            when (val r = llamada()) {
                is Resultado.Exito -> _estado.update {
                    it.copy(procesando = null, exito = mensaje, solicitudes = it.solicitudes.filterNot { x -> x.id == s.id })
                }
                is Resultado.Rechazo -> {
                    // Quizá otro administrador ya la atendió desde la web: se recarga la lista
                    _estado.update { it.copy(procesando = null, error = r.mensaje) }
                    if (r.estado == 404 || r.estado == 409) cargar(limpiarMensajes = false)
                }
                else -> _estado.update { it.copy(procesando = null, error = mensajeDe(r)) }
            }
        }
    }
}
