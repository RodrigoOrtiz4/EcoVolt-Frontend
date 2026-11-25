package com.ecovolt.app.service

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

// ---------------------------------------------------------------- Lo que devuelve el OCR

// Un pedazo de texto que el OCR encontró en la foto y dónde está (en píxeles).
// Si el texto no trae posición (ancho y alto en 0), se usa solo el texto.
data class ElementoOcr(
    val texto: String,
    val x: Int = 0,
    val y: Int = 0,
    val ancho: Int = 0,
    val alto: Int = 0
)

// Un renglón de texto con sus pedazos de izquierda a derecha
data class LineaOcr(val texto: String, val elementos: List<ElementoOcr> = emptyList()) {
    // Alto de las letras del renglón: los números de la pantalla del medidor son los más grandes de la foto
    val alto: Int get() = elementos.maxOfOrNull { it.alto } ?: 0
}

// Una lectura de la foto con un tratamiento distinto (foto original, recorte con contraste, invertida...).
// Se hacen varias porque cada medidor se ve mejor con una distinta; los números que salen en
// varias pasadas son más confiables.
data class PasadaOcr(val nombre: String, val lineas: List<LineaOcr>) {
    companion object {
        // Para cuando solo se tiene el texto (sin posiciones): un renglón por línea
        fun deTexto(texto: String, nombre: String = "texto") = PasadaOcr(
            nombre,
            texto.lines().filter { it.isNotBlank() }.map { renglon ->
                LineaOcr(renglon, renglon.split(Regex("\\s+")).filter { it.isNotEmpty() }.map { ElementoOcr(it) })
            }
        )
    }
}

// ---------------------------------------------------------------- Extractor

// Busca en lo que leyó el OCR el número que muy probablemente es la lectura del medidor.
// El OCR no es perfecto, por eso siempre se le muestran al usuario los candidatos para confirmar.
//
// Qué toma en cuenta (calibrado para pantallas de medidores digitales de CFE):
//  1. Corrige letras que el OCR confunde con dígitos de 7 segmentos (O→0, I→1, Z→2, S→5, b→6, B→8, g→9...).
//  2. Une dígitos separados por espacios ("0 1 9 9 7" → 01997) y el decimal que va en otro recuadro.
//  3. Prefiere el número con letras más grandes: el de la pantalla, no la serie ni "1000 imp/kWh".
//  4. Prefiere el que aparece en varias pasadas de la foto.
//  5. Si se conoce la lectura anterior, prefiere los números que pueden seguirle (el medidor solo avanza)
//     y prueba el punto decimal que el OCR no vio (19973 → 1997.3).
object ExtractorLectura {

    // Letras que el OCR suele leer en lugar de un dígito, sobre todo en pantallas de 7 segmentos
    private val confusiones = mapOf(
        'O' to '0', 'o' to '0', 'D' to '0', 'Q' to '0', 'U' to '0',
        'I' to '1', 'l' to '1', 'i' to '1', '|' to '1', '!' to '1', ']' to '1', '[' to '1',
        'Z' to '2', 'z' to '2',
        'h' to '4',
        'S' to '5', 's' to '5', '$' to '5',
        'G' to '6', 'b' to '6',
        'T' to '7',
        'B' to '8', '&' to '8',
        'g' to '9', 'q' to '9'
    )

    // Lo que el OCR lee como punto decimal
    private val puntos = setOf('.', ',', '·', '•', '\'', '’', '`', ':')

    // Mayor avance creíble entre dos lecturas (kWh). Las lecturas son de viernes y lunes, así que
    // en una semana avanza decenas o cientos de kWh; 5,000 deja margen para varias semanas sin
    // lecturas y aun así descarta números que no pueden ser (la serie del medidor, un año, etc.).
    private const val AVANCE_MAXIMO = 5_000.0

    private const val MAXIMO_CANDIDATOS = 4

    // Versión sencilla: solo con el texto plano del OCR
    fun candidatos(texto: String, anterior: Double? = null): List<String> =
        candidatos(listOf(PasadaOcr.deTexto(texto)), anterior)

    fun candidatos(pasadas: List<PasadaOcr>, anterior: Double? = null): List<String> {
        // valor (redondeado a centésimas) -> mejor candidato encontrado y en qué pasadas salió
        val acumulado = mutableMapOf<Long, Acumulado>()

        for (pasada in pasadas) {
            val lineasNumericas = pasada.lineas.filter { linea -> linea.texto.count { it.isDigit() } >= 2 }
            val altoMaximo = lineasNumericas.maxOfOrNull { it.alto }?.takeIf { it > 0 }

            for (linea in pasada.lineas) {
                val tamano = if (altoMaximo != null && linea.alto > 0) linea.alto.toDouble() / altoMaximo else 0.5
                for (texto in grupos(linea)) {
                    for (variante in variantes(texto, anterior)) {
                        val puntos = puntaje(variante, tamano, anterior)
                        val clave = (variante.valor * 100).roundToLong()
                        val previo = acumulado[clave]
                        if (previo == null) {
                            acumulado[clave] = Acumulado(variante, puntos, mutableSetOf(pasada.nombre))
                        } else {
                            previo.pasadas.add(pasada.nombre)
                            if (puntos > previo.puntos) {
                                previo.puntos = puntos
                                previo.variante = variante
                            }
                        }
                    }
                }
            }
        }

        return acumulado.values
            .sortedByDescending { it.puntos + 1.5 * (it.pasadas.size - 1) }
            .map { it.variante.texto }
            .distinct()
            .take(MAXIMO_CANDIDATOS)
    }

