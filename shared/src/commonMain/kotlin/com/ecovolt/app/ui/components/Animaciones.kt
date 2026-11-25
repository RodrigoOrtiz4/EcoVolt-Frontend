package com.ecovolt.app.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// Animaciones que se reutilizan en toda la app. Son cortas (≤ 450 ms) para que la app se
// sienta ágil y no estorben al usarla rápido.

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
 * Hace pulsable cualquier elemento: se encoge un poco al presionarlo (efecto de "botón físico"),
 * muestra el efecto de toque de Material y, en la web, el cursor de mano al pasar encima.
 */
fun Modifier.pulsable(habilitado: Boolean = true, alPulsar: () -> Unit): Modifier = composed {
    val fuente = remember { MutableInteractionSource() }
    this
        .efectoPresion(fuente)
        .pointerHoverIcon(if (habilitado) PointerIcon.Hand else PointerIcon.Default)
        .clickable(interactionSource = fuente, indication = LocalIndication.current, enabled = habilitado, onClick = alPulsar)
}

/** Encoge el elemento mientras [fuente] está presionada (para botones que ya manejan su clic). */
fun Modifier.efectoPresion(fuente: MutableInteractionSource, escalaPresionado: Float = 0.97f): Modifier = composed {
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

/** Cursor de mano en la web para lo que se puede pulsar (en Android no hace nada). */
fun Modifier.cursorMano(): Modifier = pointerHoverIcon(PointerIcon.Hand)

/** Cambio entre pantallas: la nueva entra desvaneciéndose y subiendo un poco. */
fun <S> AnimatedContentTransitionScope<S>.transicionPantalla(): ContentTransform =
    (fadeIn(tween(Duracion.MEDIA, delayMillis = 60)) +
        slideInVertically(tween(Duracion.LARGA, easing = FastOutSlowInEasing)) { alto -> alto / 28 } +
        scaleIn(tween(Duracion.LARGA, easing = FastOutSlowInEasing), initialScale = 0.985f))
        .togetherWith(fadeOut(tween(Duracion.CORTA)))

/** Cambio de pestaña: solo un fundido rápido, el menú se queda quieto. */
fun <S> AnimatedContentTransitionScope<S>.transicionPestana(): ContentTransform =
    fadeIn(tween(Duracion.MEDIA, delayMillis = 40)).togetherWith(fadeOut(tween(Duracion.CORTA - 30)))
