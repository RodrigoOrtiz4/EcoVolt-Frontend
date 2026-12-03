package com.ecovolt.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.ecovolt.app.model.PreferenciasAccesibilidad
import com.ecovolt.app.model.Tema
import com.ecovolt.app.resources.Res
import com.ecovolt.app.resources.nunito_black
import com.ecovolt.app.resources.nunito_bold
import com.ecovolt.app.resources.nunito_extrabold
import com.ecovolt.app.resources.nunito_regular
import com.ecovolt.app.resources.nunito_semibold
import org.jetbrains.compose.resources.Font

// Colores de la app. Hay cuatro paletas: claro y oscuro, cada una normal o de alto contraste
// (RNF-U-003; la oscura es la de la guía, sección 10.2). Las pantallas siempre usan EcoColores.X:
// EcoVoltTheme elige la paleta y, como se guarda en un estado de Compose, todo se vuelve a pintar al cambiarla.
data class Paleta(
    // Marca
    val verde: Color,           // botones, pestaña activa, textos de acción
    val verdeOscuro: Color,
    val verdeBrillante: Color,  // barras de la gráfica y progreso
    val verdeClaro: Color,      // fondos suaves verdes
    val verdeBorde: Color,
    val amarillo: Color,        // "volt": logo y barra destacada
    val amarilloClaro: Color,
    val amarilloBorde: Color,
    val ambar: Color,           // texto sobre fondos amarillos, chip "Desperdicio"
    val marca: Color,           // fondo verde del splash y la bienvenida
    val sobreColor: Color,      // texto sobre los colores fuertes (botones, chips elegidos)
    // Neutros
    val fondo: Color,
    val superficie: Color,
    val borde: Color,
    val pista: Color,           // fondo de las barras de progreso
    val texto: Color,
    val textoSuave: Color,
    val gris: Color,
    val grisOscuro: Color,
    val grisClaro: Color,
    // Avisos
    val azul: Color,
    val azulClaro: Color,
    val azulBorde: Color,
    val rojo: Color,
    val rojoClaro: Color,
    val rojoBorde: Color,
    val morado: Color,
    val moradoClaro: Color,
    // Medidor ilustrado
    val medidorPanel: Color,
    val medidorCuerpo: Color,
    val medidorMarco: Color,
    val medidorPantalla: Color,
    val medidorNumero: Color,
    val oscura: Boolean
)

object Paletas {
    // La del diseño en Figma
    val Claro = Paleta(
        verde = Color(0xFF167A44), verdeOscuro = Color(0xFF0F5A31), verdeBrillante = Color(0xFF2CCC72),
        verdeClaro = Color(0xFFE8F6EE), verdeBorde = Color(0xFFA9D9BC),
        amarillo = Color(0xFFFFD93E), amarilloClaro = Color(0xFFFFF6CB), amarilloBorde = Color(0xFFE6CF77), ambar = Color(0xFF7A5B00),
        marca = Color(0xFF167A44), sobreColor = Color.White,
        fondo = Color(0xFFF6F8F6), superficie = Color.White, borde = Color(0xFFE1E7E4), pista = Color(0xFFE3ECE7),
        texto = Color(0xFF15302A), textoSuave = Color(0xFF5F6E68), gris = Color(0xFF8A9591),
        grisOscuro = Color(0xFF56665F), grisClaro = Color(0xFFE8EDEA),
        azul = Color(0xFF1F63B0), azulClaro = Color(0xFFEAF4FE), azulBorde = Color(0xFFA9CBEE),
        rojo = Color(0xFFD63B3B), rojoClaro = Color(0xFFFCECEC), rojoBorde = Color(0xFFF2A9A9),
        morado = Color(0xFF8A5CD6), moradoClaro = Color(0xFFF0EBFF),
        medidorPanel = Color(0xFFD9E4DE), medidorCuerpo = Color(0xFFF8F6E9), medidorMarco = Color(0xFF78837D),
        medidorPantalla = Color(0xFF1E2F29), medidorNumero = Color(0xFFD6F9D1),
        oscura = false
    )

