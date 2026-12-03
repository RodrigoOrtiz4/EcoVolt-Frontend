package com.ecovolt.app.ui.inmersiva

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.ecovolt.app.navigation.ManejadorAtras
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import com.ecovolt.app.data.repository.LecturaInmersivaRepository
import com.ecovolt.app.model.FondoLectura
import com.ecovolt.app.model.Fragmento
import com.ecovolt.app.model.PreferenciasLectura
import com.ecovolt.app.model.TamanoLectura
import com.ecovolt.app.model.TipoFragmento
import com.ecovolt.app.model.VelocidadLectura
import com.ecovolt.app.service.EstadoVoz
import com.ecovolt.app.service.LectorVoz
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.BotonCircular
import com.ecovolt.app.ui.components.BotonSecundario
import com.ecovolt.app.ui.components.ChipOpcion
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.service.aImagen
import com.ecovolt.app.ui.theme.EcoColores
import com.ecovolt.app.ui.theme.LocalReducirAnimaciones

// Colores de la hoja de lectura (no dependen del tema de la app: los elige quien lee)
private class Hoja(val fondo: Color, val texto: Color, val suave: Color, val marca: Color, val palabra: Color, val textoPalabra: Color)

private fun hojaDe(fondo: FondoLectura) = when (fondo) {
    FondoLectura.CLARO -> Hoja(Color(0xFFFFFFFF), Color(0xFF1F2937), Color(0xFF5B6472), Color(0xFFE6F4EA), Color(0xFFFFE08A), Color(0xFF1F2937))
    FondoLectura.CREMA -> Hoja(Color(0xFFFBF4E2), Color(0xFF3A2F22), Color(0xFF6E6150), Color(0xFFF1E3BE), Color(0xFFFFD66B), Color(0xFF2A2117))
    FondoLectura.OSCURO -> Hoja(Color(0xFF121A17), Color(0xFFE8EDEA), Color(0xFFA9B4AF), Color(0xFF223630), Color(0xFFFFD66B), Color(0xFF15120A))
}

