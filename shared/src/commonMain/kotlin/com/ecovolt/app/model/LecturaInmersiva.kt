package com.ecovolt.app.model

// Lectura inmersiva de una lección: el texto en pantalla limpia, con letra y espacios más cómodos,
// lectura en voz alta y la palabra que se está leyendo resaltada.

// Lo que se muestra (y se lee) en orden: el título, cada párrafo, cada nota, cada punto de una
// lista y el pie de cada imagen. Las imágenes se ven, pero solo se lee su pie.
enum class TipoFragmento { TITULO, PARRAFO, NOTA, SUBTITULO, ELEMENTO, IMAGEN }

data class Fragmento(
    val tipo: TipoFragmento,
    val texto: String,
    val imagen: String? = null,   // nombre de la imagen (tipo IMAGEN)
    val tono: String = ""         // tono de la nota: consejo, dato o aviso
) {
    // Lo que se lee en voz alta (vacío = se salta)
    val seLee: Boolean get() = texto.isNotBlank()
}

fun fragmentosDe(leccion: Leccion): List<Fragmento> = buildList {
    add(Fragmento(TipoFragmento.TITULO, leccion.titulo))
    for (b in leccion.bloques) {
        when (b.tipo) {
            "texto" -> b.parrafos.forEach { add(Fragmento(TipoFragmento.PARRAFO, it)) }
            "nota" -> {
                val texto = unirConPunto(b.titulo, b.texto)
                if (texto.isNotEmpty()) add(Fragmento(TipoFragmento.NOTA, texto, tono = b.tono))
            }
            "lista" -> {
                if (b.titulo.isNotBlank()) add(Fragmento(TipoFragmento.SUBTITULO, b.titulo.trim()))
                b.elementos.filter { it.isNotBlank() }.forEach { add(Fragmento(TipoFragmento.ELEMENTO, it.trim())) }
            }
            "imagen" -> add(Fragmento(TipoFragmento.IMAGEN, b.pie.trim(), imagen = b.imagen))
        }
    }
}

// Título y texto de una nota como una sola frase: "Dato: Un foco" -> "Dato. Un foco."; "¿Cómo se mide?" se queda igual
private fun unirConPunto(vararg partes: String): String =
    partes.map { it.trim().trimEnd(':').trim() }.filter { it.isNotEmpty() }
        .joinToString(" ") { if (it.last() in ".?!¡¿…") it else "$it." }

// Inicio de la palabra donde cae `posicion` (para seguir leyendo desde esa palabra al reanudar)
fun inicioDePalabra(texto: String, posicion: Int): Int {
    var i = posicion.coerceIn(0, texto.length)
    while (i > 0 && !texto[i - 1].isWhitespace()) i--
    return i
}

// ---------------------------------------------------------------- Preferencias (se guardan en el teléfono)

enum class TamanoLectura(val clave: String, val etiqueta: String, val escala: Float) {
    NORMAL("normal", "Normal", 1.15f),
    GRANDE("grande", "Grande", 1.35f),
    MAS_GRANDE("mas_grande", "Más grande", 1.6f),
    ENORME("enorme", "Enorme", 1.9f);

    companion object {
        fun de(clave: String?) = entries.firstOrNull { it.clave == clave } ?: NORMAL
    }
}

enum class FondoLectura(val clave: String, val etiqueta: String) {
    CLARO("claro", "Claro"),
    CREMA("crema", "Crema"),
    OSCURO("oscuro", "Oscuro");

    companion object {
        fun de(clave: String?) = entries.firstOrNull { it.clave == clave } ?: CREMA
    }
}

enum class VelocidadLectura(val clave: String, val etiqueta: String, val factor: Float) {
    LENTA("lenta", "Lenta", 0.75f),
    NORMAL("normal", "Normal", 1.0f),
    RAPIDA("rapida", "Rápida", 1.3f);

    companion object {
        fun de(clave: String?) = entries.firstOrNull { it.clave == clave } ?: NORMAL
    }
}

data class PreferenciasLectura(
    val tamano: TamanoLectura = TamanoLectura.NORMAL,
    val espaciado: Boolean = false,       // más espacio entre letras, palabras y renglones
    val fondo: FondoLectura = FondoLectura.CREMA,
    val enfoque: Boolean = true,          // atenúa todo menos el párrafo que se está leyendo
    val velocidad: VelocidadLectura = VelocidadLectura.NORMAL
)
