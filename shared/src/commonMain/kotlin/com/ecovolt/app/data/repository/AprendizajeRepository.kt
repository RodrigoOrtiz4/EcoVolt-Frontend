package com.ecovolt.app.data.repository

import com.ecovolt.app.data.local.AjustesStorage
import com.ecovolt.app.data.local.SesionStorage
import com.ecovolt.app.data.remote.AprendizajeApi
import com.ecovolt.app.data.remote.Resultado
import com.ecovolt.app.model.ConsumoEscuela
import com.ecovolt.app.model.GrupoDocente
import com.ecovolt.app.model.GrupoUnido
import com.ecovolt.app.model.MisCursos
import com.ecovolt.app.model.Recomendacion
import com.ecovolt.app.model.RespuestaElegida
import com.ecovolt.app.model.CursoAlumno
import com.ecovolt.app.model.Evaluacion
import com.ecovolt.app.model.Leccion
import com.ecovolt.app.model.ResultadoEvaluacion
import com.ecovolt.app.model.EnvioReto
import com.ecovolt.app.model.MisRetos
import com.ecovolt.app.model.Reto
import com.ecovolt.app.model.RetoEnviado
import com.ecovolt.app.model.TablaPosiciones
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

// Respuestas de un cuestionario que se dejó a medias (RNF-F-002): se guardan en el teléfono
// con cada respuesta elegida para retomarlo donde se quedó, aunque se cierre la app.
@Serializable
data class BorradorCuestionario(val indice: Int = 0, val respuestas: Map<Int, Int> = emptyMap())

