package com.ecovolt.app.ui.cursos

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.BloqueLeccion
import com.ecovolt.app.model.MomentoEvaluacion
import com.ecovolt.app.model.Opcion
import com.ecovolt.app.model.Pregunta
import com.ecovolt.app.model.TipoBloque
import com.ecovolt.app.ui.adaptativo.margenLateral
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BarraProgreso
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CabeceraResultado
import com.ecovolt.app.ui.components.CargandoPantalla
import com.ecovolt.app.ui.components.Duracion
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.components.pulsable
import com.ecovolt.app.ui.theme.EcoColores

private val FormaOpcion = RoundedCornerShape(18.dp)

// ---------------------------------------------------------------- Evaluación (inicial o final)

// Una pregunta a la vez con opciones de respuesta. La inicial no muestra si acertó:
// solo mide de dónde parte la persona. Las respuestas correctas se ven al terminar el curso.
@Composable
fun EvaluacionScreen(
    viewModel: CursosViewModel,
    cursoId: Int,
    momento: MomentoEvaluacion,
    alSalir: () -> Unit,
    alTerminar: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(cursoId, momento) {
        viewModel.cargar()
        viewModel.iniciarEvaluacion(cursoId, momento)
    }
    var confirmarSalida by remember { mutableStateOf(false) }

    val curso = estado.curso(cursoId)
    val evaluacion = estado.evaluacion
    if (curso == null || evaluacion == null || evaluacion.cursoId != cursoId || evaluacion.momento != momento) {
        Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            EncabezadoPantalla(titulo = momento.titulo, alVolver = alSalir)
            CargandoPantalla("Preparando la evaluación...")
        }
        return
    }

    val preguntas = curso.preguntas(momento)
    val pregunta = preguntas[evaluacion.indice]
    val elegida = evaluacion.respuestas[pregunta.id]
    val esUltima = evaluacion.indice == preguntas.lastIndex
    val contestadas = preguntas.count { it.id in evaluacion.respuestas }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = momento.titulo,
            subtitulo = curso.titulo,
            alVolver = { if (evaluacion.respuestas.isEmpty()) salir(viewModel, alSalir) else confirmarSalida = true }
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = margenLateral(), vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Avance
            Column {
                Row {
                    Text(
                        "Pregunta ${evaluacion.indice + 1} de ${preguntas.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = EcoColores.Texto,
                        modifier = Modifier.weight(1f)
                    )
                    Text("$contestadas contestadas", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                }
                Spacer(Modifier.height(10.dp))
                BarraProgreso((evaluacion.indice + 1).toFloat() / preguntas.size)
            }

            if (momento == MomentoEvaluacion.INICIAL && evaluacion.indice == 0) {
                Aviso(
                    TipoAviso.INFO,
                    "Contesta lo que sepas",
                    "Esta evaluación no cuenta para calificación: sirve para comparar con la evaluación final y ver cuánto aprendiste.",
                    icono = EcoIconos.Info
                )
            }

            Text(pregunta.enunciado, style = MaterialTheme.typography.headlineSmall, color = EcoColores.Texto)

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                pregunta.opciones.forEachIndexed { i, opcion ->
                    OpcionRespuesta(
                        letra = ('A' + i).toString(),
                        opcion = opcion,
                        elegida = elegida == opcion.id,
                        alElegir = { viewModel.elegirRespuesta(pregunta.id, opcion.id) }
                    )
                }
            }

            if (esUltima) {
                val faltan = preguntas.size - contestadas
                if (faltan > 0 && elegida != null) {
                    Aviso(
                        TipoAviso.ADVERTENCIA,
                        null,
                        if (faltan == 1) "Te falta 1 pregunta por contestar." else "Te faltan $faltan preguntas por contestar.",
                        icono = EcoIconos.TriangleAlert
                    )
                }
                BotonPrincipal(
                    "Terminar evaluación",
                    alPulsar = { if (viewModel.terminarEvaluacion()) alTerminar() },
                    icono = EcoIconos.CircleCheck,
                    habilitado = contestadas == preguntas.size
                )
            } else {
                BotonPrincipal(
                    "Siguiente",
                    alPulsar = viewModel::siguientePregunta,
                    icono = EcoIconos.ChevronRight,
                    habilitado = elegida != null
                )
            }
            if (evaluacion.indice > 0) {
                BotonTexto("Pregunta anterior", alPulsar = viewModel::preguntaAnterior)
            }
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Salir de la evaluación?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("Se perderán las respuestas que llevas. Podrás empezarla otra vez desde el curso.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSalida = false
                    salir(viewModel, alSalir)
                }) {
                    Text("Salir", style = MaterialTheme.typography.titleMedium, color = EcoColores.Rojo)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) {
                    Text("Seguir contestando", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

private fun salir(viewModel: CursosViewModel, alSalir: () -> Unit) {
    viewModel.abandonarEvaluacion()
    alSalir()
}

// Opción de respuesta: tarjeta con letra; la elegida se pinta de verde
@Composable
private fun OpcionRespuesta(letra: String, opcion: Opcion, elegida: Boolean, alElegir: () -> Unit) {
    // Al elegir una respuesta el color cambia suave en lugar de saltar
    val fondo by animateColorAsState(if (elegida) EcoColores.VerdeClaro else EcoColores.Superficie, tween(Duracion.MEDIA), label = "fondoOpcion")
    val borde by animateColorAsState(if (elegida) EcoColores.Verde else EcoColores.Borde, tween(Duracion.MEDIA), label = "bordeOpcion")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FormaOpcion)
            .background(fondo)
            .border(if (elegida) 2.dp else 1.dp, borde, FormaOpcion)
            .pulsable(alPulsar = alElegir)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(50))
                .background(if (elegida) EcoColores.Verde else EcoColores.GrisClaro),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(letra, style = MaterialTheme.typography.titleSmall, color = if (elegida) EcoColores.Superficie else EcoColores.GrisOscuro)
        }
        Spacer(Modifier.width(14.dp))
        Text(opcion.texto, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto, modifier = Modifier.weight(1f))
        if (elegida) {
            Spacer(Modifier.width(8.dp))
            Icon(EcoIconos.CircleCheck, contentDescription = "Elegida", tint = EcoColores.Verde, modifier = Modifier.size(24.dp))
        }
    }
}

