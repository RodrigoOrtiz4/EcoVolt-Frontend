package com.ecovolt.app.data.repository

import com.ecovolt.app.data.remote.EcoVoltApi
import com.ecovolt.app.data.remote.GrupoDto
import com.ecovolt.app.model.Grupo
import kotlin.coroutines.cancellation.CancellationException

private fun GrupoDto.toModel() = Grupo(id, codigo, nombre, activo, alumnos, docente)

// Grupos y códigos de registro. Viven en el servidor; solo docentes y director pueden usarlos
// (el servidor vuelve a revisar el rol).
class GrupoRepository(private val api: EcoVoltApi) {

    suspend fun grupos(): Result<List<Grupo>> = intentar { api.obtenerGrupos().map { it.toModel() } }

    suspend fun crear(nombre: String): Result<Grupo> = intentar { api.crearGrupo(nombre.trim()).toModel() }

    suspend fun cambiarActivo(id: Int, activo: Boolean): Result<Grupo> =
        intentar { api.cambiarGrupoActivo(id, activo).toModel() }

    private inline fun <T> intentar(bloque: () -> T): Result<T> =
        try {
            Result.success(bloque())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
}