// Lectura inmersiva de una lección: ocupa toda la pantalla en lugar de la lección;
// "atrás" (botón o gesto) la cierra y regresa a la lección.
@Composable
fun LecturaInmersiva(
    fragmentos: List<Fragmento>,
    imagenes: Map<String, ByteArray>,
    voz: LectorVoz?,
    repositorio: LecturaInmersivaRepository,
    alCerrar: () -> Unit
) {
    val control = remember(fragmentos) { LecturaInmersivaEstado(fragmentos, voz, repositorio) }
    LaunchedEffect(control) { if (voz != null) control.alPreparar(voz.preparar()) }
    DisposableEffect(control) { onDispose { control.cerrar() } }

    val cerrar = { control.cerrar(); alCerrar() }
    ManejadorAtras(habilitado = true, alPresionar = cerrar)
    LecturaInmersivaScreen(control, imagenes, alCerrar = cerrar)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LecturaInmersivaScreen(control: LecturaInmersivaEstado, imagenes: Map<String, ByteArray>, alCerrar: () -> Unit) {
    val estado by control.estado.collectAsState()
    val prefs by control.preferencias.collectAsState()
    var opciones by rememberSaveable { mutableStateOf(false) }
    val hoja = hojaDe(prefs.fondo)
    val lista = rememberLazyListState()
    val reducir = LocalReducirAnimaciones.current

    // El párrafo que se lee se mantiene a la vista
    LaunchedEffect(estado.actual, estado.empezo) {
        if (estado.empezo) {
            if (reducir) lista.scrollToItem(estado.actual) else lista.animateScrollToItem(estado.actual)
        }
    }

    Column(Modifier.fillMaxSize().background(hoja.fondo)) {
        // Barra de arriba
        Row(
            Modifier.fillMaxWidth().background(EcoColores.Superficie).statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BotonCircular(EcoIconos.X, "Cerrar la lectura inmersiva", alCerrar, fondo = EcoColores.GrisClaro)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Lectura inmersiva", style = MaterialTheme.typography.titleMedium, color = EcoColores.Texto,
                    modifier = Modifier.semantics { heading() })
                Text("Toca un párrafo para leer desde ahí", style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave)
            }
            BotonCircular(
                EcoIconos.Letra, if (opciones) "Ocultar opciones de lectura" else "Opciones de lectura", { opciones = !opciones },
                fondo = if (opciones) EcoColores.Verde else EcoColores.VerdeClaro,
                tinte = if (opciones) EcoColores.SobreColor else EcoColores.Texto
            )
        }
        if (opciones) Opciones(prefs, control::cambiarPreferencias)

        // Avisos de la voz
        when (estado.voz) {
            EstadoVoz.SIN_VOZ_ESPANOL -> Column(Modifier.background(EcoColores.Superficie).padding(16.dp)) {
                Aviso(TipoAviso.ADVERTENCIA, "Falta la voz en español",
                    "Descárgala en tu teléfono para escuchar la lección. Mientras, puedes leerla con estas opciones.")
                Spacer(Modifier.height(8.dp))
                var sinAjustes by remember { mutableStateOf(false) }
                BotonSecundario("Descargar la voz", alPulsar = { sinAjustes = !control.instalarVoz() }, icono = EcoIconos.Download)
                if (sinAjustes) Text("Búscala en Ajustes → Accesibilidad → Salida de texto a voz.",
                    style = MaterialTheme.typography.bodySmall, color = EcoColores.TextoSuave, modifier = Modifier.padding(top = 6.dp))
            }
            EstadoVoz.NO_DISPONIBLE -> Column(Modifier.background(EcoColores.Superficie).padding(16.dp)) {
                Aviso(TipoAviso.INFO, null, "Este teléfono no puede leer en voz alta, pero puedes usar el resto de las opciones de lectura.")
            }
            else -> Unit
        }

        // El texto
        val base = MaterialTheme.typography.bodyLarge
        LazyColumn(
            state = lista,
            modifier = Modifier.weight(1f).fillMaxWidth()
                .then(if (estado.voz == EstadoVoz.NO_DISPONIBLE || estado.voz == EstadoVoz.SIN_VOZ_ESPANOL) Modifier.navigationBarsPadding() else Modifier),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (prefs.espaciado) 22.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            itemsIndexed(control.fragmentos) { i, f ->
                val esActual = estado.empezo && i == estado.actual
                val atenuado = prefs.enfoque && estado.empezo && !esActual && f.tipo != TipoFragmento.IMAGEN
                FragmentoVista(
                    f = f,
                    estilo = estiloDe(f.tipo, base, prefs),
                    hoja = hoja,
                    resaltado = esActual,
                    palabra = if (esActual) estado.palabra else null,
                    imagenes = imagenes,
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().alpha(if (atenuado) 0.35f else 1f),
                    alPulsar = { control.irA(i) }
                )
            }
        }

        // Controles de la voz
        if (estado.voz != EstadoVoz.NO_DISPONIBLE && estado.voz != EstadoVoz.SIN_VOZ_ESPANOL) {
            Row(
                Modifier.fillMaxWidth().background(EcoColores.Superficie).navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                BotonCircular(EcoIconos.Anterior, "Párrafo anterior", control::anterior, fondo = EcoColores.GrisClaro)
                Spacer(Modifier.width(20.dp))
                if (estado.voz == EstadoVoz.PREPARANDO) {
                    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EcoColores.Verde, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                    }
                } else {
                    BotonCircular(
                        if (estado.leyendo) EcoIconos.Pausa else EcoIconos.Reproducir,
                        when {
                            estado.leyendo -> "Pausar la lectura"
                            estado.termino -> "Leer otra vez desde el principio"
                            estado.empezo -> "Seguir leyendo"
                            else -> "Leer en voz alta"
                        },
                        control::alternar,
                        fondo = EcoColores.Verde, tinte = EcoColores.SobreColor, tamano = 64.dp
                    )
                }
                Spacer(Modifier.width(20.dp))
                BotonCircular(EcoIconos.Siguiente, "Párrafo siguiente", control::siguiente, fondo = EcoColores.GrisClaro)
            }
        }
    }
}

private fun estiloDe(tipo: TipoFragmento, base: TextStyle, p: PreferenciasLectura): TextStyle {
    val tam = base.fontSize * p.tamano.escala
    val estilo = base.copy(
        fontSize = tam,
        lineHeight = tam * (if (p.espaciado) 1.9f else 1.5f),
        letterSpacing = if (p.espaciado) 0.08.em else 0.01.em
    )
    return when (tipo) {
        TipoFragmento.TITULO -> estilo.copy(fontSize = tam * 1.4f, lineHeight = tam * 1.4f * 1.3f, fontWeight = FontWeight.Bold)
        TipoFragmento.SUBTITULO -> estilo.copy(fontWeight = FontWeight.Bold)
        TipoFragmento.IMAGEN -> estilo.copy(fontSize = tam * 0.85f, lineHeight = tam * 0.85f * 1.5f)
        else -> estilo
    }
}

