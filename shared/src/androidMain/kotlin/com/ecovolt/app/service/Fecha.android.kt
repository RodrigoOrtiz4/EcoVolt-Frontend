package com.ecovolt.app.service

import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Date
import java.util.Locale
import java.util.UUID

// Código específico de Android
private val ZONA_ESCUELA: ZoneId = ZoneId.of("America/Mexico_City")
private val FORMATO_FECHA: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val FORMATO_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

actual fun fechaHoy(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

actual fun horaActual(): String = SimpleDateFormat("HH:mm", Locale.US).format(Date())

actual fun ahoraIso(): String = OffsetDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString()

actual fun aHoraEscuela(iso: String): FechaHora? = try {
    val local = OffsetDateTime.parse(iso).atZoneSameInstant(ZONA_ESCUELA)
    FechaHora(local.format(FORMATO_FECHA), local.format(FORMATO_HORA))
} catch (e: Exception) {
    null
}

actual fun limiteCierreDeLaSemana(iso: String): String? = try {
    OffsetDateTime.parse(iso).atZoneSameInstant(ZONA_ESCUELA)
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        .plusDays(4).withHour(20).withMinute(0).withSecond(0).withNano(0)
        .toOffsetDateTime().toString()
} catch (e: Exception) {
    null
}

actual fun noDespuesDe(a: String, b: String): Boolean =
    !OffsetDateTime.parse(a).toInstant().isAfter(OffsetDateTime.parse(b).toInstant())

actual fun nuevoUuid(): String = UUID.randomUUID().toString()
