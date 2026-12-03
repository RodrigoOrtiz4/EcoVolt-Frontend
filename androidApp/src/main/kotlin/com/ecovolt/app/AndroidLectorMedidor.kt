package com.ecovolt.app

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.Rect
import android.media.ExifInterface
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.ecovolt.app.service.ElementoOcr
import com.ecovolt.app.service.LectorMedidor
import com.ecovolt.app.service.LineaOcr
import com.ecovolt.app.service.PasadaOcr
import com.ecovolt.app.service.ResultadoCaptura
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.min

// Toma la foto del medidor con la app de cámara y la lee con ML Kit (en el celular, sin internet).
//
// Calibración para pantallas de medidores digitales: la foto se lee varias veces con distintos
// tratamientos, porque cada medidor y cada luz se leen mejor con uno distinto:
//   1. "original":  la foto completa, para encontrar dónde está la pantalla.
//   2. "contraste": solo la pantalla, ampliada y en escala de grises con el contraste estirado.
//   3. "invertida": lo mismo en negativo (pantallas con números claros sobre fondo oscuro).
//   4. "segmentos": la pantalla en blanco y negro con un ligero desenfoque que une los segmentos
//                   de cada dígito (el OCR lee mal los dígitos de 7 segmentos con huecos).
// Todas las líneas leídas, con su posición, van a ExtractorLectura, que elige el número.
// El procesamiento se hace en un hilo aparte para que la pantalla no se trabe.
// Tamaño máximo de la foto que se envía con la lectura (la API acepta hasta 200 KB)
private const val MAX_FOTO_BYTES = 195 * 1024

class AndroidLectorMedidor(private val actividad: ComponentActivity) : LectorMedidor {

    private var alTerminar: ((ResultadoCaptura) -> Unit)? = null
    private var foto: File? = null
    private val reconocedor = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val hilo = Executors.newSingleThreadExecutor()
    private val principal = Handler(Looper.getMainLooper())

    private val lanzador = actividad.registerForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val callback = alTerminar
        val archivo = foto
        alTerminar = null
        if (callback == null || archivo == null) return@registerForActivityResult

