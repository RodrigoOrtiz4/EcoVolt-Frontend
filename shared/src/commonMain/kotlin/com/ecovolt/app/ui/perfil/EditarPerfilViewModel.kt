package com.ecovolt.app.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.ResultadoGuardado
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.Validador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditarPerfilUiState(
    val nombre: String = "",
    val apellido: String = "",
    val telefono: String = "",
    val errorNombre: String? = null,
    val errorApellido: String? = null,
    val errorTelefono: String? = null,
    val mensaje: String? = null,
    val guardando: Boolean = false,
    val nombreDeGoogle: Boolean = false
)

// Nombre, apellido y teléfono (PUT /perfil). El correo y el rol no se cambian desde la app,
// ni el nombre y el apellido si se tomaron de la cuenta de Google.
class EditarPerfilViewModel(private val auth: AuthRepository, usuario: Usuario) : ViewModel() {

    private val _estado = MutableStateFlow(
        EditarPerfilUiState(usuario.nombre, usuario.apellido.orEmpty(), usuario.telefono.orEmpty(), nombreDeGoogle = usuario.nombreDeGoogle)
    )
    val estado: StateFlow<EditarPerfilUiState> = _estado.asStateFlow()

    fun alCambiarNombre(valor: String) {
        if (valor.length > 30 || _estado.value.nombreDeGoogle) return
        _estado.update { it.copy(nombre = valor, errorNombre = null, mensaje = null) }
    }

    fun alCambiarApellido(valor: String) {
        if (valor.length > 30 || _estado.value.nombreDeGoogle) return
        _estado.update { it.copy(apellido = valor, errorApellido = null, mensaje = null) }
    }

    fun alCambiarTelefono(valor: String) {
        if (valor.length > 10 || !valor.all { it.isDigit() }) return
        _estado.update { it.copy(telefono = valor, errorTelefono = null, mensaje = null) }
    }

    fun guardar(alExito: (Usuario, String) -> Unit, alSesionVencida: () -> Unit) {
        val actual = _estado.value
        if (actual.guardando) return

        val errorNombre = if (actual.nombreDeGoogle) null else Validador.validarNombrePersona(actual.nombre)
        val errorApellido = if (actual.nombreDeGoogle) null else Validador.validarNombrePersona(actual.apellido, "tu apellido")
        val errorTelefono = Validador.validarTelefono(actual.telefono)
        if (errorNombre != null || errorApellido != null || errorTelefono != null) {
            _estado.update { it.copy(errorNombre = errorNombre, errorApellido = errorApellido, errorTelefono = errorTelefono) }
            return
        }

        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, mensaje = null) }
            when (val r = auth.actualizarPerfil(actual.nombre, actual.apellido, actual.telefono)) {
                is ResultadoGuardado.Exito -> {
                    _estado.update { it.copy(guardando = false) }
                    alExito(r.datos, r.mensaje)
                }
                is ResultadoGuardado.Rechazado -> _estado.update {
                    it.copy(
                        guardando = false,
                        errorNombre = r.campos["nombre"],
                        errorApellido = r.campos["apellido"],
                        errorTelefono = r.campos["telefono"],
                        mensaje = if (r.campos.isEmpty()) r.mensaje else null
                    )
                }
                is ResultadoGuardado.Error -> _estado.update { it.copy(guardando = false, mensaje = r.mensaje) }
                ResultadoGuardado.SesionVencida -> alSesionVencida()
            }
        }
    }
}
