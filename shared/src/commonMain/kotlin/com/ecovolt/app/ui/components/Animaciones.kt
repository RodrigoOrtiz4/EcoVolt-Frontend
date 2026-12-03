package com.ecovolt.app.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ecovolt.app.ui.theme.LocalReducirAnimaciones
import kotlinx.coroutines.delay

// Animaciones que se reutilizan en toda la app (tomadas del prototipo). Son cortas (≤ 450 ms)
// para que la app se sienta ágil. Con "Reducir animaciones" (Accesibilidad) ninguna se mueve:
// todo aparece en su lugar al instante.

object Duracion {
    const val CORTA = 150
    const val MEDIA = 280
    const val LARGA = 450
}

/**
 * Entrada suave: el elemento aparece desvaneciéndose y subiendo un poco. Con [indice] se
 * escalonan varios elementos (0, 1, 2...) para que entren uno tras otro.
 */
fun Modifier.aparecer(indice: Int = 0, desplazamiento: Dp = 18.dp): Modifier = composed {
    if (LocalReducirAnimaciones.current) return@composed this
    val avance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(indice.coerceIn(0, 8) * 60L)
        avance.animateTo(1f, tween(Duracion.LARGA, easing = FastOutSlowInEasing))
    }
    graphicsLayer {
        alpha = avance.value
        translationY = (1f - avance.value) * desplazamiento.toPx()
    }
}

/**
 * Hace pulsable cualquier elemento: se encoge un poco al presionarlo (efecto de "botón físico")
 * y muestra el efecto de toque de Material.
 */
fun Modifier.pulsable(habilitado: Boolean = true, alPulsar: () -> Unit): Modifier = composed {
    val fuente = remember { MutableInteractionSource() }
    this
        .efectoPresion(fuente)
        .clickable(interactionSource = fuente, indication = LocalIndication.current, enabled = habilitado, onClick = alPulsar)
}

/** Encoge el elemento mientras [fuente] está presionada (para botones que ya manejan su clic). */
fun Modifier.efectoPresion(fuente: MutableInteractionSource, escalaPresionado: Float = 0.97f): Modifier = composed {
    if (LocalReducirAnimaciones.current) return@composed this
    val presionado by fuente.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) escalaPresionado else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "presion"
    )
    graphicsLayer {
        scaleX = escala
        scaleY = escala
    }
}

private val sinTransicion = EnterTransition.None togetherWith ExitTransition.None

/** Cambio entre pantallas: la nueva entra desvaneciéndose y subiendo un poco. */
fun <S> AnimatedContentTransitionScope<S>.transicionPantalla(reducir: Boolean): ContentTransform =
    if (reducir) sinTransicion
    else (fadeIn(tween(Duracion.MEDIA, delayMillis = 60)) +
        slideInVertically(tween(Duracion.LARGA, easing = FastOutSlowInEasing)) { alto -> alto / 28 } +
        scaleIn(tween(Duracion.LARGA, easing = FastOutSlowInEasing), initialScale = 0.985f))
        .togetherWith(fadeOut(tween(Duracion.CORTA)))

/** Cambio de pestaña: solo un fundido rápido, el menú se queda quieto. */
fun <S> AnimatedContentTransitionScope<S>.transicionPestana(reducir: Boolean): ContentTransform =
    if (reducir) sinTransicion
    else fadeIn(tween(Duracion.MEDIA, delayMillis = 40)).togetherWith(fadeOut(tween(Duracion.CORTA - 30)))

// ---------------------------------------------------------------- Sol y hoja del panel verde

/** Sol amarillo que gira muy despacio (una vuelta cada 40 s). */
@Composable
fun SolGirando(color: Color, modifier: Modifier = Modifier) {
    val angulo = if (LocalReducirAnimaciones.current) {
        0f
    } else {
        val giro = rememberInfiniteTransition(label = "sol")
        giro.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart),
            label = "anguloSol"
        ).value
    }
    Icon(EcoIconos.SunDelgado, contentDescription = null, tint = color, modifier = modifier.graphicsLayer { rotationZ = angulo })
}

/** Hoja que se mece de un lado a otro, como movida por el viento (ida y vuelta en 6 s). */
@Composable
fun HojaMeciendose(color: Color, modifier: Modifier = Modifier) {
    val angulo = if (LocalReducirAnimaciones.current) {
        0f
    } else {
        val vaiven = rememberInfiniteTransition(label = "hoja")
        vaiven.animateFloat(
            initialValue = -6f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(tween(3_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "anguloHoja"
        ).value
    }
    Icon(EcoIconos.LeafDelgado, contentDescription = null, tint = color, modifier = modifier.graphicsLayer { rotationZ = angulo })
}
