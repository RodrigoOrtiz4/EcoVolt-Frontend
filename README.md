# EcoVolt — app móvil (Kotlin Multiplatform, Android)

- `shared/src/commonMain`: pantallas (Compose), modelos, repositorios y lógica compartida.
- `shared/src/androidMain`: lo que depende de Android (almacenamiento, recordatorios, voz).
- `shared/src/commonTest`: pruebas de la lógica compartida.
- `androidApp`: la aplicación Android (actividad, Firebase, cámara y OCR, Google).

La app habla con el backend Ktor (`movil/backend`), que reenvía a la API PHP central.

## Compilar

| Qué | Comando |
|---|---|
| Versión de desarrollo | `./gradlew :androidApp:assembleDebug` |
| Pruebas | `./gradlew :shared:testAndroidHostTest` |
| Versión final | `./gradlew :androidApp:assembleRelease` |

La dirección del backend Ktor va en `gradle.properties` (sin `/api/v1` ni diagonal final) y **la app no permite cambiarla**:

| Propiedad | Para qué | Si queda vacía |
|---|---|---|
| `ecovolt.urlServidor` | Versión final. Tiene que ser HTTPS, por ejemplo `https://movil.tuescuela.edu.mx` | La versión final no se compila |
| `ecovolt.urlDesarrollo` | Versión de desarrollo. En un celular: `http://IP-de-la-computadora:3000` | Usa `http://10.0.2.2:3000` (la computadora vista desde el emulador) |

La versión final apunta al Ktor de Railway (`https://ktor-ecovolt-movil.up.railway.app`) y sale **firmada con la llave de depuración** de la computadora que la compila (`%USERPROFILE%\.android\debug.keystore`), cuya SHA-1 ya está registrada en Google Cloud para «Continuar con Google». El APK queda en `androidApp/build/outputs/apk/release/androidApp-release.apk`; se publica en la portada web como `web/public/descargas/ecovolt.apk`. Nunca publiques el APK de desarrollo.

- **Respalda `debug.keystore`.** Una actualización solo se instala encima de la app si se firma con la misma llave. Compilada en otra computadora (con otra llave de depuración), habría que desinstalar la app antes de instalar la nueva.
- Para cada versión nueva sube `versionCode` (y `versionName`) en `androidApp/build.gradle.kts`.
- Play Store no acepta esta llave: para publicar ahí habría que crear una llave propia y registrar su SHA-1 en Google Cloud.

## Leer el medidor con la cámara (OCR)

Disponible para los roles **Director** y **Responsable de lecturas** (botón "📷 Leer medidor con la cámara" en la pantalla de inicio).

1. Se elige si es la lectura del **viernes** (cierre) o del **lunes** (inicio).
2. Se toma la foto con la app de cámara del sistema y **ML Kit** reconoce el texto en el celular, sin internet.
3. `ExtractorLectura` propone los números que parecen la lectura; el usuario elige o corrige el valor.
4. Al tocar **Guardar lectura** se envía al backend con `POST /lecturas` (con el token de la sesión). Si el servidor la acepta, también se guarda en el teléfono.

Archivos de la función:

```
shared/src/commonMain/.../service/LectorMedidor.kt      Contrato de la cámara (lo implementa androidApp)
shared/src/commonMain/.../service/ExtractorLectura.kt   Busca la lectura dentro del texto del OCR
shared/src/commonMain/.../service/Fecha.kt              fechaHoy() (expect) + androidMain/.../Fecha.android.kt (actual)
shared/src/commonMain/.../ui/captura/                   CapturaScreen y CapturaViewModel
shared/src/commonMain/.../data/remote/EcovoltApi.kt     enviarLectura() → POST /lecturas
androidApp/.../AndroidLectorMedidor.kt                  Cámara del sistema + ML Kit
androidApp/src/main/res/xml/file_paths.xml              Carpeta temporal de la foto (FileProvider)
```

Requiere el backend con la ruta `POST /lecturas` (EcoVolt - BackEnd).

---

## Reportes de desperdicio o falla (RFN-19)

Disponible para **todos los roles** (botón "📝 Reportar desperdicio o falla" en la pantalla de inicio).

1. Se elige el tipo: **Desperdicio** (luces o equipos encendidos sin uso) o **Falla** (algo descompuesto).
2. Se escribe el **área** (hay botones rápidos: Salón, Baños, Laboratorio...) y una **descripción** (10 a 500 caracteres).
3. Se agrega una **foto** con la cámara o desde la galería. `AndroidSelectorFoto` la reduce a 1280 px y la comprime en JPG (~200 KB).
4. Al tocar **Enviar reporte** se manda al backend con `POST /reportes` (la foto va en Base64 dentro del JSON).
5. En la lista, el **Director** y el **Responsable** ven todos los reportes con el nombre de quien los envió; los demás ven solo los suyos. La foto se descarga al tocar "Ver foto" (`GET /reportes/{id}/foto`).

