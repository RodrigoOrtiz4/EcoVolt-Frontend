package com.ecovolt.app.data.local

// Ajustes sencillos del teléfono (dirección del servidor, preferencias). Nada sensible:
// el token de la sesión se guarda aparte, cifrado (SesionStorage).
interface AjustesStorage {
    fun leer(clave: String): String?
    fun guardar(clave: String, valor: String?)
}
