# EcoVolt en el navegador (web app)

La versión web es **la misma app** de `shared` (mismas pantallas, ViewModels y llamadas al backend) compilada a **WebAssembly** con Compose Multiplatform. Solo cambian las piezas que dependen de la plataforma.

## Probarla en la computadora

1. Abre el proyecto en Android Studio (la carpeta que tiene `settings.gradle.kts`) y espera a que termine de sincronizar Gradle.
2. En la terminal de Android Studio:

   ```
   ./gradlew :webApp:wasmJsBrowserDevelopmentRun
   ```

   En Windows: `gradlew.bat :webApp:wasmJsBrowserDevelopmentRun`

3. Se abre http://localhost:8080 con la app. La primera vez tarda porque descarga las herramientas de Kotlin/Wasm.

Para probarla desde el celular en la misma red Wi-Fi, abre `http://IP-de-tu-computadora:8080`.

> No hace falta correr tareas de *lock* (`kotlinWasmUpgradeYarnLock`, `kotlinWasmUpgradePackageLock`): están desactivadas en `build.gradle.kts` porque en Windows a veces fallan. Usa una carpeta sin espacios ni símbolos, por ejemplo `C:\EcoVolt\FrontEnd`.

> Si el navegador muestra **"Cannot use 'import.meta' outside a module"**: detén la tarea, borra la carpeta `build` de la raíz y la de `webApp`, vuelve a correr la tarea y recarga con **Ctrl + Shift + R**. En la terminal debe salir la línea `[EcoVolt] webpack.config.d aplicado: salida módulo ES, sin eval`; si no sale, Gradle no tomó el archivo `webApp/webpack.config.d/ecovolt-modulo.js`.

## Generar los archivos para publicarla

```
./gradlew :webApp:wasmJsBrowserDistribution
```

El resultado queda en `webApp/build/dist/wasmJs/productionExecutable/` (index.html, ecovolt.js, los .wasm y las fuentes). Es un sitio **estático**: se sube esa carpeta completa a cualquier hosting de archivos, por ejemplo:

- **Netlify Drop** (app.netlify.com/drop): arrastrar la carpeta y listo.
- **GitHub Pages**: subir el contenido de la carpeta a un repositorio y activar Pages.
- **Render → Static Site**: un repositorio con esos archivos y *Publish directory* = la carpeta.

El servidor debe entregar los `.wasm` con el tipo MIME **`application/wasm`**; si no, el navegador no puede compilar la app. Abrir `index.html` con doble clic **no** funciona: hay que usar un servidor.

## Configuración del servidor (MIME, nginx, Apache, Docker)

Todo está en `webApp/deploy/` y en los archivos que viajan con el sitio:

| Archivo | Para qué |
| --- | --- |
| `webApp/deploy/nginx/mime.types` | Lista de tipos MIME de nginx con `application/wasm`, `text/javascript` para `.mjs` y `application/manifest+json` |
| `webApp/deploy/nginx/ecovolt.conf` | Sitio para un nginx instalado a mano (Linux o Windows) |
| `webApp/deploy/nginx/ecovolt.conf.template` | El mismo sitio para Docker; el puerto se toma de la variable `PORT` |
| `webApp/deploy/Dockerfile` | Imagen `nginx:alpine` con el sitio listo |
| `webApp/deploy/preparar-web.ps1` / `.sh` | Compila la web y la copia a `webApp/deploy/sitio/` |
| `.htaccess` (dentro del sitio) | Lo mismo para Apache (XAMPP, hosting compartido) |
| `_headers` (dentro del sitio) | Lo mismo para Netlify y Cloudflare Pages |

La configuración de nginx (y la de Apache) hace esto:

- `.wasm` → `application/wasm`, aunque el `mime.types` del servidor sea viejo y no lo tenga.
- Comprime con gzip el `.wasm`, el JavaScript, el CSS y las fuentes (el `.wasm` baja a menos de la mitad).
- `index.html`, `ecovolt.js` y los `.wasm` con `Cache-Control: no-cache`: al publicar una versión nueva los navegadores la toman de inmediato. Fuentes e imágenes se guardan 7 días.
- Cualquier ruta desconocida regresa a `index.html` (la app tiene una sola página).

Se probó con nginx 1.24 y Apache 2.4: los `.wasm` salen como `application/wasm`, comprimidos, y las rutas desconocidas regresan la app.

### Opción A: Docker con nginx (sirve para Render)

1. Genera el sitio. En PowerShell, desde la carpeta del proyecto:

   ```powershell
   .\webApp\deploy\preparar-web.ps1
   ```

   Si no tienes `JAVA_HOME`, el script usa el Java de Android Studio (`C:\Program Files\Android\Android Studio\jbr`).
2. Pruébalo en tu computadora (necesitas Docker Desktop):

   ```
   cd webApp/deploy
   docker build -t ecovolt-web .
   docker run -p 8080:8080 ecovolt-web
   ```

   y abre http://localhost:8080.
3. En **Render**: sube el proyecto con la carpeta `webApp/deploy/sitio/` incluida, crea un **Web Service** con *Runtime: Docker*, *Root Directory* `webApp/deploy` y *Dockerfile Path* `Dockerfile`. Render pasa el puerto en `PORT` y nginx lo usa solo. Cada vez que cambies la app vuelve a correr `preparar-web.ps1` y sube los cambios.

### Opción B: nginx instalado a mano

