# Probar la app en un celular real (M8)

Todo lo de M1 a M8 se probó en el emulador Pixel 9 (Android 17). Esta guía es para la prueba en un teléfono físico. Ahí se revisa lo que el emulador no puede hacer: la cámara con un medidor de verdad, las notificaciones con la pantalla apagada y la lectura en voz alta de TalkBack.

## 1. Preparar la computadora

1. Arrancar XAMPP: Apache (puerto 8080) y MySQL (3307).
2. Arrancar el backend Ktor en `movil/backend`:

   ```powershell
   java -cp "build/install/ecovolt-backend-kotlin/lib/*" com.ecovolt.backend.MainKt
   ```

   Debe decir `Notificaciones push activadas (proyecto ecovolt-38776)`. Escucha en todas las interfaces (`0.0.0.0:3000`).
3. Conectar la computadora y el teléfono **a la misma red Wi-Fi**.
4. Buscar la IP de la computadora con `ipconfig` (por ejemplo `192.168.0.18`).
5. Windows ya tiene la regla de firewall **EcoVolt API** (TCP 3000, entrada).
6. Para comprobar, abrir `http://IP:3000/api/v1/salud` en el navegador del teléfono.

## 2. Instalar la app

- **Con Android Studio:** activar *Opciones de desarrollador → Depuración por USB* en el teléfono, conectarlo y pulsar **Run** con el teléfono elegido.
- **Con el APK:** copiar `movil/frontend/androidApp/build/outputs/apk/debug/androidApp-debug.apk` al teléfono e instalarlo. Hay que permitir "instalar apps de origen desconocido".

La app de depuración apunta a `10.0.2.2:3000`, que solo existe en el emulador, y la dirección no se puede cambiar desde la app. **Antes de compilar**, escribe en `movil/frontend/gradle.properties`:

```
ecovolt.urlDesarrollo=http://IP:3000
```

con la IP del paso 1.4. Al terminar la prueba, déjala vacía otra vez para volver al emulador.

## 3. Qué revisar

| # | Prueba | Cómo | Qué debe pasar |
|---|---|---|---|
| 1 | OCR con un medidor real | Lectura → Tomar foto del medidor | Reconoce los dígitos; si no, ofrece capturar a mano |
| 2 | Push con la pantalla apagada | Entrar como operativo; desde otra cuenta enviar un reporte | Llega "Nuevo reporte en …"; al tocarla abre el reporte |
| 3 | Envío al volver la red | Modo avión → tomar una lectura → cerrar la app → quitar modo avión | "Se enviaron tus pendientes" |
| 4 | Recordatorios | Dejar la app cerrada varias horas el día límite de la lectura | "Hoy toca la lectura de …" |
| 5 | Modo oscuro | Perfil → Accesibilidad → Oscuro; también "Como el teléfono" con el modo oscuro de Android | Todas las pantallas oscuras y legibles; barra de estado con íconos claros |
| 6 | Tamaño de letra | A++ y además letra grande en Ajustes de Android | Nada se corta ni se encima |
| 7 | Alto contraste | Activarlo con tema claro y oscuro | Textos y bordes más marcados |
| 8 | Reducir animaciones | Activarlo y abrir la app | Pasa directo, sin la barra animada del inicio |
| 9 | TalkBack | Ajustes de Android → Accesibilidad → TalkBack | Lee los botones, los interruptores ("activado/desactivado") y las opciones elegidas |
| 10 | Rendimiento | Usar la app 10 minutos | Sin cierres; las fotos de los reportes pesan ≤ 195 KB |

Anotar el modelo del teléfono, la versión de Android y el resultado de cada prueba en `documentacion/Pruebas Unitarias.docx`. Se agregan en `documentacion/generar/pruebas.js`, en la sección "M8".
