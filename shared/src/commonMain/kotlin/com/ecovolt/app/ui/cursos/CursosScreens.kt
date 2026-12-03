package com.ecovolt.app.ui.cursos

import com.ecovolt.app.data.repository.LecturaInmersivaRepository
import com.ecovolt.app.model.fragmentosDe
import com.ecovolt.app.service.LectorVoz
import com.ecovolt.app.ui.inmersiva.LecturaInmersiva
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.BloqueLeccion
import com.ecovolt.app.model.CursoAlumno
import com.ecovolt.app.model.EstadoLeccion
import com.ecovolt.app.model.LeccionResumen
import com.ecovolt.app.model.LeccionTerminada
import com.ecovolt.app.model.MomentoEvaluacion
import com.ecovolt.app.model.OpcionCuestionario
import com.ecovolt.app.model.PasoCurso
import com.ecovolt.app.model.PreguntaCuestionario
import com.ecovolt.app.service.aImagen
import com.ecovolt.app.ui.components.pulsable
import com.ecovolt.app.ui.components.aparecer
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BarraProgreso
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CabeceraResultado
import com.ecovolt.app.ui.components.CargandoPantalla
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.theme.EcoColores
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// Recurso pedagógico para niños de 6 a 12 años (guía 7.10): botones grandes, poco texto e íconos.
// Curso: evaluación inicial → lecciones en orden → evaluación final (mismas preguntas).

fun porcentaje(calificacion: Double?): String = calificacion?.let { "${it.roundToInt()} %" } ?: "—"

// Qué le toca en el curso, en pocas palabras (lista de cursos e inicio)
fun textoPaso(curso: CursoAlumno): String = when (curso.paso) {
    PasoCurso.INICIAL -> "Empieza con la evaluación inicial"
    PasoCurso.LECCIONES -> curso.siguienteLeccion?.let { "Lección ${it.numero} de ${curso.totalLecciones}" } ?: "Lecciones"
    PasoCurso.FINAL -> "Te falta la evaluación final"
    else -> "Terminado · ganaste ${curso.puntos} puntos"
}

// "la lección" o "las 3 lecciones"
fun lasLecciones(n: Int): String = if (n == 1) "la lección" else "las $n lecciones"

// Por qué una lección todavía no se abre
fun motivoBloqueo(curso: CursoAlumno): String =
    if (curso.paso == PasoCurso.INICIAL) "Primero contesta la evaluación inicial; así sabremos de dónde partes."
    else curso.siguienteLeccion?.let { "Primero termina la lección ${it.numero}: ${it.titulo}." } ?: "Termina la lección anterior."

@Composable
private fun IndicadorCarga(cargando: Boolean, alRecargar: () -> Unit) {
    if (cargando) {
        CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
    } else {
        BotonCircular(EcoIconos.RefreshCw, "Actualizar", alRecargar)
    }
}

// ================================================================ Lista de cursos

@Composable
fun CursosScreen(viewModel: MisCursosViewModel, alAbrirCurso: (Int) -> Unit, alUnirse: () -> Unit) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val datos = estado.datos

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Mis cursos",
            subtitulo = datos?.let { "Grupo ${it.grupo.nombre} · ${it.puntos} puntos" } ?: "Aprende a cuidar la energía",
            accion = { IndicadorCarga(estado.cargando, viewModel::cargar) }
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (estado.sinGrupo) {
                item {
                    Aviso(TipoAviso.ADVERTENCIA, "Aún no tienes grupo", estado.mensaje ?: "Únete a un grupo con el código de tu docente.")
                }
                item { BotonPrincipal("Unirme a un grupo", alPulsar = alUnirse, icono = EcoIconos.UserPlus) }
            } else {
                estado.mensaje?.let { item { Aviso(TipoAviso.INFO, null, it) } }
            }
            if (datos != null && datos.cursos.isEmpty()) {
                item { Aviso(TipoAviso.INFO, "Sin cursos por ahora", "Cuando tu docente publique un curso para tu grupo, aparecerá aquí.") }
            }
            itemsIndexed(datos?.cursos.orEmpty(), key = { _, it -> it.id }) { indice, curso ->
                TarjetaCurso(curso, alPulsar = { alAbrirCurso(curso.id) }, modifier = Modifier.aparecer(indice))
            }
        }
    }
}