1. Copia el contenido de `webApp/build/dist/wasmJs/productionExecutable/` a la carpeta del sitio (por ejemplo `/var/www/ecovolt`, o en Windows `C:/nginx/html/ecovolt`).
2. Copia `webApp/deploy/nginx/mime.types` y `ecovolt.conf` a la carpeta `conf` de nginx.
3. En `ecovolt.conf` cambia `root` por la carpeta del paso 1 (y `listen` si no usas el puerto 80).
4. En `nginx.conf`, dentro del bloque `http { ... }`, deja `include mime.types;` y agrega `include ecovolt.conf;`. Quita o cambia el `server` de ejemplo que trae nginx si también usa el puerto 80.
5. Revisa y recarga: `nginx -t` y luego `nginx -s reload`.

### Opción C: Apache, Netlify, GitHub Pages

Solo sube la carpeta `productionExecutable`: el `.htaccess` (Apache, necesita `AllowOverride All`) y el `_headers` (Netlify) ya van adentro. GitHub Pages ya sirve los `.wasm` con el tipo correcto.

## El backend

La web llama al mismo backend de Render (`AppConfig.BASE_URL`). Como la página está en otro dominio, el navegador exige **CORS**: el backend actualizado ya lo trae (`install(CORS)` en `Application.kt`), así que **hay que volver a desplegarlo**.

- Sin configurar nada, acepta peticiones desde cualquier sitio (la sesión viaja en el encabezado `Authorization`, no en cookies).
- Si al iniciar sesión sale "No se pudo conectar con el servidor", casi siempre es que en Render sigue el backend **anterior, sin CORS** (el navegador bloquea la respuesta y Ktor solo ve "Failed to fetch"). Otra causa es que el servicio gratuito de Render esté dormido: la primera petición tarda ~1 minuto; espera y vuelve a intentar. Para revisarlo, en la consola del navegador (F12) aparece un aviso de CORS cuando es lo primero.
- Para permitir solo tu web, en Render → Environment agrega `CORS_ORIGENES` con las direcciones separadas por comas, por ejemplo:
  `https://ecovolt-web.netlify.app,http://localhost:8080`

## Qué cambia respecto a Android

| Función | Android | Web |
| --- | --- | --- |
| Guardar sesión, lecturas, consejos y avance de cursos | SharedPreferences | localStorage del navegador |
| Foto del medidor | Cámara + ML Kit (sin internet) | Celular: abre la cámara. Computadora: elegir una foto. OCR con Tesseract.js, que se descarga la primera vez (necesita internet) |
| Si el OCR no lee el número | "No pudimos leer la foto" + captura manual | Igual |
| Fotos de los reportes | Cámara o galería, reducidas a 1280 px | Igual (cámara o archivo), reducidas a 1280 px en el navegador |
| Exportar historial (CSV) | Menú para compartir | Se descarga el archivo |
| Notificaciones push | Firebase Cloud Messaging | No disponibles en la web |
| Botón "atrás" del sistema | Regresa a la pantalla anterior | Se usa la flecha de cada pantalla |

El OCR de Tesseract.js es menos preciso que ML Kit con pantallas de 7 segmentos; por eso la app siempre deja confirmar o corregir el número.

La app ocupa toda la ventana y se acomoda al ancho: en el celular se ve como en Android y en la computadora aparece el menú lateral con el contenido en columnas (ver `docs/DISENO_ADAPTATIVO.md`).

## Navegadores compatibles

Kotlin/Wasm necesita WebAssembly con recolector de basura (WasmGC): **Chrome o Edge 119+**, **Firefox 120+** y **Safari 18.2+** (iPhone con iOS 18.2 o más nuevo). En navegadores más viejos la página se queda en "Cargando EcoVolt…" y muestra un aviso para actualizar.

## Archivos

| Archivo | Qué hace |
| --- | --- |
| `webApp/build.gradle.kts` | Módulo web (wasmJs) que usa `shared` |
| `webApp/webpack.config.d/ecovolt-modulo.js` | Empaqueta la app como módulo ES sin `eval`. Kotlin 2.4.20 genera código con `import.meta` (KT-87116) que de otra forma falla con "Cannot use 'import.meta' outside a module" |
| `webApp/src/wasmJsMain/kotlin/.../web/Main.kt` | Arranca la app en la página y carga las fuentes de respaldo |
| `webApp/src/wasmJsMain/resources/index.html` | La página, con la pantalla de carga |
| `webApp/src/wasmJsMain/resources/ecovolt-web.js` | Cámara/archivos, reducción de fotos, OCR con Tesseract.js y descargas |
| `webApp/src/wasmJsMain/resources/.htaccess`, `_headers` | Tipos MIME y caché para Apache y Netlify |
| `webApp/deploy/` | nginx (`mime.types`, `ecovolt.conf`), Dockerfile y scripts para generar el sitio |
| `webApp/src/commonMain/composeResources/files/` | Fuentes de respaldo: emojis (Noto Color Emoji) y flechas (Noto Sans Math), recortadas a los caracteres que usa la app |
| `shared/src/wasmJsMain/...` | Versiones web de: localStorage, fecha y hora, imágenes, cámara/OCR, fotos y descarga del CSV |
| `shared/build.gradle.kts` | Agrega el destino `wasmJs` y el motor HTTP del navegador (`ktor-client-js`) |

Las fuentes Noto son de Google bajo la licencia SIL Open Font License 1.1 (la misma que Nunito, ver `NUNITO_LICENCIA_OFL.txt`).