```
shared/src/commonMain/.../model/Reporte.kt                 TipoReporte y Reporte
shared/src/commonMain/.../service/SelectorFoto.kt          Contrato para conseguir la foto (lo implementa androidApp)
shared/src/commonMain/.../service/Imagen.kt                ByteArray.aImagen() (expect) + androidMain/.../Imagen.android.kt (actual)
shared/src/commonMain/.../data/remote/ReporteDto.kt        JSON de /reportes
shared/src/commonMain/.../data/repository/ReporteRepository.kt
shared/src/commonMain/.../ui/reportes/                     ReportesScreen (lista) y NuevoReporteScreen (formulario) con sus ViewModels
androidApp/.../AndroidSelectorFoto.kt                      Cámara / galería del sistema, reducir y comprimir la foto
```

## Consejos de ahorro (RFN-25)

Disponible para **todos los roles** (botón "💡 Consejos de ahorro").

- Pestañas **Escuela** y **Hogar**. Los consejos vienen del backend (`GET /consejos`) y se guardan en el teléfono para verlos sin internet.
- En la pestaña Escuela aparece una **recomendación con datos reales**: con las lecturas guardadas se calcula el consumo del último fin de semana; si pasa el umbral de `ConsumoService.hayConsumoFantasma` (5 kWh) se avisa de **consumo fantasma**.

```
shared/src/commonMain/.../model/Consejo.kt                 AmbitoConsejo y Consejo
shared/src/commonMain/.../data/remote/ConsejoDto.kt        JSON de /consejos
shared/src/commonMain/.../data/local/ConsejoStorage.kt     Contrato + androidMain/.../SharedPrefsConsejoStorage.kt
shared/src/commonMain/.../data/repository/ConsejoRepository.kt
shared/src/commonMain/.../ui/consejos/                     ConsejosScreen y ConsejosViewModel
```

Ambos módulos requieren el backend con las rutas `/reportes` y `/consejos` (EcoVolt - BackEnd).

## Cursos: evaluación, lecciones y puntos (alumno)

Pestaña **Cursos** (y "Sigue aprendiendo" en Inicio). Cada curso tiene tres pasos que se abren en orden:

1. **Evaluación inicial**: una pregunta por pantalla. Al enviarla se ve "Tu punto de partida"; las respuestas correctas no se muestran para no adelantar el contenido.
2. **Lecciones**, una tras otra: título, resumen, minutos de lectura y bloques (texto, notas de color, listas con palomitas e imágenes). Al final puede haber una **pregunta rápida** que no cuenta para la calificación: se ve al momento si se acertó. "Terminé, siguiente lección" la marca como leída.
3. **Evaluación final**: las mismas preguntas. El resultado compara "Al iniciar → Al terminar", dice cuánto mejoró, cuántos puntos ganó (25 por curso) y cuántos tiene, y deja revisar las respuestas.

Si se toca algo bloqueado, la app explica por qué y en qué paso va (por ejemplo, "Vas en la lección 2 de 3"). Las respuestas de una evaluación a medias se guardan en el teléfono para seguir después; los cursos y lecciones abiertos se pueden ver sin internet. Un recordatorio local avisa una vez al día si hay un curso a medias.

```
shared/src/commonMain/.../model/Aprendizaje.kt              CursoAlumno, Evaluacion, Leccion, BloqueLeccion, ResultadoEvaluacion...
shared/src/commonMain/.../data/remote/AprendizajeApi.kt      /mis-cursos, /mis-cursos/{id}/evaluacion, /mis-sesiones/{id}, /lecciones/imagenes/{nombre}
shared/src/commonMain/.../data/repository/AprendizajeRepository.kt
shared/src/commonMain/.../ui/cursos/                         CursosScreens (lista, pasos, evaluación, resultado y lección) y sus ViewModels
```

## Retos (alumno)

Pestaña **Retos**: los que publicó el docente en su grupo, con su estado (pendiente, en revisión, validado, rechazado con el motivo o vencido). Se envían con una foto opcional y un comentario; los puntos llegan cuando el docente valida (escuela 10, hogar 15). Un reto rechazado se puede volver a enviar. Llegan avisos push cuando hay un reto nuevo y cuando se valida o rechaza.

Las rutas nuevas pasan por el intermediario Ktor (`movil/backend`, lista `RUTAS_MOVIL` en `Intermediario.kt`).

## Lectura inmersiva de las lecciones

