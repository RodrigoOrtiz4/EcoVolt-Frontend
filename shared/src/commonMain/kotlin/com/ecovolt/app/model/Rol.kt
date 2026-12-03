package com.ecovolt.app.model

import kotlinx.serialization.Serializable

// Roles de EcoVolt, con los mismos nombres que la columna usuarios.rol de la base central.
// Cada rol trae el texto que se muestra en pantalla. El rol real siempre lo decide el servidor.
@Serializable
enum class Rol(val etiqueta: String, val descripcion: String) {
    ADMINISTRATIVO("Administrativo", "Registra lecturas del medidor y da seguimiento a los reportes."),
    OPERATIVO("Operativo", "Atiende los reportes de desperdicio y fallas de la escuela."),
    DOCENTE("Docente", "Consulta las posiciones de tus grupos y reporta desperdicios."),
    RESPONSABLE_LECTURA("Responsable de lectura", "Toma las lecturas de inicio y cierre del medidor."),
    ALUMNO("Alumno", "Aprende a ahorrar energía, cumple retos y reporta desperdicios.");

    // Lecturas semanales del medidor (POST /lecturas-medidor)
    val capturaLecturas: Boolean get() = this == RESPONSABLE_LECTURA || this == ADMINISTRATIVO

    // Ven todos los reportes y cambian su estatus (PUT /reportes/{id}/estatus)
    val atiendeReportes: Boolean get() = this == ADMINISTRATIVO || this == OPERATIVO
}
