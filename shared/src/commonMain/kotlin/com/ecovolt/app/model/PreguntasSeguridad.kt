package com.ecovolt.app.model

// Preguntas de seguridad que puede elegir un alumno al registrarse. Sirven para recuperar la
// contraseña sin ayuda. Deben ser exactamente las mismas que PREGUNTAS_SEGURIDAD del backend
// (Reglas.kt), porque el servidor solo acepta preguntas de su lista.
val PREGUNTAS_SEGURIDAD = listOf(
    "¿Cómo se llama tu primera mascota?",
    "¿Cuál es tu comida favorita?",
    "¿Cómo se llama tu mejor amigo o amiga de la infancia?",
    "¿Cuál fue el nombre de tu primera escuela?",
    "¿En qué ciudad nació tu mamá o tu papá?",
    "¿Cuál es tu película favorita?"
)

// Largo del código de grupo: 6 letras o números (por ejemplo ECO3A1)
const val LARGO_CODIGO_GRUPO = 6
