package com.ecovolt.app.service

import com.ecovolt.app.model.PasoCurso
import com.ecovolt.app.model.MisCursos
import com.ecovolt.app.model.Recordatorios
import com.ecovolt.app.navigation.TipoLocal

// Notificación que el teléfono programa por su cuenta, sin Firebase ni internet (RF-011 y RF-031).
// `clave` evita repetirla: cada clave se muestra una sola vez. `tipo` y `enlace` dicen qué abrir al tocarla.
data class AvisoLocal(
    val clave: String,
    val titulo: String,
    val texto: String,
    val tipo: String = TipoLocal.RECORDATORIO_LECTURA,
    val enlace: String? = null
)

// Decide qué recordar. La plataforma (WorkManager en Android) lo revisa cada pocas horas,
// con los datos de la API o, sin internet, con los últimos guardados.
object RecordatoriosLocales {

    // Responsable de lectura (RF-011): la lectura que vence hoy y la que ya venció
    fun deLecturas(recordatorios: Recordatorios, hoy: String, tiposSinEnviar: Set<String> = emptySet()): List<AvisoLocal> =
        listOf(recordatorios.inicio, recordatorios.cierre).mapNotNull { r ->
            val tipo = r.tipo.etiqueta.lowercase()
            when {
                r.hecha || r.tipo.etiqueta.lowercase() in tiposSinEnviar -> null
                r.vencida -> AvisoLocal(
                    "lectura:${r.semana}:${r.tipo.name}:vencida",
                    "Falta la lectura de $tipo",
                    "El plazo era el ${fechaCorta(r.fechaLimite)}. Tómala cuanto antes para calcular el consumo."
                )
                r.fechaLimite.take(10) == hoy -> AvisoLocal(
                    "lectura:${r.semana}:${r.tipo.name}:hoy",
                    "Hoy toca la lectura de $tipo",
                    "Tómala antes de las ${r.fechaLimite.drop(11).take(5)} h."
                )
                else -> null
            }
        }

    // Alumno (RF-031): un curso empezado y sin terminar, como máximo un recordatorio al día
    fun deCursos(cursos: MisCursos, hoy: String): List<AvisoLocal> {
        val curso = cursos.cursos.firstOrNull { it.paso == PasoCurso.LECCIONES || it.paso == PasoCurso.FINAL } ?: return emptyList()
        val texto = curso.siguienteLeccion?.let { "Sigue con la lección ${it.numero}: \"${it.titulo}\"" } ?: "Solo te falta la evaluación final"
        return listOf(
            AvisoLocal(
                "curso:$hoy",
                "Tienes un curso a medias",
                "$texto de ${curso.titulo} y gana ${curso.puntos} puntos.",
                tipo = TipoLocal.SESION_A_MEDIAS,
                enlace = "/mis-cursos/${curso.id}"
            )
        )
    }

    // "2026-11-24T12:00:00-06:00" → "24/11 a las 12:00 h"
    private fun fechaCorta(iso: String): String {
        val fecha = iso.take(10).split("-")
        if (fecha.size != 3) return iso
        return "${fecha[2]}/${fecha[1]} a las ${iso.drop(11).take(5)} h"
    }
}
