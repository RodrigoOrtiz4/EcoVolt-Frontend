package com.ecovolt.app.ui.cursos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecovolt.app.model.Curso
import com.ecovolt.app.model.EtapaCurso
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.MomentoEvaluacion
import com.ecovolt.app.model.NivelCurso
import com.ecovolt.app.model.ProgresoCurso
import com.ecovolt.app.model.avanceDe
import com.ecovolt.app.model.etapaDe
import com.ecovolt.app.ui.adaptativo.columnasDisponibles
import com.ecovolt.app.ui.adaptativo.itemsEnRejilla
import com.ecovolt.app.ui.adaptativo.margenLateral
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BarraProgreso
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CargandoPantalla
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.components.pulsable
import com.ecovolt.app.ui.theme.EcoColores

// ---------------------------------------------------------------- Lista de cursos

// Cursos disponibles con el avance de cada uno.
// Puede abrirse como pestaña (sin botón de volver) o desde Perfil (con `alVolver`).
@Composable
fun CursosScreen(
    viewModel: CursosViewModel,
    alAbrirCurso: (Int) -> Unit,
    alVolver: (() -> Unit)? = null
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val columnas = columnasDisponibles(anchoMinimo = 340.dp)

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Cursos",
            subtitulo = "Aprende a cuidar la energía",
            alVolver = alVolver,
            accion = if (estado.cargando) {
                { CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp)) }
            } else {
                null
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f).then(if (alVolver != null) Modifier.navigationBarsPadding() else Modifier),
            contentPadding = PaddingValues(start = margenLateral(), end = margenLateral(), top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Aviso(
                    TipoAviso.INFO,
                    "¿Cómo funcionan?",
                    "Cada curso empieza con una evaluación para ver cuánto sabes, sigue con lecciones cortas " +
                        "y termina con otra evaluación para ver cuánto aprendiste.",
                    icono = EcoIconos.GraduationCap
                )
            }
            estado.mensaje?.let { mensaje ->
                item {
                    Column {
                        Aviso(TipoAviso.ERROR, null, mensaje)
                        BotonTexto("Intentar de nuevo", alPulsar = viewModel::reintentar, color = EcoColores.Verde)
                    }
                }
            }
            // Una columna en celular; dos o tres en tablet y computadora
            itemsEnRejilla(estado.cursos, columnas, clave = { it.id }) { curso ->
                TarjetaCurso(curso, estado.progreso[curso.id], alPulsar = { alAbrirCurso(curso.id) })
            }
        }
    }
}

@Composable
private fun TarjetaCurso(curso: Curso, progreso: ProgresoCurso?, alPulsar: () -> Unit) {
    val etapa = etapaDe(curso, progreso)
    Tarjeta(modifier = Modifier.clip(RoundedCornerShape(24.dp)).pulsable(alPulsar = alPulsar), relleno = 16.dp) {
        Row(verticalAlignment = Alignment.Top) {
            IconoCurso(curso)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EtiquetaNivel(curso.nivel)
                    EtiquetaEtapa(etapa, curso, progreso)
                }
                Spacer(Modifier.height(8.dp))
                Text(curso.titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(4.dp))
                Text(curso.descripcion, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                Spacer(Modifier.height(8.dp))
                Text(
                    "${curso.lecciones.size} lecciones · ${curso.duracionMinutos} min",
                    style = MaterialTheme.typography.labelMedium,
                    color = EcoColores.TextoSuave
                )
            }
        }
        if (etapa != EtapaCurso.SIN_EMPEZAR) {
            Spacer(Modifier.height(14.dp))
            BarraProgreso(avanceDe(curso, progreso), alto = 10.dp)
        }
    }
}

@Composable
private fun IconoCurso(curso: Curso, tamano: Int = 56) {
    Box(
        modifier = Modifier.size(tamano.dp).clip(RoundedCornerShape(16.dp)).background(EcoColores.VerdeClaro),
        contentAlignment = Alignment.Center
    ) {
        Text(curso.icono, fontSize = (tamano / 2).sp)
    }
}

@Composable
private fun EtiquetaNivel(nivel: NivelCurso) {
    when (nivel) {
        NivelCurso.BASICO -> Etiqueta(nivel.etiqueta, EcoColores.VerdeClaro, EcoColores.Verde)
        NivelCurso.INTERMEDIO -> Etiqueta(nivel.etiqueta, EcoColores.MoradoClaro, EcoColores.Morado)
        NivelCurso.AVANZADO -> Etiqueta(nivel.etiqueta, EcoColores.RojoClaro, EcoColores.Rojo)
    }
}

