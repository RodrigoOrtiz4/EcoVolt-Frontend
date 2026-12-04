package com.ecovolt.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.rememberCoroutineScope
import com.ecovolt.app.data.remote.AvisoApi
import com.ecovolt.app.data.remote.SolicitudesApi
import com.ecovolt.app.data.repository.LecturaInmersivaRepository
import com.ecovolt.app.service.LectorVoz
import com.ecovolt.app.ui.solicitudes.SolicitudesScreen
import com.ecovolt.app.ui.respaldos.RespaldosScreen
import com.ecovolt.app.ui.respaldos.RespaldosViewModel
import com.ecovolt.app.data.remote.RespaldosApi
import com.ecovolt.app.ui.solicitudes.SolicitudesViewModel
import com.ecovolt.app.data.repository.AprendizajeRepository
import com.ecovolt.app.data.repository.AuthRepository
import com.ecovolt.app.data.repository.EstadoSesion
import com.ecovolt.app.data.repository.LecturaRepository
import com.ecovolt.app.data.repository.PushRepository
import com.ecovolt.app.data.repository.ReporteRepository
import com.ecovolt.app.data.repository.Sincronizador
import com.ecovolt.app.model.PasoCurso
import com.ecovolt.app.model.Rol
import com.ecovolt.app.model.Usuario
import com.ecovolt.app.service.LectorMedidor
import com.ecovolt.app.service.InicioGoogle
import com.ecovolt.app.service.ResultadoGoogle
import com.ecovolt.app.service.SelectorFoto
import com.ecovolt.app.ui.alumno.GruposDocenteViewModel
import com.ecovolt.app.ui.alumno.PosicionesScreen
import com.ecovolt.app.ui.alumno.PosicionesViewModel
import com.ecovolt.app.ui.alumno.EnviarRetoScreen
import com.ecovolt.app.ui.alumno.EnviarRetoViewModel
import com.ecovolt.app.ui.alumno.RetosScreen
import com.ecovolt.app.ui.alumno.RetosViewModel
import com.ecovolt.app.ui.alumno.UnirseGrupoScreen
import com.ecovolt.app.ui.alumno.UnirseGrupoViewModel
import com.ecovolt.app.ui.avisos.AvisosScreen
import com.ecovolt.app.ui.avisos.AvisosViewModel
import com.ecovolt.app.ui.components.BarraInferior
import com.ecovolt.app.ui.components.EcoIconos
import com.ecovolt.app.ui.components.ItemBarra
import com.ecovolt.app.ui.consejos.ConsejosScreen
import com.ecovolt.app.ui.consejos.ConsejosViewModel
import com.ecovolt.app.ui.cursos.CursoDetalleScreen
import com.ecovolt.app.ui.cursos.EvaluacionScreen
import com.ecovolt.app.ui.cursos.EvaluacionViewModel
import com.ecovolt.app.ui.cursos.LeccionScreen
import com.ecovolt.app.ui.cursos.LeccionViewModel
import com.ecovolt.app.ui.cursos.CursosScreen
import com.ecovolt.app.ui.cursos.MisCursosViewModel
import com.ecovolt.app.ui.cursos.ResultadoEvaluacionScreen
import com.ecovolt.app.ui.historial.HistorialScreen
import com.ecovolt.app.ui.historial.HistorialViewModel
import com.ecovolt.app.ui.inicio.BienvenidaScreen
import com.ecovolt.app.ui.inicio.InicioAlumnoScreen
import com.ecovolt.app.ui.inicio.InicioDocenteScreen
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
import com.ecovolt.app.ui.perfil.EstadoGoogle
import com.ecovolt.app.ui.perfil.CambiarContrasenaViewModel
import com.ecovolt.app.ui.perfil.ContrasenaActualizadaScreen
import com.ecovolt.app.ui.perfil.EditarPerfilScreen
import com.ecovolt.app.ui.perfil.EditarPerfilViewModel
import com.ecovolt.app.ui.perfil.PerfilScreen
import com.ecovolt.app.ui.registro.RegistroScreen
import com.ecovolt.app.ui.registro.RegistroViewModel
import com.ecovolt.app.ui.reportes.NuevoReporteScreen
import com.ecovolt.app.ui.reportes.ReporteDetalleScreen
import com.ecovolt.app.ui.reportes.ReporteDetalleViewModel
import com.ecovolt.app.ui.reportes.NuevoReporteViewModel
import com.ecovolt.app.ui.reportes.ReporteEnviadoScreen
import com.ecovolt.app.ui.reportes.ReportesScreen
import com.ecovolt.app.ui.reportes.ReportesViewModel
import com.ecovolt.app.ui.components.transicionPantalla
import com.ecovolt.app.ui.components.transicionPestana
import com.ecovolt.app.ui.theme.EcoColores
import com.ecovolt.app.ui.theme.LocalReducirAnimaciones
import com.ecovolt.app.ui.perfil.AccesibilidadScreen
import com.ecovolt.app.data.repository.AccesibilidadRepository
import com.ecovolt.app.data.repository.ResultadoGuardado
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Todo lo que las pantallas necesitan de fuera (repositorios y servicios de la plataforma)
class Dependencias(
    val lecturas: LecturaRepository,
    val auth: AuthRepository,
    val reportes: ReporteRepository,
    val aprendizaje: AprendizajeRepository,
    val avisos: AvisoApi,
    val solicitudes: SolicitudesApi,
    val respaldos: RespaldosApi,
    val push: PushRepository,
    val lector: LectorMedidor,
    val selectorFoto: SelectorFoto,
    val google: InicioGoogle?,                 // null en plataformas sin inicio con Google
    val sincronizador: Sincronizador,
    val accesibilidad: AccesibilidadRepository,
    val voz: LectorVoz? = null,                // null en plataformas sin lectura en voz alta
    val lecturaInmersiva: LecturaInmersivaRepository
)