@Composable
private fun FragmentoVista(
    f: Fragmento,
    estilo: TextStyle,
    hoja: Hoja,
    resaltado: Boolean,
    palabra: IntRange?,
    imagenes: Map<String, ByteArray>,
    modifier: Modifier,
    alPulsar: () -> Unit
) {
    val texto = remember(f.texto, palabra, hoja) { conPalabra(f.texto, palabra, hoja) }
    val tocable = if (f.seLee) Modifier.clickable(onClickLabel = "Leer desde aquí", onClick = alPulsar) else Modifier
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (resaltado) hoja.marca else Color.Transparent)
            .then(tocable)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        when (f.tipo) {
            TipoFragmento.IMAGEN -> {
                val bytes = f.imagen?.let { imagenes[it] }
                val imagen = remember(bytes) { bytes?.aImagen() }
                if (imagen != null) {
                    Image(
                        imagen, contentDescription = f.texto.ifBlank { "Imagen de la lección" },
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(RoundedCornerShape(16.dp))
                    )
                }
                if (f.seLee) {
                    Spacer(Modifier.height(6.dp))
                    Text(texto, style = estilo, color = hoja.suave)
                }
            }
            TipoFragmento.ELEMENTO -> Row(verticalAlignment = Alignment.Top) {
                Text("•", style = estilo, color = hoja.texto)
                Spacer(Modifier.width(12.dp))
                Text(texto, style = estilo, color = hoja.texto)
            }
            TipoFragmento.NOTA -> Row(verticalAlignment = Alignment.Top) {
                Icon(
                    when (f.tono) { "consejo" -> EcoIconos.Lightbulb; "aviso" -> EcoIconos.TriangleAlert; else -> EcoIconos.Sparkles },
                    contentDescription = null, tint = hoja.suave, modifier = Modifier.padding(top = 4.dp).size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(texto, style = estilo, color = hoja.texto)
            }
            TipoFragmento.TITULO, TipoFragmento.SUBTITULO ->
                Text(texto, style = estilo, color = hoja.texto, modifier = Modifier.semantics { heading() })
            TipoFragmento.PARRAFO -> Text(texto, style = estilo, color = hoja.texto)
        }
    }
}

// Texto con la palabra que se está leyendo resaltada
private fun conPalabra(texto: String, palabra: IntRange?, hoja: Hoja): AnnotatedString = buildAnnotatedString {
    append(texto)
    if (palabra != null && !palabra.isEmpty()) {
        val inicio = palabra.first.coerceIn(0, texto.length)
        val fin = (palabra.last + 1).coerceIn(inicio, texto.length)
        if (fin > inicio) addStyle(SpanStyle(background = hoja.palabra, color = hoja.textoPalabra), inicio, fin)
    }
}

// ---------------------------------------------------------------- Opciones

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Opciones(p: PreferenciasLectura, alCambiar: (PreferenciasLectura) -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(EcoColores.Superficie).padding(horizontal = 16.dp).padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Grupo("Tamaño de letra") {
            TamanoLectura.entries.forEach { t ->
                ChipOpcion(t.etiqueta, p.tamano == t, { alCambiar(p.copy(tamano = t)) })
            }
        }
        Grupo("Fondo") {
            FondoLectura.entries.forEach { f ->
                ChipOpcion(f.etiqueta, p.fondo == f, { alCambiar(p.copy(fondo = f)) })
            }
        }
        Grupo("Velocidad de la voz") {
            VelocidadLectura.entries.forEach { v ->
                ChipOpcion(v.etiqueta, p.velocidad == v, { alCambiar(p.copy(velocidad = v)) })
            }
        }
        Interruptor("Más espacio entre letras y renglones", p.espaciado) { alCambiar(p.copy(espaciado = it)) }
        Interruptor("Enfocar el párrafo que se lee", p.enfoque) { alCambiar(p.copy(enfoque = it)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Grupo(titulo: String, contenido: @Composable () -> Unit) {
    Column {
        Text(titulo, style = MaterialTheme.typography.titleSmall, color = EcoColores.Texto)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.selectableGroup().semantics { contentDescription = titulo },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { contenido() }
    }
}

@Composable
private fun Interruptor(texto: String, activo: Boolean, alCambiar: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(value = activo, role = Role.Switch, onValueChange = alCambiar).padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = EcoColores.Texto, modifier = Modifier.weight(1f))
        Switch(
            checked = activo, onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EcoColores.SobreColor, checkedTrackColor = EcoColores.Verde,
                uncheckedThumbColor = EcoColores.Gris, uncheckedTrackColor = EcoColores.GrisClaro, uncheckedBorderColor = EcoColores.Borde
            )
        )
    }
}