@Composable
private fun EtiquetaEtapa(etapa: EtapaCurso, curso: Curso, progreso: ProgresoCurso?) {
    when (etapa) {
        EtapaCurso.SIN_EMPEZAR -> Etiqueta("Nuevo", EcoColores.AzulClaro, EcoColores.Azul)
        EtapaCurso.LECCIONES -> {
            val vistas = curso.lecciones.count { progreso?.leccionesCompletadas?.contains(it.id) == true }
            Etiqueta("En curso · $vistas/${curso.lecciones.size}", EcoColores.AmarilloClaro, EcoColores.Ambar)
        }
        EtapaCurso.EVALUACION_FINAL -> Etiqueta("Falta la evaluación final", EcoColores.AmarilloClaro, EcoColores.Ambar)
        EtapaCurso.TERMINADO -> Etiqueta("Terminado · ${progreso?.calificacionFinal ?: 0} %", EcoColores.VerdeClaro, EcoColores.Verde)
    }
}

// ---------------------------------------------------------------- Detalle del curso

// Explica los tres pasos del curso, muestra las lecciones y el botón para seguir donde se quedó
@Composable
fun CursoDetalleScreen(
    viewModel: CursosViewModel,
    cursoId: Int,
    alVolver: () -> Unit,
    alIniciarEvaluacion: (MomentoEvaluacion) -> Unit,
    alAbrirLeccion: (Int) -> Unit,
    alVerResultado: () -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val curso = estado.curso(cursoId)
    if (curso == null) {
        Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            EncabezadoPantalla(titulo = "Curso", alVolver = alVolver)
            CargandoPantalla("Cargando el curso...")
        }
        return
    }
    val progreso = estado.progreso[cursoId]
    val etapa = etapaDe(curso, progreso)
    var confirmarReinicio by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = curso.titulo, subtitulo = "${curso.nivel.etiqueta} · ${curso.duracionMinutos} min", alVolver = alVolver)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = margenLateral(), vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Presentación y avance
            Tarjeta(fondo = EcoColores.VerdeClaro, borde = EcoColores.VerdeBorde) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconoCurso(curso, tamano = 64)
                    Spacer(Modifier.width(16.dp))
                    Text(curso.descripcion, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(16.dp))
                Row {
                    Text("Tu avance", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto, modifier = Modifier.weight(1f))
                    Text("${(avanceDe(curso, progreso) * 100).toInt()} %", style = MaterialTheme.typography.titleMedium, color = EcoColores.Verde)
                }
                Spacer(Modifier.height(10.dp))
                BarraProgreso(avanceDe(curso, progreso))
            }

            // Resultado final, si ya terminó
            if (etapa == EtapaCurso.TERMINADO && progreso != null) {
                ComparacionCalificaciones(progreso.calificacionInicial, progreso.calificacionFinal ?: 0)
            }

            // Botón para seguir donde se quedó
            when (etapa) {
                EtapaCurso.SIN_EMPEZAR -> BotonPrincipal(
                    "Empezar evaluación inicial",
                    alPulsar = { alIniciarEvaluacion(MomentoEvaluacion.INICIAL) },
                    icono = EcoIconos.ClipboardList
                )
                EtapaCurso.LECCIONES -> {
                    val siguiente = curso.lecciones.first { progreso?.leccionesCompletadas?.contains(it.id) != true }
                    BotonPrincipal(
                        "Continuar: lección ${siguiente.orden}",
                        alPulsar = { alAbrirLeccion(siguiente.id) },
                        icono = EcoIconos.BookOpen
                    )
                }
                EtapaCurso.EVALUACION_FINAL -> BotonPrincipal(
                    "Presentar evaluación final",
                    alPulsar = { alIniciarEvaluacion(MomentoEvaluacion.FINAL) },
                    icono = EcoIconos.ClipboardCheck
                )
                EtapaCurso.TERMINADO -> {
                    BotonPrincipal("Revisar mis respuestas", alPulsar = alVerResultado, icono = EcoIconos.ListChecks)
                }
            }

            // Los tres pasos
            TituloSeccion("Pasos del curso")
            Tarjeta(relleno = 12.dp) {
                PasoCurso(
                    numero = 1,
                    titulo = MomentoEvaluacion.INICIAL.titulo,
                    detalle = progreso?.calificacionInicial?.let { "Obtuviste $it %" }
                        ?: "${curso.evaluacionInicial.size} preguntas para saber cuánto sabes",
                    hecho = progreso?.inicialPresentada == true,
                    bloqueado = false
                )
                Separador(Modifier.padding(vertical = 2.dp))
                PasoCurso(
                    numero = 2,
                    titulo = "Lecciones",
                    detalle = "${curso.lecciones.count { progreso?.leccionesCompletadas?.contains(it.id) == true }} de ${curso.lecciones.size} terminadas",
                    hecho = etapa == EtapaCurso.EVALUACION_FINAL || etapa == EtapaCurso.TERMINADO,
                    bloqueado = etapa == EtapaCurso.SIN_EMPEZAR
                )
                Separador(Modifier.padding(vertical = 2.dp))
                PasoCurso(
                    numero = 3,
                    titulo = MomentoEvaluacion.FINAL.titulo,
                    detalle = progreso?.calificacionFinal?.let { "Obtuviste $it %" }
                        ?: "Se abre al terminar todas las lecciones",
                    hecho = progreso?.terminado == true,
                    bloqueado = etapa == EtapaCurso.SIN_EMPEZAR || etapa == EtapaCurso.LECCIONES
                )
            }

            // Lecciones: se abren después de la evaluación inicial
            TituloSeccion("Lecciones")
            if (etapa == EtapaCurso.SIN_EMPEZAR) {
                Aviso(
                    TipoAviso.ADVERTENCIA,
                    null,
                    "Las lecciones se abren al terminar la evaluación inicial. No cuenta para calificación: solo sirve para saber de dónde partes.",
                    icono = EcoIconos.Lock
                )
            }
            Tarjeta(relleno = 12.dp) {
                curso.lecciones.forEachIndexed { i, leccion ->
                    if (i > 0) Separador(Modifier.padding(vertical = 2.dp))
                    FilaLeccion(
                        leccion = leccion,
                        completada = progreso?.leccionesCompletadas?.contains(leccion.id) == true,
                        bloqueada = etapa == EtapaCurso.SIN_EMPEZAR,
                        alPulsar = { alAbrirLeccion(leccion.id) }
                    )
                }
            }

            if (etapa != EtapaCurso.SIN_EMPEZAR) {
                BotonTexto("Volver a tomar el curso", alPulsar = { confirmarReinicio = true }, color = EcoColores.TextoSuave)
            }
        }
    }

    if (confirmarReinicio) {
        AlertDialog(
            onDismissRequest = { confirmarReinicio = false },
            title = { Text("¿Volver a empezar?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Se borrará tu avance y tus calificaciones de este curso. Empezarás otra vez con la evaluación inicial.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarReinicio = false
                    viewModel.reiniciarCurso(cursoId)
                }) {
                    Text("Empezar de nuevo", style = MaterialTheme.typography.titleMedium, color = EcoColores.Rojo)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarReinicio = false }) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

@Composable
private fun PasoCurso(numero: Int, titulo: String, detalle: String, hecho: Boolean, bloqueado: Boolean) {
    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    when {
                        hecho -> EcoColores.Verde
                        bloqueado -> EcoColores.GrisClaro
                        else -> EcoColores.VerdeClaro
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                hecho -> Icon(EcoIconos.Check, contentDescription = "Hecho", tint = EcoColores.Superficie, modifier = Modifier.size(22.dp))
                bloqueado -> Icon(EcoIconos.Lock, contentDescription = "Bloqueado", tint = EcoColores.Gris, modifier = Modifier.size(20.dp))
                else -> Text("$numero", style = MaterialTheme.typography.titleMedium, color = EcoColores.Verde)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = if (bloqueado) EcoColores.Gris else EcoColores.Texto)
            Text(detalle, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
        }
    }
}