@Composable
private fun TarjetaCurso(curso: CursoAlumno, alPulsar: () -> Unit, modifier: Modifier = Modifier) {
    Tarjeta(modifier = modifier.clip(RoundedCornerShape(24.dp)).pulsable(alPulsar = alPulsar), relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCaja(
                if (curso.terminado) EcoIconos.BadgeCheck else EcoIconos.BookOpen,
                EcoColores.VerdeClaro, EcoColores.Verde, tamano = 52.dp, tamanoIcono = 26.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(curso.titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Text(textoPaso(curso), style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
            }
            Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.TextoSuave)
        }
        if (curso.descripcion.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(curso.descripcion, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BarraProgreso(curso.avance / 100f, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            Text("${curso.avance} %", style = MaterialTheme.typography.titleSmall, color = EcoColores.Verde)
        }
    }
}

// ================================================================ Detalle del curso: sus pasos

private enum class EstadoPaso { HECHO, ACTUAL, BLOQUEADO }

@Composable
fun CursoDetalleScreen(
    viewModel: MisCursosViewModel,
    cursoId: Int,
    alVolver: () -> Unit,
    alEvaluacion: () -> Unit,
    alAbrirLeccion: (Int) -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val curso = estado.datos?.cursos?.firstOrNull { it.id == cursoId }
    var aviso by remember { mutableStateOf<String?>(null) }
    val lista = rememberLazyListState()
    val alcance = rememberCoroutineScope()
    // Explica por qué algo está bloqueado y sube para que se vea
    val explicar: (String) -> Unit = { texto -> aviso = texto; alcance.launch { lista.animateScrollToItem(0) } }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = curso?.titulo ?: "Curso", subtitulo = "Curso", alVolver = alVolver)
        if (curso == null) {
            if (estado.cargando) CargandoPantalla() else Column(Modifier.padding(20.dp)) {
                Aviso(TipoAviso.ERROR, "No encontramos el curso", estado.mensaje ?: "Puede que ya no esté publicado para tu grupo.")
            }
            return
        }
        LazyColumn(
            state = lista,
            modifier = Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            aviso?.let { item { Aviso(TipoAviso.ADVERTENCIA, "Todavía no", it, icono = EcoIconos.Lock) } }
            estado.mensaje?.let { item { Aviso(TipoAviso.INFO, null, it) } }
            item { Box(Modifier.aparecer(0)) { CabeceraCurso(curso) } }
            // Si dejó la evaluación a medias en este teléfono, el botón dice "Continuar"
            val aMedias = when (curso.paso) {
                PasoCurso.INICIAL -> viewModel.evaluacionAMedias(curso.id, MomentoEvaluacion.INICIAL)
                PasoCurso.FINAL -> viewModel.evaluacionAMedias(curso.id, MomentoEvaluacion.FINAL)
                else -> false
            }
            item { Box(Modifier.aparecer(1)) { AccionPrincipal(curso, aMedias, alEvaluacion, alAbrirLeccion) } }
            item { TituloSeccion("Pasos del curso") }
            item { Box(Modifier.aparecer(2)) { PasosCurso(curso, alEvaluacion, alAbrirLeccion, explicar) } }
            if (curso.lecciones.isNotEmpty()) {
                item { TituloSeccion("Lecciones") }
                items(curso.lecciones.sortedBy { it.numero }, key = { it.id }) { leccion ->
                    FilaLeccion(leccion, alPulsar = {
                        if (leccion.estado == EstadoLeccion.BLOQUEADA) explicar(motivoBloqueo(curso)) else alAbrirLeccion(leccion.id)
                    })
                }
            }
        }
    }
}

