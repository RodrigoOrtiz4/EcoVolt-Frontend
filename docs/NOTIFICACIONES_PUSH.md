# Notificaciones push (Firebase Cloud Messaging)

La app y el backend ya traen el código. Solo falta conectar tu proyecto de Firebase: un archivo en la app y una llave en el servidor. Mientras no los pongas, todo funciona igual, solo que sin notificaciones.

## Qué avisos llegan

| Cuándo | A quién |
| --- | --- |
| Alguien envía un reporte de desperdicio o falla | Director y responsable de lecturas |
| Cambia el estatus de un reporte (en proceso, resuelto) | Quien lo envió |
| La lectura del lunes marca más de 5 kWh desde el viernes (consumo fantasma) | Todos |
| Viernes 13:00 y 14:30 si falta la lectura de cierre; lunes 7:30 y 8:30 si falta la de apertura | Director y responsable de lecturas |

## 1. Crear el proyecto en Firebase

1. Entra a [console.firebase.google.com](https://console.firebase.google.com) y crea un proyecto (por ejemplo "EcoVolt"). Google Analytics no hace falta.
2. En el proyecto: **Agregar app → Android**.
3. **Nombre del paquete:** `com.example.myapplication`. Tiene que ser exactamente el `applicationId` de `androidApp/build.gradle.kts`; si algún día lo cambias, registra la app otra vez en Firebase.
4. Descarga **google-services.json** y ponlo en la carpeta **`androidApp/`** (junto a su `build.gradle.kts`). El nombre debe ser exacto, sin "(1)".
5. Los demás pasos del asistente de Firebase (agregar plugins y dependencias) ya están hechos en el proyecto: sáltalos.
6. En Android Studio, **Sync** y luego **Run**. Al iniciar sesión, la app pide permiso para mostrar notificaciones (Android 13 o más nuevo).

Para probar en el emulador, usa una imagen **con Google Play** (en el Device Manager, la que tiene el ícono de Play Store). En un celular físico funciona directo.

## 2. Llave del servidor (backend)

1. En Firebase: **⚙ Configuración del proyecto → Cuentas de servicio → Generar nueva clave privada**. Se descarga un JSON.
2. **Esa llave es secreta**: no la subas a GitHub ni la mandes por chat.
3. **En tu computadora:** guárdala como `firebase-credenciales.json` en la carpeta del backend (junto a `build.gradle.kts`). Ya está en el `.gitignore`.
4. **En Render:** en el servicio del backend, **Environment → Secret Files → Add Secret File**:
   - Filename: `firebase-credenciales.json`. Contenido: pega todo el JSON.
   - Agrega la variable de entorno `FIREBASE_CREDENTIALS_PATH` = `/etc/secrets/firebase-credenciales.json`.
   - Guarda; Render vuelve a desplegar.

Al arrancar, el backend debe mostrar `Notificaciones push activadas (proyecto ...)`. Si dice `Notificaciones push desactivadas`, no encontró la llave.

## 3. Probar

1. Abre la app, inicia sesión y acepta el permiso de notificaciones.
2. Manda una notificación de prueba a tus propios teléfonos:

   ```
   POST https://TU-BACKEND/notificaciones/prueba
   Authorization: Bearer <tu token>
   ```

   Si no tienes cómo mandar la petición, prueba el flujo real: entra como `alumno1` desde un teléfono y envía un reporte; al `director` (en otro teléfono) le llega el aviso.

## Cómo funciona por dentro

- El teléfono se identifica con su **ID de instalación de Firebase (FID)**. Es la forma actual; los "tokens" de FCM están en desuso desde Cloud Messaging 25.1.0. En el manifest está activado con `firebase_messaging_installation_id_enabled`.
- Al iniciar sesión, y cada vez que se abre la app con sesión, la app llama a `FirebaseMessaging.register()` y manda el FID a `POST /dispositivos`. Al cerrar sesión lo da de baja con `DELETE /dispositivos/{fid}`.
- Si otra persona inicia sesión en el mismo teléfono, el teléfono pasa a ser suyo.
- El backend manda los avisos con el Firebase Admin SDK y borra los teléfonos que Firebase reporta como inexistentes.
- **Render gratuito se duerme** cuando nadie lo usa. Los recordatorios de lectura tienen 30 minutos de margen, pero si el servidor está dormido toda esa media hora, ese recordatorio no sale. Los avisos de reportes y consumo fantasma sí llegan siempre, porque se mandan justo cuando alguien usa la app.

## Archivos

| Parte | Archivo |
| --- | --- |
| Permiso y registro del teléfono | `androidApp/.../AndroidNotificacionesPush.kt` |
| Recibir y mostrar notificaciones | `androidApp/.../EcoVoltMessagingService.kt` |
| Canal de notificaciones | `androidApp/.../CanalNotificaciones.kt` |
| Alta y baja en el backend | `shared/.../data/repository/PushRepository.kt` |
| Backend: a quién avisar y cuándo | `Notificador.kt`, `Recordatorios.kt`, `EnvioFcm.kt` |