// Recurso pedagógico del alumno y posiciones del docente, contra la API central.
// Caché mínima (guía 7.8): cursos, lecciones y evaluaciones abiertas, posiciones recientes y recomendaciones,
// para verlos sin internet. Todo se guarda por usuario para no mezclar cuentas en el mismo teléfono.
class AprendizajeRepository(
    private val api: AprendizajeApi,
    private val ajustes: AjustesStorage,
    private val sesion: SesionStorage
) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun clave(nombre: String) = "aprendizaje_${sesion.obtener()?.id ?: 0}_$nombre"

    private fun <T> guardar(nombre: String, serializador: KSerializer<T>, valor: T) =
        ajustes.guardar(clave(nombre), json.encodeToString(serializador, valor))

    private fun <T> leer(nombre: String, serializador: KSerializer<T>): T? =
        ajustes.leer(clave(nombre))?.let { runCatching { json.decodeFromString(serializador, it) }.getOrNull() }

    private suspend fun <T> conCache(nombre: String, serializador: KSerializer<T>, llamada: suspend () -> Resultado<T>): Resultado<T> {
        val r = llamada()
        if (r is Resultado.Exito) guardar(nombre, serializador, r.datos)
        return r
    }

    // ---------------------------------------------------------------- Cursos, evaluaciones y lecciones

    suspend fun misCursos() = conCache("cursos", MisCursos.serializer()) { api.misCursos() }
    fun misCursosGuardados(): MisCursos? = leer("cursos", MisCursos.serializer())

    // Consumo de la escuela para las equivalencias del inicio (se guarda para verlo sin internet)
    suspend fun consumoEscuela() = conCache("consumo_escuela", ConsumoEscuela.serializer()) { api.consumoEscuela() }
    fun consumoEscuelaGuardado(): ConsumoEscuela? = leer("consumo_escuela", ConsumoEscuela.serializer())

    // Un curso: también actualiza la copia de la lista para que se vea igual en las dos pantallas
    suspend fun curso(id: Int): Resultado<CursoAlumno> {
        val r = api.curso(id)
        if (r is Resultado.Exito) {
            misCursosGuardados()?.let { g -> guardar("cursos", MisCursos.serializer(), g.copy(cursos = g.cursos.map { if (it.id == id) r.datos else it })) }
        }
        return r
    }

    suspend fun evaluacion(cursoId: Int) = conCache("evaluacion_$cursoId", Evaluacion.serializer()) { api.evaluacion(cursoId) }
    fun evaluacionGuardada(cursoId: Int): Evaluacion? = leer("evaluacion_$cursoId", Evaluacion.serializer())

    suspend fun responder(cursoId: Int, momento: String, respuestas: Map<Int, Int>): Resultado<ResultadoEvaluacion> {
        val r = api.responder(cursoId, momento, respuestas.map { (pregunta, opcion) -> RespuestaElegida(pregunta, opcion) })
        // Ya contestada (aquí o en otro teléfono): el borrador ya no sirve
        if (r is Resultado.Exito || (r is Resultado.Rechazo && r.codigo == "YA_CONTESTADO")) borrarBorrador(cursoId, momento)
        return r
    }

    suspend fun leccion(id: Int) = conCache("leccion_$id", Leccion.serializer()) { api.leccion(id) }
    fun leccionGuardada(id: Int): Leccion? = leer("leccion_$id", Leccion.serializer())

    suspend fun terminarLeccion(id: Int) = api.terminarLeccion(id)

    // Imágenes de los bloques: se guardan en memoria mientras la app está abierta
    private val imagenes = mutableMapOf<String, ByteArray>()
    suspend fun imagenLeccion(nombre: String): ByteArray? {
        imagenes[nombre]?.let { return it }
        val r = api.imagenLeccion(nombre)
        return (r as? Resultado.Exito)?.datos?.also { imagenes[nombre] = it }
    }

    // Respuestas de la evaluación a medias, por curso y momento
    fun borrador(cursoId: Int, momento: String): BorradorCuestionario? =
        leer("borrador_${cursoId}_$momento", BorradorCuestionario.serializer())
    fun guardarBorrador(cursoId: Int, momento: String, borrador: BorradorCuestionario) =
        guardar("borrador_${cursoId}_$momento", BorradorCuestionario.serializer(), borrador)
    fun borrarBorrador(cursoId: Int, momento: String) = ajustes.guardar(clave("borrador_${cursoId}_$momento"), null)

    // ---------------------------------------------------------------- Retos, grupo y posiciones

    suspend fun retos() = conCache("mis_retos", MisRetos.serializer()) { api.retos() }
    fun retosGuardados(): MisRetos? = leer("mis_retos", MisRetos.serializer())
    fun retoGuardado(id: Int): Reto? = retosGuardados()?.retos?.firstOrNull { it.id == id }

    // La foto es obligatoria; viaja en Base64 dentro del JSON (máximo 200 KB, ya comprimida).
    @OptIn(ExperimentalEncodingApi::class)
    suspend fun enviarReto(id: Int, foto: ByteArray?, comentario: String): Resultado<RetoEnviado> {
        val r = api.enviarReto(id, EnvioReto(comentario = comentario.trim().ifBlank { null }, fotoBase64 = foto?.let { Base64.encode(it) }))
        // Se actualiza la copia guardada para que la lista lo muestre "en revisión" aun sin internet
        if (r is Resultado.Exito) {
            retosGuardados()?.let { g -> guardar("mis_retos", MisRetos.serializer(), g.copy(retos = g.retos.map { if (it.id == id) r.datos.reto else it })) }
        }
        return r
    }

    suspend fun posiciones(grupoId: Int?) =
        conCache("posiciones_${grupoId ?: "mio"}", TablaPosiciones.serializer()) { api.posiciones(grupoId) }
    fun posicionesGuardadas(grupoId: Int?): TablaPosiciones? = leer("posiciones_${grupoId ?: "mio"}", TablaPosiciones.serializer())

    suspend fun unirse(codigo: String): Resultado<GrupoUnido> = api.unirse(codigo.trim().uppercase())

    suspend fun gruposDocente() = conCache("grupos", ListSerializer(GrupoDocente.serializer())) { api.gruposDocente() }
    fun gruposGuardados(): List<GrupoDocente>? = leer("grupos", ListSerializer(GrupoDocente.serializer()))

    // ---------------------------------------------------------------- Recomendaciones (todos los roles)

    suspend fun recomendaciones(tipo: String) =
        conCache("recomendaciones_$tipo", ListSerializer(Recomendacion.serializer())) { api.recomendaciones(tipo) }
    fun recomendacionesGuardadas(tipo: String): List<Recomendacion>? =
        leer("recomendaciones_$tipo", ListSerializer(Recomendacion.serializer()))
}
