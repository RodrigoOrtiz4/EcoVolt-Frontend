package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.CursosLocales
import com.ecovolt.app.data.local.ProgresoCursoStorage
import com.ecovolt.app.data.remote.EcoVoltApi
import com.ecovolt.app.data.remote.toModel
import com.ecovolt.app.model.Curso
import com.ecovolt.app.model.ProgresoCurso
import kotlin.coroutines.cancellation.CancellationException

// De dónde salen los cursos. La app solo conoce esta interfaz:
//  - FuenteCursosLocal: los cursos escritos en CursosLocales (lo que se usa por ahora).
//  - FuenteCursosRemota: GET /cursos, cuando el backend los tenga en la base de datos.
// Para cambiar de una a otra solo se cambia la fuente que se pasa en App.kt.
interface FuenteCursos {
    suspend fun obtenerCursos(): List<Curso>
}

class FuenteCursosLocal : FuenteCursos {
    override suspend fun obtenerCursos(): List<Curso> = CursosLocales.cursos
}

class FuenteCursosRemota(private val api: EcoVoltApi) : FuenteCursos {
    override suspend fun obtenerCursos(): List<Curso> = api.obtenerCursos().map { it.toModel() }
}

// Repositorio de cursos: entrega los cursos y guarda el avance de cada persona.
class CursoRepository(
    private val fuente: FuenteCursos,
    private val progresoStorage: ProgresoCursoStorage
) {

    suspend fun cursos(): Result<List<Curso>> =
        try {
            Result.success(fuente.obtenerCursos())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }

    // Avance de un usuario en todos sus cursos, por id de curso
    fun progresoDe(usuarioId: Int): Map<Int, ProgresoCurso> =
        progresoStorage.obtener().filter { it.usuarioId == usuarioId }.associateBy { it.cursoId }

    // Guarda (o reemplaza) el avance de un usuario en un curso
    fun guardarProgreso(progreso: ProgresoCurso) {
        val otros = progresoStorage.obtener().filterNot {
            it.usuarioId == progreso.usuarioId && it.cursoId == progreso.cursoId
        }
        progresoStorage.guardar(otros + progreso)
    }
}
