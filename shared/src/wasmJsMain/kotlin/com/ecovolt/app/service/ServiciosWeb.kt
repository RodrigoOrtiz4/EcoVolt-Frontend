@file:OptIn(ExperimentalWasmJsInterop::class)

package com.ecovolt.app.service

import kotlin.io.encoding.Base64
import kotlin.js.Promise

// Versión web de la cámara, el OCR, las fotos de los reportes y la exportación del historial.
// El trabajo con el navegador lo hace ecovolt-web.js (en webApp), que se carga en index.html:
//   ecovoltElegirFoto(camara)  → abre la cámara o el selector de archivos y devuelve la foto
//                                reducida a 1280 px en JPG (Base64), o null si se canceló
//   ecovoltLeerTexto(base64)   → OCR con Tesseract.js; devuelve "" si no está disponible
//   ecovoltDescargar(...)      → descarga un archivo (el CSV del historial)

@JsFun("(camara) => window.ecovoltElegirFoto(camara)")
private external fun elegirFotoJs(camara: Boolean): Promise<JsString?>

@JsFun("(base64) => window.ecovoltLeerTexto(base64)")
private external fun leerTextoJs(base64: String): Promise<JsString>

@JsFun("(nombre, tipo, contenido) => window.ecovoltDescargar(nombre, tipo, contenido)")
private external fun descargarJs(nombre: String, tipo: String, contenido: String)

private fun mensajeDe(error: JsAny?): String = error?.toString() ?: "Error desconocido"

// Pide una foto al navegador y avisa el resultado en Base64 (null = cancelada)
private fun pedirFoto(camara: Boolean, alTerminar: (String?) -> Unit, alFallar: (String) -> Unit) {
    try {
        elegirFotoJs(camara)
            .then { r -> alTerminar(r?.toString()); null }
            .catch { e -> alFallar(mensajeDe(e)); null }
    } catch (e: Throwable) {
        alFallar(e.message ?: "No se pudo abrir la cámara")
    }
}

// Lectura del medidor: foto con la cámara del teléfono o de la computadora y OCR en el navegador.
// Si el OCR no reconoce nada, la app muestra "No pudimos leer la foto" con la captura manual.
class WebLectorMedidor : LectorMedidor {
    override fun capturar(alTerminar: (ResultadoCaptura) -> Unit) {
        pedirFoto(
            camara = true,
            alTerminar = { base64 ->
                if (base64 == null) {
                    alTerminar(ResultadoCaptura.Cancelado)
                } else {
                    val foto = Base64.Default.decode(base64)
                    try {
                        leerTextoJs(base64)
                            .then { texto -> alTerminar(ResultadoCaptura.Texto(texto.toString(), foto)); null }
                            .catch { _ -> alTerminar(ResultadoCaptura.Texto("", foto)); null }
                    } catch (e: Throwable) {
                        alTerminar(ResultadoCaptura.Texto("", foto))
                    }
                }
            },
            alFallar = { alTerminar(ResultadoCaptura.Error("No se pudo tomar la foto: $it")) }
        )
    }
}

// Fotos de los reportes: cámara o archivo de la computadora, ya reducidas y en JPG
class WebSelectorFoto : SelectorFoto {
    override fun tomarFoto(alTerminar: (ResultadoFoto) -> Unit) = obtener(true, alTerminar)

    override fun elegirDeGaleria(alTerminar: (ResultadoFoto) -> Unit) = obtener(false, alTerminar)

    private fun obtener(camara: Boolean, alTerminar: (ResultadoFoto) -> Unit) {
        pedirFoto(
            camara = camara,
            alTerminar = { base64 ->
                alTerminar(
                    if (base64 == null) ResultadoFoto.Cancelada
                    else ResultadoFoto.Obtenida(Foto(Base64.Default.decode(base64)))
                )
            },
            alFallar = { alTerminar(ResultadoFoto.Error("No se pudo obtener la foto: $it")) }
        )
    }
}

// En la web no hay menú para compartir: el CSV del historial se descarga como archivo
class WebCompartidor : Compartidor {
    override fun compartirArchivo(nombreArchivo: String, tipoMime: String, contenido: String): String? =
        try {
            descargarJs(nombreArchivo, tipoMime, contenido)
            null
        } catch (e: Throwable) {
            "No se pudo descargar el archivo"
        }
}