        if (!tomada) {
            archivo.delete()
            callback(ResultadoCaptura.Cancelado)
        } else {
            reconocer(archivo, callback)
        }
    }

    override fun capturar(alTerminar: (ResultadoCaptura) -> Unit) {
        val carpeta = File(actividad.cacheDir, "fotos").apply { mkdirs() }
        val archivo = File(carpeta, "medidor_${System.currentTimeMillis()}.jpg")
        this.foto = archivo
        this.alTerminar = alTerminar

        val uri = FileProvider.getUriForFile(actividad, "${actividad.packageName}.fileprovider", archivo)
        try {
            lanzador.launch(uri)
        } catch (e: ActivityNotFoundException) {
            // El teléfono (o el emulador) no tiene una app de cámara instalada
            this.alTerminar = null
            archivo.delete()
            alTerminar(ResultadoCaptura.Error("No se encontró una app de cámara en este dispositivo."))
        }
    }

    private fun reconocer(archivo: File, callback: (ResultadoCaptura) -> Unit) {
        hilo.execute {
            val resultado = try {
                procesarFoto(archivo)
            } catch (e: OutOfMemoryError) {
                ResultadoCaptura.Error("La foto es demasiado grande. Intenta de nuevo o usa la captura manual.")
            } catch (e: Exception) {
                ResultadoCaptura.Error("No se pudo leer el texto de la foto.")
            } finally {
                archivo.delete() // el archivo original solo se necesita para leer el número
            }
            principal.post { callback(resultado) }
        }
    }

    // ---------------------------------------------------------------- Pasadas del OCR

    private fun procesarFoto(archivo: File): ResultadoCaptura {
        val (cargada, grados) = cargarBitmap(archivo) ?: return ResultadoCaptura.Error("No se pudo abrir la foto.")
        val derecha = girar(cargada, grados)
        // Copia pequeña de la foto para mostrarla en "Confirmar lectura"
        val vista = vistaPrevia(derecha)

        val pasadas = mutableListOf<PasadaOcr>()
        val textoOriginal = leer(derecha)
        pasadas.add(aPasada("original", textoOriginal))

        // Recorte de la pantalla del medidor, ampliado para que los dígitos midan unos 110 px
        val (zona, altoDigito) = zonaDeDigitos(textoOriginal, derecha.width, derecha.height)
        if (zona.width() < 16 || zona.height() < 16) {
            return ResultadoCaptura.Texto(textoOriginal.text, vista, pasadas)
        }
        val escala = (ALTO_OBJETIVO / altoDigito.toFloat())
            .coerceIn(0.5f, 4f)
            .coerceAtMost(2200f / zona.width())
            .coerceAtMost(1200f / zona.height())
        val recorte = Bitmap.createBitmap(
            derecha, zona.left, zona.top, zona.width(), zona.height(),
            Matrix().apply { postScale(escala, escala) }, true
        )
        if (derecha !== cargada) cargada.recycle()

        val pantallaGris = grisConContraste(recorte)
        // Si una pasada falla, las demás siguen sirviendo
        runCatching { pasadas.add(aPasada("contraste", leer(pantallaGris))) }
        runCatching { pasadas.add(aPasada("invertida", leer(invertir(pantallaGris)))) }
        runCatching { pasadas.add(aPasada("segmentos", leer(unirSegmentos(pantallaGris, (altoDigito * escala).toInt())))) }

        val texto = pasadas.flatMap { it.lineas }.joinToString("\n") { it.texto }
        return ResultadoCaptura.Texto(texto, vista, pasadas)
    }

    // Lee una imagen con ML Kit. Se puede esperar aquí porque no estamos en el hilo principal.
    private fun leer(imagen: Bitmap): Text =
        Tasks.await(reconocedor.process(InputImage.fromBitmap(imagen, 0)), 20, TimeUnit.SECONDS)

    // Convierte el resultado de ML Kit al formato del código compartido (texto + posición)
    private fun aPasada(nombre: String, texto: Text) = PasadaOcr(
        nombre,
        texto.textBlocks.flatMap { bloque ->
            bloque.lines.map { linea ->
                LineaOcr(
                    texto = linea.text,
                    elementos = linea.elements.map { e ->
                        val caja = e.boundingBox ?: Rect()
                        ElementoOcr(e.text, caja.left, caja.top, caja.width(), caja.height())
                    }
                )
            }
        }
    )

    // Dónde está la pantalla: el renglón con aspecto de número y letras más grandes.
    // Si no se encontró ninguno, se usa el centro de la foto (donde la persona suele encuadrar).
    // Devuelve la zona a recortar y el alto aproximado de los dígitos.
    private fun zonaDeDigitos(texto: Text, ancho: Int, alto: Int): Pair<Rect, Int> {
        val pantalla = texto.textBlocks
            .flatMap { it.lines }
            .filter { linea -> linea.boundingBox != null && pareceLectura(linea.text) }
            .maxByOrNull { it.boundingBox!!.height() }
            ?.boundingBox

        if (pantalla == null) {
            val zona = Rect((ancho * 0.08f).toInt(), (alto * 0.25f).toInt(), (ancho * 0.92f).toInt(), (alto * 0.75f).toInt())
            return zona to max(1, zona.height() / 4)
        }
        val altoLinea = max(1, pantalla.height())
        // Margen a los lados por si el OCR no vio el primer dígito o el decimal en otro recuadro
        val margenX = (altoLinea * 1.5f).toInt()
        val margenY = (altoLinea * 0.6f).toInt()
        val zona = Rect(
            max(0, pantalla.left - margenX),
            max(0, pantalla.top - margenY),
            min(ancho, pantalla.right + margenX),
            min(alto, pantalla.bottom + margenY)
        )
        return zona to altoLinea
    }

    // Al menos 3 caracteres que parecen dígitos (contando letras que el OCR confunde) y 1 dígito real
    private fun pareceLectura(texto: String): Boolean {
        val reales = texto.count { it.isDigit() }
        val parecidos = texto.count { it.isDigit() || it in "OoDQIl|ZSsbBgqhT" }
        return reales >= 1 && parecidos >= 3
    }

    // ---------------------------------------------------------------- Tratamientos de la imagen

    // Escala de grises con el contraste estirado: el 2 % más oscuro queda negro y el 2 % más claro, blanco
    private fun grisConContraste(imagen: Bitmap): Bitmap {
        val w = imagen.width
        val h = imagen.height
        val pixeles = IntArray(w * h)
        imagen.getPixels(pixeles, 0, w, 0, 0, w, h)

        val luz = IntArray(pixeles.size)
        val histograma = IntArray(256)
        for (i in pixeles.indices) {
            val c = pixeles[i]
            val l = (((c shr 16) and 0xff) * 299 + ((c shr 8) and 0xff) * 587 + (c and 0xff) * 114) / 1000
            luz[i] = l
            histograma[l]++
        }
        val bajo = percentil(histograma, pixeles.size, 0.02)
        val altoP = percentil(histograma, pixeles.size, 0.98)
        val rango = max(1, altoP - bajo)
        for (i in pixeles.indices) {
            pixeles[i] = gris(((luz[i] - bajo) * 255 / rango).coerceIn(0, 255))
        }
        return Bitmap.createBitmap(pixeles, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun invertir(imagen: Bitmap): Bitmap {
        val w = imagen.width
        val h = imagen.height
        val pixeles = IntArray(w * h)
        imagen.getPixels(pixeles, 0, w, 0, 0, w, h)
        for (i in pixeles.indices) pixeles[i] = gris(255 - (pixeles[i] and 0xff))
        return Bitmap.createBitmap(pixeles, w, h, Bitmap.Config.ARGB_8888)
    }

    // Desenfoca un poco (para cerrar los huecos entre segmentos) y deja la imagen en blanco y negro
    // con el umbral de Otsu. Los dígitos quedan negros sobre blanco, sin importar el color original.
    private fun unirSegmentos(imagen: Bitmap, altoDigito: Int): Bitmap {
        val w = imagen.width
        val h = imagen.height
        val pixeles = IntArray(w * h)
        imagen.getPixels(pixeles, 0, w, 0, 0, w, h)
        val luz = IntArray(pixeles.size) { pixeles[it] and 0xff }

        val radio = (altoDigito / 22).coerceIn(1, 8)
        val suave = desenfocar(luz, w, h, radio)

        val histograma = IntArray(256)
        suave.forEach { histograma[it]++ }
        val umbral = otsu(histograma, suave.size)
        val oscuros = suave.count { it <= umbral }
        // Los dígitos ocupan menos área que el fondo: si lo oscuro es mayoría, los dígitos son claros
        val digitosOscuros = oscuros * 2 < suave.size
        for (i in suave.indices) {
            val esDigito = if (digitosOscuros) suave[i] <= umbral else suave[i] > umbral
            pixeles[i] = gris(if (esDigito) 0 else 255)
        }
        return Bitmap.createBitmap(pixeles, w, h, Bitmap.Config.ARGB_8888)
    }

    // Desenfoque de caja separable (primero horizontal y luego vertical) con sumas acumuladas
    private fun desenfocar(valores: IntArray, w: Int, h: Int, radio: Int): IntArray {
        val temporal = IntArray(valores.size)
        val salida = IntArray(valores.size)
        for (y in 0 until h) {
            var suma = 0
            val fila = y * w
            for (x in -radio..radio) suma += valores[fila + x.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                temporal[fila + x] = suma / (2 * radio + 1)
                suma += valores[fila + (x + radio + 1).coerceAtMost(w - 1)] - valores[fila + (x - radio).coerceAtLeast(0)]
            }
        }
        for (x in 0 until w) {
            var suma = 0
            for (y in -radio..radio) suma += temporal[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                salida[y * w + x] = suma / (2 * radio + 1)
                suma += temporal[(y + radio + 1).coerceAtMost(h - 1) * w + x] - temporal[(y - radio).coerceAtLeast(0) * w + x]
            }
        }
        return salida
    }

    // Umbral que mejor separa lo claro de lo oscuro (método de Otsu)
    private fun otsu(histograma: IntArray, total: Int): Int {
        var sumaTotal = 0.0
        for (i in 0..255) sumaTotal += i * histograma[i].toDouble()
        var sumaFondo = 0.0
        var pesoFondo = 0
        var mejor = 0.0
        var umbral = 127
        for (t in 0..255) {
            pesoFondo += histograma[t]
            if (pesoFondo == 0) continue
            val pesoFrente = total - pesoFondo
            if (pesoFrente == 0) break
            sumaFondo += t * histograma[t].toDouble()
            val mediaFondo = sumaFondo / pesoFondo
            val mediaFrente = (sumaTotal - sumaFondo) / pesoFrente
            val varianza = pesoFondo.toDouble() * pesoFrente * (mediaFondo - mediaFrente) * (mediaFondo - mediaFrente)
            if (varianza > mejor) {
                mejor = varianza
                umbral = t
            }
        }
        return umbral
    }

    private fun percentil(histograma: IntArray, total: Int, fraccion: Double): Int {
        val objetivo = (total * fraccion).toInt()
        var acumulado = 0
        for (i in 0..255) {
            acumulado += histograma[i]
            if (acumulado > objetivo) return i
        }
        return 255
    }

    private fun gris(v: Int): Int = (0xff shl 24) or (v shl 16) or (v shl 8) or v

    // ---------------------------------------------------------------- Cargar y preparar la foto

    // La foto ya derecha (como se tomó), para que las posiciones del OCR tengan sentido
    private fun girar(imagen: Bitmap, grados: Int): Bitmap {
        if (grados == 0) return imagen
        val matriz = Matrix().apply { postRotate(grados.toFloat()) }
        return Bitmap.createBitmap(imagen, 0, 0, imagen.width, imagen.height, matriz, true)
    }

    // JPG de máximo 1024 px y 200 KB (límite de la API, RF-014): se baja la calidad y, si no
    // alcanza, el tamaño. Esta misma foto se envía con la lectura. Si algo falla, no hay foto.
    private fun vistaPrevia(imagen: Bitmap): ByteArray? =
        try {
            var lado = 1024f
            var resultado: ByteArray? = null
            while (resultado == null && lado >= 480f) {
                val escala = minOf(1f, lado / maxOf(imagen.width, imagen.height))
                val chica = if (escala < 1f) {
                    Bitmap.createScaledBitmap(imagen, (imagen.width * escala).toInt(), (imagen.height * escala).toInt(), true)
                } else {
                    imagen
                }
                for (calidad in intArrayOf(80, 70, 60, 50, 40)) {
                    val salida = ByteArrayOutputStream()
                    chica.compress(Bitmap.CompressFormat.JPEG, calidad, salida)
                    if (salida.size() <= MAX_FOTO_BYTES) {
                        resultado = salida.toByteArray()
                        break
                    }
                }
                if (chica !== imagen) chica.recycle() // la original se sigue usando para el OCR
                lado *= 0.75f
            }
            resultado
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }

    // Reduce la foto (las de la cámara son enormes) y lee su orientación para que el OCR la vea derecha
    private fun cargarBitmap(archivo: File): Pair<Bitmap, Int>? {
        val medidas = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.path, medidas)

        var reduccion = 1
        while (medidas.outWidth / reduccion > 2500 || medidas.outHeight / reduccion > 2500) reduccion *= 2

        val bitmap = BitmapFactory.decodeFile(
            archivo.path,
            BitmapFactory.Options().apply { inSampleSize = reduccion }
        ) ?: return null

        val grados = when (
            ExifInterface(archivo.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
        return bitmap to grados
    }

    private companion object {
        // Alto al que se amplían los dígitos de la pantalla antes de leerlos (en píxeles)
        const val ALTO_OBJETIVO = 110f
    }
}