En cada lección, el botón **«Escuchar y leer cómodo»** abre la lección en pantalla completa para leerla con calma:

- **Lectura en voz alta** con el motor de voz del teléfono (`androidApp/AndroidLectorVoz.kt`, TextToSpeech, voz en español de México o cualquier español). Sin internet ni servicios externos. Botones de anterior, reproducir/pausar y siguiente; al pausar, sigue desde la palabra en la que iba.
- **La palabra que se lee se resalta** y el párrafo actual se marca (y los demás se atenúan si está activo «Enfocar el párrafo»). Tocar un párrafo lo lee desde ahí.
- **Opciones** (botón «T»): tamaño de letra, fondo claro, crema u oscuro, velocidad de la voz y más espacio entre letras y renglones. Se guardan en el teléfono (`LecturaInmersivaRepository`).
- Si falta la voz en español, avisa y ofrece descargarla; si el teléfono no tiene motor de voz, quedan las opciones de lectura.
- Se lee el título, los párrafos, las notas, las listas y el pie de las imágenes (`fragmentosDe` en `model/LecturaInmersiva.kt`). La lógica está en `ui/inmersiva/LecturaInmersivaEstado.kt` y sus pruebas en `LecturaInmersivaTest`.
- El manifiesto declara `TTS_SERVICE` en `<queries>`: desde Android 11 es necesario para usar el motor de voz.

## Nombre tomado de Google

Si el alumno se registra con Google y Google da su nombre y apellido, esos campos se llenan solos y quedan en solo lectura ("Se toma de tu cuenta de Google"); la API también los toma del comprobante de Google. En "Mis datos" tampoco se pueden editar mientras `nombreDeGoogle` sea `true` (migración 015); el teléfono sí.

## Solicitudes de cuenta (Administrativo)

Pestaña **Cuentas**, solo del Administrativo: las solicitudes del personal que llegaron desde la web, con rol solicitado, teléfono, fecha y si entrará con contraseña o con Google. Se elige el rol que tendrá (puede ser otro) y se **acepta** o se **rechaza** (pide confirmación). La API le manda el correo a la persona, igual que desde la web.

Con cada solicitud nueva llega el aviso "Nueva solicitud de cuenta" (también por push); al tocarlo se abre esta pestaña. Rutas: `GET /usuarios?estado=PENDIENTE`, `POST /usuarios/{id}/aceptar` (`rol`) y `POST /usuarios/{id}/rechazar`, con 30 s de espera porque mandan correo.

```
shared/src/commonMain/.../ui/solicitudes/    SolicitudesScreen y SolicitudesViewModel
shared/src/commonMain/.../data/remote/SolicitudesApi.kt, model/SolicitudCuenta.kt
```

## Inicio de sesión con Google

«Continuar con Google» en el login, «Registrarme con Google» al crear la cuenta de alumno y «Cuenta de Google» en Perfil (vincular o desvincular), con **Credential Manager** de Android:

- `androidApp/AndroidInicioGoogle.kt` muestra la hoja «Elige una cuenta» y obtiene el ID token, con un `nonce`.
- El ID de cliente web (`serverClientId`) se lo pide la app a la API en `/auth/google/configuracion`. Si la API no tiene Google configurado, el botón no aparece.
- Para que Google acepte la app debe existir en Google Cloud un ID de cliente **Android** con el paquete `com.ecovolt.app` y la SHA-1 de la llave de firma (ver `api/README.md`). El emulador necesita una cuenta de Google agregada en Ajustes.
- **Registrarme con Google** (`ui/registro/Registro*`): si esa cuenta de Google ya tiene cuenta en EcoVolt, entra directo. Si no, el formulario deja de pedir correo y contraseña (pide el código de grupo, nombre, apellido y teléfono; el nombre llega de Google) y `POST /cuentas/google/alumnos` crea la cuenta y abre la sesión.
- Una cuenta creada con Google no tiene contraseña (`usuario.tieneContrasena = false`): en Perfil, la fila «Contraseña» explica que ahí no se puede cambiar ni restablecer y que se crea con «¿Olvidaste tu contraseña?» (código por correo), y la de Google no deja desvincularla.
- Las rutas pasan por el intermediario Ktor (`RUTAS_MOVIL`).

## Recuperar la contraseña

«¿Olvidaste tu contraseña?» manda un código de 6 dígitos al correo (`/auth/codigo-recuperacion`). Con él se crea la contraseña nueva (también la primera de una cuenta creada con Google). Desde el 29/11 no hay pregunta de seguridad ni contraseña temporal, así que al entrar no hay pantallas obligatorias. Todo vive en `ui/login/RecuperarContrasena*`.

