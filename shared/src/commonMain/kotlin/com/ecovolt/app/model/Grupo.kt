package com.ecovolt.app.model

// Grupo escolar. Sus alumnos se registran en la app con `codigo` (6 letras o números).
// Si `activo` es false, el código ya no acepta registros nuevos.
data class Grupo(
    val id: Int,
    val codigo: String,
    val nombre: String,
    val activo: Boolean,
    val alumnos: Int,
    val docente: String?
)