private const val AVISO_SESION = "Tu sesión expiró o se cerró desde otro dispositivo."

// ViewModels. Llevan el id del usuario en su `key`: viven mientras la app está abierta y así,
// si otra persona inicia sesión en el mismo teléfono, no ve los datos de la anterior.
@Composable
private fun lecturaViewModel(u: Usuario, d: Dependencias): LecturaViewModel =
    viewModel(key = "lectura-${u.id}") { LecturaViewModel(d.lector, d.lecturas) }

@Composable
private fun historialViewModel(u: Usuario, d: Dependencias): HistorialViewModel =
    viewModel(key = "historial-${u.id}") { HistorialViewModel(d.lecturas) }

@Composable
private fun reportesViewModel(u: Usuario, d: Dependencias): ReportesViewModel =
    viewModel(key = "reportes-${u.id}") { ReportesViewModel(d.reportes, gestiona = u.rol.atiendeReportes) }

@Composable
private fun nuevoReporteViewModel(u: Usuario, d: Dependencias): NuevoReporteViewModel =
    viewModel(key = "nuevo-reporte-${u.id}") { NuevoReporteViewModel(d.selectorFoto, d.reportes) }

@Composable
private fun consejosViewModel(u: Usuario, d: Dependencias): ConsejosViewModel =
    viewModel(key = "consejos-${u.id}") { ConsejosViewModel(d.aprendizaje) }

@Composable
private fun avisosViewModel(u: Usuario, d: Dependencias): AvisosViewModel =
    viewModel(key = "avisos-${u.id}") { AvisosViewModel(d.avisos) }

@Composable
private fun solicitudesViewModel(u: Usuario, d: Dependencias): SolicitudesViewModel =
    viewModel(key = "solicitudes-${u.id}") { SolicitudesViewModel(d.solicitudes) }

@Composable
private fun misCursosViewModel(u: Usuario, d: Dependencias): MisCursosViewModel =
    viewModel(key = "cursos-${u.id}") { MisCursosViewModel(d.aprendizaje) }

// La evaluación y su resultado comparten el mismo ViewModel (el resultado lee lo que se envió).
// "vez" cambia cada vez que se abre, para que empiece con la evaluación que toca ahora.
@Composable
private fun evaluacionViewModel(u: Usuario, d: Dependencias, cursoId: Int, vez: Int): EvaluacionViewModel =
    viewModel(key = "evaluacion-$cursoId-$vez-${u.id}") { EvaluacionViewModel(d.aprendizaje, cursoId) }

