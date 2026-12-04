package com.ecovolt.app.data.remote

import com.ecovolt.app.model.RespaldoRestaurado
import com.ecovolt.app.model.Respaldos
import kotlinx.serialization.Serializable

@Serializable
data class RestaurarPeticion(val confirmacion: String)

// Restaurar reemplaza todos los datos de la escuela: con una escuela grande puede tardar minutos
private const val TIEMPO_RESTAURAR_MS = 330_000L

// Respaldos de la escuela (solo el Administrativo). Las mismas rutas que usa la web.
class RespaldosApi(private val api: ApiClient) {

    suspend fun listar(): Resultado<Respaldos> = api.get("/respaldos")

    suspend fun restaurar(id: String, confirmacion: String): Resultado<RespaldoRestaurado> =
        api.post("/respaldos/$id/restaurar", RestaurarPeticion(confirmacion), tiempoMs = TIEMPO_RESTAURAR_MS)
}
