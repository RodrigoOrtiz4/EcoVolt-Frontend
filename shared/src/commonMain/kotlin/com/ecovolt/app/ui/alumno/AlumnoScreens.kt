package com.ecovolt.app.ui.alumno

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.ecovolt.app.model.EstadoReto
import com.ecovolt.app.service.Fechas
import com.ecovolt.app.service.aImagen
import com.ecovolt.app.ui.components.FilaInfo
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Posicion
import com.ecovolt.app.model.Reto
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.CargandoPantalla
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.ColoresChip
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.theme.EcoColores

@Composable
private fun AccionCarga(cargando: Boolean, alRecargar: () -> Unit) {
    if (cargando) {
        CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
    } else {
        BotonCircular(EcoIconos.RefreshCw, "Actualizar", alRecargar)
    }
}

// ================================================================ Retos de ahorro

@Composable
fun RetosScreen(viewModel: RetosViewModel, alEnviar: (Reto) -> Unit) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Retos",
            subtitulo = "Ganaste ${estado.puntos} puntos con retos",
            accion = { AccionCarga(estado.cargando, viewModel::cargar) }
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChipOpcion(conCuenta("Escuela", estado.cuantos("escuela")), estado.tipo == "escuela", { viewModel.elegirTipo("escuela") },
                        colores = ColoresChip.Verde, icono = EcoIconos.School)
                    ChipOpcion(conCuenta("Hogar", estado.cuantos("hogar")), estado.tipo == "hogar", { viewModel.elegirTipo("hogar") },
                        colores = ColoresChip.Azul, icono = EcoIconos.House)
                }
            }
            estado.logro?.let { item { Aviso(TipoAviso.EXITO, null, it, icono = EcoIconos.Sparkles) } }
            estado.mensaje?.let { item { Aviso(TipoAviso.INFO, null, it) } }
            if (estado.visibles.isEmpty() && !estado.cargando && estado.mensaje == null) {
                item {
                    Aviso(TipoAviso.INFO, "Sin retos", if (estado.tipo == "escuela") "Tu docente todavía no publica retos para la escuela."
                        else "Tu docente todavía no publica retos para hacer en casa.")
                }
            }
            items(estado.visibles, key = { it.id }) { reto -> TarjetaReto(reto, alEnviar = { alEnviar(reto) }) }
        }
    }
}

private fun conCuenta(texto: String, n: Int) = if (n > 0) "$texto ($n)" else texto

