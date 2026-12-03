package com.ecovolt.app.ui.lectura

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecovolt.app.model.EstadoPendiente
import com.ecovolt.app.model.Lectura
import com.ecovolt.app.model.MetodoLectura
import com.ecovolt.app.model.Recordatorio
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.Fechas
import com.ecovolt.app.service.aHoraEscuela
import com.ecovolt.app.service.formatoKwh
import com.ecovolt.app.service.formatoNumero
import com.ecovolt.app.service.numeroDeTexto
import com.ecovolt.app.ui.components.aparecer
import com.ecovolt.app.ui.components.pulsable
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonAvisos
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonPrincipal
import com.ecovolt.app.ui.components.FilaPendiente
import com.ecovolt.app.ui.components.SeccionPendientes
import com.ecovolt.app.ui.components.coloresPendiente
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.BotonTexto
import com.ecovolt.app.ui.components.CabeceraResultado
import com.ecovolt.app.ui.components.CampoTexto
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.ColoresChip
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.IconoEnCaja
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.components.VistaMedidor
import com.ecovolt.app.ui.theme.EcoColores

// Contenido desplazable común a las pantallas de lectura: márgenes, espacio entre bloques y
// lugar para el teclado (imePadding) y la barra de navegación del teléfono.
@Composable
private fun ColumnScope.Contenido(conBarraInferior: Boolean = false, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .then(if (conBarraInferior) Modifier else Modifier.navigationBarsPadding())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = contenido
    )
}

// "156766.3" → "156,766.3" respetando los decimales que se escribieron
private fun valorParaMostrar(texto: String): String {
    val numero = numeroDeTexto(texto) ?: return texto.ifBlank { "—" }
    val decimales = numero.toString().substringAfter('.', "").let { if (it == "0") 0 else it.length.coerceAtMost(2) }
    return formatoNumero(numero, decimales)
}

// ISO de la API → "24 nov · 12:00 h" (hora de la escuela)
fun fechaHoraCorta(iso: String): String =
    aHoraEscuela(iso)?.let { "${Fechas.diaMes(it.fecha)} · ${it.hora} h" } ?: iso

// Colores del tipo de lectura (guía de estilo): inicio = verde, cierre = morado
fun coloresTipo(tipo: TipoLectura): Pair<Color, Color> =
    if (tipo == TipoLectura.INICIO) EcoColores.VerdeClaro to EcoColores.Verde else EcoColores.MoradoClaro to EcoColores.Morado

// Estado del recordatorio: hecha = éxito, pendiente = ámbar, vencida = peligro
private fun etiquetaEstado(r: Recordatorio): Triple<String, Color, Color> = when (r.estado) {
    "hecha" -> Triple("Hecha", EcoColores.VerdeClaro, EcoColores.Verde)
    "vencida" -> Triple("Vencida", EcoColores.RojoClaro, EcoColores.Rojo)
    else -> Triple("Pendiente", EcoColores.AmarilloClaro, EcoColores.Ambar)
}

// ================================================================ 1. Inicio de lectura (pestaña)

