# Registro de alumnos con código de grupo

## Cómo funciona

- **Alumnos**: se registran en la app (Soy alumno → Crear cuenta) con:
  - **Código de grupo**: 6 letras o números (por ejemplo `ECO3A1`). Se escribe en mayúsculas automáticamente.
  - Nombre completo, usuario, contraseña y confirmación.
  - **Pregunta de seguridad** (se elige de una lista) y su **respuesta**.
- **Personal** (director, docentes y responsable de lecturas): no cambia. Entra por "Acceso de adultos" con la cuenta que le asigna la dirección.
- El servidor solo acepta el registro si el código existe y el grupo está **abierto**. El rol siempre es ALUMNO.

## Grupos y códigos (docente y director)

En **Perfil → Grupos y códigos**:

- **Crear grupo**: se escribe el nombre (por ejemplo "3° A matutino") y el servidor genera el código. Los códigos no usan O/0 ni I/1/L para que no se confundan al dictarlos.
- La lista muestra cada grupo con su código, cuántos alumnos se registraron y si está abierto.
- El interruptor **cierra el código** cuando ya se registraron todos (los alumnos registrados no se ven afectados).
- El docente ve sus grupos; el director ve los de toda la escuela.

La base de datos nueva trae el grupo de prueba **`ECO3A1`** (del usuario `docente1`) para probar el registro.

## Recuperar contraseña (alumnos)

En el acceso de alumnos, "¿Olvidaste tu contraseña?" abre dos pasos:

1. Escribe su usuario y la app muestra su pregunta de seguridad.
2. Escribe la respuesta (no importan mayúsculas ni acentos) y una contraseña nueva (8+ caracteres, una mayúscula y un número).

Tras 5 respuestas equivocadas el servidor bloquea la recuperación 15 minutos. Al cambiarla se cierran las sesiones abiertas en otros teléfonos. Las cuentas de alumno creadas antes de este cambio no tienen pregunta: a ellas las ayuda la dirección.

En el acceso de adultos el botón sigue mostrando que la dirección restablece la contraseña.

## Archivos

| Parte | Archivo |
| --- | --- |
| Preguntas de seguridad (deben ser iguales a las del backend, `Reglas.kt`) | `shared/.../model/PreguntasSeguridad.kt` |
| Validaciones (código, pregunta, respuesta, contraseña nueva, nombre de grupo) | `shared/.../service/Validador.kt` |
| Registro | `shared/.../ui/registro/` |
| Recuperar contraseña | `shared/.../ui/login/RecuperarContrasena*.kt` |
| Grupos | `shared/.../ui/grupos/`, `data/repository/GrupoRepository.kt`, `model/Grupo.kt` |
| Campo para elegir de una lista | `shared/.../ui/components/CampoSeleccion.kt` |
| Llamadas al backend | `data/remote/AuthApi.kt` (registro y recuperación), `data/remote/EcovoltApi.kt` (grupos) |

## Rutas del backend que usa

`POST /auth/register`, `POST /auth/recuperar/pregunta`, `POST /auth/recuperar`, `GET /grupos`, `POST /grupos`, `PATCH /grupos/{id}`. El detalle está en el README del backend.