@Composable
private fun CabeceraCurso(curso: CursoAlumno) {
    Tarjeta(fondo = EcoColores.VerdeClaro, borde = EcoColores.VerdeBorde, relleno = 16.dp) {
        if (curso.descripcion.isNotBlank()) {
            Text(curso.descripcion, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
            Spacer(Modifier.height(12.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tu avance", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto, modifier = Modifier.weight(1f))
            Text("${curso.avance} %", style = MaterialTheme.typography.headlineSmall, color = EcoColores.Verde)
        }
        Spacer(Modifier.height(8.dp))
        BarraProgreso(curso.avance / 100f)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(EcoIconos.Sparkles, contentDescription = null, tint = EcoColores.Ambar, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (curso.terminado) "Ganaste ${curso.puntos} puntos con este curso." else "Al terminarlo ganas ${curso.puntos} puntos.",
                style = MaterialTheme.typography.bodyMedium, color = EcoColores.Texto
            )
        }
    }
}

@Composable
private fun AccionPrincipal(curso: CursoAlumno, aMedias: Boolean, alEvaluacion: () -> Unit, alAbrirLeccion: (Int) -> Unit) {
    when (curso.paso) {
        PasoCurso.INICIAL -> BotonPrincipal(
            if (aMedias) "Continuar evaluación inicial" else "Empezar evaluación inicial",
            alPulsar = alEvaluacion, icono = EcoIconos.ClipboardList
        )
        PasoCurso.LECCIONES -> curso.siguienteLeccion?.let { s ->
            BotonPrincipal(
                if (curso.leccionesTerminadas == 0) "Empezar lección ${s.numero}" else "Continuar: lección ${s.numero}",
                alPulsar = { alAbrirLeccion(s.id) }, icono = EcoIconos.BookOpen
            )
        }
        PasoCurso.FINAL -> BotonPrincipal(
            if (aMedias) "Continuar evaluación final" else "Hacer la evaluación final",
            alPulsar = alEvaluacion, icono = EcoIconos.BadgeCheck
        )
        else -> Aviso(
            TipoAviso.EXITO, "¡Curso terminado!",
            "Al iniciar ${porcentaje(curso.evaluacionInicial?.calificacion)} → al terminar ${porcentaje(curso.evaluacionFinal?.calificacion)}.",
            icono = EcoIconos.BadgeCheck
        )
    }
}

// Los tres pasos, como en la guía: hecho (palomita), el que sigue (número) o bloqueado (candado)
@Composable
private fun PasosCurso(curso: CursoAlumno, alEvaluacion: () -> Unit, alAbrirLeccion: (Int) -> Unit, explicar: (String) -> Unit) {
    val paso = curso.paso
    val inicial = if (curso.evaluacionInicial != null) EstadoPaso.HECHO else EstadoPaso.ACTUAL
    val lecciones = when (paso) {
        PasoCurso.INICIAL -> EstadoPaso.BLOQUEADO
        PasoCurso.LECCIONES -> EstadoPaso.ACTUAL
        else -> EstadoPaso.HECHO
    }
    val final = when (paso) {
        PasoCurso.TERMINADO -> EstadoPaso.HECHO
        PasoCurso.FINAL -> EstadoPaso.ACTUAL
        else -> EstadoPaso.BLOQUEADO
    }
    Tarjeta(relleno = 14.dp) {
        FilaPaso(1, "Evaluación inicial", inicial,
            if (inicial == EstadoPaso.HECHO) "Obtuviste ${porcentaje(curso.evaluacionInicial?.calificacion)}" else "Contesta lo que sepas: es tu punto de partida",
            alPulsar = { if (inicial == EstadoPaso.ACTUAL) alEvaluacion() })
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = EcoColores.Borde)
        FilaPaso(2, "Lecciones", lecciones,
            when (lecciones) {
                EstadoPaso.BLOQUEADO -> "Se abren al contestar la evaluación inicial"
                else -> "${curso.leccionesTerminadas} de ${curso.totalLecciones} terminadas"
            },
            alPulsar = {
                when (lecciones) {
                    EstadoPaso.BLOQUEADO -> explicar("Las lecciones se abren al contestar la evaluación inicial.")
                    EstadoPaso.ACTUAL -> curso.siguienteLeccion?.let { alAbrirLeccion(it.id) }
                    EstadoPaso.HECHO -> Unit
                }
            })
        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = EcoColores.Borde)
        FilaPaso(3, "Evaluación final", final,
            when (final) {
                EstadoPaso.HECHO -> "Obtuviste ${porcentaje(curso.evaluacionFinal?.calificacion)}"
                EstadoPaso.ACTUAL -> "Las mismas preguntas: verás cuánto aprendiste"
                EstadoPaso.BLOQUEADO -> "Se abre al terminar ${lasLecciones(curso.totalLecciones)}"
            },
            alPulsar = {
                when (final) {
                    EstadoPaso.ACTUAL -> alEvaluacion()
                    EstadoPaso.BLOQUEADO -> explicar(
                        if (paso == PasoCurso.INICIAL) "Primero contesta la evaluación inicial y lee las lecciones."
                        else "La evaluación final se abre al terminar ${lasLecciones(curso.totalLecciones)}. Vas en la lección ${curso.siguienteLeccion?.numero ?: curso.leccionesTerminadas} de ${curso.totalLecciones}."
                    )
                    EstadoPaso.HECHO -> Unit
                }
            })
    }
}