@Composable
private fun retosViewModel(u: Usuario, d: Dependencias): RetosViewModel =
    viewModel(key = "retos-${u.id}") { RetosViewModel(d.aprendizaje) }

@Composable
private fun gruposDocenteViewModel(u: Usuario, d: Dependencias): GruposDocenteViewModel =
    viewModel(key = "grupos-${u.id}") { GruposDocenteViewModel(d.aprendizaje) }

private fun itemDe(pestana: Pestana, rol: Rol): ItemBarra = when (pestana) {
    Pestana.LECTURA -> ItemBarra("Lectura", EcoIconos.ClipboardCheck)
    Pestana.HISTORIAL -> ItemBarra("Historial", EcoIconos.History)
    Pestana.INICIO -> ItemBarra("Inicio", EcoIconos.House)
    Pestana.REPORTES -> ItemBarra(if (rol.atiendeReportes) "Reportes" else "Reportar", EcoIconos.CircleAlert)
    Pestana.CUENTAS -> ItemBarra("Cuentas", EcoIconos.UserPlus)
    Pestana.CURSOS -> ItemBarra("Cursos", EcoIconos.BookOpen)
    Pestana.RETOS -> ItemBarra("Retos", EcoIconos.ListChecks)
    Pestana.CONSEJOS -> ItemBarra("Consejos", EcoIconos.Lightbulb)
    Pestana.PERFIL -> ItemBarra("Perfil", EcoIconos.User)
}

// Contenido + menú inferior
@Composable
private fun ConBarraInferior(
    usuario: Usuario,
    pestana: Pestana,
    alElegir: (Pestana) -> Unit,
    contenido: @Composable (Pestana) -> Unit
) {
    val pestanas = pestanasDe(usuario.rol)
    val reducir = LocalReducirAnimaciones.current
    Column(Modifier.fillMaxSize().background(EcoColores.Fondo)) {
        Box(Modifier.weight(1f)) {
            AnimatedContent(
                targetState = pestana,
                transitionSpec = { transicionPestana(reducir) },
                label = "pestanas"
            ) { p -> contenido(p) }
        }
        BarraInferior(
            items = pestanas.map { itemDe(it, usuario.rol) },
            seleccionado = pestanas.indexOf(pestana).coerceAtLeast(0),
            alElegir = { indice -> alElegir(pestanas[indice]) }
        )
    }
}