    // Guía 10.2: los acentos se aclaran y el texto sobre ellos se vuelve oscuro
    val Oscuro = Paleta(
        verde = Color(0xFF4ADE80), verdeOscuro = Color(0xFF86EFAC), verdeBrillante = Color(0xFF34D399),
        verdeClaro = Color(0xFF173A2B), verdeBorde = Color(0xFF2F6B4A),
        amarillo = Color(0xFFFFD93E), amarilloClaro = Color(0xFF3A3216), amarilloBorde = Color(0xFF6B5A1E), ambar = Color(0xFFFCD34D),
        marca = Color(0xFF0F4D2B), sobreColor = Color(0xFF0E1411),
        fondo = Color(0xFF0E1411), superficie = Color(0xFF161E1A), borde = Color(0xFF2B3631), pista = Color(0xFF2B3631),
        texto = Color(0xFFE6EAE7), textoSuave = Color(0xFFA3ADA7), gris = Color(0xFF7C8781),
        grisOscuro = Color(0xFFA3ADA7), grisClaro = Color(0xFF222C27),
        azul = Color(0xFF60A5FA), azulClaro = Color(0xFF1A2B3F), azulBorde = Color(0xFF2B4A6E),
        rojo = Color(0xFFF87171), rojoClaro = Color(0xFF3A1F22), rojoBorde = Color(0xFF6E3434),
        morado = Color(0xFFA78BFA), moradoClaro = Color(0xFF2A2440),
        medidorPanel = Color(0xFF2B3631), medidorCuerpo = Color(0xFFE9E6D6), medidorMarco = Color(0xFF78837D),
        medidorPantalla = Color(0xFF1E2F29), medidorNumero = Color(0xFFD6F9D1),
        oscura = true
    )

    // Alto contraste: fondo blanco, grises y bordes más oscuros, acentos más intensos
    val ClaroContraste = Claro.copy(
        verde = Color(0xFF0F5A31), verdeBorde = Color(0xFF2F7A4E), ambar = Color(0xFF5C4400), amarilloBorde = Color(0xFF8A6D00),
        fondo = Color.White, borde = Color(0xFF6B7280), pista = Color(0xFFD1D5DB),
        texto = Color(0xFF0B1F19), textoSuave = Color(0xFF374151), gris = Color(0xFF4B5563), grisOscuro = Color(0xFF374151),
        azul = Color(0xFF174E8C), azulBorde = Color(0xFF4A7BB5), rojo = Color(0xFFB42318), rojoBorde = Color(0xFFC25454),
        morado = Color(0xFF6B3FB8)
    )

    // Guía 10.2: fondo negro, textos grises #D1D5DB y bordes #7C8781
    val OscuroContraste = Oscuro.copy(
        fondo = Color.Black, superficie = Color(0xFF0B0F0D), borde = Color(0xFF7C8781), pista = Color(0xFF3B4741),
        texto = Color.White, textoSuave = Color(0xFFD1D5DB), gris = Color(0xFFB6BEB9), grisOscuro = Color(0xFFD1D5DB),
        grisClaro = Color(0xFF1B2420), verdeBorde = Color(0xFF3FA868), amarilloBorde = Color(0xFFB8962A),
        azulBorde = Color(0xFF5B8FD0), rojoBorde = Color(0xFFC25454)
    )

    fun de(oscuro: Boolean, altoContraste: Boolean): Paleta = when {
        oscuro && altoContraste -> OscuroContraste
        oscuro -> Oscuro
        altoContraste -> ClaroContraste
        else -> Claro
    }
}

object EcoColores {
    // La paleta en uso. Es un estado de Compose: leer un color dentro de una pantalla la suscribe a los cambios.
    var paleta by mutableStateOf(Paletas.Claro)
        internal set

    val Verde get() = paleta.verde
    val VerdeBrillante get() = paleta.verdeBrillante
    val VerdeClaro get() = paleta.verdeClaro
    val VerdeBorde get() = paleta.verdeBorde
    val Amarillo get() = paleta.amarillo
    val AmarilloClaro get() = paleta.amarilloClaro
    val AmarilloBorde get() = paleta.amarilloBorde
    val Ambar get() = paleta.ambar
    val Marca get() = paleta.marca
    val SobreColor get() = paleta.sobreColor

    // Texto e íconos sobre el amarillo del logo: siempre oscuro
    val SobreAmarillo = Color(0xFF15302A)

    val Fondo get() = paleta.fondo
    val Superficie get() = paleta.superficie
    val Borde get() = paleta.borde
    val Pista get() = paleta.pista
    val Texto get() = paleta.texto
    val TextoSuave get() = paleta.textoSuave
    val Gris get() = paleta.gris
    val GrisOscuro get() = paleta.grisOscuro
    val GrisClaro get() = paleta.grisClaro