@Composable
private fun CirculoEstado(estado: EstadoPaso, numero: Int, tamano: Int = 44) {
    val (fondo, tinta) = when (estado) {
        EstadoPaso.HECHO -> EcoColores.Verde to EcoColores.SobreColor
        EstadoPaso.ACTUAL -> EcoColores.VerdeClaro to EcoColores.Verde
        EstadoPaso.BLOQUEADO -> EcoColores.GrisClaro to EcoColores.GrisOscuro
    }
    Box(Modifier.size(tamano.dp).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
        when (estado) {
            EstadoPaso.HECHO -> Icon(EcoIconos.Check, contentDescription = "Hecho", tint = tinta)
            EstadoPaso.BLOQUEADO -> Icon(EcoIconos.Lock, contentDescription = "Bloqueado", tint = tinta, modifier = Modifier.size(20.dp))
            EstadoPaso.ACTUAL -> Text(numero.toString(), style = MaterialTheme.typography.titleMedium, color = tinta)
        }
    }
}

@Composable
private fun FilaPaso(numero: Int, titulo: String, estado: EstadoPaso, detalle: String, alPulsar: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).pulsable(alPulsar = alPulsar).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CirculoEstado(estado, numero)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
            Text(detalle, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
        }
        if (estado == EstadoPaso.ACTUAL) Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.Verde)
    }
}

@Composable
private fun FilaLeccion(leccion: LeccionResumen, alPulsar: () -> Unit) {
    val estado = when (leccion.estado) {
        EstadoLeccion.TERMINADA -> EstadoPaso.HECHO
        EstadoLeccion.DISPONIBLE -> EstadoPaso.ACTUAL
        else -> EstadoPaso.BLOQUEADO
    }
    Tarjeta(modifier = Modifier.clip(RoundedCornerShape(24.dp)).pulsable(alPulsar = alPulsar), relleno = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CirculoEstado(estado, leccion.numero)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(leccion.titulo, style = MaterialTheme.typography.titleMedium,
                    color = if (estado == EstadoPaso.BLOQUEADO) EcoColores.TextoSuave else EcoColores.Texto)
                Text(
                    listOfNotNull(leccion.resumen?.takeIf { it.isNotBlank() }, "${leccion.minutos} min de lectura").joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            when (estado) {
                EstadoPaso.HECHO -> Etiqueta("Leída", EcoColores.VerdeClaro, EcoColores.Verde)
                EstadoPaso.ACTUAL -> Etiqueta("Sigue", EcoColores.AmarilloClaro, EcoColores.Ambar)
                EstadoPaso.BLOQUEADO -> Unit
            }
        }
    }
}

// ================================================================ Evaluación (una pregunta a la vez)

