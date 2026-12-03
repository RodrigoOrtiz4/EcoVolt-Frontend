package com.ecovolt.app

import com.ecovolt.app.model.CursoAlumno
import com.ecovolt.app.model.GrupoAlumno
import com.ecovolt.app.model.MisCursos
import com.ecovolt.app.model.Notificacion
import com.ecovolt.app.model.Notificaciones
import com.ecovolt.app.model.Recordatorio
import com.ecovolt.app.model.Recordatorios
import com.ecovolt.app.model.LeccionRef
import com.ecovolt.app.model.PasoCurso
import com.ecovolt.app.model.Rol
import com.ecovolt.app.model.TipoLectura
import com.ecovolt.app.data.repository.ResumenEnvio
import com.ecovolt.app.navigation.DestinoNotificacion
import com.ecovolt.app.navigation.Pestana
import com.ecovolt.app.navigation.Screen
import com.ecovolt.app.navigation.TipoLocal
import com.ecovolt.app.navigation.pantallasPara
import com.ecovolt.app.service.RecordatoriosLocales
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// M7: avisos de la API y recordatorios que programa el teléfono
class AvisosTest {

    private fun rec(tipo: TipoLectura, estado: String, limite: String) = Recordatorio("2026-11-23", "23–27 nov", tipo, limite, estado)

    @Test
    fun lecturaQueVenceHoyYLaVencida() {
        val r = Recordatorios(
            inicio = rec(TipoLectura.INICIO, "vencida", "2026-11-24T12:00:00-06:00"),
            cierre = rec(TipoLectura.CIERRE, "pendiente", "2026-11-27T20:00:00-06:00")
        )
        val avisos = RecordatoriosLocales.deLecturas(r, hoy = "2026-11-27")
        assertEquals(listOf("Falta la lectura de inicio", "Hoy toca la lectura de cierre"), avisos.map { it.titulo })
        assertEquals("Tómala antes de las 20:00 h.", avisos[1].texto)
        assertTrue(avisos[0].texto.startsWith("El plazo era el 24/11 a las 12:00 h"))
        // Otro día, la de cierre todavía no toca
        assertEquals(1, RecordatoriosLocales.deLecturas(r, hoy = "2026-11-25").size)
    }

    @Test
    fun noRecuerdaLoHechoNiLoQueYaSeTomoSinEnviar() {
        val r = Recordatorios(
            inicio = rec(TipoLectura.INICIO, "hecha", "2026-11-24T12:00:00-06:00"),
            cierre = rec(TipoLectura.CIERRE, "pendiente", "2026-11-27T20:00:00-06:00")
        )
        assertTrue(RecordatoriosLocales.deLecturas(r, hoy = "2026-11-27", tiposSinEnviar = setOf("cierre")).isEmpty())
    }

    @Test
    fun cursoAMediasUnaVezAlDia() {
        val cursos = MisCursos(
            GrupoAlumno(1, "1° A"), 30,
            listOf(
                // Sin empezar: no se recuerda (todavía no hay nada a medias)
                CursoAlumno(2, "Sensores", puntos = 25, paso = PasoCurso.INICIAL),
                CursoAlumno(1, "Brigada", puntos = 25, paso = PasoCurso.LECCIONES, totalLecciones = 3, leccionesTerminadas = 1,
                    siguienteLeccion = LeccionRef(27, 2, "Cazadores"))
            )
        )
        val aviso = RecordatoriosLocales.deCursos(cursos, "2026-11-25").single()
        assertEquals("curso:2026-11-25", aviso.clave)
        assertTrue("Cazadores" in aviso.texto)
        assertEquals("/mis-cursos/1", aviso.enlace)
        // Solo le falta la evaluación final
        val final = cursos.copy(cursos = listOf(cursos.cursos[1].copy(paso = PasoCurso.FINAL, siguienteLeccion = null)))
        assertTrue("evaluación final" in RecordatoriosLocales.deCursos(final, "2026-11-25").single().texto)
        assertTrue(RecordatoriosLocales.deCursos(cursos.copy(cursos = emptyList()), "2026-11-25").isEmpty())
    }