// Navegación de toda la app: decide qué pantalla se ve según la pila y si hay sesión.
@Composable
fun AppNavHost(
    d: Dependencias,
    sesionVencida: StateFlow<Boolean>,
    alAtenderSesionVencida: () -> Unit
) {
    val nav = remember { Navegador(Screen.Splash) }
    val alcance = rememberCoroutineScope()
    var usuario by remember { mutableStateOf(d.auth.sesionActual()) }
    var aviso by remember { mutableStateOf<String?>(null) }
    // Mensaje de éxito que muestra Perfil al volver de editar algo ("¡Datos guardados correctamente!")
    var mensajePerfil by remember { mutableStateOf<String?>(null) }
    // Mensaje de éxito en el inicio del alumno ("¡Ya eres parte del grupo!")
    var mensajeInicio by remember { mutableStateOf<String?>(null) }
    var vecesEvaluacion by remember { mutableStateOf(0) }
    // Fila "Cuenta de Google" del perfil: ID de cliente (null = Google no configurado) y su estado
    var clienteGoogle by remember { mutableStateOf<String?>(null) }
    var estadoGoogle by remember { mutableStateOf(EstadoGoogle()) }

    // Al abrir la app se confirma con la API que la sesión guardada sigue sirviendo
    var estadoInicial by remember { mutableStateOf<EstadoSesion?>(null) }
    var splashTerminado by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { estadoInicial = d.auth.validarSesion() }

    fun principal(u: Usuario, pestana: Pestana? = null) = Screen.Principal(pestana ?: pestanasDe(u.rol).first())

    // Después de iniciar sesión (con contraseña, con Google o al crear la cuenta)
    fun entrar(u: Usuario) {
        usuario = u
        aviso = null
        mensajePerfil = null
        d.sincronizador.enviarEnSegundoPlano()
        nav.reiniciar(principal(u))
    }

    // mensaje != null: la API rechazó el token; se borra lo local y se lleva al login con el aviso
    fun cerrarSesion(mensaje: String?) {
        // Primero se da de baja el teléfono (necesita el token, que se borra después).
        // Si la API ya rechazó el token, no se puede: la API lo reasigna cuando otra persona entre.
        if (mensaje == null) {
            alcance.launch {
                d.push.darDeBaja()
                d.auth.cerrarSesion()
            }
        } else {
            d.auth.olvidarSesion()
        }
        usuario = null
        aviso = mensaje
        mensajePerfil = null
        if (mensaje == null) nav.reiniciar(Screen.Bienvenida) else nav.reiniciar(Screen.Bienvenida, Screen.Login)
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

    // Se tocó una notificación: se abre su sección en cuanto hay sesión (después del splash) y el
    // aviso de la API queda leído. Sin sesión, se descarta.
    val destino by AbrirNotificacion.destino.collectAsState()
    val enSesion = usuario != null && nav.actual !is Screen.Splash
    // La lista de retos del alumno se recarga al abrir un aviso de reto (nuevo, validado o rechazado)
    val retosAlumno = usuario?.takeIf { it.rol == Rol.ALUMNO }?.let { retosViewModel(it, d) }
    LaunchedEffect(destino, enSesion) {
        val abrir = destino ?: return@LaunchedEffect
        val u = usuario
        if (u == null) {
            if (nav.actual !is Screen.Splash) AbrirNotificacion.atendido()
            return@LaunchedEffect
        }
        if (!enSesion) return@LaunchedEffect
        // Fuera de este efecto: al limpiar el destino, el efecto se reinicia y cancelaría la llamada
        abrir.avisoId?.let { id -> alcance.launch { d.avisos.marcarLeido(id) } }
        AbrirNotificacion.atendido()
        nav.reiniciar(*pantallasPara(abrir, u.rol).toTypedArray())
        if (abrir.enlace.orEmpty().startsWith("/mis-retos/")) retosAlumno?.let { it.ocultarLogro(); it.cargar() }
    }

    // Botón "atrás": regresa en la pila; en una pestaña que no es la primera, vuelve a la primera
    val actual = nav.actual
    val enPestanaSecundaria = actual is Screen.Principal &&
        usuario?.let { actual.pestana != pestanasDe(it.rol).first() } == true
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
    // misma clave para que cambiar de pestaña no mueva el menú (ConBarraInferior funde solo el contenido).
    val reducirAnimaciones = LocalReducirAnimaciones.current
    AnimatedContent(
        targetState = actual,
        modifier = Modifier.fillMaxSize(),
        contentKey = { pantalla -> if (pantalla is Screen.Principal) "principal" else pantalla },
        transitionSpec = { transicionPantalla(reducirAnimaciones) },
        label = "pantallas"
    ) { actual ->
    // ---------------------------------------------------------------- Pantallas sin sesión
    when (actual) {
        Screen.Splash -> {
            SplashScreen { splashTerminado = true }
            // Se sale del splash cuando terminó la animación y ya se revisó la sesión
            val inicial = estadoInicial
            LaunchedEffect(splashTerminado, inicial) {
                if (!splashTerminado || inicial == null) return@LaunchedEffect
                when (inicial) {
                    EstadoSesion.SinSesion -> {
                        usuario = null
                        nav.reiniciar(Screen.Bienvenida)
                    }
                    is EstadoSesion.Valida -> entrar(inicial.usuario)
                    is EstadoSesion.SinConfirmar -> entrar(inicial.usuario)
                }
            }
            return@AnimatedContent
        }
        Screen.Bienvenida -> {
            BienvenidaScreen(
                alIniciarSesion = { nav.ir(Screen.Login) },
                alCrearCuenta = { nav.ir(Screen.Registro) },
                alAccesibilidad = { nav.ir(Screen.Accesibilidad) }
            )
            return@AnimatedContent
        }
        // Con o sin sesión
        Screen.Accesibilidad -> {
            val preferencias by d.accesibilidad.preferencias.collectAsState()
            AccesibilidadScreen(preferencias = preferencias, alCambiar = d.accesibilidad::cambiar, alVolver = nav::atras)
            return@AnimatedContent
        }
        Screen.Login -> {
            val vm = viewModel(key = "login") { LoginViewModel(d.auth, d.google) }
            LoginScreen(
                viewModel = vm,
                aviso = aviso,
                alVolver = if (nav.puedeRetroceder) {
                    {
                        vm.limpiar()
                        aviso = null
                        nav.atras()
                    }
                } else null,
                alIrARegistro = { nav.ir(Screen.Registro) },
                alRecuperar = { nav.ir(Screen.RecuperarContrasena) },
                alEntrar = ::entrar
            )
            return@AnimatedContent
        }
        Screen.Registro -> {
            val vm = viewModel(key = "registro") { RegistroViewModel(d.auth, d.google) }
            RegistroScreen(
                viewModel = vm,
                alVolverALogin = {
                    vm.limpiar()
                    if (nav.puedeRetroceder) nav.atras() else nav.reiniciar(Screen.Bienvenida)
                },
                alRegistrar = ::entrar,
                alCreadaSinSesion = {
                    aviso = "Tu cuenta se creó. Inicia sesión con tu correo y tu contraseña."
                    nav.reiniciar(Screen.Bienvenida, Screen.Login)
                }
            )
            return@AnimatedContent
        }
        Screen.RecuperarContrasena -> {
            val vm = viewModel(key = "recuperar") { RecuperarContrasenaViewModel(d.auth) }
            RecuperarContrasenaScreen(
                viewModel = vm,
                alVolver = {
                    vm.limpiar()
                    nav.atras()
                },
                alRecuperada = { nav.reiniciar(Screen.Bienvenida, Screen.ContrasenaActualizada) }
            )
            return@AnimatedContent
        }
        Screen.ContrasenaActualizada -> {
            ContrasenaActualizadaScreen {
                nav.reiniciar(Screen.Bienvenida, Screen.Login)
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
        is Screen.Principal -> {
          val avisosVm = avisosViewModel(u, d)
          val avisosSinLeer = avisosVm.estado.collectAsState().value.noLeidas
          LaunchedEffect(actual.pestana) { avisosVm.cargar() }
          val alVerAvisos = { nav.ir(Screen.Avisos) }
          ConBarraInferior(u, actual.pestana, alElegir = {
            mensajePerfil = null
            mensajeInicio = null
            nav.reemplazar(Screen.Principal(it))
        }) { pestana ->
            when (pestana) {
                Pestana.LECTURA -> LecturaInicioScreen(lecturaViewModel(u, d), u, irAPaso, avisosSinLeer, alVerAvisos)
                Pestana.HISTORIAL -> HistorialScreen(historialViewModel(u, d), subtitulo = u.etiquetaRol)
                Pestana.INICIO -> if (u.rol == Rol.ALUMNO) {
                    InicioAlumnoScreen(
                        usuario = u,
                        viewModel = misCursosViewModel(u, d),
                        alAbrirCurso = { nav.ir(Screen.CursoDetalle(it)) },
                        alVerCursos = { nav.reemplazar(Screen.Principal(Pestana.CURSOS)) },
                        alVerPosiciones = { nav.ir(Screen.Posiciones(null)) },
                        alVerConsejos = { nav.ir(Screen.Consejos) },
                        alReportar = { nav.ir(Screen.NuevoReporte) },
                        alUnirse = { mensajeInicio = null; nav.ir(Screen.UnirseGrupo) },
                        aviso = mensajeInicio,
                        avisosSinLeer = avisosSinLeer,
                        alVerAvisos = alVerAvisos
                    )
                } else {
                    InicioDocenteScreen(
                        usuario = u,
                        viewModel = gruposDocenteViewModel(u, d),
                        alVerPosiciones = { nav.ir(Screen.Posiciones(it)) },
                        alVerConsejos = { nav.reemplazar(Screen.Principal(Pestana.CONSEJOS)) },
                        alReportar = { nav.ir(Screen.NuevoReporte) },
                        avisosSinLeer = avisosSinLeer,
                        alVerAvisos = alVerAvisos
                    )
                }
                Pestana.REPORTES -> ReportesScreen(
                    usuario = u,
                    viewModel = reportesViewModel(u, d),
                    alNuevoReporte = { nav.ir(Screen.NuevoReporte) },
                    alAbrir = { id -> nav.ir(Screen.ReporteDetalle(id)) },
                    // La campana va aquí cuando Reportes es la primera pestaña (operativo)
                    avisosSinLeer = avisosSinLeer,
                    alVerAvisos = if (pestanasDe(u.rol).first() == Pestana.REPORTES) alVerAvisos else null
                )
                Pestana.CUENTAS -> {
                    // Al volver a la pestaña (o al abrirla desde un aviso) se recarga la lista
                    val vm = solicitudesViewModel(u, d)
                    LaunchedEffect(Unit) { vm.cargar() }
                    SolicitudesScreen(vm)
                }
                Pestana.CURSOS -> CursosScreen(
                    misCursosViewModel(u, d),
                    alAbrirCurso = { nav.ir(Screen.CursoDetalle(it)) },
                    alUnirse = { nav.ir(Screen.UnirseGrupo) }
                )
                Pestana.RETOS -> RetosScreen(retosViewModel(u, d), alEnviar = { nav.ir(Screen.EnviarReto(it.id)) })
                Pestana.CONSEJOS -> ConsejosScreen(consejosViewModel(u, d))
                Pestana.PERFIL -> {
                  LaunchedEffect(u.id) {
                      if (d.google != null) clienteGoogle = d.auth.clienteGoogle()
                      estadoGoogle = EstadoGoogle()
                  }
                  PerfilScreen(
                    usuario = u,
                    mensaje = mensajePerfil,
                    alEditarPerfil = { mensajePerfil = null; nav.ir(Screen.EditarPerfil) },
                    alCambiarContrasena = { mensajePerfil = null; nav.ir(Screen.CambiarContrasena) },
                    alVerConsejos = if (Pestana.CONSEJOS in pestanasDe(u.rol)) null else { { nav.ir(Screen.Consejos) } },
                    alCerrarSesion = { cerrarSesion(null) },
                    alVerAvisos = alVerAvisos,
                    avisosSinLeer = avisosSinLeer,
                    alAccesibilidad = { mensajePerfil = null; nav.ir(Screen.Accesibilidad) },
                    alCambiarGrupo = if (u.rol == Rol.ALUMNO) { { mensajePerfil = null; nav.ir(Screen.UnirseGrupo) } } else null,
                    alRespaldos = if (u.rol == Rol.ADMINISTRATIVO) { { mensajePerfil = null; nav.ir(Screen.Respaldos) } } else null,
                    google = if (clienteGoogle != null || u.googleCorreo != null) estadoGoogle else null,
                    alVincularGoogle = {
                        val cliente = clienteGoogle
                        val inicio = d.google
                        if (cliente != null && inicio != null) alcance.launch {
                            mensajePerfil = null
                            estadoGoogle = EstadoGoogle(cargando = true)
                            estadoGoogle = when (val cuenta = inicio.pedirCuenta(cliente)) {
                                ResultadoGoogle.Cancelado -> EstadoGoogle()
                                is ResultadoGoogle.Error -> EstadoGoogle(error = cuenta.mensaje)
                                is ResultadoGoogle.Token -> when (val r = d.auth.vincularGoogle(cuenta.idToken, cuenta.nonce)) {
                                    is ResultadoGuardado.Exito -> {
                                        usuario = r.datos
                                        mensajePerfil = r.mensaje
                                        EstadoGoogle()
                                    }
                                    is ResultadoGuardado.Rechazado -> EstadoGoogle(error = r.mensaje)
                                    is ResultadoGuardado.Error -> EstadoGoogle(error = r.mensaje)
                                    ResultadoGuardado.SesionVencida -> {
                                        cerrarSesion(AVISO_SESION)
                                        EstadoGoogle()
                                    }
                                }
                            }
                        }
                    },
                    alDesvincularGoogle = {
                        alcance.launch {
                            mensajePerfil = null
                            estadoGoogle = EstadoGoogle(cargando = true)
                            estadoGoogle = when (val r = d.auth.desvincularGoogle()) {
                                is ResultadoGuardado.Exito -> {
                                    usuario = r.datos
                                    mensajePerfil = r.mensaje
                                    EstadoGoogle()
                                }
                                is ResultadoGuardado.Rechazado -> EstadoGoogle(error = r.mensaje)
                                is ResultadoGuardado.Error -> EstadoGoogle(error = r.mensaje)
                                ResultadoGuardado.SesionVencida -> {
                                    cerrarSesion(AVISO_SESION)
                                    EstadoGoogle()
                                }
                            }
                        }
                    }
                  )
                }
            }
          }
        }

        Screen.ConfirmarLectura -> ConfirmarLecturaScreen(lecturaViewModel(u, d), alVolver = nav::atras, alPaso = irAPaso)
        Screen.LecturaIlegible -> LecturaIlegibleScreen(lecturaViewModel(u, d), alVolver = nav::atras, alPaso = irAPaso)
        Screen.CapturaManual -> CapturaManualScreen(lecturaViewModel(u, d), alVolver = nav::atras, alPaso = irAPaso)
        Screen.RevisarLectura -> {
            val vm = lecturaViewModel(u, d)
            RevisarLecturaScreen(
                viewModel = vm,
                alVolver = nav::atras,
                alCorregir = { vm.corregirLectura(); irAPaso(PasoLectura.MANUAL) },
                alPaso = irAPaso
            )
        }
        Screen.LecturaGuardada -> ConBarraInferior(u, Pestana.LECTURA, alElegir = { nav.reiniciar(Screen.Principal(it)) }) {
            LecturaGuardadaScreen(
                viewModel = lecturaViewModel(u, d),
                alVerHistorial = { nav.reiniciar(Screen.Principal(Pestana.HISTORIAL)) },
                alOtraLectura = { nav.reiniciar(Screen.Principal(Pestana.LECTURA)) }
            )
        }

        Screen.NuevoReporte -> NuevoReporteScreen(
            viewModel = nuevoReporteViewModel(u, d),
            alVolver = nav::atras,
            alEnviar = { reporte -> nav.reemplazar(Screen.ReporteEnviado(reporte)) }
        )
        is Screen.ReporteDetalle -> {
            val vm = viewModel(key = "reporte-${actual.id}-${u.id}") { ReporteDetalleViewModel(d.reportes, actual.id) }
            val lista = reportesViewModel(u, d)
            ReporteDetalleScreen(viewModel = vm, alVolver = nav::atras, alCambiar = lista::cargar)
        }
        is Screen.ReporteEnviado -> ReporteEnviadoScreen(
            reporte = actual.reporte,
            alVerReportes = { nav.reiniciar(Screen.Principal(Pestana.REPORTES)) },
            alVolverAlInicio = { nav.reiniciar(principal(u)) }
        )

        is Screen.EnviarReto -> {
            val vm = viewModel(key = "enviar-reto-${actual.retoId}-${u.id}") { EnviarRetoViewModel(d.selectorFoto, d.aprendizaje, actual.retoId) }
            val lista = retosViewModel(u, d)
            EnviarRetoScreen(
                viewModel = vm,
                alVolver = nav::atras,
                alEnviar = { reto, mensaje ->
                    lista.alEnviar(reto, mensaje)
                    nav.atras()
                }
            )
        }

        Screen.Consejos -> ConsejosScreen(consejosViewModel(u, d), alVolver = nav::atras)
        Screen.Avisos -> AvisosScreen(
            viewModel = avisosViewModel(u, d),
            alVolver = nav::atras,
            alAbrirReporte = { nav.ir(Screen.ReporteDetalle(it)) },
            alAbrirCurso = { nav.ir(Screen.CursoDetalle(it)) },
            alAbrirRetos = {
                retosAlumno?.let { it.ocultarLogro(); it.cargar() }
                nav.reiniciar(Screen.Principal(Pestana.RETOS))
            },
            alAbrirSolicitudes = if (Pestana.CUENTAS in pestanasDe(u.rol)) {
                { nav.reiniciar(Screen.Principal(pestanasDe(u.rol).first()), Screen.Principal(Pestana.CUENTAS)) }
            } else null
        )

        // Recurso pedagógico. La evaluación, su resultado y las lecciones se reemplazan entre sí
        // para que "atrás" siempre regrese al curso.
        is Screen.CursoDetalle -> CursoDetalleScreen(
            viewModel = misCursosViewModel(u, d),
            cursoId = actual.cursoId,
            alVolver = nav::atras,
            alEvaluacion = { vecesEvaluacion++; nav.ir(Screen.Evaluacion(actual.cursoId)) },
            alAbrirLeccion = { nav.ir(Screen.Leccion(it)) }
        )
        is Screen.Evaluacion -> EvaluacionScreen(
            viewModel = evaluacionViewModel(u, d, actual.cursoId, vecesEvaluacion),
            alSalir = nav::atras,
            alTerminar = { nav.reemplazar(Screen.ResultadoEvaluacion(actual.cursoId)) }
        )
        is Screen.ResultadoEvaluacion -> {
            val vm = evaluacionViewModel(u, d, actual.cursoId, vecesEvaluacion)
            ResultadoEvaluacionScreen(
                viewModel = vm,
                alEmpezarLecciones = {
                    val siguiente = vm.estado.value.siguienteLeccion
                    if (siguiente != null) nav.reemplazar(Screen.Leccion(siguiente.id)) else nav.atras()
                },
                alVolverAlCurso = nav::atras
            )
        }
        is Screen.Leccion -> LeccionScreen(
            viewModel = viewModel(key = "leccion-${actual.leccionId}-${u.id}-${nav.pila.size}") { LeccionViewModel(d.aprendizaje, actual.leccionId) },
            voz = d.voz,
            lecturaInmersiva = d.lecturaInmersiva,
            alVolver = nav::atras,
            alTerminar = { hecho ->
                val siguiente = hecho.siguiente
                val curso = nav.pila.getOrNull(nav.pila.lastIndex - 1) as? Screen.CursoDetalle
                when {
                    siguiente != null -> nav.reemplazar(Screen.Leccion(siguiente.id))
                    hecho.paso == PasoCurso.FINAL && curso != null -> { vecesEvaluacion++; nav.reemplazar(Screen.Evaluacion(curso.cursoId)) }
                    else -> nav.atras()
                }
            }
        )
        is Screen.Posiciones -> {
            val vm = viewModel(key = "posiciones-${actual.grupoId}-${u.id}") { PosicionesViewModel(d.aprendizaje, actual.grupoId) }
            PosicionesScreen(vm, alVolver = nav::atras, esDocente = u.rol != Rol.ALUMNO)
        }
        Screen.UnirseGrupo -> {
            val vm = viewModel(key = "unirse-${u.id}") { UnirseGrupoViewModel(d.aprendizaje) }
            UnirseGrupoScreen(
                viewModel = vm,
                alVolver = {
                    vm.limpiar()
                    nav.atras()
                },
                alUnirse = { mensaje ->
                    mensajeInicio = mensaje
                    nav.reiniciar(Screen.Principal(Pestana.INICIO))
                }
            )
        }

        Screen.CambiarContrasena -> {
            val vm = viewModel(key = "contrasena-${u.id}") { CambiarContrasenaViewModel(d.auth) }
            CambiarContrasenaScreen(
                viewModel = vm,
                alVolver = {
                    vm.limpiar()
                    nav.atras()
                },
                alCambiada = { mensaje ->
                    // La API cerró las sesiones de los demás dispositivos; esta sigue abierta
                    mensajePerfil = mensaje
                    nav.atras()
                },
                alSesionVencida = { cerrarSesion(AVISO_SESION) }
            )
        }

        Screen.EditarPerfil -> {
            val vm = viewModel(key = "perfil-${u.id}") { EditarPerfilViewModel(d.auth, u) }
            EditarPerfilScreen(
                viewModel = vm,
                usuario = u,
                alVolver = nav::atras,
                alGuardado = { actualizado, mensaje ->
                    usuario = actualizado
                    mensajePerfil = mensaje
                    nav.atras()
                },
                alSesionVencida = { cerrarSesion(AVISO_SESION) }
            )
        }

        Screen.Respaldos -> {
            val vm = viewModel(key = "respaldos-${u.id}") { RespaldosViewModel(d.respaldos) }
            RespaldosScreen(
                viewModel = vm,
                alVolver = nav::atras,
                alRestaurado = { mensaje -> cerrarSesion(mensaje) },
                alSesionVencida = { cerrarSesion(AVISO_SESION) }
            )
        }

        // Las pantallas sin sesión ya se atendieron arriba
        Screen.Splash, Screen.Bienvenida, Screen.Registro, Screen.RecuperarContrasena,
        Screen.Login, Screen.ContrasenaActualizada -> Unit
    }
    }
}
