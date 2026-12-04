package com.ecovolt.app.ui.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ecovolt.app.model.Rol
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.ui.components.aparecer
import com.ecovolt.app.ui.components.Aviso
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.LogoGoogle
import com.ecovolt.app.ui.components.TipoAviso
import com.ecovolt.app.ui.components.EncabezadoPantalla
import com.ecovolt.app.ui.components.Etiqueta
import com.ecovolt.app.ui.components.FilaInfo
import com.ecovolt.app.ui.components.Separador
import com.ecovolt.app.ui.components.Tarjeta
import com.ecovolt.app.ui.components.TituloSeccion
import com.ecovolt.app.ui.theme.EcoColores

// Colores de la etiqueta de cada rol (los mismos de los chips del login)
fun coloresRol(rol: Rol): Pair<Color, Color> = when (rol) {
    Rol.RESPONSABLE_LECTURA -> EcoColores.VerdeClaro to EcoColores.Verde
    Rol.ADMINISTRATIVO -> EcoColores.AzulClaro to EcoColores.Azul
    Rol.OPERATIVO -> EcoColores.RojoClaro to EcoColores.Rojo
    Rol.DOCENTE -> EcoColores.MoradoClaro to EcoColores.Morado
    Rol.ALUMNO -> EcoColores.AmarilloClaro to EcoColores.Ambar
}

// "Ana López" → "AL"
private fun iniciales(nombre: String): String =
    nombre.trim().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