@Composable
private fun TarjetaReto(reto: Reto, alEnviar: () -> Unit) {
    val escuela = reto.tipo == "escuela"
    val validado = reto.estado == EstadoReto.VALIDADO
    val enRevision = reto.estado == EstadoReto.POR_VALIDAR
    val rechazado = reto.estado == EstadoReto.RECHAZADO
    Tarjeta(
        fondo = if (validado) EcoColores.VerdeClaro else EcoColores.Superficie,
        borde = when {
            validado -> EcoColores.VerdeBorde
            rechazado && reto.puedeEnviar -> EcoColores.RojoBorde
            else -> EcoColores.Borde
        },
        relleno = 16.dp
    ) {
        Row(verticalAlignment = Alignment.Top) {
            IconoEnCaja(
                when {
                    validado -> EcoIconos.CircleCheck
                    enRevision -> EcoIconos.Clock
                    rechazado -> EcoIconos.CircleX
                    escuela -> EcoIconos.School
                    else -> EcoIconos.House
                },
                when {
                    validado -> EcoColores.Superficie
                    enRevision -> EcoColores.AmarilloClaro
                    rechazado -> EcoColores.RojoClaro
                    escuela -> EcoColores.VerdeClaro
                    else -> EcoColores.AzulClaro
                },
                when {
                    validado -> EcoColores.Verde
                    enRevision -> EcoColores.Ambar
                    rechazado -> EcoColores.Rojo
                    escuela -> EcoColores.Verde
                    else -> EcoColores.Azul
                },
                tamano = 48.dp, tamanoIcono = 24.dp, radio = 14.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(reto.titulo, style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(4.dp))
                Text(reto.descripcion, style = MaterialTheme.typography.bodyLarge, color = EcoColores.TextoSuave)
                if (reto.docente.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Lo propuso ${reto.docente}", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Etiqueta("${reto.puntos} puntos", EcoColores.AmarilloClaro, EcoColores.Ambar)
            reto.fechaLimite?.let {
                if (reto.vencido) Etiqueta("Venció el ${Fechas.diaMes(it)}", EcoColores.GrisClaro, EcoColores.GrisOscuro)
                else if (!validado) Etiqueta("Hasta el ${Fechas.diaMes(it)}", EcoColores.AzulClaro, EcoColores.Azul)
            }
            Spacer(Modifier.weight(1f))
            when {
                validado -> Etiqueta("¡Validado!", EcoColores.Superficie, EcoColores.Verde)
                enRevision -> Etiqueta("En revisión", EcoColores.AmarilloClaro, EcoColores.Ambar)
                rechazado -> Etiqueta("Rechazado", EcoColores.RojoClaro, EcoColores.Rojo)
            }
        }
        if (rechazado && !reto.motivo.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            Aviso(TipoAviso.ADVERTENCIA, "Tu docente dice", reto.motivo, icono = EcoIconos.Info)
        }
        if (enRevision) {
            Spacer(Modifier.height(8.dp))
            Text("Tu docente lo está revisando. Al validarlo ganarás tus puntos.", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
        }
        if (reto.puedeEnviar) {
            Spacer(Modifier.height(12.dp))
            BotonSecundario(if (rechazado) "Enviar otra vez" else "Lo cumplí: enviar", alPulsar = alEnviar, icono = EcoIconos.Send)
        } else if (reto.vencido && !validado && !enRevision) {
            Spacer(Modifier.height(8.dp))
            Text("Ya no se puede enviar: la fecha límite pasó.", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
        }
    }
}

// ================================================================ Enviar un reto

@Composable
fun EnviarRetoScreen(viewModel: EnviarRetoViewModel, alVolver: () -> Unit, alEnviar: (Reto, String) -> Unit) {
    val estado by viewModel.estado.collectAsState()
    var elegirFoto by remember { mutableStateOf(false) }
    val reto = estado.reto

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Enviar reto", subtitulo = reto?.titulo, alVolver = alVolver)
        if (reto == null) {
            Column(Modifier.padding(20.dp)) { Aviso(TipoAviso.ERROR, "No encontramos el reto", "Vuelve a la lista de retos y actualízala.") }
            return
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Tarjeta(relleno = 16.dp) {
                Text(reto.descripcion, style = MaterialTheme.typography.bodyLarge, color = EcoColores.Texto)
                Spacer(Modifier.height(10.dp))
                Etiqueta("Ganas ${reto.puntos} puntos cuando tu docente lo valide", EcoColores.AmarilloClaro, EcoColores.Ambar)
            }
            if (reto.estado == EstadoReto.RECHAZADO && !reto.motivo.isNullOrBlank()) {
                Aviso(TipoAviso.ADVERTENCIA, "Corrige esto antes de enviarlo", reto.motivo, icono = EcoIconos.Info)
            }

            Column {
                Text("Foto de evidencia (opcional)", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Spacer(Modifier.height(8.dp))
                val imagen = estado.foto?.let { remember(it) { it.bytes.aImagen() } }
                if (imagen == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(EcoColores.AzulClaro)
                            .border(1.dp, if (estado.errorFoto != null) EcoColores.Rojo else EcoColores.AzulBorde, RoundedCornerShape(24.dp))
                            .clickable(enabled = !estado.ocupado) { elegirFoto = true }
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (estado.procesandoFoto) {
                            CircularProgressIndicator(color = EcoColores.Azul, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                        } else {
                            Icon(EcoIconos.Camera, contentDescription = null, tint = EcoColores.Azul, modifier = Modifier.size(36.dp))
                        }
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (estado.procesandoFoto) "Preparando la foto..." else "Agrega una foto", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                            Text("Ayuda a tu docente a validarlo.", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                        }
                        Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.Azul)
                    }
                } else {
                    Image(
                        bitmap = imagen,
                        contentDescription = "Foto de evidencia del reto",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(24.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        BotonSecundario("Cambiar foto", icono = EcoIconos.Camera, habilitado = !estado.ocupado, alPulsar = { elegirFoto = true }, modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::quitarFoto, enabled = !estado.ocupado) {
                            Icon(EcoIconos.Trash2, contentDescription = null, tint = EcoColores.Rojo, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Quitar", style = MaterialTheme.typography.titleMedium, color = EcoColores.Rojo)
                        }
                    }
                }
                estado.errorFoto?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = EcoColores.Rojo)
                }
            }

            Aviso(
                TipoAviso.ADVERTENCIA,
                "No salgan personas en la foto",
                "Fotografía solo lo que hiciste: luces, aparatos, ventanas. Evita rostros y datos personales.",
                icono = EcoIconos.ShieldAlert
            )

            CampoTexto(
                valor = estado.comentario,
                alCambiar = viewModel::alCambiarComentario,
                etiqueta = "Comentario (opcional)",
                placeholder = "Cuéntale a tu docente cómo lo hiciste",
                error = estado.errorComentario,
                ayuda = "${estado.comentario.length}/300",
                capitalizacion = KeyboardCapitalization.Sentences,
                lineas = 3
            )

            estado.mensaje?.let { Aviso(TipoAviso.ERROR, "No se envió el reto", it) }

            BotonPrincipal(
                texto = "Enviar reto",
                icono = EcoIconos.Send,
                cargando = estado.enviando,
                habilitado = !estado.procesandoFoto,
                alPulsar = { viewModel.enviar(alEnviar) }
            )
        }
    }

    if (elegirFoto) {
        AlertDialog(
            onDismissRequest = { elegirFoto = false },
            confirmButton = {
                TextButton(onClick = { elegirFoto = false }) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.TextoSuave)
                }
            },
            title = { Text("Agregar foto", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column {
                    FilaInfo(
                        icono = EcoIconos.Camera, fondoIcono = EcoColores.VerdeClaro, tinteIcono = EcoColores.Verde,
                        titulo = "Tomar foto", subtitulo = "Con la cámara del teléfono",
                        alPulsar = { elegirFoto = false; viewModel.tomarFoto() }
                    )
                    FilaInfo(
                        icono = EcoIconos.Image, fondoIcono = EcoColores.AzulClaro, tinteIcono = EcoColores.Azul,
                        titulo = "Elegir de la galería", subtitulo = "Una foto que ya tengas",
                        alPulsar = { elegirFoto = false; viewModel.elegirDeGaleria() }
                    )
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

// ================================================================ Tabla de posiciones

@Composable
fun PosicionesScreen(viewModel: PosicionesViewModel, alVolver: () -> Unit, esDocente: Boolean) {
    val estado by viewModel.estado.collectAsState()
    LaunchedEffect(Unit) { viewModel.cargar() }
    val tabla = estado.tabla

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Tabla de posiciones",
            subtitulo = tabla?.let { "Grupo ${it.grupo.nombre}" },
            alVolver = alVolver,
            accion = { AccionCarga(estado.cargando, viewModel::cargar) }
        )
        if (tabla == null) {
            if (estado.cargando || estado.mensaje == null) CargandoPantalla() else Column(Modifier.padding(20.dp)) {
                Aviso(TipoAviso.ERROR, "No se cargó la tabla", estado.mensaje ?: "")
            }
            return
        }
        LazyColumn(
            modifier = Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            estado.mensaje?.let { item { Aviso(TipoAviso.INFO, null, it) } }
            item {
                Text(
                    if (esDocente) "Por puntos ganados en cursos y retos. Con los mismos puntos comparten lugar."
                    else "Gana puntos con tus cursos y retos. Con los mismos puntos se comparte el lugar.",
                    style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave
                )
            }
            if (tabla.posiciones.isEmpty()) {
                item { Aviso(TipoAviso.INFO, "Sin alumnos", "Este grupo todavía no tiene alumnos.") }
            }
            items(tabla.posiciones, key = { it.alumno.id }) { FilaPosicion(it) }
        }
    }
}

@Composable
private fun FilaPosicion(p: Posicion) {
    val podio = p.lugar <= 3
    val forma = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(if (p.esTu) EcoColores.VerdeClaro else EcoColores.Superficie)
            .border(if (p.esTu) 2.dp else 1.dp, if (p.esTu) EcoColores.Verde else EcoColores.Borde, forma)
            .semantics { contentDescription = "Lugar ${p.lugar}, ${p.alumno.nombre}, ${p.puntos} puntos" + if (p.esTu) ", eres tú" else "" }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(if (podio) EcoColores.AmarilloClaro else EcoColores.GrisClaro),
            contentAlignment = Alignment.Center
        ) {
            Text("${p.lugar}", style = MaterialTheme.typography.titleMedium, color = if (podio) EcoColores.Ambar else EcoColores.GrisOscuro)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            if (p.esTu) "${p.alumno.nombre} (tú)" else p.alumno.nombre,
            style = MaterialTheme.typography.titleMedium,
            color = EcoColores.Texto,
            modifier = Modifier.weight(1f)
        )
        Text("${p.puntos} pts", style = MaterialTheme.typography.titleMedium, color = if (p.esTu) EcoColores.Verde else EcoColores.Texto)
    }
}

// ================================================================ Unirse a otro grupo

@Composable
fun UnirseGrupoScreen(viewModel: UnirseGrupoViewModel, alVolver: () -> Unit, alUnirse: (String) -> Unit) {
    val estado by viewModel.estado.collectAsState()

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Unirme a un grupo", subtitulo = "Con el código de tu docente", alVolver = alVolver)
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Aviso(
                TipoAviso.INFO,
                "Conservas tus puntos",
                "Si ya estabas en un grupo, te cambias al nuevo y tus puntos se van contigo.",
                icono = EcoIconos.Info
            )
            CampoTexto(
                valor = estado.codigo,
                alCambiar = viewModel::alCambiarCodigo,
                etiqueta = "Código del grupo",
                placeholder = "Ej. UL7TXS",
                icono = EcoIconos.Hash,
                error = estado.error,
                capitalizacion = KeyboardCapitalization.Characters,
                habilitado = !estado.enviando
            )
            BotonPrincipal(
                if (estado.enviando) "Uniéndote..." else "Unirme",
                alPulsar = { viewModel.unirse(alUnirse) },
                icono = EcoIconos.UserPlus,
                cargando = estado.enviando
            )
        }
    }
}
