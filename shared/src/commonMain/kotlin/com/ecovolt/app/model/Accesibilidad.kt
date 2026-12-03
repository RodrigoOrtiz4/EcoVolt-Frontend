package com.ecovolt.app.model

// Ajustes de accesibilidad (RNF-U-003), los mismos que la web: tamaño de letra, modo oscuro,
// alto contraste y reducir animaciones. Son del teléfono, no de la cuenta.

enum class TamanoLetra(val clave: String, val escala: Float, val etiqueta: String, val descripcion: String) {
    NORMAL("normal", 1f, "A", "Normal"),
    GRANDE("grande", 1.125f, "A+", "Grande"),
    MUY_GRANDE("muy-grande", 1.25f, "A++", "Muy grande");

    companion object {
        fun de(clave: String?) = entries.firstOrNull { it.clave == clave } ?: NORMAL
    }
}

enum class Tema(val clave: String, val etiqueta: String) {
    SISTEMA("sistema", "Como el teléfono"),
    CLARO("claro", "Claro"),
    OSCURO("oscuro", "Oscuro");

    companion object {
        fun de(clave: String?) = entries.firstOrNull { it.clave == clave } ?: SISTEMA
    }
}

data class PreferenciasAccesibilidad(
    val letra: TamanoLetra = TamanoLetra.NORMAL,
    val tema: Tema = Tema.SISTEMA,
    val altoContraste: Boolean = false,
    val reducirAnimaciones: Boolean = false
)