@Composable
fun EvaluacionScreen(viewModel: EvaluacionViewModel, alSalir: () -> Unit, alTerminar: () -> Unit) {
    val estado by viewModel.estado.collectAsState()
    val evaluacion = estado.evaluacion
    val preguntas = evaluacion?.preguntas.orEmpty().sortedBy { it.orden }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = evaluacion?.let { MomentoEvaluacion.titulo(it.momento) } ?: "Evaluación",
            subtitulo = evaluacion?.curso?.titulo, alVolver = alSalir
        )
        if (evaluacion == null || preguntas.isEmpty()) {
            if (estado.cargando || estado.mensaje == null) CargandoPantalla("Preparando las preguntas...") else Column(Modifier.padding(20.dp)) {
                Aviso(TipoAviso.ADVERTENCIA, "Todavía no", estado.mensaje ?: "", icono = EcoIconos.Lock)
                Spacer(Modifier.height(12.dp))
                BotonSecundario("Volver al curso", alPulsar = alSalir, icono = EcoIconos.ArrowLeft)
            }
            return
        }
        val indice = estado.indice.coerceIn(0, preguntas.lastIndex)
        val pregunta = preguntas[indice]
        val elegida = estado.respuestas[pregunta.id]
        val contestadas = preguntas.count { it.id in estado.respuestas }
        val esUltima = indice == preguntas.lastIndex

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column {
                Row {
                    Text("Pregunta ${indice + 1} de ${preguntas.size}", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto, modifier = Modifier.weight(1f))
                    Text("$contestadas contestadas", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                }
                Spacer(Modifier.height(10.dp))
                BarraProgreso((indice + 1).toFloat() / preguntas.size)
            }
            if (estado.retomado) {
                Aviso(TipoAviso.INFO, "Seguimos donde te quedaste", "Tus respuestas anteriores se guardaron en el teléfono.", icono = EcoIconos.History)
            } else if (indice == 0) {
                Aviso(
                    TipoAviso.INFO, null,
                    if (evaluacion.momento == MomentoEvaluacion.INICIAL) "Contesta lo que sepas; no pasa nada si alguna no la sabes. Al final del curso contestarás las mismas preguntas."
                    else "Son las mismas preguntas del inicio. Al terminar verás cuánto aprendiste y ganarás ${evaluacion.puntos} puntos.",
                    icono = EcoIconos.Lightbulb
                )
            }
            Text(pregunta.enunciado, style = MaterialTheme.typography.headlineSmall, color = EcoColores.Texto)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                pregunta.opciones.forEachIndexed { i, opcion ->
                    OpcionRespuesta(('A' + i).toString(), opcion, elegida == opcion.id) { viewModel.elegir(pregunta.id, opcion.id) }
                }
            }
            estado.errorEnvio?.let { Aviso(TipoAviso.ADVERTENCIA, null, it) }
            if (esUltima) {
                BotonPrincipal(
                    if (estado.enviando) "Enviando..." else "Enviar respuestas",
                    alPulsar = { viewModel.enviar(alTerminar) },
                    icono = EcoIconos.Send,
                    habilitado = contestadas == preguntas.size,
                    cargando = estado.enviando
                )
                if (contestadas < preguntas.size) {
                    val faltan = preguntas.size - contestadas
                    Text(
                        if (faltan == 1) "Te falta 1 pregunta." else "Te faltan $faltan preguntas.",
                        style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                    )
                }
            } else {
                BotonPrincipal("Siguiente", alPulsar = viewModel::siguiente, icono = EcoIconos.ChevronRight, habilitado = elegida != null)
            }
            if (indice > 0) BotonTexto("Pregunta anterior", alPulsar = viewModel::anterior)
            Text(
                "Tus respuestas se guardan en el teléfono: si sales, puedes seguir después.",
                style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave
            )
        }
    }
}

private val FormaOpcion = RoundedCornerShape(20.dp)

