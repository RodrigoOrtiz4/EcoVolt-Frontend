package com.ecovolt.app.navigation

import androidx.compose.runtime.mutableStateListOf
import com.ecovolt.app.model.MomentoEvaluacion
import com.ecovolt.app.model.Reporte
import com.ecovolt.app.model.Rol

// Secciones del menú inferior
enum class Pestana { LECTURA, HISTORIAL, INICIO, REPORTES, CURSOS, CONSEJOS, PERFIL }

// Quien toma lecturas (director y responsable) ve Lectura e Historial;
// alumnos y docentes ven un Inicio con el resumen, los Cursos y los Consejos.
// Director y responsable abren Cursos y Consejos desde Perfil.
fun pestanasDe(rol: Rol): List<Pestana> =
    if (rol.capturaLecturas) {
        listOf(Pestana.LECTURA, Pestana.HISTORIAL, Pestana.REPORTES, Pestana.PERFIL)
    } else {
        listOf(Pestana.INICIO, Pestana.REPORTES, Pestana.CURSOS, Pestana.CONSEJOS, Pestana.PERFIL)
    }

// Pantallas de la app. Para agregar una nueva solo se suma un objeto aquí y su rama en AppNavHost.
sealed interface Screen {
    // Sin sesión
    data object Splash : Screen
    data object Bienvenida : Screen
    data class Login(val personal: Boolean) : Screen          // personal = acceso de adultos
    data object Registro : Screen                             // solo alumnos, con código de grupo
    data object RecuperarContrasena : Screen                  // alumnos: con la pregunta de seguridad
    data class ContrasenaActualizada(val personal: Boolean) : Screen

    // Con sesión: las secciones con menú inferior
    data class Principal(val pestana: Pestana) : Screen

    // Toma de lectura
    data object ConfirmarLectura : Screen
    data object LecturaIlegible : Screen
    data object CapturaManual : Screen
    data object RevisarLectura : Screen
    data object LecturaGuardada : Screen

    // Reportes (RFN-19)
    data object NuevoReporte : Screen
    data class ReporteEnviado(val reporte: Reporte) : Screen

    // Cursos: evaluación inicial -> lecciones -> evaluación final
    data object Cursos : Screen          // cuando no es una pestaña (director y responsable)
    data class CursoDetalle(val cursoId: Int) : Screen
    data class Evaluacion(val cursoId: Int, val momento: MomentoEvaluacion) : Screen
    data class ResultadoEvaluacion(val cursoId: Int, val momento: MomentoEvaluacion) : Screen
    data class Leccion(val cursoId: Int, val leccionId: Int) : Screen

    // Otras
    data object Consejos : Screen        // RFN-25, cuando no es una pestaña
    data object CambiarContrasena : Screen
    data object Grupos : Screen          // docente y director: códigos de grupo para registrar alumnos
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
