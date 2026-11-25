# Apartado de Cursos

Cada curso tiene tres pasos:

1. **Evaluación inicial**: mide cuánto sabe la persona. No muestra las respuestas correctas.
2. **Lecciones**: se desbloquean al terminar la evaluación inicial.
3. **Evaluación final**: se abre al terminar todas las lecciones. Compara la calificación con la inicial y muestra la revisión de cada pregunta con su explicación.

## Cursos incluidos

| # | Curso | Nivel | Lecciones | Preguntas |
| --- | --- | --- | --- | --- |
| 1 | Energía en mi escuela | Básico | 4 | 5 |
| 2 | Iluminación eficiente | Básico | 3 | 5 |
| 3 | Equipos y aire acondicionado | Intermedio | 3 | 5 |
| 4 | Tu recibo de luz y las tarifas de CFE | Avanzado | 4 | 6 |
| 5 | Auditoría energética de la escuela | Avanzado | 4 | 6 |

Los avanzados usan cálculos (kWh, costo con IVA, porcentaje de ahorro y tiempo de recuperación de la inversión) y temas del recibo de CFE (tarifa DAC, PDBT/GDBT, demanda contra consumo y factor de potencia). Los precios por kWh de los ejemplos son ilustrativos: el precio real cambia cada mes y por región.

## Dónde está

| Parte | Archivo |
| --- | --- |
| Modelo (Curso, Leccion, Pregunta, ProgresoCurso) | `shared/.../model/Curso.kt` |
| Cursos escritos en la app (por ahora) | `shared/.../data/local/CursosLocales.kt` |
| Fuente local / remota y repositorio | `shared/.../data/repository/CursoRepository.kt` |
| JSON esperado del backend | `shared/.../data/remote/CursoDto.kt` |
| Avance guardado en el teléfono | `ProgresoCursoStorage.kt` y `SharedPrefsProgresoCursoStorage.kt` |
| Pantallas y ViewModel | `shared/.../ui/cursos/` |
| Tablas y datos para la base de datos | `docs/cursos_base_de_datos.sql` |

Alumnos y docentes ven la pestaña **Cursos** en el menú inferior. Director y responsable la abren desde **Perfil**.

## Pasar los cursos a la base de datos

1. Ejecutar `docs/cursos_base_de_datos.sql` en la base del backend. Crea las tablas y carga los mismos 5 cursos que trae la app.
2. Hacer en el backend `GET /cursos`. Debe devolver una lista de cursos con el formato de `CursoDto`: cada curso con sus `lecciones` (y sus `bloques`), `evaluacion_inicial` y `evaluacion_final` (cada pregunta con sus `opciones`).
3. En `App.kt`, cambiar `FuenteCursosLocal()` por `FuenteCursosRemota(api)`.

Las pantallas no cambian, porque solo conocen la interfaz `FuenteCursos`.

El avance (calificaciones y lecciones vistas) se guarda por usuario en el teléfono. Las tablas `progreso_cursos`, `progreso_lecciones` y `respuestas_evaluacion` ya están listas para cuando se quiera guardar también en el servidor.
