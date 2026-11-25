package com.ecovolt.app.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.ConsejoRepository
import com.ecovolt.app.data.repository.CursoRepository
import com.ecovolt.app.data.repository.GrupoRepository
import com.ecovolt.app.data.repository.LecturaRepository
import com.ecovolt.app.data.repository.PushRepository
import com.ecovolt.app.data.repository.ReporteRepository
import com.ecovolt.app.model.MomentoEvaluacion
import com.ecovolt.app.model.Rol
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.Compartidor
import com.ecovolt.app.service.LectorMedidor
import com.ecovolt.app.service.SelectorFoto
import com.ecovolt.app.ui.adaptativo.AnchoMaximo
import com.ecovolt.app.ui.adaptativo.AreaDeContenido
import com.ecovolt.app.ui.adaptativo.ContenidoCentrado
import com.ecovolt.app.ui.adaptativo.LocalAnchoContenido
import com.ecovolt.app.ui.adaptativo.LocalTamanoVentana
import com.ecovolt.app.ui.adaptativo.TamanoVentana
import com.ecovolt.app.ui.components.BarraInferior
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.ItemBarra
import com.ecovolt.app.ui.components.MenuLateral
import com.ecovolt.app.ui.components.PanelMarca
import com.ecovolt.app.ui.components.RielNavegacion
import com.ecovolt.app.ui.components.transicionPantalla
import com.ecovolt.app.ui.components.transicionPestana
import com.ecovolt.app.ui.consejos.ConsejosScreen
import com.ecovolt.app.ui.consejos.ConsejosViewModel
import com.ecovolt.app.ui.cursos.CursoDetalleScreen
import com.ecovolt.app.ui.cursos.CursosScreen
import com.ecovolt.app.ui.cursos.CursosViewModel
import com.ecovolt.app.ui.cursos.EvaluacionScreen
import com.ecovolt.app.ui.cursos.LeccionScreen
import com.ecovolt.app.ui.cursos.ResultadoEvaluacionScreen
import com.ecovolt.app.ui.grupos.GruposScreen
import com.ecovolt.app.ui.grupos.GruposViewModel
import com.ecovolt.app.ui.historial.HistorialScreen
import com.ecovolt.app.ui.historial.HistorialViewModel
import com.ecovolt.app.ui.inicio.BienvenidaScreen
import com.ecovolt.app.ui.inicio.InicioScreen
import com.ecovolt.app.ui.inicio.SplashScreen
import com.ecovolt.app.ui.lectura.CapturaManualScreen
import com.ecovolt.app.ui.lectura.ConfirmarLecturaScreen
import com.ecovolt.app.ui.lectura.LecturaGuardadaScreen
import com.ecovolt.app.ui.lectura.LecturaIlegibleScreen
import com.ecovolt.app.ui.lectura.LecturaInicioScreen
import com.ecovolt.app.ui.lectura.LecturaViewModel
import com.ecovolt.app.ui.lectura.PasoLectura
import com.ecovolt.app.ui.lectura.RevisarLecturaScreen
import com.ecovolt.app.ui.login.LoginScreen
import com.ecovolt.app.ui.login.LoginViewModel
import com.ecovolt.app.ui.login.RecuperarContrasenaScreen
import com.ecovolt.app.ui.login.RecuperarContrasenaViewModel
import com.ecovolt.app.ui.perfil.CambiarContrasenaScreen
import com.ecovolt.app.ui.perfil.CambiarContrasenaViewModel
import com.ecovolt.app.ui.perfil.ContrasenaActualizadaScreen
import com.ecovolt.app.ui.perfil.PerfilScreen
import com.ecovolt.app.ui.registro.RegistroScreen
import com.ecovolt.app.ui.registro.RegistroViewModel
import com.ecovolt.app.ui.reportes.NuevoReporteScreen
import com.ecovolt.app.ui.reportes.NuevoReporteViewModel
import com.ecovolt.app.ui.reportes.ReporteEnviadoScreen
import com.ecovolt.app.ui.reportes.ReportesScreen
import com.ecovolt.app.ui.reportes.ReportesViewModel
import com.ecovolt.app.ui.theme.EcoColores
import kotlinx.coroutines.flow.StateFlow

