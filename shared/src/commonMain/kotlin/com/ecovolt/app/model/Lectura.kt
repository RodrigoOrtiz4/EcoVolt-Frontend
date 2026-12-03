package com.ecovolt.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Lecturas semanales del medidor (guía, secciones 6.3 a 6.5). Nombres iguales a los de la API.
// Inicio = al empezar la semana de clases; cierre = al terminarla. Los textos nunca dicen
// "lunes" ni "viernes", porque con días feriados las lecturas se toman otros días.
@Serializable
enum class TipoLectura(val etiqueta: String, val descripcion: String) {
    @SerialName("inicio") INICIO("Inicio", "Al empezar la semana de clases"),
    @SerialName("cierre") CIERRE("Cierre", "Al terminar la semana de clases")
}

// Cómo se obtuvo el número
@Serializable
enum class MetodoLectura(val etiqueta: String) {
    @SerialName("ocr") OCR("Foto"),
    @SerialName("manual") MANUAL("Manual")
}

@Serializable
data class ResponsableLectura(val id: Int, val nombre: String)

@Serializable
data class Lectura(
    val id: Int,
    val uuidCliente: String = "",
    val tipo: TipoLectura,
    val valorKwh: Double,
    val capturadaEn: String,           // ISO 8601 en UTC
    val recibidaEn: String? = null,
    val metodo: MetodoLectura,
    val estado: String = "registrada", // registrada, usada_en_calculo u omitida
    val esAtipica: Boolean = false,
    val tieneFoto: Boolean = false,
    val responsable: ResponsableLectura? = null
)

// GET /lecturas-medidor/ultima: la última de todas y la última de cada tipo
@Serializable
data class UltimasLecturas(val ultima: Lectura? = null, val cierre: Lectura? = null, val inicio: Lectura? = null)

// GET /recordatorios/pendientes: estado de las dos lecturas de esta semana
@Serializable
data class Recordatorio(
    val semana: String,
    val etiqueta: String,         // "23–27 nov"
    val tipo: TipoLectura,
    val fechaLimite: String,      // "2026-11-27T20:00:00-06:00"
    val estado: String            // hecha, pendiente o vencida
) {
    val hecha: Boolean get() = estado == "hecha"
    val vencida: Boolean get() = estado == "vencida"
}

@Serializable
data class Recordatorios(val inicio: Recordatorio, val cierre: Recordatorio) {
    fun de(tipo: TipoLectura): Recordatorio = if (tipo == TipoLectura.INICIO) inicio else cierre

    // La que toca: la primera que falta (primero la vencida), o null si ya están las dos
    val siguiente: Recordatorio?
        get() = listOf(inicio, cierre).filter { !it.hecha }.minByOrNull { if (it.vencida) 0 else 1 }
}

// Consumo que calculó la API al registrar la lectura (fin de semana o semana de clases)
@Serializable
data class ConsumoCalculado(val id: Int = 0, val tipo: String, val consumoKwh: Double)

// Alerta que generó la lectura (consumo fantasma o excesivo)
@Serializable
data class AlertaGenerada(val id: Int = 0, val tipo: String, val consumoKwh: Double = 0.0, val mensaje: String = "")

// Lista paginada de la API: { elementos, pagina, porPagina, total, totalPaginas }
@Serializable
data class Pagina<T>(
    val elementos: List<T> = emptyList(),
    val pagina: Int = 1,
    val porPagina: Int = 20,
    val total: Int = 0,
    val totalPaginas: Int = 0
)
