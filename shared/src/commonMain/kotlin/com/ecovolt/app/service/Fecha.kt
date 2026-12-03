package com.ecovolt.app.service

// La fecha y la hora dependen de la plataforma.
// fechaHoy() devuelve el formato 2026-10-13 y horaActual() el formato 13:18.
expect fun fechaHoy(): String

expect fun horaActual(): String

// Fecha y hora actuales en ISO 8601 con la zona del teléfono: "2026-11-27T13:05:00-06:00".
// Así se envía capturadaEn a la API.
expect fun ahoraIso(): String

// Fecha y hora de la escuela (America/Mexico_City) a partir de un ISO 8601 de la API,
// que viene en UTC ("2026-11-23T13:30:00Z") o con zona. Null si el texto no es una fecha.
data class FechaHora(val fecha: String, val hora: String)

expect fun aHoraEscuela(iso: String): FechaHora?

// Hora límite del cierre de la semana de esa fecha: viernes 20:00 en la escuela (igual que la API).
// Devuelve ISO 8601 con zona, p. ej. "2026-11-27T20:00-06:00"; null si el texto no es una fecha.
expect fun limiteCierreDeLaSemana(iso: String): String?

// ¿La fecha a ocurre antes (o al mismo tiempo) que la b? Compara instantes, sin importar la zona.
expect fun noDespuesDe(a: String, b: String): Boolean

// Identificador único (UUID v4) para que la API no duplique un registro si se reenvía
expect fun nuevoUuid(): String
