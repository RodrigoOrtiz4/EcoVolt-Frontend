package com.ecovolt.app.data.remote

import com.ecovolt.app.model.Notificaciones
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer

@Serializable
data class Dispositivo(val fid: String, val plataforma: String = "android")

// Avisos dentro de la app (guía 6.8) y teléfonos que reciben notificaciones push (guía 7.9)
class AvisoApi(private val api: ApiClient) {

    suspend fun avisos(limite: Int = 30): Resultado<Notificaciones> = api.get("/notificaciones?limite=$limite")

    suspend fun marcarLeido(id: Int): Resultado<Unit> =
        api.pedir(HttpMethod.Put, "/notificaciones/$id/leida", Unit.serializer())

    suspend fun leerTodos(): Resultado<Unit> =
        api.pedir(HttpMethod.Post, "/notificaciones/leer-todas", Unit.serializer())

    suspend fun registrarDispositivo(fid: String): Resultado<SoloMensaje> = api.post("/dispositivos", Dispositivo(fid))

    suspend fun eliminarDispositivo(fid: String): Resultado<Unit> =
        api.pedir(HttpMethod.Delete, "/dispositivos/$fid", Unit.serializer())
}