// Todo lo que las pantallas necesitan de fuera (repositorios y servicios de la plataforma)
class Dependencias(
    val lecturas: LecturaRepository,
    val auth: AuthRepository,
    val reportes: ReporteRepository,
    val consejos: ConsejoRepository,
    val cursos: CursoRepository,
    val grupos: GrupoRepository,
    val push: PushRepository,
    val lector: LectorMedidor,
    val selectorFoto: SelectorFoto,
    val compartidor: Compartidor
)

private const val AVISO_SESION = "Tu sesión expiró o se cerró desde otro dispositivo."

// ViewModels. Llevan el id del usuario en su `key`: viven mientras la app está abierta y así,
// si otra persona inicia sesión en el mismo teléfono, no ve los datos de la anterior.
@Composable
private fun lecturaViewModel(u: Usuario, d: Dependencias): LecturaViewModel =
    viewModel(key = "lectura-${u.id}") { LecturaViewModel(d.lector, d.lecturas) }

@Composable
private fun historialViewModel(u: Usuario, d: Dependencias): HistorialViewModel =
    viewModel(key = "historial-${u.id}") { HistorialViewModel(d.lecturas, d.compartidor) }

@Composable
private fun reportesViewModel(u: Usuario, d: Dependencias): ReportesViewModel =
    viewModel(key = "reportes-${u.id}") { ReportesViewModel(d.reportes) }

@Composable
private fun nuevoReporteViewModel(u: Usuario, d: Dependencias): NuevoReporteViewModel =
    viewModel(key = "nuevo-reporte-${u.id}") { NuevoReporteViewModel(d.selectorFoto, d.reportes) }

@Composable
private fun consejosViewModel(d: Dependencias): ConsejosViewModel =
    viewModel(key = "consejos") { ConsejosViewModel(d.consejos, d.lecturas) }

@Composable
private fun cursosViewModel(u: Usuario, d: Dependencias): CursosViewModel =
    viewModel(key = "cursos-${u.id}") { CursosViewModel(d.cursos, u.id) }

private fun itemDe(pestana: Pestana, rol: Rol): ItemBarra = when (pestana) {
    Pestana.LECTURA -> ItemBarra("Lectura", EcoIconos.ClipboardCheck)
    Pestana.HISTORIAL -> ItemBarra("Historial", EcoIconos.History)
    Pestana.INICIO -> ItemBarra("Inicio", EcoIconos.House)
    Pestana.REPORTES -> ItemBarra(if (rol.atiendeReportes) "Reportes" else "Reportar", EcoIconos.CircleAlert)
    Pestana.CURSOS -> ItemBarra("Cursos", EcoIconos.BookOpen)
    Pestana.CONSEJOS -> ItemBarra("Consejos", EcoIconos.Lightbulb)
    Pestana.PERFIL -> ItemBarra("Perfil", EcoIconos.User)
}

// Contenido + menú de pestañas. El menú cambia con el ancho de la ventana:
// abajo en celular, riel lateral en tablet y menú lateral completo en computadora.
@Composable
private fun ConNavegacion(
    usuario: Usuario,
    pestana: Pestana,
    alElegir: (Pestana) -> Unit,
    contenido: @Composable (Pestana) -> Unit
) {
    val pestanas = pestanasDe(usuario.rol)
    // El menú se queda quieto; solo el contenido de la pestaña se funde al cambiar
    val contenidoAnimado: @Composable () -> Unit = {
        AnimatedContent(targetState = pestana, transitionSpec = { transicionPestana() }, label = "pestanas") { p ->
            contenido(p)
        }
    }
    val items = pestanas.map { itemDe(it, usuario.rol) }
    val seleccionado = pestanas.indexOf(pestana).coerceAtLeast(0)
    val elegir: (Int) -> Unit = { indice -> alElegir(pestanas[indice]) }

    when (LocalTamanoVentana.current) {
        TamanoVentana.COMPACTO -> Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            AreaDeContenido(Modifier.weight(1f)) { contenidoAnimado() }
            BarraInferior(items = items, seleccionado = seleccionado, alElegir = elegir)
        }
        TamanoVentana.MEDIANO -> Row(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            RielNavegacion(items = items, seleccionado = seleccionado, alElegir = elegir)
            AreaDeContenido(Modifier.weight(1f).navigationBarsPadding()) { contenidoAnimado() }
        }
        TamanoVentana.EXPANDIDO -> Row(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            MenuLateral(
                items = items,
                seleccionado = seleccionado,
                alElegir = elegir,
                nombreUsuario = usuario.nombre,
                rolUsuario = usuario.rol.etiqueta
            )
            AreaDeContenido(Modifier.weight(1f).navigationBarsPadding()) { contenidoAnimado() }
        }
    }
}