// Opción de respuesta: tarjeta grande con letra; la elegida se pinta de verde.
// En la pregunta rápida, una vez elegida se muestra si era la correcta.
@Composable
private fun OpcionRespuesta(
    letra: String,
    opcion: OpcionCuestionario,
    elegida: Boolean,
    revisada: Boolean = false,
    alElegir: () -> Unit
) {
    val (fondo, borde) = when {
        revisada && opcion.correcta -> EcoColores.VerdeClaro to EcoColores.Verde
        revisada && elegida -> EcoColores.RojoClaro to EcoColores.Rojo
        elegida -> EcoColores.VerdeClaro to EcoColores.Verde
        else -> EcoColores.Superficie to EcoColores.Borde
    }
    val marcada = elegida || (revisada && opcion.correcta)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FormaOpcion)
            .background(fondo)
            .border(if (marcada) 2.dp else 1.dp, borde, FormaOpcion)
            .pulsable(habilitado = !revisada, alPulsar = alElegir)
            .semantics { contentDescription = "Opción $letra: ${opcion.texto}" + if (elegida) ", elegida" else "" }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(if (marcada) borde else EcoColores.GrisClaro),
            contentAlignment = Alignment.Center
        ) {
            Text(letra, style = MaterialTheme.typography.titleSmall, color = if (marcada) EcoColores.Superficie else EcoColores.GrisOscuro)
        }
        Spacer(Modifier.width(14.dp))
        Text(opcion.texto, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto, modifier = Modifier.weight(1f))
        if (marcada) {
            Spacer(Modifier.width(8.dp))
            Icon(
                if (revisada && !opcion.correcta) EcoIconos.CircleX else EcoIconos.CircleCheck,
                contentDescription = null, tint = borde, modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ================================================================ Resultado de la evaluación

@Composable
fun ResultadoEvaluacionScreen(viewModel: EvaluacionViewModel, alEmpezarLecciones: () -> Unit, alVolverAlCurso: () -> Unit) {
    val estado by viewModel.estado.collectAsState()
    val resultado = estado.resultado
    if (resultado == null) {
        LaunchedEffect(Unit) { alVolverAlCurso() }
        return
    }
    val final = resultado.momento == MomentoEvaluacion.FINAL

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoColores.Fondo)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        if (!final) {
            CabeceraResultado(
                icono = EcoIconos.ClipboardCheck,
                titulo = "¡Evaluación inicial lista!",
                texto = "Acertaste ${resultado.correctas} de ${resultado.total} preguntas. Ya sabemos de dónde partes; al final verás cuánto aprendiste."
            )
            Tarjeta(modifier = Modifier.aparecer(0), fondo = EcoColores.VerdeClaro, borde = EcoColores.VerdeBorde) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tu punto de partida", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto, modifier = Modifier.weight(1f))
                    Text(porcentaje(resultado.calificacion), style = MaterialTheme.typography.headlineMedium, color = EcoColores.Verde)
                }
                Spacer(Modifier.height(10.dp))
                BarraProgreso((resultado.calificacion / 100.0).toFloat())
            }
            Aviso(TipoAviso.INFO, null, "Las respuestas correctas las verás al terminar la evaluación final, para no adelantarte el contenido.", icono = EcoIconos.Lock)
            BotonPrincipal("Empezar lecciones", alPulsar = alEmpezarLecciones, icono = EcoIconos.BookOpen)
            BotonTexto("Volver al curso", alPulsar = alVolverAlCurso)
            return@Column
        }

        CabeceraResultado(
            icono = EcoIconos.BadgeCheck,
            titulo = "¡Curso terminado!",
            texto = "Acertaste ${resultado.correctas} de ${resultado.total} preguntas."
        )
        Tarjeta {
            Text("Lo que aprendiste", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Al iniciar", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                    Text(porcentaje(resultado.calificacionInicial), style = MaterialTheme.typography.headlineMedium, color = EcoColores.GrisOscuro)
                }
                Icon(EcoIconos.ChevronRight, contentDescription = "pasó a", tint = EcoColores.TextoSuave)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Al terminar", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                    Text(porcentaje(resultado.calificacion), style = MaterialTheme.typography.headlineMedium, color = EcoColores.Verde)
                }
            }
            resultado.mejora?.let { mejora ->
                Spacer(Modifier.height(12.dp))
                val puntosMejora = abs(mejora).roundToInt()
                val (texto, fondo, tinta) = when {
                    puntosMejora == 0 -> Triple("Mismo resultado que al iniciar", EcoColores.AzulClaro, EcoColores.Azul)
                    mejora > 0 -> Triple("Mejoraste $puntosMejora puntos", EcoColores.VerdeClaro, EcoColores.Verde)
                    else -> Triple("Bajaste $puntosMejora puntos; repasa las lecciones", EcoColores.AmarilloClaro, EcoColores.Ambar)
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Etiqueta(texto, fondo, tinta) }
            }
        }
        // Puntos ganados con el curso
        Tarjeta(fondo = EcoColores.AmarilloClaro, borde = EcoColores.AmarilloBorde) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoEnCaja(EcoIconos.Sparkles, EcoColores.Superficie, EcoColores.Ambar, tamano = 48.dp, tamanoIcono = 24.dp, radio = 24.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (resultado.puntosGanados > 0) "¡Ganaste ${resultado.puntosGanados} puntos!" else "Ya tenías los puntos de este curso",
                        style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto
                    )
                    Text("Ahora tienes ${resultado.puntosTotales} puntos.", style = MaterialTheme.typography.bodyMedium, color = EcoColores.Texto)
                }
            }
        }
        BotonPrincipal("Volver al curso", alPulsar = alVolverAlCurso, icono = EcoIconos.ArrowLeft)

        TituloSeccion("Revisa tus respuestas")
        val preguntas = estado.evaluacion?.preguntas.orEmpty().sortedBy { it.orden }
        preguntas.forEachIndexed { i, pregunta ->
            val d = resultado.detalle.firstOrNull { it.preguntaId == pregunta.id }
            val elegida = pregunta.opciones.firstOrNull { it.id == d?.opcionElegida }
            val correcta = pregunta.opciones.firstOrNull { it.id == d?.opcionCorrecta }
            val acerto = d?.acerto == true
            Tarjeta(relleno = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pregunta ${i + 1}", style = MaterialTheme.typography.labelLarge, color = EcoColores.TextoSuave, modifier = Modifier.weight(1f))
                    if (acerto) Etiqueta("Correcta", EcoColores.VerdeClaro, EcoColores.Verde) else Etiqueta("Incorrecta", EcoColores.RojoClaro, EcoColores.Rojo)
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
            }
        }
    }
}

