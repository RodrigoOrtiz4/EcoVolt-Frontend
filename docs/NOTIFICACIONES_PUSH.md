# Notificaciones (avisos, push y recordatorios)

La app tiene tres formas de avisar. Las dos primeras funcionan sin configurar nada; la tercera (push) usa el proyecto de Firebase del equipo (`ecovolt-38776`), ya configurado y probado en el emulador.

| Qué | Cómo llega | Necesita |
| --- | --- | --- |
| **Avisos** dentro de la app (reportes nuevos, alertas de consumo, lecturas que faltan o registradas, cursos publicados, solicitudes de cuenta) | Campana con el número sin leer (Inicio, Lectura o Reportes) y en Perfil → Avisos | Nada: vienen de `GET /notificaciones` de la API |
| **Recordatorios** del teléfono: lectura que vence hoy o que ya venció (RF-011); sesión del curso a medias (RF-031) | Notificación que programa el propio teléfono con WorkManager, cada 3 horas y al abrir la app | Permiso de notificaciones (Android 13+). Funciona sin internet con los últimos datos guardados |
| **Push** de los mismos avisos de la API, con la app cerrada | Firebase Cloud Messaging | `google-services.json` en la app y la cuenta de servicio en el backend Ktor |

## Qué avisos hay y a quién llegan

| Aviso | Lo recibe | Al tocarlo en Avisos |
| --- | --- | --- |
| Nuevo reporte | Administrativos y operativos | Abre el reporte |
| Nuevo curso | Alumnos de los grupos donde el docente lo publica (si ya estaba publicado, solo los grupos nuevos) | Abre el curso |
| Lectura registrada | Administrativos (no a quien la registró) | Solo la marca como leída |
| Alerta de consumo, lectura faltante, solicitud de cuenta | Administrativos / responsables | Solo la marca como leída |

## Al tocar una notificación

La app abre la sección del aviso (`navigation/DestinoNotificacion.kt`) y lo marca como leído:

| Notificación | Abre |
| --- | --- |
| Nuevo reporte | Detalle del reporte |
| Nuevo curso / sesión a medias | El curso |
| Lectura registrada | Historial de lecturas |
| Lectura faltante / recordatorio de lectura | Lectura |
| Envío de pendientes | Lectura (o Reportes si solo eran reportes) |
| Alerta de consumo, solicitud de cuenta | Lista de avisos |

El push lleva en sus datos `tipo`, `enlace` y `avisoId`. Con la app cerrada, Firebase arma la notificación y pone esos datos como extras del intent; con la app abierta la arma `AvisosDelTelefono`. `MainActivity` (launchMode `singleTask`) los lee en `onCreate` y `onNewIntent`.

## Envío automático de pendientes

Si una lectura o un reporte se guarda en el teléfono sin conexión, se programa `EnvioPendientesWorker` (WorkManager, condición "hay red"). Cuando vuelve la red, aunque la app esté cerrada, envía la cola y avisa: "Se enviaron tus pendientes" o, si una lectura salió atípica, "Revisa tus pendientes". A los administradores les llega además el push de "Lectura registrada".

## Cómo viaja un aviso push (guía 7.9)

```
API PHP crea el aviso (tabla notificaciones)
   └─ busca los teléfonos de esa persona (tabla dispositivos, migración 007)
      └─ POST http://127.0.0.1:3000/interno/push  (backend Ktor, con la clave PUSH_CLAVE)
         └─ Ktor lo manda con Firebase y responde qué teléfonos ya no existen
            └─ la API los borra
```

- La app da de alta el teléfono con `POST /dispositivos { fid, plataforma }` al iniciar sesión y cada vez que se abre, y lo da de baja con `DELETE /dispositivos/{fid}` al cerrar sesión (antes de borrar el token).
- El teléfono se identifica con su **ID de instalación de Firebase (FID)**. Si otra persona inicia sesión en el mismo teléfono, el FID pasa a esa persona.
- Si Ktor está apagado o Firebase no está configurado, el aviso igual queda en la API y se ve en la campana.

## Configurar Firebase (cuando el equipo cree el proyecto)

1. En [console.firebase.google.com](https://console.firebase.google.com): crear el proyecto y **Agregar app → Android** con el paquete **`com.ecovolt.app`**.
2. Descargar **google-services.json** y ponerlo en **`androidApp/`**. Sin ese archivo la app compila igual, pero sin push (`androidApp/build.gradle.kts` solo aplica el plugin si existe).
3. En Firebase: **Configuración del proyecto → Cuentas de servicio → Generar nueva clave privada**. Guardarla como **`firebase-credenciales.json`** en la carpeta del backend Ktor (`movil/backend`). Es secreta: ya está en el `.gitignore`.
4. Al arrancar Ktor debe decir `Notificaciones push activadas (proyecto ...)` y `Push de la API central: activo`.
5. Para el emulador, usar una imagen **con Google Play**.

## Clave entre la API y Ktor

- La API lee `PUSH_URL` y `PUSH_CLAVE` de `api/.env`.
- Ktor lee la misma clave de la variable `PUSH_CLAVE` o del archivo `movil/backend/push-clave.txt` (no se sube al repositorio).
- `/interno/push` solo acepta llamadas desde la misma computadora y con esa clave.

## Probar sin Firebase

1. Registrar un FID de prueba con `POST /dispositivos` y crear un aviso (por ejemplo, un reporte nuevo de un alumno: le llega al operativo).
2. En la consola de Ktor aparece: `Aviso "Nuevo reporte en ..." para 1 teléfono(s): Firebase no está configurado, no se envía.`

## Archivos

| Parte | Archivo |
| --- | --- |
| Pantalla de avisos y campana | `shared/.../ui/avisos/`, `ui/components/BotonAvisos.kt` |
| Rutas de avisos y dispositivos | `shared/.../data/remote/AvisoApi.kt` |
| Alta y baja del teléfono | `shared/.../data/repository/PushRepository.kt` |
| Qué recordar y cuándo | `shared/.../service/RecordatoriosLocales.kt` |
| Recordatorios programados | `androidApp/.../RecordatoriosWorker.kt` |
| Mostrar notificaciones y leer lo que traen | `androidApp/.../AvisosDelTelefono.kt` |
| Qué sección abre cada una | `shared/.../navigation/DestinoNotificacion.kt` |
| Envío de pendientes al volver la red | `androidApp/.../EnvioPendientesWorker.kt`, `shared/.../service/EnvioAutomatico.kt` |
| Permiso y FID de Firebase | `androidApp/.../AndroidNotificacionesPush.kt` |
| Recibir push con la app abierta | `androidApp/.../EcoVoltMessagingService.kt` |
| API: teléfonos y envío | `api/app/Http/Controllers/DispositivoController.php`, `Repositories/NotificacionConPush.php`, `Support/EnvioPush.php` |
| Ktor: envío con Firebase | `movil/backend/.../PushInterno.kt`, `EnvioFcm.kt` |
