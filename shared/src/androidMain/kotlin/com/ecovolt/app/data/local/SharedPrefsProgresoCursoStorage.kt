package com.ecovolt.app.data.local

import android.content.Context
import com.ecovolt.app.config.AppConfig
import com.ecovolt.app.model.ProgresoCurso
import kotlinx.serialization.json.Json

// Código específico de Android: guarda el avance de los cursos como JSON en SharedPreferences
// (el mismo archivo que las lecturas y los consejos, con otra clave).
class SharedPrefsProgresoCursoStorage(context: Context) : ProgresoCursoStorage {

    private val prefs = context.getSharedPreferences(AppConfig.STORAGE_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun guardar(progresos: List<ProgresoCurso>) {
        prefs.edit().putString(KEY, json.encodeToString(progresos)).apply()
    }

    override fun obtener(): List<ProgresoCurso> {
        val texto = prefs.getString(KEY, null) ?: return emptyList()
        // Si lo guardado está dañado se ignora y el avance empieza de cero
        return try {
            json.decodeFromString<List<ProgresoCurso>>(texto)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val KEY = "progreso_cursos"
    }
}