@Composable
fun PerfilScreen(
    usuario: Usuario,
    mensaje: String?,                      // "¡Datos guardados correctamente!" al volver de una edición
    alEditarPerfil: () -> Unit,
    alCambiarContrasena: () -> Unit,
    alVerConsejos: (() -> Unit)?,
    alCerrarSesion: () -> Unit,
    alVerAvisos: () -> Unit = {},
    avisosSinLeer: Int = 0,
    alAccesibilidad: () -> Unit = {},
    // Solo alumnos: cambiarse a otro grupo con el código del docente
    alCambiarGrupo: (() -> Unit)? = null,
    // Solo Administrativo: restaurar un respaldo de la escuela
    alRespaldos: (() -> Unit)? = null,
    // Google (migración 012): null = la API no lo tiene configurado y la cuenta no está vinculada
    google: EstadoGoogle? = null,
    alVincularGoogle: () -> Unit = {},
    alDesvincularGoogle: () -> Unit = {}
) {
    var confirmarSalida by remember { mutableStateOf(false) }
    var confirmarDesvincular by remember { mutableStateOf(false) }
    var verAcercaDe by remember { mutableStateOf(false) }
    val (fondoRol, tintaRol) = coloresRol(usuario.rol)
    val flecha: @Composable () -> Unit = { Icon(EcoIconos.ChevronRight, contentDescription = null, tint = EcoColores.TextoSuave) }

    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        EncabezadoPantalla(titulo = "Perfil", subtitulo = "Tu cuenta de EcoVolt")
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            mensaje?.let { Aviso(TipoAviso.EXITO, null, it) }
            google?.error?.let { Aviso(TipoAviso.ERROR, "Cuenta de Google", it) }
            Tarjeta {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier.size(88.dp).clip(CircleShape).background(fondoRol),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(iniciales(usuario.nombreCompleto), style = MaterialTheme.typography.headlineLarge, color = tintaRol)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(usuario.nombreCompleto, style = MaterialTheme.typography.headlineSmall, color = EcoColores.Texto, textAlign = TextAlign.Center)
                    Text(usuario.correo, style = MaterialTheme.typography.bodyLarge, color = EcoColores.TextoSuave, textAlign = TextAlign.Center)
                    usuario.institucion?.let {
                        Text(it.nombre, style = MaterialTheme.typography.bodyMedium, color = EcoColores.TextoSuave, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(10.dp))
                    Etiqueta(usuario.etiquetaRol, fondoRol, tintaRol)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        usuario.rol.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = EcoColores.TextoSuave,
                        textAlign = TextAlign.Center
                    )
                }
            }

            TituloSeccion("Cuenta", modifier = Modifier.aparecer(1))
            Tarjeta(modifier = Modifier.aparecer(2), relleno = 12.dp) {
                FilaInfo(
                    icono = EcoIconos.User,
                    fondoIcono = EcoColores.AzulClaro,
                    tinteIcono = EcoColores.Azul,
                    titulo = "Mis datos",
                    subtitulo = "Nombre, apellido y teléfono",
                    alPulsar = alEditarPerfil,
                    alFinal = flecha
                )
                if (alCambiarGrupo != null) {
                    Separador(Modifier.padding(vertical = 2.dp))
                    FilaInfo(
                        icono = EcoIconos.UserPlus,
                        fondoIcono = EcoColores.AmarilloClaro,
                        tinteIcono = EcoColores.Ambar,
                        titulo = "Cambiar de grupo",
                        subtitulo = "Con el código que te da tu docente; tus puntos se van contigo",
                        alPulsar = alCambiarGrupo,
                        alFinal = flecha
                    )
                }
                Separador(Modifier.padding(vertical = 2.dp))
                if (usuario.tieneContrasena) {
                    FilaInfo(
                        icono = EcoIconos.KeyRound,
                        fondoIcono = EcoColores.VerdeClaro,
                        tinteIcono = EcoColores.Verde,
                        titulo = "Cambiar contraseña",
                        subtitulo = "Mínimo 8 caracteres, una mayúscula, un número y un carácter especial",
                        alPulsar = alCambiarContrasena,
                        alFinal = flecha
                    )
                } else {
                    // Cuenta creada con Google (migración 013): no hay contraseña que cambiar
                    FilaInfo(
                        icono = EcoIconos.KeyRound,
                        fondoIcono = EcoColores.AzulClaro,
                        tinteIcono = EcoColores.Azul,
                        titulo = "Contraseña",
                        subtitulo = "Tu cuenta entra con Google y no tiene contraseña, así que aquí no puedes cambiarla ni restablecerla. " +
                            "Si necesitas una, cierra sesión y usa «¿Olvidaste tu contraseña?»: te enviamos un código a tu correo."
                    )
                }
                if (google != null) {
                    Separador(Modifier.padding(vertical = 2.dp))
                    FilaInfo(
                        icono = LogoGoogle,
                        fondoIcono = EcoColores.Superficie,
                        tinteIcono = Color.Unspecified,
                        titulo = "Cuenta de Google",
                        subtitulo = when {
                            google.cargando -> "Un momento..."
                            usuario.googleCorreo != null && !usuario.tieneContrasena ->
                                "${usuario.googleCorreo}. Es tu forma de entrar, por eso no se puede desvincular."
                            usuario.googleCorreo != null -> "Vinculada con ${usuario.googleCorreo}"
                            else -> "Vincúlala para entrar sin escribir tu contraseña"
                        },
                        // Sin contraseña, desvincular la dejaría sin forma de entrar
                        alPulsar = if (google.cargando || (usuario.googleCorreo != null && !usuario.tieneContrasena)) null else {
                            { if (usuario.googleCorreo != null) confirmarDesvincular = true else alVincularGoogle() }
                        },
                        alFinal = if (usuario.googleCorreo != null && !usuario.tieneContrasena) null else flecha
                    )
                }
                Separador(Modifier.padding(vertical = 2.dp))
                FilaInfo(
                    icono = EcoIconos.Bell,
                    fondoIcono = EcoColores.RojoClaro,
                    tinteIcono = EcoColores.Rojo,
                    titulo = "Avisos",
                    subtitulo = when (avisosSinLeer) {
                        0 -> "Reportes, alertas y recordatorios"
                        1 -> "1 sin leer"
                        else -> "$avisosSinLeer sin leer"
                    },
                    alPulsar = alVerAvisos,
                    alFinal = flecha
                )
                if (alVerConsejos != null) {
                    Separador(Modifier.padding(vertical = 2.dp))
                    FilaInfo(
                        icono = EcoIconos.Lightbulb,
                        fondoIcono = EcoColores.AmarilloClaro,
                        tinteIcono = EcoColores.Ambar,
                        titulo = "Consejos de ahorro",
                        subtitulo = "Para la escuela y el hogar",
                        alPulsar = alVerConsejos,
                        alFinal = flecha
                    )
                }
                Separador(Modifier.padding(vertical = 2.dp))
                FilaInfo(
                    icono = EcoIconos.Accesibilidad,
                    fondoIcono = EcoColores.VerdeClaro,
                    tinteIcono = EcoColores.Verde,
                    titulo = "Accesibilidad",
                    subtitulo = "Tamaño de letra, modo oscuro y contraste",
                    alPulsar = alAccesibilidad,
                    alFinal = flecha
                )
                if (alRespaldos != null) {
                    Separador(Modifier.padding(vertical = 2.dp))
                    FilaInfo(
                        icono = EcoIconos.History,
                        fondoIcono = EcoColores.AzulClaro,
                        tinteIcono = EcoColores.Azul,
                        titulo = "Respaldos",
                        subtitulo = "Copias de cada noche de tu escuela",
                        alPulsar = alRespaldos,
                        alFinal = flecha
                    )
                }
                Separador(Modifier.padding(vertical = 2.dp))
                FilaInfo(
                    icono = EcoIconos.CircleHelp,
                    fondoIcono = EcoColores.AzulClaro,
                    tinteIcono = EcoColores.Azul,
                    titulo = "Acerca de EcoVolt",
                    subtitulo = "Versión 1.0",
                    alPulsar = { verAcercaDe = true },
                    alFinal = flecha
                )
            }

            Tarjeta(modifier = Modifier.aparecer(3), relleno = 12.dp) {
                FilaInfo(
                    icono = EcoIconos.LogOut,
                    fondoIcono = EcoColores.RojoClaro,
                    tinteIcono = EcoColores.Rojo,
                    titulo = "Cerrar sesión",
                    colorTitulo = EcoColores.Rojo,
                    alPulsar = { confirmarSalida = true }
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Cerrar sesión?", style = MaterialTheme.typography.headlineSmall) },
            text = { Text("Tendrás que volver a escribir tu correo y tu contraseña para entrar.", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSalida = false
                    alCerrarSesion()
                }) {
                    Text("Cerrar sesión", style = MaterialTheme.typography.titleMedium, color = EcoColores.Rojo)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.TextoSuave)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }

    if (confirmarDesvincular) {
        AlertDialog(
            onDismissRequest = { confirmarDesvincular = false },
            title = { Text("¿Desvincular Google?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Ya no podrás entrar con ${usuario.googleCorreo ?: "tu cuenta de Google"}. Seguirás entrando con tu correo y tu contraseña.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarDesvincular = false
                    alDesvincularGoogle()
                }) {
                    Text("Desvincular", style = MaterialTheme.typography.titleMedium, color = EcoColores.Rojo)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDesvincular = false }) {
                    Text("Cancelar", style = MaterialTheme.typography.titleMedium, color = EcoColores.TextoSuave)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }

    if (verAcercaDe) {
        AlertDialog(
            onDismissRequest = { verAcercaDe = false },
            title = { Text("EcoVolt ⚡", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    "Sistema de gestión y ahorro de energía para escuelas: lecturas del medidor con la cámara, " +
                        "reportes de desperdicio y consejos de ahorro.\n\nVersión 1.0",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                TextButton(onClick = { verAcercaDe = false }) {
                    Text("Cerrar", style = MaterialTheme.typography.titleMedium, color = EcoColores.Verde)
                }
            },
            containerColor = EcoColores.Superficie
        )
    }
}

// Estado de la fila "Cuenta de Google" del perfil
data class EstadoGoogle(val cargando: Boolean = false, val error: String? = null)
