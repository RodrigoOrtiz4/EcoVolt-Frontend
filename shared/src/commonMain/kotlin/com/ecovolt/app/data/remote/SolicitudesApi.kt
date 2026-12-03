package com.ecovolt.app.data.remote

import com.ecovolt.app.model.Pagina
import com.ecovolt.app.model.Rol
import com.ecovolt.app.model.SolicitudCuenta
import kotlinx.serialization.Serializable

@Serializable
data class AceptarSolicitudPeticion(val rol: Rol)

// Cuerpo vacío ({}) para los POST que no necesitan datos
@Serializable
class SinDatos

// Aceptar y rechazar mandan un correo a quien solicitó: se espera más que en una petición normal
private const val TIEMPO_CON_CORREO_MS = 30_000L

// Solicitudes de cuenta del personal (solo el Administrativo). Las mismas rutas que usa la web.
class SolicitudesApi(private val api: ApiClient) {

    suspend fun pendientes(): Resultado<Pagina<SolicitudCuenta>> =
        api.get("/usuarios?estado=PENDIENTE&porPagina=100")

    suspend fun aceptar(id: Int, rol: Rol): Resultado<SoloMensaje> =
        api.post("/usuarios/$id/aceptar", AceptarSolicitudPeticion(rol), tiempoMs = TIEMPO_CON_CORREO_MS)

    suspend fun rechazar(id: Int): Resultado<SoloMensaje> =
        api.post("/usuarios/$id/rechazar", SinDatos(), tiempoMs = TIEMPO_CON_CORREO_MS)
}