@Composable
private fun FilaRespuesta(icono: ImageVector, color: Color, texto: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
    }
}

// ================================================================ Lección

@Composable
fun LeccionScreen(
    viewModel: LeccionViewModel,
    alVolver: () -> Unit,
    alTerminar: (LeccionTerminada) -> Unit,
    voz: LectorVoz? = null,
    lecturaInmersiva: LecturaInmersivaRepository? = null
) {
    val estado by viewModel.estado.collectAsState()
    val leccion = estado.leccion
    var inmersiva by rememberSaveable { mutableStateOf(false) }
    if (inmersiva && leccion != null && lecturaInmersiva != null) {
        LecturaInmersiva(
            fragmentos = remember(leccion) { fragmentosDe(leccion) },
            imagenes = estado.imagenes,
            voz = voz,
            repositorio = lecturaInmersiva,
            alCerrar = { inmersiva = false }
        )
        return
    }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = leccion?.let { "Lección ${it.numero} de ${it.totalLecciones}" } ?: "Lección",
            subtitulo = leccion?.curso?.titulo,
            alVolver = alVolver
        )
        if (leccion == null) {
            if (estado.cargando || estado.mensaje == null) CargandoPantalla("Abriendo la lección...") else Column(Modifier.padding(20.dp)) {
                if (estado.bloqueada) {
                    Aviso(TipoAviso.ADVERTENCIA, "Todavía no", estado.mensaje ?: "", icono = EcoIconos.Lock)
                } else {
                    Aviso(TipoAviso.ERROR, "No se abrió la lección", estado.mensaje ?: "")
                    Spacer(Modifier.height(12.dp))
                    BotonSecundario("Intentar de nuevo", alPulsar = viewModel::cargar, icono = EcoIconos.RefreshCw)
                }
                Spacer(Modifier.height(12.dp))
                BotonTexto("Volver al curso", alPulsar = alVolver)
            }
            return
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BarraProgreso(leccion.numero.toFloat() / leccion.totalLecciones.coerceAtLeast(1), alto = 8.dp)
            Column {
                Text(leccion.titulo, style = MaterialTheme.typography.headlineMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(4.dp))
                Text(
                    listOfNotNull(leccion.resumen?.takeIf { it.isNotBlank() }, "${leccion.minutos} min de lectura").joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                )
            }
            if (lecturaInmersiva != null) {
                BotonSecundario(
                    if (voz != null) "Escuchar y leer cómodo" else "Leer cómodo",
                    alPulsar = { inmersiva = true },
                    icono = EcoIconos.Volumen
                )
            }
            estado.mensaje?.let { Aviso(TipoAviso.INFO, null, it) }
            leccion.bloques.forEach { BloqueVista(it, estado.imagenes) }
            leccion.repaso?.let { PreguntaRapida(it, estado.repasoElegida, viewModel::elegirRepaso) }
            estado.errorTerminar?.let { Aviso(TipoAviso.ADVERTENCIA, null, it) }
            BotonPrincipal(
                when {
                    estado.terminando -> "Guardando..."
                    leccion.siguiente != null -> if (leccion.terminada) "Siguiente lección" else "Terminé, siguiente lección"
                    else -> if (leccion.terminada) "Ir a la evaluación final" else "Terminé, ir a la evaluación final"
                },
                alPulsar = { viewModel.terminar(alTerminar) },
                icono = EcoIconos.ChevronRight,
                cargando = estado.terminando
            )
            BotonTexto("Volver al curso", alPulsar = alVolver)
        }
    }
}