    @Test
    fun avisosDeLaApiYSuReporte() {
        val texto = """{"noLeidas":1,"elementos":[
            {"id":482,"tipo":"reporte_nuevo","titulo":"Nuevo reporte en Aulas","mensaje":"Prueba.","enlace":"/reportes/198","leida":false,"creadaEn":"2026-11-26T03:29:15Z"},
            {"id":470,"tipo":"alerta_consumo","titulo":"Consumo fantasma","mensaje":"...","enlace":"/alertas","leida":true,"creadaEn":"2026-11-20T10:00:00Z"}]}"""
        val avisos = Json { ignoreUnknownKeys = true }.decodeFromString(Notificaciones.serializer(), texto)
        assertEquals(1, avisos.noLeidas)
        assertEquals(198, avisos.elementos[0].reporteId)
        assertNull(avisos.elementos[1].reporteId)
    }

    @Test
    fun cadaNotificacionAbreSuSeccion() {
        fun abre(tipo: String, enlace: String?, rol: Rol) = pantallasPara(DestinoNotificacion(tipo, enlace), rol)
        assertEquals(listOf(Screen.Principal(Pestana.REPORTES), Screen.ReporteDetalle(216)), abre("reporte_nuevo", "/reportes/216", Rol.OPERATIVO))
        assertEquals(listOf(Screen.Principal(Pestana.CURSOS), Screen.CursoDetalle(1)), abre("curso_publicado", "/mis-cursos/1", Rol.ALUMNO))
        assertEquals(listOf(Screen.Principal(Pestana.HISTORIAL)), abre("lectura_registrada", "/lecturas-medidor", Rol.ADMINISTRATIVO))
        assertEquals(listOf(Screen.Principal(Pestana.LECTURA)), abre("lectura_faltante", "/lecturas-medidor", Rol.RESPONSABLE_LECTURA))
        assertEquals(listOf(Screen.Principal(Pestana.CURSOS), Screen.CursoDetalle(3)), abre(TipoLocal.SESION_A_MEDIAS, "/mis-cursos/3", Rol.ALUMNO))
        assertEquals(listOf(Screen.Principal(Pestana.LECTURA)), abre(TipoLocal.ENVIO_PENDIENTES, null, Rol.RESPONSABLE_LECTURA))
        assertEquals(listOf(Screen.Principal(Pestana.REPORTES)), abre(TipoLocal.ENVIO_PENDIENTES, "reportes", Rol.ALUMNO))
        // Nueva solicitud de cuenta: la pestaña Cuentas del Administrativo
        assertEquals(listOf(Screen.Principal(Pestana.CUENTAS)), abre("solicitud_cuenta", "/usuarios/solicitudes", Rol.ADMINISTRATIVO))
        assertEquals(listOf(Screen.Principal(Pestana.REPORTES), Screen.Avisos), abre("solicitud_cuenta", "/usuarios/solicitudes", Rol.OPERATIVO))
        // Sin una pantalla propia (o de una sección que ese rol no tiene): la lista de avisos
        assertEquals(listOf(Screen.Principal(Pestana.LECTURA), Screen.Avisos), abre("alerta_consumo", "/alertas", Rol.ADMINISTRATIVO))
        assertEquals(listOf(Screen.Principal(Pestana.REPORTES), Screen.Avisos), abre("curso_publicado", "/mis-cursos/1", Rol.OPERATIVO))
    }

    @Test
    fun avisoDeLosPendientesQueSeEnviaronSolos() {
        assertNull(ResumenEnvio(nada = true).avisoAutomatico)
        assertNull(ResumenEnvio(sinConexion = true).avisoAutomatico)
        assertEquals(
            "Se enviaron tus pendientes" to "1 lectura se envió al volver la conexión.",
            ResumenEnvio(enviados = 1, lecturas = 1).avisoAutomatico
        )
        assertEquals(
            "2 lecturas y 1 reporte se enviaron al volver la conexión.",
            ResumenEnvio(enviados = 3, lecturas = 2, reportes = 1).avisoAutomatico?.second
        )
        assertEquals(
            "Revisa tus pendientes" to "1 lectura se envió al volver la conexión. 1 lectura necesita tu confirmación.",
            ResumenEnvio(enviados = 1, lecturas = 1, porConfirmar = 1).avisoAutomatico
        )
    }

    @Test
    fun avisoDeCursoPublicadoAbreElCurso() {
        val curso = Notificacion(1, "curso_publicado", "Nuevo curso: Brigada", enlace = "/mis-cursos/7")
        assertEquals(7, curso.cursoId)
        assertNull(curso.reporteId)
        val lectura = Notificacion(2, "lectura_registrada", "Lectura de cierre registrada", enlace = "/lecturas-medidor")
        assertNull(lectura.cursoId)
        assertNull(lectura.reporteId)
    }
}
