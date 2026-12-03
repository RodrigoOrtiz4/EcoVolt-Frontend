# Registro de alumnos con código de grupo

Actualizado el 30/11/2026. Todo pasa por la API central (a través del intermediario Ktor); la app no tiene datos propios de cuentas.

## Cómo funciona

En la app: **Soy alumno y no tengo cuenta → Crear cuenta**. Siempre se crea una cuenta de **alumno**, activa al momento y dentro de su grupo. Hay dos formas:

- **Con correo y contraseña:** código de grupo, nombre, apellido, teléfono, correo, contraseña y confirmación (`POST /cuentas/alumnos`). Después la app entra sola con esos datos.
- **Con Google («Registrarme con Google»):** si esa cuenta de Google ya tiene cuenta en EcoVolt, simplemente entra. Si no, el formulario deja de pedir correo y contraseña; el nombre llega de Google y se puede corregir (`POST /cuentas/google/alumnos`, que crea la cuenta y abre la sesión en el mismo paso). La cuenta no tiene contraseña: en Perfil se explica que se crea con «¿Olvidaste tu contraseña?» y no deja desvincular Google.

En los dos casos la API manda el correo **«¡Bienvenido a EcoVolt!»** con la escuela y el grupo.

El **código de grupo** lo da el docente desde la web (6 letras o números). La API solo lo acepta si el grupo existe y está activo.

El **personal** no se registra en la app: solicita su cuenta en la web (con correo y contraseña o con Google) y el administrador la acepta.

## Recuperar la contraseña

«¿Olvidaste tu contraseña?» manda un código de 6 dígitos al correo y con él se crea una contraseña nueva. También así crea su primera contraseña una cuenta hecha con Google. Ya no hay pregunta de seguridad (se quitó el 29/11/2026).

## Archivos

| Parte | Archivo |
| --- | --- |
| Pantalla y lógica del registro (también con Google) | `shared/.../ui/registro/RegistroScreen.kt`, `RegistroViewModel.kt` |
| Recuperar contraseña | `shared/.../ui/login/RecuperarContrasena*.kt` |
| Validaciones (código, nombre, teléfono, correo, contraseña) | `shared/.../service/Validador.kt` |
| Llamadas a la API | `shared/.../data/remote/AuthApi.kt` y `data/repository/AuthRepository.kt` |
| Elegir la cuenta de Google (Credential Manager) | `androidApp/.../AndroidInicioGoogle.kt` |

## Rutas de la API que usa

`POST /cuentas/alumnos`, `POST /cuentas/google/alumnos`, `GET /auth/google/configuracion`, `POST /auth/google` y las tres de `/auth/codigo-recuperacion`. El detalle está en `api/README.md`.
