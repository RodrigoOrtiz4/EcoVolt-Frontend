package com.ecovolt.app.data.remote

import com.ecovolt.app.model.GrupoDocente
import com.ecovolt.app.model.GrupoUnido
import com.ecovolt.app.model.MisCursos
import com.ecovolt.app.model.Recomendacion
import com.ecovolt.app.model.RespuestaElegida
import com.ecovolt.app.model.ConsumoEscuela
import com.ecovolt.app.model.CursoAlumno
import com.ecovolt.app.model.Evaluacion
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.LeccionTerminada
import com.ecovolt.app.model.ResultadoEvaluacion
import com.ecovolt.app.model.EnvioReto
import com.ecovolt.app.model.MisRetos
import com.ecovolt.app.model.RetoEnviado
import com.ecovolt.app.model.TablaPosiciones
import kotlinx.serialization.Serializable

@Serializable
data class Respuestas(val respuestas: List<RespuestaElegida>)

@Serializable
data class CodigoGrupo(val codigoGrupo: String)

// Rutas del recurso pedagógico (guía 5.3 y 6.7). Las del alumno solo las acepta un ALUMNO;
// GET /grupos y GET /posiciones?grupo= las usa el DOCENTE para ver sus grupos.
class AprendizajeApi(private val api: ApiClient) {

    suspend fun misCursos(): Resultado<MisCursos> = api.get("/mis-cursos")

    suspend fun curso(id: Int): Resultado<CursoAlumno> = api.get("/mis-cursos/$id")

    // Preguntas del momento que le toca (inicial o final); 409 si está bloqueada o ya terminó
    suspend fun evaluacion(cursoId: Int): Resultado<Evaluacion> = api.get("/mis-cursos/$cursoId/evaluacion")

    suspend fun responder(cursoId: Int, momento: String, respuestas: List<RespuestaElegida>): Resultado<ResultadoEvaluacion> =
        api.post("/mis-cursos/$cursoId/evaluacion/$momento", Respuestas(respuestas))

    // Lecciones (en la API, "sesiones")
    suspend fun leccion(id: Int): Resultado<Leccion> = api.get("/mis-sesiones/$id")

    suspend fun terminarLeccion(id: Int): Resultado<LeccionTerminada> = api.post("/mis-sesiones/$id/terminar")

    suspend fun imagenLeccion(nombre: String): Resultado<ByteArray> = api.descargar("/lecciones/imagenes/$nombre")

    suspend fun retos(): Resultado<MisRetos> = api.get("/mis-retos")

    // Consumo de la escuela (última semana de clases y la anterior) para las equivalencias del inicio
    suspend fun consumoEscuela(): Resultado<ConsumoEscuela> = api.get("/mi-escuela/consumo")

    suspend fun enviarReto(id: Int, envio: EnvioReto): Resultado<RetoEnviado> = api.post("/mis-retos/$id/envios", envio)

    suspend fun posiciones(grupoId: Int?): Resultado<TablaPosiciones> =
        api.get("/posiciones" + (grupoId?.let { "?grupo=$it" } ?: ""))

    suspend fun recomendaciones(tipo: String): Resultado<List<Recomendacion>> = api.get("/recomendaciones?tipo=$tipo")

    suspend fun unirse(codigo: String): Resultado<GrupoUnido> = api.post("/grupos/unirse", CodigoGrupo(codigo))

    suspend fun gruposDocente(): Resultado<List<GrupoDocente>> = api.get("/grupos")
}