// Un bloque de la lección: texto, nota de color, lista con palomitas o imagen
@Composable
private fun BloqueVista(bloque: BloqueLeccion, imagenes: Map<String, ByteArray>) {
    when (bloque.tipo) {
        "texto" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            bloque.parrafos.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto) }
        }
        "nota" -> {
            val (tipo, icono) = when (bloque.tono) {
                "consejo" -> TipoAviso.EXITO to EcoIconos.Lightbulb
                "aviso" -> TipoAviso.ADVERTENCIA to EcoIconos.TriangleAlert
                else -> TipoAviso.INFO to EcoIconos.Sparkles
            }
            Aviso(tipo, bloque.titulo.ifBlank { null }, bloque.texto, icono = icono)
        }
        "lista" -> Tarjeta(relleno = 18.dp) {
            if (bloque.titulo.isNotBlank()) {
                Text(bloque.titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(10.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bloque.elementos.forEach { x ->
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(EcoIconos.Check, contentDescription = null, tint = EcoColores.Verde, modifier = Modifier.size(22.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(x, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
                    }
                }
            }
        }
        "imagen" -> Column {
            val bytes = bloque.imagen?.let { imagenes[it] }
            val imagen = remember(bytes) { bytes?.aImagen() }
            if (imagen != null) {
                Image(
                    imagen, contentDescription = bloque.pie.ifBlank { "Imagen de la lección" },
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                )
            } else {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 160.dp).clip(RoundedCornerShape(20.dp)).background(EcoColores.GrisClaro),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(EcoIconos.Image, contentDescription = "Cargando imagen", tint = EcoColores.GrisOscuro, modifier = Modifier.size(36.dp))
                }
            }
            if (bloque.pie.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(bloque.pie, style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave)
            }
        }
    }
}

// Pregunta rápida de repaso: se ve al momento si acertó; no cuenta para la calificación
@Composable
private fun PreguntaRapida(pregunta: PreguntaCuestionario, elegida: Int?, alElegir: (Int) -> Unit) {
    Tarjeta(fondo = EcoColores.MoradoClaro, borde = EcoColores.MoradoClaro, relleno = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(EcoIconos.CircleHelp, contentDescription = null, tint = EcoColores.Morado, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("Pregunta rápida", style = MaterialTheme.typography.titleMedium, color = EcoColores.Morado, modifier = Modifier.weight(1f))
            Text("No cuenta para tu calificación", style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave, textAlign = TextAlign.End)
        }
        Spacer(Modifier.height(10.dp))
        Text(pregunta.enunciado, style = MaterialTheme.typography.titleLarge, color = EcoColores.Texto)
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            pregunta.opciones.forEachIndexed { i, opcion ->
                OpcionRespuesta(('A' + i).toString(), opcion, elegida == opcion.id, revisada = elegida != null) { alElegir(opcion.id) }
            }
        }
        if (elegida != null) {
            Spacer(Modifier.height(12.dp))
            val acerto = pregunta.opciones.firstOrNull { it.id == elegida }?.correcta == true
            Text(
                if (acerto) "¡Correcto! Muy bien." else "Casi. La respuesta es: ${pregunta.opciones.firstOrNull { it.correcta }?.texto ?: ""}",
                style = MaterialTheme.typography.titleMedium, color = if (acerto) EcoColores.Verde else EcoColores.Rojo
            )
        }
    }
}