@Composable
private fun FilaLeccion(leccion: Leccion, completada: Boolean, bloqueada: Boolean, alPulsar: () -> Unit) {
    FilaInfo(
        icono = when {
            completada -> EcoIconos.CircleCheck
            bloqueada -> EcoIconos.Lock
            else -> EcoIconos.BookOpen
        },
        fondoIcono = when {
            completada -> EcoColores.VerdeClaro
            bloqueada -> EcoColores.GrisClaro
            else -> EcoColores.AzulClaro
        },
        tinteIcono = when {
            completada -> EcoColores.Verde
            bloqueada -> EcoColores.Gris
            else -> EcoColores.Azul
        },
        titulo = "${leccion.orden}. ${leccion.titulo}",
        subtitulo = "${leccion.resumen} · ${leccion.duracionMinutos} min",
        colorTitulo = if (bloqueada) EcoColores.Gris else EcoColores.Texto,
        alPulsar = if (bloqueada) null else alPulsar,
        alFinal = if (bloqueada) null else {
            { Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.TextoSuave) }
        }
    )
}

// "Al iniciar 40 % → Al terminar 100 %": se usa en el detalle y en el resultado final
@Composable
fun ComparacionCalificaciones(inicial: Int?, final: Int) {
    Tarjeta {
        Text("Lo que aprendiste", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CalificacionColumna("Al iniciar", inicial, EcoColores.GrisOscuro, Modifier.weight(1f))
            Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.TextoSuave, modifier = Modifier.size(28.dp))
            CalificacionColumna("Al terminar", final, EcoColores.Verde, Modifier.weight(1f))
        }
        if (inicial != null) {
            Spacer(Modifier.height(14.dp))
            val diferencia = final - inicial
            val (texto, fondo, tinta) = when {
                diferencia > 0 -> Triple("Subiste $diferencia puntos", EcoColores.VerdeClaro, EcoColores.Verde)
                diferencia == 0 -> Triple("Mismo resultado que al iniciar", EcoColores.AzulClaro, EcoColores.Azul)
                else -> Triple("Bajaste ${-diferencia} puntos: repasa las lecciones", EcoColores.AmarilloClaro, EcoColores.Ambar)
            }
            Box(Modifier.align(Alignment.CenterHorizontally)) { Etiqueta(texto, fondo, tinta) }
        }
    }
}

@Composable
private fun CalificacionColumna(titulo: String, calificacion: Int?, color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(titulo, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
        Text(
            calificacion?.let { "$it %" } ?: "—",
            style = MaterialTheme.typography.headlineLarge,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}