    private class Acumulado(var variante: Variante, var puntos: Double, val pasadas: MutableSet<String>)

    // Un número posible: el texto que se le muestra al usuario y su valor
    private data class Variante(val texto: String, val valor: Double, val digitos: Int, val decimalInventado: Boolean)

    // ---------------------------------------------------------------- 1) Unir los pedazos de un renglón

    // Devuelve los textos numéricos de un renglón. Une los pedazos que están pegados
    // (dígitos de 7 segmentos separados por espacios) y, aparte, prueba a unir el número
    // con un dígito suelto a su derecha (el decimal en otro recuadro o de otro color).
    private fun grupos(linea: LineaOcr): List<String> {
        val elementos = linea.elementos.ifEmpty { listOf(ElementoOcr(linea.texto)) }
        val conPosicion = elementos.all { it.ancho > 0 && it.alto > 0 }
        val ordenados = if (conPosicion) elementos.sortedBy { it.x } else elementos

        // Separa por espacios lo que el OCR haya juntado en un mismo pedazo
        val piezas = ordenados.flatMap { e ->
            val partes = e.texto.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (partes.size <= 1) listOf(e) else partes.map { e.copy(texto = it) }
        }

        val resultado = mutableListOf<String>()
        // Cada pieza sola (pueden traer letras alrededor: "1997.3kWh")
        piezas.forEach { resultado.addAll(tramosNumericos(it.texto)) }

        // Piezas numéricas seguidas, unidas en grupos (se separan donde hay texto o un hueco grande)
        val gruposPiezas = mutableListOf<MutableList<ElementoOcr>>()
        var previa: ElementoOcr? = null
        for (p in piezas) {
            val numerica = pareceNumero(p.texto)
            if (!numerica) {
                previa = null
                continue
            }
            val pegada = previa != null &&
                (!conPosicion || p.x - (previa.x + previa.ancho) <= max(previa.alto, p.alto) * 0.9)
            if (pegada) gruposPiezas.last().add(p) else gruposPiezas.add(mutableListOf(p))
            previa = p
        }
        for (grupo in gruposPiezas) {
            resultado.addAll(tramosNumericos(grupo.joinToString("") { it.texto }))
            decimalAlFinal(grupo, conPosicion)?.let { resultado.add(it) }
        }

        // Número + 1 o 2 dígitos sueltos a la derecha (otro grupo cercano) → "número.decimal"
        for (i in 0 until gruposPiezas.size - 1) {
            val izquierda = gruposPiezas[i]
            val derecha = gruposPiezas[i + 1]
            val entero = normalizar(izquierda.joinToString("") { it.texto }) ?: continue
            val decimal = normalizar(derecha.joinToString("") { it.texto }) ?: continue
            if ('.' in entero || '.' in decimal || decimal.length !in 1..2) continue
            val ultima = izquierda.last()
            val cerca = !conPosicion || derecha.first().x - (ultima.x + ultima.ancho) <= ultima.alto * 2.5
            if (cerca) resultado.add("$entero.$decimal")
        }
        return resultado.distinct()
    }

    // En un grupo de dígitos sueltos ("0","1","9","9","7","3"), el decimal suele estar en su propio
    // recuadro: más separado que el resto o un poco más chico. Si es así, propone "1997.3".
    private fun decimalAlFinal(grupo: List<ElementoOcr>, conPosicion: Boolean): String? {
        if (!conPosicion || grupo.size < 4) return null
        val ultimo = grupo.last()
        if (ultimo.texto.length != 1) return null
        val huecos = grupo.zipWithNext { a, b -> b.x - (a.x + a.ancho) }
        val huecoFinal = huecos.last()
        val otros = huecos.dropLast(1).sorted()
        val huecoNormal = otros[otros.size / 2].coerceAtLeast(1)
        val altoNormal = grupo.dropLast(1).map { it.alto }.sorted()[grupo.size / 2 - 1]
        val separado = huecoFinal > huecoNormal * 1.8 && huecoFinal - huecoNormal >= ultimo.alto * 0.12
        val masChico = ultimo.alto < altoNormal * 0.9
        if (!separado && !masChico) return null
        val entero = normalizar(grupo.dropLast(1).joinToString("") { it.texto }) ?: return null
        val decimal = normalizar(ultimo.texto) ?: return null
        return if ('.' in entero || '.' in decimal) null else "$entero.$decimal"
    }

