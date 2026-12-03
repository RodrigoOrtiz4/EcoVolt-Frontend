package com.ecovolt.app.service

import kotlin.math.ceil
import kotlin.math.roundToLong

// Convierte el consumo de la escuela en cosas que un alumno de primaria entiende (RNF-U-002).
// Son aproximaciones redondas para comparar, no mediciones.
object Equivalencias {
    const val KG_CO2_POR_KWH = 0.444                 // 1 kWh consumido = 0.444 kg de CO₂
    const val KWH_FOCO_LED_SEMANA = 0.010 * 24 * 5   // foco LED de 10 W prendido día y noche de lunes a viernes
    const val KWH_HORA_TELE = 0.100                  // una hora de una televisión de 100 W
    const val KWH_CARGA_CELULAR = 0.015              // una carga completa de celular
    const val KG_CO2_ARBOL_ANIO = 22.0               // CO₂ que limpia un árbol en un año

    enum class Tipo { CO2, ARBOLES, FOCOS, TELE, CELULAR }

    data class Equivalencia(val tipo: Tipo, val cantidad: Double, val titulo: String, val detalle: String)

    fun co2Kg(kwh: Double, kgCo2PorKwh: Double = KG_CO2_POR_KWH): Double = kwh * kgCo2PorKwh

    fun de(kwh: Double, kgCo2PorKwh: Double = KG_CO2_POR_KWH): List<Equivalencia> {
        if (kwh <= 0.0) return emptyList()
        val co2 = co2Kg(kwh, kgCo2PorKwh)
        val arboles = ceil(co2 / KG_CO2_ARBOL_ANIO).toLong()
        val focos = (kwh / KWH_FOCO_LED_SEMANA).roundToLong().coerceAtLeast(1)
        val horasTele = (kwh / KWH_HORA_TELE).roundToLong()
        val cargas = (kwh / KWH_CARGA_CELULAR).roundToLong()
        return listOf(
            Equivalencia(
                Tipo.CO2, co2, "${formatoNumero(co2, 1)} kg de CO₂",
                "Cada kWh que se usa manda ${formatoNumero(kgCo2PorKwh, 3)} kg de CO₂ al aire."
            ),
            Equivalencia(
                Tipo.ARBOLES, arboles.toDouble(), "${entero(arboles)} ${if (arboles == 1L) "árbol" else "árboles"}",
                "Es lo que ${if (arboles == 1L) "tendría" else "tendrían"} que crecer un año entero para limpiar ese CO₂."
            ),
            Equivalencia(
                Tipo.FOCOS, focos.toDouble(), "${entero(focos)} ${if (focos == 1L) "foco LED" else "focos LED"}",
                "Prendidos día y noche de lunes a viernes."
            ),
            Equivalencia(
                Tipo.TELE, horasTele.toDouble(), "${entero(horasTele)} horas de tele",
                "Unos ${entero((horasTele / 24.0).roundToLong().coerceAtLeast(1))} días seguidos con la tele encendida."
            ),
            Equivalencia(
                Tipo.CELULAR, cargas.toDouble(), "${entero(cargas)} cargas de celular",
                "Llenando la batería de 0 a 100 %."
            )
        )
    }

    // Cuánto cambió respecto a la semana anterior, en % (negativo = ahorraron). Null si no hay con qué comparar.
    fun cambioPorcentaje(actual: Double, anterior: Double?): Double? =
        anterior?.takeIf { it > 0.0 }?.let { (actual - it) / it * 100.0 }

    private fun entero(n: Long) = formatoNumero(n.toDouble(), 0)
}