// Atajos para centrar la pantalla con su ancho máximo en ventanas anchas
// Formularios (login, registro, contraseñas): en computadora llevan el panel verde de EcoVolt a la izquierda
@Composable
private fun Formulario(contenido: @Composable () -> Unit) {
    if (LocalAnchoContenido.current >= 960.dp) {
        Row(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
            PanelMarca(Modifier.weight(0.9f).fillMaxHeight())
            AreaDeContenido(Modifier.weight(1f).fillMaxHeight()) {
                ContenidoCentrado(AnchoMaximo.Formulario, contenido)
            }
        }
    } else {
        ContenidoCentrado(AnchoMaximo.Formulario, contenido)
    }
}
@Composable private fun Pantalla(contenido: @Composable () -> Unit) = ContenidoCentrado(AnchoMaximo.Pantalla, contenido)
@Composable private fun Tablero(contenido: @Composable () -> Unit) = ContenidoCentrado(AnchoMaximo.Tablero, contenido)

// Navegación de toda la app: decide qué pantalla se ve según la pila y si hay sesión.
@Composable
fun AppNavHost(
    d: Dependencias,
    sesionVencida: StateFlow<Boolean>,
    alAtenderSesionVencida: () -> Unit
) {
    val nav = remember { Navegador(Screen.Splash) }
    var usuario by remember { mutableStateOf(d.auth.sesionActual()) }
    var aviso by remember { mutableStateOf<String?>(null) }

    fun principal(u: Usuario, pestana: Pestana? = null) = Screen.Principal(pestana ?: pestanasDe(u.rol).first())

    fun cerrarSesion(mensaje: String?) {
        val personal = usuario?.rol != Rol.ALUMNO
        // Primero se da de baja el teléfono (necesita el token que se borra en la siguiente línea)
        d.push.darDeBaja()
        d.auth.cerrarSesion()
        usuario = null
        aviso = mensaje
        if (mensaje == null) nav.reiniciar(Screen.Bienvenida) else nav.reiniciar(Screen.Bienvenida, Screen.Login(personal))
    }

    // Notificaciones push: cada vez que hay una sesión (al entrar o al abrir la app ya con sesión)
    // se registra este teléfono en el backend para la persona que entró
    LaunchedEffect(usuario?.id) {
        if (usuario != null) d.push.registrar()
    }

    // El servidor rechazó el token (venció o se cambió la contraseña en otro dispositivo)
    val vencida by sesionVencida.collectAsState()
    LaunchedEffect(vencida) {
        if (vencida) {
            alAtenderSesionVencida()
            if (usuario != null) cerrarSesion(AVISO_SESION)
        }
    }

    // Botón "atrás": regresa en la pila; en una pestaña que no es la primera, vuelve a la primera
    val arriba = nav.actual
    val enPestanaSecundaria = arriba is Screen.Principal &&
        usuario?.let { arriba.pestana != pestanasDe(it.rol).first() } == true
    ManejadorAtras(habilitado = nav.puedeRetroceder || enPestanaSecundaria) {
        val u = usuario
        if (nav.puedeRetroceder) nav.atras() else if (u != null) nav.reemplazar(principal(u))
    }

    // Pasos de la toma de lectura: los que se repiten se reemplazan para que "atrás" tenga sentido
    val irAPaso: (PasoLectura) -> Unit = { paso ->
        val arriba = nav.actual
        when (paso) {
            PasoLectura.CONFIRMAR, PasoLectura.ILEGIBLE -> {
                val destino = if (paso == PasoLectura.CONFIRMAR) Screen.ConfirmarLectura else Screen.LecturaIlegible
                if (arriba == Screen.ConfirmarLectura || arriba == Screen.LecturaIlegible) nav.reemplazar(destino) else nav.ir(destino)
            }
            PasoLectura.MANUAL ->
                if (arriba == Screen.LecturaIlegible || arriba == Screen.RevisarLectura) nav.reemplazar(Screen.CapturaManual)
                else if (arriba != Screen.CapturaManual) nav.ir(Screen.CapturaManual)
            PasoLectura.REVISAR -> if (arriba != Screen.RevisarLectura) nav.ir(Screen.RevisarLectura)
            PasoLectura.GUARDADA -> nav.reiniciar(Screen.Principal(Pestana.LECTURA), Screen.LecturaGuardada)
        }
    }

    // Cada cambio de pantalla se anima (fundido + leve desplazamiento). Las pestañas comparten la
    // misma clave para que cambiar de pestaña no mueva el menú (ConNavegacion funde solo el contenido).
    AnimatedContent(
        targetState = nav.actual,
        contentKey = { pantalla -> if (pantalla is Screen.Principal) "principal" else pantalla },
        transitionSpec = { transicionPantalla() },
        label = "pantallas"
    ) { actual ->
        // ---------------------------------------------------------------- Pantallas sin sesión
        when (actual) {
            Screen.Splash -> {
                SplashScreen {
                    val u = usuario
                    if (u == null) nav.reiniciar(Screen.Bienvenida) else nav.reiniciar(principal(u))
                }
                return@AnimatedContent
            }
            Screen.Bienvenida -> {
                BienvenidaScreen(
                    alEntrarPersonal = { nav.ir(Screen.Login(personal = true)) },
                    alEntrarAlumno = { nav.ir(Screen.Login(personal = false)) }
                )
                return@AnimatedContent
            }
            is Screen.Login -> {
                val vm = viewModel(key = "login") { LoginViewModel(d.auth) }
                Formulario { LoginScreen(
                    viewModel = vm,
                    personal = actual.personal,
                    aviso = aviso,
                    alVolver = {
                        vm.limpiar()
                        aviso = null
                        if (nav.puedeRetroceder) nav.atras() else nav.reiniciar(Screen.Bienvenida)
                    },
                    alIrARegistro = { nav.ir(Screen.Registro) },
                    alRecuperar = { nav.ir(Screen.RecuperarContrasena) },
                    alEntrar = { u ->
                        usuario = u
                        aviso = null
                        nav.reiniciar(principal(u))
                    }
                ) }
                return@AnimatedContent
            }
            Screen.Registro -> {
                val vm = viewModel(key = "registro") { RegistroViewModel(d.auth) }
                Formulario {
                    RegistroScreen(
                        viewModel = vm,
                        alVolverALogin = {
                            vm.limpiar()
                            nav.atras()
                        }
                    ) { u ->
                        vm.limpiar()
                        usuario = u
                        nav.reiniciar(principal(u))
                    }
                }
                return@AnimatedContent
            }
            Screen.RecuperarContrasena -> {
                val vm = viewModel(key = "recuperar") { RecuperarContrasenaViewModel(d.auth) }
                Formulario {
                    RecuperarContrasenaScreen(
                        viewModel = vm,
                        alVolver = {
                            vm.limpiar()
                            nav.atras()
                        },
                        alRecuperada = { nav.reiniciar(Screen.Bienvenida, Screen.ContrasenaActualizada(personal = false)) }
                    )
                }
                return@AnimatedContent
            }
            is Screen.ContrasenaActualizada -> {
                Formulario {
                    ContrasenaActualizadaScreen {
                        nav.reiniciar(Screen.Bienvenida, Screen.Login(actual.personal))
                    }
                }
                return@AnimatedContent
            }
            else -> Unit
        }

        // ---------------------------------------------------------------- Pantallas con sesión
        val u = usuario
        if (u == null) {
            // Solo si esta es la pantalla de verdad (no la que se está desvaneciendo al cerrar sesión)
            LaunchedEffect(Unit) { if (nav.actual == actual) nav.reiniciar(Screen.Bienvenida) }
            return@AnimatedContent
        }

        when (actual) {
            is Screen.Principal -> ConNavegacion(u, actual.pestana, alElegir = { nav.reemplazar(Screen.Principal(it)) }) { pestana ->
                // Lectura y Perfil son de una sola columna; las demás acomodan columnas si hay espacio
                val ancho = if (pestana == Pestana.LECTURA || pestana == Pestana.PERFIL) AnchoMaximo.Pantalla else AnchoMaximo.Tablero
                ContenidoCentrado(ancho) { when (pestana) {
                    Pestana.LECTURA -> LecturaInicioScreen(lecturaViewModel(u, d), u, irAPaso)
                    Pestana.HISTORIAL -> HistorialScreen(historialViewModel(u, d), subtitulo = u.rol.etiqueta)
                    Pestana.INICIO -> InicioScreen(
                        usuario = u,
                        viewModel = historialViewModel(u, d),
                        alReportar = { nav.ir(Screen.NuevoReporte) },
                        alVerConsejos = { nav.reemplazar(Screen.Principal(Pestana.CONSEJOS)) }
                    )
                    Pestana.REPORTES -> ReportesScreen(u, reportesViewModel(u, d), alNuevoReporte = { nav.ir(Screen.NuevoReporte) })
                    Pestana.CURSOS -> CursosScreen(cursosViewModel(u, d), alAbrirCurso = { nav.ir(Screen.CursoDetalle(it)) })
                    Pestana.CONSEJOS -> ConsejosScreen(consejosViewModel(d))
                    Pestana.PERFIL -> PerfilScreen(
                        usuario = u,
                        alCambiarContrasena = { nav.ir(Screen.CambiarContrasena) },
                        alVerConsejos = if (Pestana.CONSEJOS in pestanasDe(u.rol)) null else { { nav.ir(Screen.Consejos) } },
                        alVerCursos = if (Pestana.CURSOS in pestanasDe(u.rol)) null else { { nav.ir(Screen.Cursos) } },
                        alVerGrupos = if (u.rol.administraGrupos) { { nav.ir(Screen.Grupos) } } else null,
                        alCerrarSesion = { cerrarSesion(null) }
                    )
                } }
            }

            Screen.ConfirmarLectura -> Pantalla { ConfirmarLecturaScreen(lecturaViewModel(u, d), alVolver = nav::atras, alPaso = irAPaso) }
            Screen.LecturaIlegible -> Pantalla { LecturaIlegibleScreen(lecturaViewModel(u, d), alVolver = nav::atras, alPaso = irAPaso) }
            Screen.CapturaManual -> Pantalla { CapturaManualScreen(lecturaViewModel(u, d), alVolver = nav::atras, alPaso = irAPaso) }
            Screen.RevisarLectura -> Pantalla {
                RevisarLecturaScreen(
                    viewModel = lecturaViewModel(u, d),
                    alVolver = nav::atras,
                    alCorregir = { irAPaso(PasoLectura.MANUAL) },
                    alPaso = irAPaso
                )
            }
            Screen.LecturaGuardada -> ConNavegacion(u, Pestana.LECTURA, alElegir = { nav.reiniciar(Screen.Principal(it)) }) { _ ->
                Pantalla {
                    LecturaGuardadaScreen(
                        viewModel = lecturaViewModel(u, d),
                        alVerHistorial = { nav.reiniciar(Screen.Principal(Pestana.HISTORIAL)) },
                        alOtraLectura = { nav.reiniciar(Screen.Principal(Pestana.LECTURA)) }
                    )
                }
            }

            Screen.NuevoReporte -> Pantalla {
                NuevoReporteScreen(
                    viewModel = nuevoReporteViewModel(u, d),
                    alVolver = nav::atras,
                    alEnviar = { reporte -> nav.reemplazar(Screen.ReporteEnviado(reporte)) }
                )
            }
            is Screen.ReporteEnviado -> Pantalla {
                ReporteEnviadoScreen(
                    reporte = actual.reporte,
                    alVerReportes = { nav.reiniciar(Screen.Principal(Pestana.REPORTES)) },
                    alVolverAlInicio = { nav.reiniciar(principal(u)) }
                )
            }

            Screen.Consejos -> Tablero { ConsejosScreen(consejosViewModel(d), alVolver = nav::atras) }

            // Cursos. Evaluaciones, resultados y lecciones se reemplazan entre sí para que "atrás"
            // siempre regrese al detalle del curso.
            Screen.Cursos -> Tablero {
                CursosScreen(
                    viewModel = cursosViewModel(u, d),
                    alAbrirCurso = { nav.ir(Screen.CursoDetalle(it)) },
                    alVolver = nav::atras
                )
            }
            is Screen.CursoDetalle -> Pantalla {
                CursoDetalleScreen(
                    viewModel = cursosViewModel(u, d),
                    cursoId = actual.cursoId,
                    alVolver = nav::atras,
                    alIniciarEvaluacion = { momento -> nav.ir(Screen.Evaluacion(actual.cursoId, momento)) },
                    alAbrirLeccion = { leccionId -> nav.ir(Screen.Leccion(actual.cursoId, leccionId)) },
                    alVerResultado = { nav.ir(Screen.ResultadoEvaluacion(actual.cursoId, MomentoEvaluacion.FINAL)) }
                )
            }
            is Screen.Evaluacion -> Pantalla {
                EvaluacionScreen(
                    viewModel = cursosViewModel(u, d),
                    cursoId = actual.cursoId,
                    momento = actual.momento,
                    alSalir = nav::atras,
                    alTerminar = { nav.reemplazar(Screen.ResultadoEvaluacion(actual.cursoId, actual.momento)) }
                )
            }
            is Screen.ResultadoEvaluacion -> Pantalla {
                val vm = cursosViewModel(u, d)
                ResultadoEvaluacionScreen(
                    viewModel = vm,
                    cursoId = actual.cursoId,
                    momento = actual.momento,
                    alEmpezarLecciones = {
                        val primera = vm.estado.value.curso(actual.cursoId)?.lecciones?.firstOrNull()
                        if (primera != null) nav.reemplazar(Screen.Leccion(actual.cursoId, primera.id)) else nav.atras()
                    },
                    alVolverAlCurso = nav::atras
                )
            }
            is Screen.Leccion -> Pantalla {
                val vm = cursosViewModel(u, d)
                LeccionScreen(
                    viewModel = vm,
                    cursoId = actual.cursoId,
                    leccionId = actual.leccionId,
                    alVolver = nav::atras,
                    alIrALeccion = { leccionId -> nav.reemplazar(Screen.Leccion(actual.cursoId, leccionId)) },
                    alIrAEvaluacionFinal = {
                        // Si se saltó alguna lección, primero se manda a la que falta
                        val estado = vm.estado.value
                        val vistas = estado.progreso[actual.cursoId]?.leccionesCompletadas.orEmpty()
                        val pendiente = estado.curso(actual.cursoId)?.lecciones?.firstOrNull { it.id !in vistas }
                        if (pendiente != null) {
                            nav.reemplazar(Screen.Leccion(actual.cursoId, pendiente.id))
                        } else {
                            nav.reemplazar(Screen.Evaluacion(actual.cursoId, MomentoEvaluacion.FINAL))
                        }
                    }
                )
            }

            Screen.CambiarContrasena -> Formulario {
                val vm = viewModel(key = "contrasena-${u.id}") { CambiarContrasenaViewModel(d.auth) }
                CambiarContrasenaScreen(
                    viewModel = vm,
                    alVolver = {
                        vm.limpiar()
                        nav.atras()
                    },
                    alCambiada = {
                        // El servidor ya cerró todas las sesiones y el repositorio borró la de este teléfono
                        val personal = u.rol != Rol.ALUMNO
                        usuario = null
                        nav.reiniciar(Screen.Bienvenida, Screen.ContrasenaActualizada(personal))
                    },
                    alSesionVencida = { cerrarSesion(AVISO_SESION) }
                )
            }

            Screen.Grupos -> {
                if (!u.rol.administraGrupos) {
                    LaunchedEffect(Unit) { nav.atras() }
                } else {
                    val vm = viewModel(key = "grupos-${u.id}") { GruposViewModel(d.grupos) }
                    Pantalla { GruposScreen(viewModel = vm, mostrarDocente = u.rol == Rol.DIRECTOR, alVolver = nav::atras) }
                }
            }

            // Las pantallas sin sesión ya se atendieron arriba
            Screen.Splash, Screen.Bienvenida, Screen.Registro, Screen.RecuperarContrasena,
            is Screen.Login, is Screen.ContrasenaActualizada -> Unit
        }
    }
}
