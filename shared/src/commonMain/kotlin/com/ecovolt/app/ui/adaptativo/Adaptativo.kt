package com.ecovolt.app.ui.adaptativo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ─────────────────────────────────────────────────────────────────────────────
// Diseño adaptativo. La misma UI se usa en celular, tablet y navegador; lo que cambia
// es el acomodo según el ancho de la ventana (las "window size classes" de Material):
//
//   COMPACTO   < 600 dp   celular en vertical      → barra de navegación abajo, 1 columna
//   MEDIANO    600–839 dp  tablet o celular acostado → riel lateral, 2 columnas
//   EXPANDIDO  ≥ 840 dp    computadora / navegador  → menú lateral, 2–3 columnas
//
// Solo depende del ancho, así que funciona igual en Android y en la web, y se acomoda
// solo si el usuario gira el teléfono o cambia el tamaño de la ventana del navegador.
// ─────────────────────────────────────────────────────────────────────────────

enum class TamanoVentana {
    COMPACTO, MEDIANO, EXPANDIDO;

    companion object {
        fun de(ancho: Dp): TamanoVentana = when {
            ancho < 600.dp -> COMPACTO
            ancho < 840.dp -> MEDIANO
            else -> EXPANDIDO
        }
    }
}

// Anchos máximos del contenido, para que en pantallas grandes no se estire de lado a lado
object AnchoMaximo {
    val Formulario = 600.dp     // login, registro, contraseña
    val Pantalla = 760.dp       // pasos de lectura, reporte, curso, perfil
    val Tablero = 1240.dp       // inicio, historial, cursos, consejos, reportes
}

/** Tamaño de toda la ventana. */
val LocalTamanoVentana = staticCompositionLocalOf { TamanoVentana.COMPACTO }

/** Ancho real del área donde se dibuja la pantalla actual (descontando el menú lateral). */
val LocalAnchoContenido = compositionLocalOf { 360.dp }

/** Ancho máximo de la columna de contenido de la pantalla actual. */
val LocalAnchoMaximo = compositionLocalOf { Dp.Infinity }

/** Mide la ventana una vez, en la raíz de la app. */
@Composable
fun ConTamanoVentana(contenido: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalTamanoVentana provides TamanoVentana.de(maxWidth),
            LocalAnchoContenido provides maxWidth
        ) { contenido() }
    }
}

/** Mide el espacio que queda para la pantalla (por ejemplo, a un lado del menú lateral). */
@Composable
fun AreaDeContenido(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    BoxWithConstraints(modifier) {
        CompositionLocalProvider(LocalAnchoContenido provides maxWidth) { contenido() }
    }
}

/**
 * Indica el ancho máximo de la columna de contenido para la pantalla de adentro.
 * No cambia el acomodo por sí solo: el encabezado sigue ocupando todo el ancho (fondo blanco
 * de lado a lado) y el contenido se alinea a una columna centrada con [margenLateral].
 */
@Composable
fun ContenidoCentrado(anchoMaximo: Dp, contenido: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAnchoMaximo provides anchoMaximo) { contenido() }
}

/**
 * Margen izquierdo/derecho del contenido. En celular es [minimo] (20 dp); en pantallas anchas crece
 * para que el contenido quede en una columna centrada de [LocalAnchoMaximo].
 * Se usa en lugar de `padding(horizontal = 20.dp)`.
 */
@Composable
fun margenLateral(minimo: Dp = 20.dp): Dp {
    val ancho = LocalAnchoContenido.current
    val maximo = LocalAnchoMaximo.current
    if (maximo == Dp.Infinity || ancho <= maximo) return minimo
    return maxOf(minimo, (ancho - maximo) / 2 + minimo)
}

/** Ancho que de verdad tiene el contenido (sin márgenes). */
@Composable
fun anchoUtil(): Dp {
    val ancho = LocalAnchoContenido.current
    return ancho - margenLateral() * 2
}

/** Cuántas columnas de al menos [anchoMinimo] caben en el ancho del contenido. */
@Composable
fun columnasDisponibles(anchoMinimo: Dp = 320.dp, maximo: Int = 3): Int =
    (anchoUtil() / anchoMinimo).toInt().coerceIn(1, maximo)

/** ¿Hay espacio para poner dos columnas lado a lado? */
@Composable
fun hayEspacioParaDosColumnas(anchoMinimo: Dp = 640.dp): Boolean = anchoUtil() >= anchoMinimo

/**
 * Dos bloques de contenido: lado a lado si hay espacio, uno debajo del otro en celular.
 * Se usa dentro de una columna con scroll.
 */
@Composable
fun DosColumnas(
    modifier: Modifier = Modifier,
    espacio: Dp = 18.dp,
    pesoPrimera: Float = 1f,
    primera: @Composable ColumnScope.() -> Unit,
    segunda: @Composable ColumnScope.() -> Unit
) {
    if (hayEspacioParaDosColumnas()) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(espacio), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(pesoPrimera), verticalArrangement = Arrangement.spacedBy(espacio), content = primera)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(espacio), content = segunda)
        }
    } else {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(espacio)) {
            primera()
            segunda()
        }
    }
}

/**
 * Como `items(...)` de LazyColumn, pero acomoda los elementos en filas de [columnas].
 * Con una columna es igual que `items(...)`. Las tarjetas se deslizan suavemente cuando la
 * lista cambia (por ejemplo al filtrar) gracias a `animateItem()`.
 */
fun <T> LazyListScope.itemsEnRejilla(
    lista: List<T>,
    columnas: Int,
    clave: (T) -> Any,
    espacio: Dp = 14.dp,
    contenido: @Composable (T) -> Unit
) {
    if (columnas <= 1) {
        items(lista.size, key = { clave(lista[it]) }) {
            Box(Modifier.animateItem()) { contenido(lista[it]) }
        }
        return
    }
    val filas = lista.chunked(columnas)
    items(filas.size, key = { i -> "fila:" + filas[i].joinToString("|") { clave(it).toString() } }) { i ->
        val fila = filas[i]
        Row(
            Modifier.fillMaxWidth().animateItem(),
            horizontalArrangement = Arrangement.spacedBy(espacio)
        ) {
            fila.forEach { elemento -> Box(Modifier.weight(1f)) { contenido(elemento) } }
            repeat(columnas - fila.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