    // Tramos dentro de un texto formados solo por dígitos, letras confundibles y puntos
    private fun tramosNumericos(texto: String): List<String> {
        val tramos = mutableListOf<String>()
        val actual = StringBuilder()
        for (c in texto) {
            if (c.isDigit() || c in confusiones || c in puntos) {
                actual.append(c)
            } else {
                if (actual.isNotEmpty()) tramos.add(actual.toString())
                actual.clear()
            }
        }
        if (actual.isNotEmpty()) tramos.add(actual.toString())
        return tramos.filter { pareceNumero(it) }
    }

    // Solo dígitos y letras confundibles, con al menos un tercio de dígitos de verdad:
    // así "Ol93B.l" (01938.1 mal leído) sí cuenta, pero palabras como "SOLO" o "DIGITAL" no.
    private fun pareceNumero(texto: String): Boolean {
        val sinPuntos = texto.filter { it !in puntos }
        if (sinPuntos.isEmpty()) return false
        val reales = sinPuntos.count { it.isDigit() }
        val numericos = sinPuntos.count { it.isDigit() || it in confusiones }
        if (numericos != sinPuntos.length) return false
        // Un dígito solo (posible decimal en su propio recuadro) también se acepta
        if (sinPuntos.length == 1) return reales == 1
        return reales >= 1 && reales * 3 >= sinPuntos.length
    }

    // ---------------------------------------------------------------- 2) Corregir y crear variantes

    // Cambia letras confundidas por dígitos y deja un solo punto decimal (si el último grupo
    // tiene 1 o 2 cifras; si tiene 3, era separador de miles). Devuelve null si no queda un número.
    fun normalizar(token: String): String? {
        val corregido = token.map { c ->
            when {
                c.isDigit() -> c
                c in puntos -> '.'
                else -> confusiones[c] ?: return null
            }
        }.joinToString("").trim('.')
        if (corregido.isEmpty() || corregido.none { it.isDigit() }) return null

        val partes = corregido.split('.').filter { it.isNotEmpty() }
        val unido = when {
            partes.size == 1 -> partes[0]
            partes.last().length in 1..2 -> partes.dropLast(1).joinToString("") + "." + partes.last()
            else -> partes.joinToString("")
        }
        return quitarCeros(unido)
    }

    // "01997.3" → "1997.3"; "0.5" se queda igual
    private fun quitarCeros(numero: String): String {
        val entero = numero.substringBefore('.').trimStart('0').ifEmpty { "0" }
        return if ('.' in numero) entero + "." + numero.substringAfter('.') else entero
    }

    private fun variantes(token: String, anterior: Double?): List<Variante> {
        val texto = normalizar(token) ?: return emptyList()
        val valor = texto.toDoubleOrNull() ?: return emptyList()
        // Dígitos que trae la pantalla, contando los ceros a la izquierda (01997.3 → 6)
        val digitos = token.count { it.isDigit() || it in confusiones }
        if (digitos !in 3..9) return emptyList()

        val lista = mutableListOf(Variante(texto, valor, digitos, decimalInventado = false))

        // El medidor suele mostrar un decimal y el OCR a veces no ve el punto: 19973 → 1997.3.
        // Solo se propone si con la lectura anterior tiene más sentido que el número sin punto.
        if (anterior != null && '.' !in texto && texto.length >= 4) {
            val conDecimal = valor / 10
            if (esCreible(conDecimal, anterior) && !esCreible(valor, anterior)) {
                lista.add(Variante(formato1Decimal(conDecimal), conDecimal, digitos, decimalInventado = true))
            }
        }
        return lista
    }

    private fun formato1Decimal(valor: Double): String {
        val decimas = (valor * 10).roundToLong()
        return "${decimas / 10}.${decimas % 10}"
    }

    // ---------------------------------------------------------------- 3) Calificar

    private fun esCreible(valor: Double, anterior: Double) = valor >= anterior && valor - anterior <= AVANCE_MAXIMO

    private fun puntaje(v: Variante, tamano: Double, anterior: Double?): Double {
        var p = 0.0
        // Las pantallas de los medidores muestran de 5 a 7 cifras (con ceros a la izquierda)
        p += when (v.digitos) {
            in 5..7 -> 2.0
            4, 8 -> 1.0
            else -> 0.0
        }
        // El número más grande de la foto es casi siempre el de la pantalla
        p += 4.0 * min(1.0, tamano)
        if ('.' in v.texto && !v.decimalInventado) p += 0.5

        if (anterior != null) {
            if (esCreible(v.valor, anterior)) {
                p += 6.0
                // Entre más cerca de la anterior, mejor (en una semana normal avanza decenas de kWh)
                p += 3.0 * (1.0 - min(1.0, (v.valor - anterior) / 3_000.0))
            } else if (v.valor < anterior) {
                // Podría ser un cambio de medidor, pero es poco probable
                p -= if (abs(v.valor - anterior) < anterior * 0.5) 2.0 else 4.0
            }
            if (v.decimalInventado) p -= 0.5
        }
        return p
    }
}
