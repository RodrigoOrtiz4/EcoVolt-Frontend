package com.ecovolt.app.model

import kotlinx.serialization.Serializable

// Respaldos de la escuela (GET /respaldos, solo Administrativo). La API los genera sola cada noche
// ("diario") o justo antes de una restauración ("previo", para deshacerla). La app no los genera.
@Serializable
data class Respaldo(
    val id: String,
    val tipo: String,
    val generadoEn: String,
    val tamanoKb: Int = 0
) {
    val previo: Boolean get() = tipo == "previo"
}

@Serializable
data class EventoRespaldo(
    val evento: String,            // generado, restaurado, error_generar, error_restaurar
    val respaldo: String? = null,
    val detalle: String? = null,
    val usuario: String? = null,
    val fecha: String
)

@Serializable
data class Respaldos(
    val institucion: String,
    val respaldos: List<Respaldo> = emptyList(),
    val eventos: List<EventoRespaldo> = emptyList()
)

@Serializable
data class RespaldoRestaurado(val restaurado: String = "", val mensaje: String = "")

// Igual que la API: sin importar mayúsculas ni espacios de más (los acentos sí cuentan)
fun confirmacionCorrecta(escrito: String, institucion: String): Boolean {
    fun normalizar(t: String) = t.trim().replace(Regex("\\s+"), " ").lowercase()
    val esperado = normalizar(institucion)
    return esperado.isNotEmpty() && normalizar(escrito) == esperado
}
