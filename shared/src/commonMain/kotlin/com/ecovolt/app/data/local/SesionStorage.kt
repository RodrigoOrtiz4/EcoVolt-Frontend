package com.ecovolt.app.data.local

import com.ecovolt.app.model.Usuario

// Contrato para recordar la sesión en el dispositivo. La implementación depende de la plataforma.
// Además del usuario se guarda el token de la API (cifrado) y cuándo vence (expiraEn, ISO 8601 UTC).
interface SesionStorage {
    fun guardar(usuario: Usuario, token: String, expiraEn: String)
    fun actualizarUsuario(usuario: Usuario)
    fun obtener(): Usuario?
    fun obtenerToken(): String?
    fun obtenerExpiracion(): String?
    fun cerrar()
}
