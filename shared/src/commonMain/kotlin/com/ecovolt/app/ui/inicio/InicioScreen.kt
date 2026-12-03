package com.ecovolt.app.ui.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.SemanaConsumo
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.Equivalencias
import com.ecovolt.app.service.formatoKwh
import com.ecovolt.app.service.formatoNumero
import com.ecovolt.app.ui.alumno.GruposDocenteViewModel
import com.ecovolt.app.ui.components.aparecer
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonAvisos
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.cursos.MisCursosViewModel
import com.ecovolt.app.ui.cursos.textoPaso
import com.ecovolt.app.ui.theme.EcoColores

private val flecha: @Composable () -> Unit = { Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.TextoSuave) }

@Composable
private fun Saludo(usuario: Usuario, avisosSinLeer: Int, alVerAvisos: (() -> Unit)?, contenido: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Hola, ${usuario.nombre.substringBefore(' ')}",
            subtitulo = usuario.etiquetaRol,
            accion = alVerAvisos?.let { { BotonAvisos(avisosSinLeer, it) } }
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) { contenido() }
    }
}

// ================================================================ Alumno: puntos, grupo, lugar y qué sigue

@Composable
fun InicioAlumnoScreen(
    usuario: Usuario,
    viewModel: MisCursosViewModel,
    alAbrirCurso: (Int) -> Unit,
    alVerCursos: () -> Unit,
    alVerPosiciones: () -> Unit,
    alVerConsejos: () -> Unit,
    alReportar: () -> Unit,
    alUnirse: () -> Unit,
    aviso: String? = null,         // "¡Ya eres parte del grupo!" al volver de cambiar de grupo
    avisosSinLeer: Int = 0,
    alVerAvisos: (() -> Unit)? = null
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val datos = estado.datos

    Saludo(usuario, avisosSinLeer, alVerAvisos) {
        aviso?.let { Aviso(TipoAviso.EXITO, null, it, icono = EcoIconos.CircleCheck) }
        if (estado.sinGrupo) {
            Aviso(TipoAviso.ADVERTENCIA, "Aún no tienes grupo", estado.mensaje ?: "Únete con el código de tu docente.")
            BotonPrincipal("Unirme a un grupo", alPulsar = alUnirse, icono = EcoIconos.UserPlus)
        } else {
            estado.mensaje?.let { Aviso(TipoAviso.INFO, null, it) }
        }

        if (datos != null) {
            // Tarjeta grande de puntos
            Tarjeta(modifier = Modifier.aparecer(0), fondo = EcoColores.VerdeClaro, borde = EcoColores.VerdeBorde, relleno = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tus puntos", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                        Text("${datos.puntos}", style = MaterialTheme.typography.displaySmall, color = EcoColores.Verde)
                    }
                    Icon(EcoIconos.Sparkles, contentDescription = null, tint = EcoColores.Ambar)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Grupo ${datos.grupo.nombre}" + (estado.miPosicion?.let { " · lugar ${it.lugar} de ${estado.companeros}" } ?: ""),
                    style = MaterialTheme.typography.bodyLarge,
                    color = EcoColores.Texto
                )
            }

            // La energía de la escuela en cosas que se entienden (focos, tele, árboles, CO₂)
            estado.consumo?.ultima?.let { semana ->
                TituloSeccion("La energía de tu escuela", modifier = Modifier.aparecer(1))
                ConsumoEscuelaTarjeta(semana, estado.consumo?.anterior, estado.consumo?.kgCo2PorKwh ?: Equivalencias.KG_CO2_POR_KWH)
            }

            // Lo que sigue: el primer curso sin terminar y el paso que le toca
            val curso = datos.cursos.firstOrNull { !it.terminado }
            if (curso != null) {
                TituloSeccion("Sigue aprendiendo", modifier = Modifier.aparecer(1))
                Tarjeta(modifier = Modifier.aparecer(2), relleno = 12.dp) {
                    FilaInfo(
                        icono = EcoIconos.BookOpen,
                        fondoIcono = EcoColores.AzulClaro,
                        tinteIcono = EcoColores.Azul,
                        titulo = curso.titulo,
                        subtitulo = textoPaso(curso),
                        alPulsar = { alAbrirCurso(curso.id) },
                        alFinal = flecha
                    )
                }
            }
        }

        TituloSeccion("¿Qué quieres hacer?", modifier = Modifier.aparecer(3))
        Tarjeta(modifier = Modifier.aparecer(4), relleno = 12.dp) {
            FilaInfo(EcoIconos.ChartColumn, EcoColores.MoradoClaro, EcoColores.Morado, "Tabla de posiciones", subtitulo = "Cómo vas en tu grupo", alPulsar = alVerPosiciones, alFinal = flecha)
            Separador(Modifier.padding(vertical = 2.dp))
            FilaInfo(EcoIconos.BookOpen, EcoColores.VerdeClaro, EcoColores.Verde, "Mis cursos", subtitulo = "Evaluaciones y lecciones", alPulsar = alVerCursos, alFinal = flecha)
            Separador(Modifier.padding(vertical = 2.dp))
            FilaInfo(EcoIconos.Lightbulb, EcoColores.AmarilloClaro, EcoColores.Ambar, "Consejos de ahorro", subtitulo = "Para la escuela y tu casa", alPulsar = alVerConsejos, alFinal = flecha)
            Separador(Modifier.padding(vertical = 2.dp))
            FilaInfo(EcoIconos.CircleAlert, EcoColores.RojoClaro, EcoColores.Rojo, "Reportar una situación", subtitulo = "Luces encendidas o algo descompuesto", alPulsar = alReportar, alFinal = flecha)
            if (!estado.sinGrupo) {
                Separador(Modifier.padding(vertical = 2.dp))
                FilaInfo(EcoIconos.UserPlus, EcoColores.GrisClaro, EcoColores.GrisOscuro, "Cambiar de grupo", subtitulo = "Con el código de tu docente; conservas tus puntos", alPulsar = alUnirse, alFinal = flecha)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

// Consumo de la última semana de clases y sus equivalencias para alumnos (RNF-U-002)
@Composable
private fun ConsumoEscuelaTarjeta(semana: SemanaConsumo, anterior: SemanaConsumo?, kgCo2PorKwh: Double) {
    Tarjeta(modifier = Modifier.aparecer(2), relleno = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Semana de clases del ${semana.etiqueta}", style = MaterialTheme.typography.bodyMedium, color = EcoColores.Gris)
                Text(formatoKwh(semana.kwh), style = MaterialTheme.typography.headlineMedium, color = EcoColores.Texto)
            }
            Icon(EcoIconos.Zap, contentDescription = null, tint = EcoColores.Ambar)
        }
        Equivalencias.cambioPorcentaje(semana.kwh, anterior?.kwh)?.let { cambio ->
            Spacer(Modifier.height(6.dp))
            val ahorro = cambio < 0
            Text(
                if (ahorro) "Usaron ${formatoNumero(-cambio, 0)} % menos que la semana anterior. ¡Sigan así!"
                else "Usaron ${formatoNumero(cambio, 0)} % más que la semana anterior. ¡Ayuda a apagar lo que no se usa!",
                style = MaterialTheme.typography.bodyLarge,
                color = if (ahorro) EcoColores.Verde else EcoColores.Ambar
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("Esa energía es igual a:", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
        Spacer(Modifier.height(4.dp))
        Equivalencias.de(semana.kwh, kgCo2PorKwh).forEachIndexed { i, e ->
            if (i > 0) Separador(Modifier.padding(vertical = 2.dp))
            val (icono, fondo, tinte) = when (e.tipo) {
                Equivalencias.Tipo.CO2 -> Triple(EcoIconos.Leaf, EcoColores.GrisClaro, EcoColores.GrisOscuro)
                Equivalencias.Tipo.ARBOLES -> Triple(EcoIconos.LeafDelgado, EcoColores.VerdeClaro, EcoColores.Verde)
                Equivalencias.Tipo.FOCOS -> Triple(EcoIconos.Lightbulb, EcoColores.AmarilloClaro, EcoColores.Ambar)
                Equivalencias.Tipo.TELE -> Triple(EcoIconos.Clock, EcoColores.AzulClaro, EcoColores.Azul)
                Equivalencias.Tipo.CELULAR -> Triple(EcoIconos.Smartphone, EcoColores.MoradoClaro, EcoColores.Morado)
            }
            FilaInfo(icono, fondo, tinte, e.titulo, subtitulo = e.detalle)
        }
    }
}

// ================================================================ Docente: sus grupos y sus posiciones

@Composable
fun InicioDocenteScreen(
    usuario: Usuario,
    viewModel: GruposDocenteViewModel,
    alVerPosiciones: (Int) -> Unit,
    alVerConsejos: () -> Unit,
    alReportar: () -> Unit,
    avisosSinLeer: Int = 0,
    alVerAvisos: (() -> Unit)? = null
) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }

    Saludo(usuario, avisosSinLeer, alVerAvisos) {
        TituloSeccion("Tus grupos", modifier = Modifier.aparecer(0))
        estado.mensaje?.let { Aviso(TipoAviso.INFO, null, it) }
        if (estado.grupos.isEmpty() && !estado.cargando && estado.mensaje == null) {
            Aviso(TipoAviso.INFO, "Sin grupos", "Crea tus grupos en la página web de EcoVolt; aquí verás sus posiciones.")
        }
        if (estado.grupos.isNotEmpty()) {
            Tarjeta(modifier = Modifier.aparecer(1), relleno = 12.dp) {
                estado.grupos.forEachIndexed { i, grupo ->
                    if (i > 0) Separador(Modifier.padding(vertical = 2.dp))
                    FilaInfo(
                        icono = EcoIconos.ChartColumn,
                        fondoIcono = EcoColores.MoradoClaro,
                        tinteIcono = EcoColores.Morado,
                        titulo = grupo.nombre,
                        subtitulo = "${grupo.alumnos} alumnos" + (grupo.codigo?.let { " · código $it" } ?: ""),
                        alPulsar = { alVerPosiciones(grupo.id) },
                        alFinal = flecha
                    )
                }
            }
            Text("Toca un grupo para ver su tabla de posiciones.", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
        }

        TituloSeccion("¿Qué quieres hacer?", modifier = Modifier.aparecer(2))
        Tarjeta(modifier = Modifier.aparecer(3), relleno = 12.dp) {
            FilaInfo(EcoIconos.CircleAlert, EcoColores.RojoClaro, EcoColores.Rojo, "Reportar una situación", subtitulo = "Luces encendidas o algo descompuesto", alPulsar = alReportar, alFinal = flecha)
            Separador(Modifier.padding(vertical = 2.dp))
            FilaInfo(EcoIconos.Lightbulb, EcoColores.AmarilloClaro, EcoColores.Ambar, "Consejos de ahorro", subtitulo = "Para la escuela y la casa", alPulsar = alVerConsejos, alFinal = flecha)
        }
        Spacer(Modifier.height(4.dp))
    }
}
