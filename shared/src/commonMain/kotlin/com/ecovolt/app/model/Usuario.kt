package com.ecovolt.app.model

import kotlinx.serialization.Serializable

@Serializable
data class Institucion(val id: Int, val nombre: String)

// Usuario con sesión iniciada, tal como lo devuelve la API (POST /auth/login, GET /auth/yo).
// No lleva contraseña ni hash.
@Serializable
data class Usuario(
    val id: Int,
    val nombre: String,
    val apellido: String? = null,
    val correo: String,
    val rol: Rol,
    val rolEtiqueta: String? = null,
    val telefono: String? = null,
    val estado: String = "ACTIVO",
    val institucion: Institucion? = null,
    // Correo de la cuenta de Google vinculada (null = sin vincular); migración 012
    val googleCorreo: String? = null,
    // false = cuenta creada con Google (migración 013): entra solo con Google y crea su contraseña
    // con un código por correo. Las sesiones guardadas antes no traen el campo: tenían contraseña.
    val tieneContrasena: Boolean = true,
    // true = nombre y apellido tomados de Google al crear la cuenta (migración 015): no se editan
    val nombreDeGoogle: Boolean = false
) {
    val nombreCompleto: String
        get() = listOfNotNull(nombre, apellido?.takeIf { it.isNotBlank() }).joinToString(" ")

    val etiquetaRol: String get() = rolEtiqueta ?: rol.etiqueta
}
