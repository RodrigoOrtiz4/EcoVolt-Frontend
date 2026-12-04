package com.ecovolt.app.navigation

import androidx.compose.runtime.mutableStateListOf
import com.ecovolt.app.model.Reporte
import com.ecovolt.app.model.Rol

// Secciones del menú inferior
enum class Pestana { LECTURA, HISTORIAL, INICIO, REPORTES, CUENTAS, CURSOS, RETOS, CONSEJOS, PERFIL }

// Menú inferior de cada rol (guía, sección 7.3):
//  - Responsable de lectura: lecturas del medidor, historial y reportes.
//  - Administrativo: lo mismo y además las solicitudes de cuenta del personal (Cuentas).
//  - Operativo: atiende los reportes.
//  - Docente: inicio (sus grupos y sus posiciones) y reportes.
//  - Alumno: inicio (puntos y lugar), cursos, retos y reportes.
// Consejos se abre desde Inicio o Perfil cuando no es una pestaña.
fun pestanasDe(rol: Rol): List<Pestana> = when (rol) {
    Rol.RESPONSABLE_LECTURA -> listOf(Pestana.LECTURA, Pestana.HISTORIAL, Pestana.REPORTES, Pestana.PERFIL)
    Rol.ADMINISTRATIVO -> listOf(Pestana.LECTURA, Pestana.HISTORIAL, Pestana.REPORTES, Pestana.CUENTAS, Pestana.PERFIL)
    Rol.OPERATIVO -> listOf(Pestana.REPORTES, Pestana.CONSEJOS, Pestana.PERFIL)
    Rol.DOCENTE -> listOf(Pestana.INICIO, Pestana.REPORTES, Pestana.CONSEJOS, Pestana.PERFIL)
    Rol.ALUMNO -> listOf(Pestana.INICIO, Pestana.CURSOS, Pestana.RETOS, Pestana.REPORTES, Pestana.PERFIL)
}

// Pantallas de la app. Para agregar una nueva solo se suma un objeto aquí y su rama en AppNavHost.
sealed interface Screen {
    // Sin sesión
    data object Splash : Screen
    data object Bienvenida : Screen
    data object Login : Screen                                // un solo login, con correo, para todos los roles
    data object Registro : Screen                             // solo alumnos, con código de grupo (o con Google)
    data object RecuperarContrasena : Screen                  // con un código por correo
    data object ContrasenaActualizada : Screen

    // Con sesión: las secciones con menú inferior
    data class Principal(val pestana: Pestana) : Screen

    // Toma de lectura
    data object ConfirmarLectura : Screen
    data object LecturaIlegible : Screen
    data object CapturaManual : Screen
    data object RevisarLectura : Screen
    data object LecturaGuardada : Screen

    // Reportes de desperdicio y fallas (RF-021 a RF-023)
    data object NuevoReporte : Screen
    data class ReporteEnviado(val reporte: Reporte) : Screen
    data class ReporteDetalle(val id: Int) : Screen

    // Recurso pedagógico (alumno): curso = evaluación inicial → lecciones → evaluación final
    data class CursoDetalle(val cursoId: Int) : Screen
    data class Evaluacion(val cursoId: Int) : Screen
    data class ResultadoEvaluacion(val cursoId: Int) : Screen
    data class Leccion(val leccionId: Int) : Screen
    data class Posiciones(val grupoId: Int?) : Screen       // null = el grupo del alumno
    data object UnirseGrupo : Screen
    data class EnviarReto(val retoId: Int) : Screen         // foto obligatoria y comentario; lo valida el docente

    // Otras
    data object Accesibilidad : Screen   // letra, tema, contraste y animaciones (con o sin sesión)
    data object Avisos : Screen          // avisos de la API (los mismos que llegan por push)
    data object Consejos : Screen        // cuando no es una pestaña
    data object CambiarContrasena : Screen
    data object EditarPerfil : Screen
    data object Respaldos : Screen       // solo Administrativo: restaurar un respaldo de la escuela
}

// Pila de pantallas: la última es la que se ve. "Atrás" quita la última.
class Navegador(inicial: Screen) {
    val pila = mutableStateListOf<Screen>(inicial)

    val actual: Screen get() = pila.last()
    val puedeRetroceder: Boolean get() = pila.size > 1

    fun ir(pantalla: Screen) {
        pila.add(pantalla)
    }

    fun reemplazar(pantalla: Screen) {
        pila[pila.lastIndex] = pantalla
    }

    // Borra el historial y deja solo estas pantallas (por ejemplo, al iniciar o cerrar sesión)
    fun reiniciar(vararg pantallas: Screen) {
        pila.clear()
        pila.addAll(pantallas.toList())
    }

    fun atras() {
        if (pila.size > 1) pila.removeAt(pila.lastIndex)
    }
}