// ---------------------------------------------------------------- Resultado de una evaluación

@Composable
fun ResultadoEvaluacionScreen(
    viewModel: CursosViewModel,
    cursoId: Int,
    momento: MomentoEvaluacion,
    alEmpezarLecciones: () -> Unit,
    alVolverAlCurso: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val curso = estado.curso(cursoId)
    val resultado = viewModel.resultadoDe(cursoId, momento)
    if (curso == null || resultado == null) {
        Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            EncabezadoPantalla(titulo = "Resultado", alVolver = alVolverAlCurso)
            CargandoPantalla("Cargando el resultado...")
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoColores.Fondo)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = margenLateral(), vertical = 32.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        if (momento == MomentoEvaluacion.INICIAL) {
            CabeceraResultado(
                icono = EcoIconos.ClipboardCheck,
                titulo = "¡Evaluación inicial lista!",
                texto = "Acertaste ${resultado.aciertos} de ${resultado.total} preguntas. " +
                    "Ya sabemos de dónde partes; al final verás cuánto aprendiste."
            )
            Tarjeta(fondo = EcoColores.VerdeClaro, borde = EcoColores.VerdeBorde) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tu punto de partida", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto, modifier = Modifier.weight(1f))
                    Text("${resultado.calificacion} %", style = MaterialTheme.typography.headlineMedium, color = EcoColores.Verde)
                }
                Spacer(Modifier.height(10.dp))
                BarraProgreso(resultado.calificacion / 100f)
            }
            Aviso(
                TipoAviso.INFO,
                null,
                "Las respuestas correctas las verás al terminar la evaluación final, para no adelantarte el contenido.",
                icono = EcoIconos.Lock
            )
            BotonPrincipal("Empezar lecciones", alPulsar = alEmpezarLecciones, icono = EcoIconos.BookOpen)
            BotonTexto("Volver al curso", alPulsar = alVolverAlCurso)
        } else {
            val mejoro = resultado.calificacionInicial != null && resultado.calificacion > resultado.calificacionInicial
            CabeceraResultado(
                icono = EcoIconos.BadgeCheck,
                titulo = "¡Curso terminado!",
                texto = "Acertaste ${resultado.aciertos} de ${resultado.total} preguntas" +
                    if (mejoro) ". ¡Aprendiste mucho!" else "."
            )
            ComparacionCalificaciones(resultado.calificacionInicial, resultado.calificacion)
            BotonPrincipal("Volver al curso", alPulsar = alVolverAlCurso, icono = EcoIconos.ArrowLeft)

            TituloSeccion("Revisa tus respuestas")
            curso.evaluacionFinal.forEachIndexed { i, pregunta ->
                RevisionPregunta(i + 1, pregunta, resultado.respuestas[pregunta.id])
            }
        }
    }
}

