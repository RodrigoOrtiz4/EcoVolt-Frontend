@file:OptIn(ExperimentalWasmJsInterop::class)

package com.ecovolt.app.data.local

import com.ecovolt.app.config.AppConfig
import com.ecovolt.app.data.remote.ConsejoDto
import com.ecovolt.app.data.remote.LecturaDto
import com.ecovolt.app.data.remote.toDto
import com.ecovolt.app.data.remote.toModel
import com.ecovolt.app.model.Consejo
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.ProgresoCurso
import com.ecovolt.app.model.Usuario
import kotlinx.serialization.json.Json

// Versión web de los almacenamientos: guardan lo mismo que SharedPreferences en Android, pero en
// el localStorage del navegador. Cada valor lleva el prefijo del almacenamiento para no chocar.
// Si el navegador bloquea el almacenamiento (por ejemplo en modo privado) la app sigue funcionando,
// solo que sin guardar nada.

private fun leerJs(clave: String): String? = js("(() => { try { return localStorage.getItem(clave); } catch (e) { return null; } })()")
private fun escribirJs(clave: String, valor: String): Unit = js("(() => { try { localStorage.setItem(clave, valor); } catch (e) { } })()")
private fun borrarJs(clave: String): Unit = js("(() => { try { localStorage.removeItem(clave); } catch (e) { } })()")

private class Almacen(private val prefijo: String) {
    fun leer(clave: String): String? = leerJs("$prefijo.$clave")
    fun escribir(clave: String, valor: String) = escribirJs("$prefijo.$clave", valor)
    fun borrar(clave: String) = borrarJs("$prefijo.$clave")
}

private val json = Json { ignoreUnknownKeys = true }

class LocalStorageLecturaStorage : LecturaStorage {
    private val almacen = Almacen(AppConfig.STORAGE_NAME)

    override fun guardar(lecturas: List<Lectura>) =
        almacen.escribir("lecturas", json.encodeToString(lecturas.map { it.toDto() }))

    override fun obtener(): List<Lectura> {
        val texto = almacen.leer("lecturas") ?: return emptyList()
        return try {
            json.decodeFromString<List<LecturaDto>>(texto).map { it.toModel() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

class LocalStorageConsejoStorage : ConsejoStorage {
    private val almacen = Almacen(AppConfig.STORAGE_NAME)

    override fun guardar(consejos: List<Consejo>) =
        almacen.escribir("consejos", json.encodeToString(consejos.map { it.toDto() }))

    override fun obtener(): List<Consejo> {
        val texto = almacen.leer("consejos") ?: return emptyList()
        return try {
            json.decodeFromString<List<ConsejoDto>>(texto).map { it.toModel() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}

class LocalStorageProgresoCursoStorage : ProgresoCursoStorage {
    private val almacen = Almacen(AppConfig.STORAGE_NAME)

    override fun guardar(progresos: List<ProgresoCurso>) =
        almacen.escribir("progreso_cursos", json.encodeToString(progresos))

    override fun obtener(): List<ProgresoCurso> {
        val texto = almacen.leer("progreso_cursos") ?: return emptyList()
        return try {
            json.decodeFromString<List<ProgresoCurso>>(texto)
        } catch (e: Exception) {
            emptyList()
        }
    }
}

class LocalStorageSesionStorage : SesionStorage {
    private val almacen = Almacen("ecovolt_sesion")

    override fun guardar(usuario: Usuario, token: String) {
        almacen.escribir("usuario", json.encodeToString(usuario))
        almacen.escribir("token", token)
    }

    override fun obtener(): Usuario? {
        val texto = almacen.leer("usuario") ?: return null
        return try {
            json.decodeFromString<Usuario>(texto)
        } catch (e: Exception) {
            null
        }
    }

    override fun obtenerToken(): String? = almacen.leer("token")

    override fun cerrar() {
        almacen.borrar("usuario")
        almacen.borrar("token")
    }
}