@Composable
fun LecturaInicioScreen(
    viewModel: LecturaViewModel,
    usuario: Usuario,
    alPaso: (PasoLectura) -> Unit,
    avisosSinLeer: Int = 0,
    alVerAvisos: (() -> Unit)? = null
) {
    val estado by viewModel.estado.collectAsState()
    var verAyuda by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(
            titulo = "Lectura del medidor",
            subtitulo = usuario.etiquetaRol,
            accion = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    alVerAvisos?.let { BotonAvisos(avisosSinLeer, it) }
                    BotonCircular(EcoIconos.CircleHelp, "Cómo funcionan las lecturas", { verAyuda = true })
                }
            }
        )
        Contenido(conBarraInferior = true) {
            estado.mensaje?.let { Aviso(TipoAviso.ERROR, "No se pudo leer el medidor", it) }
            estado.errorCarga?.let {
                // Con datos guardados se puede seguir: la lectura queda pendiente de envío
                if (estado.recordatorios != null) {
                    Aviso(TipoAviso.ADVERTENCIA, "Sin conexión", "Ves los datos de la última vez. Puedes tomar la lectura: se guardará en el teléfono y se enviará después.")
                } else {
                    Aviso(TipoAviso.ADVERTENCIA, "No se cargaron los recordatorios", it)
                }
                BotonSecundario("Intentar de nuevo", alPulsar = viewModel::cargar, icono = EcoIconos.History)
            }

            // Modo sin conexión: lo que quedó en el teléfono
            if (estado.pendientes.isNotEmpty()) {
                val porEnviar = estado.pendientes.count { it.estado == EstadoPendiente.PENDIENTE }
                SeccionPendientes(
                    titulo = if (estado.pendientes.size == 1) "1 lectura sin enviar" else "${estado.pendientes.size} lecturas sin enviar",
                    porEnviar = porEnviar,
                    enviando = estado.enviandoPendientes,
                    mensaje = estado.mensajePendientes,
                    exito = estado.exitoPendientes,
                    alEnviar = viewModel::enviarPendientes
                ) {
                    estado.pendientes.forEach { p ->
                        FilaPendiente(
                            titulo = "${formatoKwh(p.valorKwh)} · ${p.tipo.etiqueta}",
                            detalle = fechaHoraCorta(p.capturadaEn) + " · " + p.metodo.etiqueta,
                            estado = p.estado,
                            mensaje = p.mensaje,
                            acciones = when (p.estado) {
                                EstadoPendiente.PENDIENTE -> null
                                EstadoPendiente.POR_CONFIRMAR -> {
                                    {
                                        BotonTexto("Descartar", alPulsar = { viewModel.descartarPendiente(p.uuidCliente) }, modifier = Modifier.weight(1f), color = EcoColores.Rojo)
                                        BotonTexto("Sí, es correcta", alPulsar = { viewModel.confirmarPendiente(p.uuidCliente) }, modifier = Modifier.weight(1f), color = EcoColores.Verde)
                                    }
                                }
                                EstadoPendiente.RECHAZADO -> {
                                    { BotonTexto("Descartar", alPulsar = { viewModel.descartarPendiente(p.uuidCliente) }, color = EcoColores.Rojo) }
                                }
                            }
                        )
                    }
                }
            }

            val recordatorios = estado.recordatorios
            if (recordatorios == null && estado.cargando) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = EcoColores.Verde, modifier = Modifier.size(32.dp))
                }
            }
            if (recordatorios != null) {
                val siguiente = recordatorios.siguiente
                val tiposSinEnviar = estado.pendientes.map { it.tipo }.toSet()
                val ultima = estado.referencia
                when {
                    estado.inicioBloqueado && ultima != null && siguiente?.tipo != TipoLectura.CIERRE -> Aviso(
                        TipoAviso.INFO, "Ahora toca la lectura de cierre",
                        "La última fue de inicio (${fechaHoraCorta(ultima.capturadaEn)}). Toma la de cierre; si no se toma antes del " +
                            "${estado.limiteCierre?.let { fechaHoraCorta(it) } ?: "viernes · 20:00 h"}, podrás tomar otra de inicio.",
                        icono = EcoIconos.Clock
                    )
                    siguiente != null && siguiente.tipo in tiposSinEnviar -> Aviso(
                        TipoAviso.INFO, "Lectura de ${siguiente.tipo.etiqueta.lowercase()} sin enviar",
                        "Ya la tomaste; está guardada en el teléfono y se enviará cuando vuelva la conexión.",
                        icono = EcoIconos.Clock
                    )
                    siguiente == null -> Aviso(
                        TipoAviso.EXITO, "Semana completa",
                        "Ya están las lecturas de inicio y de cierre de la semana del ${recordatorios.inicio.etiqueta}.",
                        icono = EcoIconos.CircleCheck
                    )
                    siguiente.vencida -> Aviso(
                        TipoAviso.ADVERTENCIA, "Lectura de ${siguiente.tipo.etiqueta.lowercase()} vencida",
                        "El plazo era el ${fechaHoraCorta(siguiente.fechaLimite)}. Tómala cuanto antes para calcular el consumo.",
                        icono = EcoIconos.Clock
                    )
                    else -> Aviso(
                        TipoAviso.INFO, "Toca la lectura de ${siguiente.tipo.etiqueta.lowercase()}",
                        "Tómala antes del ${fechaHoraCorta(siguiente.fechaLimite)}.",
                        icono = EcoIconos.Clock
                    )
                }

                Text("¿Qué lectura vas a tomar?", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TipoLectura.entries.forEach { tipo ->
                        TarjetaRecordatorio(
                            recordatorio = recordatorios.de(tipo),
                            sinEnviar = tipo in tiposSinEnviar,
                            elegida = estado.tipo == tipo,
                            bloqueada = tipo == TipoLectura.INICIO && estado.inicioBloqueado,
                            alElegir = { viewModel.elegirTipo(tipo) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            TituloSeccion("Antes de tomar la foto", modifier = Modifier.aparecer(3))
            Tarjeta(modifier = Modifier.aparecer(4), relleno = 12.dp) {
                val consejos = listOf(
                    Triple(EcoIconos.CircleCheck, "Limpia la pantalla", "Sin polvo ni reflejos"),
                    Triple(EcoIconos.Sun, "Busca buena luz", "Evita usar flash de frente"),
                    Triple(EcoIconos.Scan, "Acércate a los números", "Que la pantalla llene la foto, completa y derecha")
                )
                val colores = listOf(
                    EcoColores.VerdeClaro to EcoColores.Verde,
                    EcoColores.AmarilloClaro to EcoColores.Ambar,
                    EcoColores.AzulClaro to EcoColores.Azul
                )
                consejos.forEachIndexed { indice, (icono, titulo, subtitulo) ->
                    val revisado = indice in estado.revisados
                    FilaInfo(
                        icono = icono,
                        fondoIcono = colores[indice].first,
                        tinteIcono = colores[indice].second,
                        titulo = titulo,
                        subtitulo = subtitulo,
                        alPulsar = { viewModel.alternarRevisado(indice) },
                        alFinal = {
                            Icon(
                                if (revisado) EcoIconos.CircleCheck else EcoIconos.Circle,
                                contentDescription = if (revisado) "Listo" else "Pendiente",
                                tint = if (revisado) EcoColores.Verde else EcoColores.Borde,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    )
                }
            }

            BotonPrincipal(
                texto = if (estado.leyendo) "Leyendo el medidor..." else "Tomar foto del medidor",
                icono = EcoIconos.Camera,
                cargando = estado.leyendo,
                alPulsar = { viewModel.tomarFoto(alPaso) }
            )
            BotonSecundario(
                texto = "Capturar a mano",
                icono = EcoIconos.Keyboard,
                habilitado = !estado.leyendo,
                alPulsar = {
                    viewModel.iniciarManual()
                    alPaso(PasoLectura.MANUAL)
                }
            )

            estado.anterior?.let { ultima -> TarjetaUltima(ultima) }
        }
    }

    if (verAyuda) {
        AlertDialog(
            onDismissRequest = { verAyuda = false },
            confirmButton = {
                TextButton(onClick = { verAyuda = false }) {
                    Text("Entendido", style = MaterialTheme.typography.titleMedium, color = EcoColores.Verde)
                }
            },
            icon = { Icon(EcoIconos.Gauge, contentDescription = null, tint = EcoColores.Verde) },
            title = { Text("Lecturas semanales", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoLectura.entries.forEach { tipo ->
                        Text("${tipo.etiqueta}: ${tipo.descripcion.lowercase()}.", style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        "Del cierre al inicio siguiente se calcula el consumo del fin de semana, con la escuela vacía. " +
                            "Cada tarjeta muestra su fecha límite.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EcoColores.TextoSuave
                    )
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

@Composable
private fun TarjetaRecordatorio(
    recordatorio: Recordatorio,
    sinEnviar: Boolean,
    elegida: Boolean,
    bloqueada: Boolean,       // inicio después de otro inicio: falta el cierre
    alElegir: () -> Unit,
    modifier: Modifier
) {
    val (fondoTipo, tintaTipo) = coloresTipo(recordatorio.tipo)
    val (textoEstado, fondoEstado, tintaEstado) = when {
        bloqueada -> Triple("Falta el cierre", EcoColores.GrisClaro, EcoColores.GrisOscuro)
        sinEnviar && !recordatorio.hecha -> coloresPendiente(EstadoPendiente.PENDIENTE)
        else -> etiquetaEstado(recordatorio)
    }
    Tarjeta(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .pulsable(habilitado = !bloqueada, alPulsar = alElegir)
            .alpha(if (bloqueada) 0.6f else 1f),
        fondo = if (elegida) fondoTipo else EcoColores.Superficie,
        borde = if (elegida) tintaTipo else EcoColores.Borde,
        relleno = 14.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconoEnCaja(EcoIconos.Gauge, if (elegida) EcoColores.Superficie else fondoTipo, tintaTipo, tamano = 40.dp, tamanoIcono = 22.dp, radio = 12.dp)
            Spacer(Modifier.width(10.dp))
            Text(recordatorio.tipo.etiqueta, style = MaterialTheme.typography.titleLarge, color = EcoColores.Texto)
        }
        Spacer(Modifier.height(10.dp))
        Etiqueta(textoEstado, fondoEstado, tintaEstado)
        Spacer(Modifier.height(8.dp))
        Text("Límite", style = MaterialTheme.typography.labelSmall, color = EcoColores.TextoSuave)
        Text(fechaHoraCorta(recordatorio.fechaLimite), style = MaterialTheme.typography.bodyMedium, color = EcoColores.Texto)
    }
}

@Composable
private fun TarjetaUltima(ultima: Lectura) {
    Tarjeta(modifier = Modifier.aparecer(2), relleno = 12.dp) {
        FilaInfo(
            icono = EcoIconos.History,
            fondoIcono = EcoColores.GrisClaro,
            tinteIcono = EcoColores.GrisOscuro,
            titulo = "Última lectura",
            subtitulo = "${fechaHoraCorta(ultima.capturadaEn)} · ${ultima.tipo.etiqueta}",
            valor = formatoKwh(ultima.valorKwh)
        )
    }
}

// Línea "+128.4 kWh desde la lectura anterior"
@Composable
private fun TextoDiferencia(estado: LecturaUiState) {
    val diferencia = estado.diferencia
    when {
        estado.referencia == null -> Text(
            "Es la primera lectura registrada",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = EcoColores.TextoSuave
        )
        diferencia == null -> Unit
        diferencia < 0 -> Text(
            "${formatoKwh(diferencia)}: es menor que la lectura anterior",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = EcoColores.Rojo
        )
        else -> Text(
            "${formatoKwh(diferencia, conSigno = true)} desde la lectura anterior",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = EcoColores.Verde
        )
    }
}

private fun subtituloCaptura(estado: LecturaUiState) = "Lectura de ${estado.tipo.etiqueta.lowercase()}"

// ================================================================ 2. Confirmar lectura (OCR)

@Composable
fun ConfirmarLecturaScreen(viewModel: LecturaViewModel, alVolver: () -> Unit, alPaso: (PasoLectura) -> Unit) {
    val estado by viewModel.estado.collectAsState()

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Confirmar lectura", subtitulo = subtituloCaptura(estado), alVolver = alVolver)
        Contenido {
            VistaMedidor(foto = estado.foto, numero = valorParaMostrar(estado.valor))
            Aviso(
                TipoAviso.INFO,
                "Revisa el número",
                "Compáralo con la foto. Si no coincide, corrígelo antes de guardar.",
                icono = EcoIconos.ScanText
            )
            estado.mensaje?.let { Aviso(TipoAviso.ERROR, "No se guardó la lectura", it) }

            Tarjeta {
                Text("LECTURA ACTUAL", style = MaterialTheme.typography.labelSmall, color = EcoColores.TextoSuave)
                Spacer(Modifier.height(8.dp))
                if (estado.editandoValor) {
                    CampoTexto(
                        valor = estado.valor,
                        alCambiar = viewModel::alCambiarValor,
                        etiqueta = null,
                        placeholder = "Ej. 156,766.3",
                        icono = EcoIconos.Gauge,
                        error = estado.errorValor,
                        teclado = KeyboardType.Decimal,
                        accionIme = ImeAction.Done,
                        alAccionIme = viewModel::alternarEdicion
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            valorParaMostrar(estado.valor),
                            style = MaterialTheme.typography.headlineLarge,
                            fontSize = 36.sp,
                            lineHeight = 42.sp,
                            color = EcoColores.Texto
                        )
                        Text(" kWh", style = MaterialTheme.typography.titleLarge, color = EcoColores.Texto)
                        Spacer(Modifier.weight(1f))
                        ChipOpcion(
                            texto = "Editar",
                            seleccionado = false,
                            alPulsar = viewModel::alternarEdicion,
                            colores = ColoresChip.Azul,
                            icono = EcoIconos.Pencil
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                TextoDiferencia(estado)

                val otros = estado.candidatos.filter { it != estado.valor }
                if (otros.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("¿Es otro número? Toca para usarlo", style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        otros.forEach { candidato ->
                            ChipOpcion(
                                texto = valorParaMostrar(candidato),
                                seleccionado = false,
                                alPulsar = { viewModel.usarCandidato(candidato) },
                                colores = ColoresChip.Gris
                            )
                        }
                    }
                }
            }

            BotonPrincipal(
                texto = "Guardar lectura",
                icono = EcoIconos.CircleCheck,
                cargando = estado.guardando,
                alPulsar = { viewModel.guardar(alPaso) }
            )
            BotonSecundario(
                texto = "Corregir",
                icono = EcoIconos.Pencil,
                habilitado = !estado.guardando,
                alPulsar = {
                    viewModel.corregirNumero()
                    alPaso(PasoLectura.MANUAL)
                }
            )
        }
    }
}

// ================================================================ 3. No pudimos leer la foto

@Composable
fun LecturaIlegibleScreen(viewModel: LecturaViewModel, alVolver: () -> Unit, alPaso: (PasoLectura) -> Unit) {
    val estado by viewModel.estado.collectAsState()

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "No pudimos leer la foto", alVolver = alVolver)
        Contenido {
            VistaMedidor(foto = estado.foto, numero = "")
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                IconoEnCaja(EcoIconos.CircleX, EcoColores.RojoClaro, EcoColores.Rojo, tamano = 96.dp, tamanoIcono = 48.dp, radio = 28.dp)
                Spacer(Modifier.height(20.dp))
                Text(
                    "No se pudo leer el medidor",
                    style = MaterialTheme.typography.headlineMedium,
                    color = EcoColores.Texto,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Toma otra foto o captura el valor a mano. Acércate un poco, evita reflejos y mantén el teléfono recto.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = EcoColores.TextoSuave,
                    textAlign = TextAlign.Center
                )
            }
            estado.mensaje?.let { Aviso(TipoAviso.ERROR, null, it) }
            Spacer(Modifier.height(12.dp))
            BotonPrincipal(
                texto = "Tomar otra foto",
                icono = EcoIconos.Camera,
                cargando = estado.leyendo,
                alPulsar = { viewModel.tomarFoto(alPaso) }
            )
            BotonSecundario(
                texto = "Capturar a mano",
                icono = EcoIconos.Keyboard,
                habilitado = !estado.leyendo,
                alPulsar = {
                    viewModel.iniciarManual()
                    alPaso(PasoLectura.MANUAL)
                }
            )
        }
    }
}

// ================================================================ 4. Captura manual

@Composable
fun CapturaManualScreen(viewModel: LecturaViewModel, alVolver: () -> Unit, alPaso: (PasoLectura) -> Unit) {
    val estado by viewModel.estado.collectAsState()
    val anterior = estado.referencia

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Capturar a mano", subtitulo = subtituloCaptura(estado), alVolver = alVolver)
        Contenido {
            Aviso(
                TipoAviso.INFO,
                "Escribe todos los dígitos",
                "Incluye el decimal tal como aparece en el medidor (máximo 2). La unidad es kWh."
            )
            if (estado.foto != null) VistaMedidor(foto = estado.foto, numero = "")

            CampoTexto(
                valor = estado.valor,
                alCambiar = viewModel::alCambiarValor,
                etiqueta = "Lectura actual (kWh)",
                placeholder = "Ej. 156,766.3",
                icono = EcoIconos.Gauge,
                error = estado.errorValor,
                teclado = KeyboardType.Decimal,
                accionIme = ImeAction.Done,
                alAccionIme = { viewModel.guardar(alPaso) },
                habilitado = !estado.guardando
            )

            Tarjeta(modifier = Modifier.aparecer(1), relleno = 14.dp) {
                FilaInfo(
                    icono = EcoIconos.History,
                    fondoIcono = EcoColores.VerdeClaro,
                    tinteIcono = EcoColores.Verde,
                    titulo = "Lectura anterior",
                    subtitulo = anterior?.let { "${fechaHoraCorta(it.capturadaEn)} · ${it.tipo.etiqueta}" + if (it.id == 0) " · sin enviar" else "" } ?: "Aún no hay lecturas",
                    valor = anterior?.let { formatoKwh(it.valorKwh) } ?: "—"
                )
                FilaInfo(
                    icono = EcoIconos.Calculator,
                    fondoIcono = EcoColores.AzulClaro,
                    tinteIcono = EcoColores.Azul,
                    titulo = "Diferencia",
                    subtitulo = if (estado.esMenorQueAnterior) "Es menor que la anterior" else "Desde la lectura anterior",
                    valor = estado.diferencia?.let { formatoKwh(it) } ?: "—",
                    colorTitulo = if (estado.esMenorQueAnterior) EcoColores.Rojo else EcoColores.Texto
                )
            }

            Aviso(
                TipoAviso.ADVERTENCIA,
                "Revisa antes de guardar",
                "Una lectura equivocada cambia las alertas y los reportes de la escuela."
            )
            estado.mensaje?.let { Aviso(TipoAviso.ERROR, "No se guardó la lectura", it) }

            BotonPrincipal(
                texto = "Guardar lectura",
                icono = EcoIconos.Save,
                cargando = estado.guardando,
                alPulsar = { viewModel.guardar(alPaso) }
            )
            BotonTexto("Cancelar", alPulsar = alVolver, habilitado = !estado.guardando)
        }
    }
}

// ================================================================ 5. Revisar lectura (atípica)

// Se llega aquí si el número es menor que la última lectura (revisión en el teléfono) o si la API
// respondió LECTURA_ATIPICA. Se muestra la foto y el valor; si la persona confirma, se reenvía la misma
// lectura (mismo uuidCliente) con confirmada = true.
@Composable
fun RevisarLecturaScreen(
    viewModel: LecturaViewModel,
    alVolver: () -> Unit,
    alCorregir: () -> Unit,
    alPaso: (PasoLectura) -> Unit
) {
    val estado by viewModel.estado.collectAsState()
    val capturada = numeroDeTexto(estado.valor)
    val anterior = estado.referencia

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Revisar lectura", subtitulo = subtituloCaptura(estado), alVolver = alVolver)
        Contenido {
            if (estado.foto != null) {
                VistaMedidor(foto = estado.foto, numero = valorParaMostrar(estado.valor))
            } else {
                IconoEnCaja(EcoIconos.TriangleAlert, EcoColores.AmarilloClaro, EcoColores.Ambar, tamano = 96.dp, tamanoIcono = 46.dp, radio = 28.dp)
            }
            Aviso(
                TipoAviso.ADVERTENCIA,
                "Esta lectura parece fuera de lo normal",
                estado.motivoRevision ?: "Revísala antes de guardar.",
                icono = EcoIconos.TriangleAlert
            )
            Tarjeta(modifier = Modifier.aparecer(1), relleno = 14.dp) {
                FilaInfo(
                    icono = EcoIconos.Gauge,
                    fondoIcono = EcoColores.AmarilloClaro,
                    tinteIcono = EcoColores.Ambar,
                    titulo = "Capturaste",
                    subtitulo = "${estado.tipo.etiqueta} · ${estado.metodo.etiqueta}",
                    valor = capturada?.let { formatoKwh(it) } ?: "—"
                )
                FilaInfo(
                    icono = EcoIconos.History,
                    fondoIcono = EcoColores.GrisClaro,
                    tinteIcono = EcoColores.GrisOscuro,
                    titulo = "Lectura anterior",
                    subtitulo = anterior?.let { "${fechaHoraCorta(it.capturadaEn)} · ${it.tipo.etiqueta}" + if (it.id == 0) " · sin enviar" else "" } ?: "Aún no hay lecturas",
                    valor = anterior?.let { formatoKwh(it.valorKwh) } ?: "—"
                )
            }
            Text(
                "Si el número está mal, corrígelo. Si coincide con el medidor (por ejemplo, porque se cambió o se reinició), confírmalo.",
                style = MaterialTheme.typography.bodyLarge,
                color = EcoColores.TextoSuave
            )
            estado.mensaje?.let { Aviso(TipoAviso.ERROR, "No se guardó la lectura", it) }

            BotonPrincipal(
                texto = "Corregir lectura",
                icono = EcoIconos.Pencil,
                habilitado = !estado.guardando,
                alPulsar = alCorregir
            )
            if (estado.guardando) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = EcoColores.Verde, modifier = Modifier.size(32.dp))
                }
            } else {
                BotonSecundario(
                    texto = "Es correcta, guardar lectura",
                    icono = EcoIconos.FileWarning,
                    alPulsar = { viewModel.confirmarAtipica(alPaso) }
                )
            }
        }
    }
}

// ================================================================ 6. ¡Lectura guardada! (con barra inferior)

@Composable
fun LecturaGuardadaScreen(viewModel: LecturaViewModel, alVerHistorial: () -> Unit, alOtraLectura: () -> Unit) {
    val estado by viewModel.estado.collectAsState()
    val registro = estado.guardada
    val sinEnvio = estado.guardadaSinEnvio

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Sin conexión: la lectura quedó en el teléfono
            if (registro == null && sinEnvio != null) {
                Spacer(Modifier.height(12.dp))
                CabeceraResultado(
                    icono = EcoIconos.Clock,
                    titulo = "Lectura guardada en el teléfono",
                    texto = "Sin conexión. Tu lectura quedó guardada y se enviará después.",
                    fondoIcono = EcoColores.MoradoClaro,
                    tinteIcono = EcoColores.Morado
                )
                Tarjeta(modifier = Modifier.aparecer(1), fondo = EcoColores.MoradoClaro, borde = EcoColores.Morado.copy(alpha = 0.35f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("LECTURA", style = MaterialTheme.typography.labelSmall, color = EcoColores.TextoSuave, modifier = Modifier.weight(1f))
                        val (texto, fondo, tinta) = coloresPendiente(EstadoPendiente.PENDIENTE)
                        Etiqueta(texto, fondo, tinta)
                    }
                    Text(formatoKwh(sinEnvio.valorKwh), style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                    Text(
                        "${sinEnvio.tipo.etiqueta} · ${sinEnvio.metodo.etiqueta} · ${fechaHoraCorta(sinEnvio.capturadaEn)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = EcoColores.Morado
                    )
                }
                Text(
                    "El consumo y las alertas se calculan cuando la lectura llegue al servidor.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = EcoColores.TextoSuave
                )
                Spacer(Modifier.height(8.dp))
                BotonPrincipal("Volver a lecturas", alPulsar = alOtraLectura, icono = EcoIconos.Gauge)
                return@Column
            }
            if (registro == null) {
                CabeceraResultado(EcoIconos.CircleCheck, "¡Lectura guardada correctamente!", null)
                BotonPrincipal("Ver historial", alPulsar = alVerHistorial, icono = EcoIconos.History)
                return@Column
            }
            val lectura = registro.lectura
            Spacer(Modifier.height(12.dp))
            CabeceraResultado(
                icono = EcoIconos.CircleCheck,
                titulo = if (registro.duplicada) "Ya estaba registrada" else "¡Lectura guardada correctamente!",
                texto = fechaHoraCorta(lectura.capturadaEn)
            )
            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(EcoColores.VerdeClaro)
                    .border(1.dp, EcoColores.VerdeBorde, RoundedCornerShape(28.dp))
                    .padding(14.dp)
            ) {
                Tarjeta {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("LECTURA", style = MaterialTheme.typography.labelSmall, color = EcoColores.TextoSuave, modifier = Modifier.weight(1f))
                        val (fondo, tinta) = coloresTipo(lectura.tipo)
                        Etiqueta(lectura.tipo.etiqueta, fondo, tinta)
                    }
                    Text(formatoKwh(lectura.valorKwh), style = MaterialTheme.typography.headlineLarge, color = EcoColores.Texto)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        buildList {
                            add(if (lectura.metodo == MetodoLectura.OCR) "Foto" else "Manual")
                            if (lectura.esAtipica) add("confirmada como atípica")
                        }.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = EcoColores.Verde
                    )
                }
                registro.consumos.forEach { consumo ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        (if (consumo.tipo == "fin_semana") "Consumo del fin de semana: " else "Consumo de la semana de clases: ") +
                            formatoKwh(consumo.consumoKwh),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = EcoColores.Texto,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            registro.alertas.forEach { alerta ->
                Aviso(
                    TipoAviso.ADVERTENCIA,
                    if (alerta.tipo == "fantasma") "Consumo fantasma" else "Consumo excesivo",
                    alerta.mensaje.ifBlank { "Se avisó a la dirección." },
                    icono = EcoIconos.TriangleAlert
                )
            }

            Spacer(Modifier.height(8.dp))
            BotonPrincipal("Ver historial", alPulsar = alVerHistorial, icono = EcoIconos.History)
            BotonTexto("Tomar otra lectura", alPulsar = alOtraLectura)
        }
    }
}
