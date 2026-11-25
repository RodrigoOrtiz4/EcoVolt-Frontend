# Diseño adaptativo

La misma interfaz de `shared` se usa en el celular, en tablets y en el navegador. Lo que cambia es **el acomodo**, según el ancho de la ventana (las *window size classes* de Material Design). Como solo depende del ancho, funciona igual en Android y en la web, y se reacomoda sola al girar el teléfono o cambiar el tamaño de la ventana del navegador.

| Ancho de la ventana | Tamaño | Menú de pestañas | Contenido |
| --- | --- | --- | --- |
| Menos de 600 dp | Compacto (celular vertical) | Barra abajo | Una columna |
| 600 a 839 dp | Mediano (tablet, celular acostado) | Riel lateral con íconos | Dos columnas donde hay espacio |
| 840 dp o más | Expandido (computadora) | Menú lateral con nombre y rol de la persona | Dos o tres columnas |

En pantallas anchas la barra blanca de arriba de cada pantalla ocupa **todo el ancho**, y el contenido se alinea a una columna centrada (el margen lateral crece con `margenLateral()`). Así no se ve como "un celular pegado en medio".

## Qué hace cada pantalla en pantallas anchas

| Pantalla | Acomodo |
| --- | --- |
| Bienvenida | Panel verde a la izquierda y opciones de entrada a la derecha |
| Login, registro, recuperar y cambiar contraseña | En computadora: panel verde de EcoVolt a la izquierda y el formulario a la derecha (máximo 600 dp) |
| Inicio | Consumo y gráfica a la izquierda; accesos rápidos y rol a la derecha |
| Historial | Filtros y gráfica a la izquierda; registros a la derecha |
| Cursos | Tarjetas de cursos en 2 o 3 columnas |
| Consejos | Tarjetas de consejos en 2 o 3 columnas |
| Reportes | Tarjetas de reportes en 2 columnas |
| Lectura, perfil y pasos (confirmar lectura, nuevo reporte, curso, lección, evaluación, grupos) | Una columna centrada (máximo 760 dp) |

Las pantallas de tablero (inicio, historial, cursos, consejos, reportes) llegan hasta 1240 dp de ancho para que en monitores muy grandes no se estiren de lado a lado.

## Dónde está en el código

| Archivo | Qué hace |
| --- | --- |
| `ui/adaptativo/Adaptativo.kt` | `TamanoVentana` (compacto, mediano, expandido), `ConTamanoVentana` (mide la ventana en la raíz), `ContenidoCentrado` (ancho máximo), `margenLateral()`, `DosColumnas`, `itemsEnRejilla` y `columnasDisponibles` |
| `ui/components/PanelMarca.kt` | Panel verde con logo, frase y sol animado (bienvenida, splash y formularios en computadora) |
| `ui/components/Animaciones.kt` | `aparecer()`, `pulsable()`, `efectoPresion()`, `cursorMano()` y las transiciones entre pantallas y pestañas |
| `ui/components/NavegacionLateral.kt` | `RielNavegacion` y `MenuLateral`, versiones laterales de `BarraInferior` |
| `navigation/AppNavHost.kt` | `ConNavegacion` elige barra, riel o menú; cada pantalla se envuelve con su ancho máximo |
| `App.kt` | Envuelve la app con `ConTamanoVentana` |

Para adaptar otra pantalla:

- **Márgenes:** usa `padding(horizontal = margenLateral(), ...)` en lugar de `padding(horizontal = 20.dp, ...)` en el contenedor con scroll.

- **Dos bloques lado a lado:** `DosColumnas(primera = { ... }, segunda = { ... })`, dentro de la columna con scroll.
- **Lista en cuadrícula:** en un `LazyColumn`, cambia `items(lista, key = { it.id }) { ... }` por `itemsEnRejilla(lista, columnasDisponibles(), clave = { it.id }) { ... }`.

## Animaciones

| Dónde | Qué hace |
| --- | --- |
| Cambio de pantalla | La nueva entra con fundido y un leve desplazamiento hacia arriba (`transicionPantalla`) |
| Cambio de pestaña | Solo el contenido se funde; el menú se queda quieto (`transicionPestana`) |
| Menú (barra, riel y menú lateral) | La píldora de la pestaña activa crece con rebote y los colores cambian suave; en el menú lateral aparece una rayita verde |
| Botones, tarjetas de cursos, filas y respuestas | Se encogen un poco al presionarlos; en la web muestran el cursor de mano |
| Listas de cursos, consejos y reportes | Las tarjetas se reacomodan deslizándose al filtrar (`animateItem`) |
| Inicio, historial, bienvenida, avisos | Los bloques entran uno tras otro (`aparecer`) |
| Gráfica de consumo y barras de progreso | Crecen desde cero y se llenan poco a poco |
| Splash y panel verde | El logo aparece con rebote; el sol gira muy despacio y la hoja se mece |
| Botón principal | Cambia suave entre el texto y la ruedita de "cargando" |

Todas duran 450 ms o menos (`Duracion` en `Animaciones.kt`) para que la app se sienta ágil.

## Cómo probarlo

- **Web:** cambia el tamaño de la ventana del navegador, o abre las herramientas (F12) y usa el modo de dispositivo para ver celular, tablet y computadora.
- **Android:** gira el teléfono (en horizontal casi todos pasan a "mediano") o usa un emulador de tablet (Pixel Tablet) o el *Resizable emulator* de Android Studio.