@Composable
private fun RevisionPregunta(numero: Int, pregunta: Pregunta, elegidaId: Int?) {
    val correcta = pregunta.opcionCorrecta
    val elegida = pregunta.opciones.firstOrNull { it.id == elegidaId }
    val acerto = elegida != null && elegida.id == correcta?.id
    Tarjeta(relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pregunta $numero", style = MaterialTheme.typography.labelLarge, color = EcoColores.TextoSuave, modifier = Modifier.weight(1f))
            if (acerto) {
                Etiqueta("Correcta", EcoColores.VerdeClaro, EcoColores.Verde)
            } else {
                Etiqueta("Incorrecta", EcoColores.RojoClaro, EcoColores.Rojo)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(pregunta.enunciado, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
        Spacer(Modifier.height(10.dp))
        FilaRespuesta(
            if (acerto) EcoIconos.CircleCheck else EcoIconos.CircleX,
            if (acerto) EcoColores.Verde else EcoColores.Rojo,
            "Tu respuesta: ${elegida?.texto ?: "sin contestar"}"
        )
        if (!acerto && correcta != null) {
            Spacer(Modifier.height(6.dp))
            FilaRespuesta(EcoIconos.CircleCheck, EcoColores.Verde, "Respuesta correcta: ${correcta.texto}")
        }
        Spacer(Modifier.height(10.dp))
        Text(pregunta.explicacion, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
    }
}

@Composable
private fun FilaRespuesta(icono: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, texto: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
    }
}

// ---------------------------------------------------------------- Lección

@Composable
fun LeccionScreen(
    viewModel: CursosViewModel,
    cursoId: Int,
    leccionId: Int,
    alVolver: () -> Unit,
    alIrALeccion: (Int) -> Unit,
    alIrAEvaluacionFinal: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val curso = estado.curso(cursoId)
    val leccion = curso?.leccion(leccionId)
    if (curso == null || leccion == null) {
        Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            EncabezadoPantalla(titulo = "Lección", alVolver = alVolver)
            CargandoPantalla("Cargando la lección...")
        }
        return
    }
    val indice = curso.lecciones.indexOf(leccion)
    val anterior = curso.lecciones.getOrNull(indice - 1)
    val siguiente = curso.lecciones.getOrNull(indice + 1)
    val scroll = rememberScrollState()
    // Al pasar de una lección a otra se regresa al principio del texto
    LaunchedEffect(leccionId) { scroll.scrollTo(0) }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Lección ${leccion.orden} de ${curso.lecciones.size}",
            subtitulo = curso.titulo,
            alVolver = alVolver
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .navigationBarsPadding()
                .padding(horizontal = margenLateral(), vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BarraProgreso((indice + 1).toFloat() / curso.lecciones.size, alto = 8.dp)
            Column {
                Text(leccion.titulo, style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${leccion.resumen} · ${leccion.duracionMinutos} min de lectura",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EcoColores.TextoSuave
                )
            }

            leccion.bloques.forEach { bloque -> Bloque(bloque) }

            Spacer(Modifier.height(4.dp))
            if (siguiente != null) {
                BotonPrincipal(
                    "Terminé, siguiente lección",
                    alPulsar = {
                        viewModel.completarLeccion(cursoId, leccion.id)
                        alIrALeccion(siguiente.id)
                    },
                    icono = EcoIconos.ChevronRight
                )
            } else {
                val faltan = curso.lecciones.count { it.id != leccion.id && it.id !in (estado.progreso[cursoId]?.leccionesCompletadas ?: emptySet()) }
                if (faltan > 0) {
                    Aviso(
                        TipoAviso.ADVERTENCIA,
                        null,
                        if (faltan == 1) "Te falta 1 lección antes de la evaluación final." else "Te faltan $faltan lecciones antes de la evaluación final.",
                        icono = EcoIconos.TriangleAlert
                    )
                }
                BotonPrincipal(
                    if (faltan > 0) "Terminé, ir a la lección pendiente" else "Terminé, ir a la evaluación final",
                    alPulsar = {
                        viewModel.completarLeccion(cursoId, leccion.id)
                        alIrAEvaluacionFinal()
                    },
                    icono = EcoIconos.ClipboardCheck
                )
            }
            if (anterior != null) {
                BotonSecundario("Lección anterior", alPulsar = { alIrALeccion(anterior.id) }, icono = EcoIconos.ArrowLeft)
            }
            BotonTexto("Volver al curso", alPulsar = alVolver)
        }
    }
}

// Cada tipo de bloque se pinta distinto: párrafo, dato clave (verde), ejemplo (azul) o lista
@Composable
private fun Bloque(bloque: BloqueLeccion) {
    when (bloque.tipo) {
        TipoBloque.PARRAFO -> Text(bloque.texto, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
        TipoBloque.DATO -> Aviso(TipoAviso.EXITO, bloque.titulo ?: "Dato clave", bloque.texto, icono = EcoIconos.Lightbulb)
        TipoBloque.EJEMPLO -> Aviso(TipoAviso.INFO, bloque.titulo ?: "Ejemplo", bloque.texto, icono = EcoIconos.Sparkles)
        TipoBloque.LISTA -> Tarjeta(relleno = 16.dp) {
            bloque.titulo?.let {
                Text(it, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(10.dp))
            }
            bloque.texto.lines().filter { it.isNotBlank() }.forEachIndexed { i, renglon ->
                if (i > 0) Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    Icon(EcoIconos.Check, contentDescription = null, tint = EcoColores.Verde, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(renglon, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
                }
            }
        }
    }
}