    val Azul get() = paleta.azul
    val AzulClaro get() = paleta.azulClaro
    val AzulBorde get() = paleta.azulBorde
    val Rojo get() = paleta.rojo
    val RojoClaro get() = paleta.rojoClaro
    val RojoBorde get() = paleta.rojoBorde
    val Morado get() = paleta.morado
    val MoradoClaro get() = paleta.moradoClaro

    val MedidorPanel get() = paleta.medidorPanel
    val MedidorCuerpo get() = paleta.medidorCuerpo
    val MedidorMarco get() = paleta.medidorMarco
    val MedidorPantalla get() = paleta.medidorPantalla
    val MedidorNumero get() = paleta.medidorNumero
}

private fun esquemaDe(p: Paleta): ColorScheme {
    val base = if (p.oscura) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.verde,
        onPrimary = p.sobreColor,
        primaryContainer = p.verdeClaro,
        onPrimaryContainer = p.verdeOscuro,
        secondary = p.amarillo,
        onSecondary = EcoColores.SobreAmarillo,
        background = p.fondo,
        onBackground = p.texto,
        surface = p.superficie,
        onSurface = p.texto,
        surfaceVariant = p.grisClaro,
        onSurfaceVariant = p.textoSuave,
        surfaceContainerHigh = p.superficie,
        surfaceContainerHighest = p.grisClaro,
        outline = p.borde,
        error = p.rojo,
        errorContainer = p.rojoClaro,
        onErrorContainer = p.rojo
    )
}

// "Reducir animaciones": las pantallas con animación la saltan si está activo
val LocalReducirAnimaciones = staticCompositionLocalOf { false }

// Nunito: la letra redondeada del diseño. Los archivos están en composeResources/font.
@Composable
private fun familiaNunito(): FontFamily = FontFamily(
    Font(Res.font.nunito_regular, FontWeight.Normal),
    Font(Res.font.nunito_semibold, FontWeight.SemiBold),
    Font(Res.font.nunito_bold, FontWeight.Bold),
    Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(Res.font.nunito_black, FontWeight.Black)
)

@Composable
private fun tipografia(): Typography {
    val nunito = familiaNunito()
    fun estilo(tamano: Int, peso: FontWeight, alto: Int = tamano + 6) = TextStyle(
        fontFamily = nunito,
        fontWeight = peso,
        fontSize = tamano.sp,
        lineHeight = alto.sp
    )
    return Typography(
        displaySmall = estilo(40, FontWeight.Black, 46),       // "EcoVolt" del splash
        headlineLarge = estilo(30, FontWeight.ExtraBold, 36),  // "Bienvenido de nuevo"
        headlineMedium = estilo(24, FontWeight.ExtraBold, 30), // título del encabezado
        headlineSmall = estilo(21, FontWeight.ExtraBold, 27),  // "Antes de tomar la foto"
        titleLarge = estilo(19, FontWeight.ExtraBold, 24),     // texto de los botones
        titleMedium = estilo(17, FontWeight.ExtraBold, 22),    // títulos de filas y avisos
        titleSmall = estilo(15, FontWeight.ExtraBold, 20),     // etiquetas de los campos
        bodyLarge = estilo(17, FontWeight.Normal, 24),
        bodyMedium = estilo(15, FontWeight.Normal, 21),
        bodySmall = estilo(13, FontWeight.Normal, 18),
        labelLarge = estilo(16, FontWeight.ExtraBold, 20),     // chips
        labelMedium = estilo(13, FontWeight.Bold, 16),         // barra inferior
        labelSmall = estilo(12, FontWeight.ExtraBold, 16)      // "LECTURA ACTUAL"
    )
}

// ¿Se ve oscuro con estas preferencias?
@Composable
fun esOscuro(preferencias: PreferenciasAccesibilidad): Boolean = when (preferencias.tema) {
    Tema.SISTEMA -> isSystemInDarkTheme()
    Tema.CLARO -> false
    Tema.OSCURO -> true
}

// Tema de la app con las preferencias de accesibilidad (RNF-U-003): paleta, tamaño de letra
// (se suma al del teléfono) y reducir animaciones.
@Composable
fun EcoVoltTheme(
    preferencias: PreferenciasAccesibilidad = PreferenciasAccesibilidad(),
    content: @Composable () -> Unit
) {
    val paleta = Paletas.de(esOscuro(preferencias), preferencias.altoContraste)
    EcoColores.paleta = paleta
    val densidad = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(densidad.density, densidad.fontScale * preferencias.letra.escala),
        LocalReducirAnimaciones provides preferencias.reducirAnimaciones
    ) {
        MaterialTheme(colorScheme = esquemaDe(paleta), typography = tipografia(), content = content)
    }
}
