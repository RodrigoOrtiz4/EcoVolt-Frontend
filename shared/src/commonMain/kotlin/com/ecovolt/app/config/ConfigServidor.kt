package com.ecovolt.app.config

// Dirección del backend de EcoVolt (Ktor), que reenvía las peticiones a la API PHP central.
// Es fija: se define al compilar (androidApp/build.gradle.kts) y no se puede cambiar desde la app.
class ConfigServidor(urlServidor: String) {
    // Dirección del servidor, sin la diagonal final: "https://movil.escuela.edu.mx"
    val url: String = urlServidor.trim().trimEnd('/')

    // Base de las rutas de la API: "https://movil.escuela.edu.mx/api/v1"
    val urlApi: String get() = "$url$PREFIJO_API"

    companion object {
        const val PREFIJO_API = "/api/v1"
    }
}
