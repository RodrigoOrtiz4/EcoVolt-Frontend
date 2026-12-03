package com.ecovolt.app.model

import kotlinx.serialization.Serializable

// Solicitud de cuenta del personal (GET /usuarios?estado=PENDIENTE): la persona la envió desde la web,
// con correo y contraseña o con Google, y el Administrativo la acepta o la rechaza.
@Serializable
data class SolicitudCuenta(
    val id: Int,
    val nombre: String,
    val apellido: String? = null,
    val correo: String,
    val rol: Rol,                         // el rol que pidió; al aceptar se puede dar otro
    val rolEtiqueta: String? = null,
    val telefono: String? = null,
    val creadoEn: String? = null,
    val googleCorreo: String? = null,
    val tieneContrasena: Boolean = true   // false = la pidió con Google
) {
    val nombreCompleto: String
        get() = listOfNotNull(nombre, apellido?.takeIf { it.isNotBlank() }).joinToString(" ")
}

// Roles que el Administrativo puede dar al aceptar (el alumno entra con código de grupo)
val ROLES_ASIGNABLES = listOf(Rol.ADMINISTRATIVO, Rol.OPERATIVO, Rol.DOCENTE, Rol.RESPONSABLE_LECTURA)
