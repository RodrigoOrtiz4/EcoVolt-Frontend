package com.ecovolt.app.data.local

import com.ecovolt.app.model.ProgresoCurso

// Avance de los cursos guardado en el teléfono (evaluaciones y lecciones vistas).
// Igual que ConsejoStorage: la app solo conoce esta interfaz y cada plataforma la implementa.
// Guarda el avance de todas las personas que usen el teléfono; se filtra por usuario al leer.
interface ProgresoCursoStorage {
    fun guardar(progresos: List<ProgresoCurso>)
    fun obtener(): List<ProgresoCurso>
}
