// Funciones del navegador que usa la versión web de EcoVolt (shared/src/wasmJsMain/.../ServiciosWeb.kt).
// Se carga en index.html antes que ecovolt.js.
(function () {
    'use strict';

    const LADO_MAXIMO = 1280;   // igual que en Android: la foto se reduce antes de enviarla
    const CALIDAD_JPG = 0.8;
    const TESSERACT_URL = 'https://cdn.jsdelivr.net/npm/tesseract.js@5/dist/tesseract.min.js';
    const LIMITE_OCR_MS = 30000;

    // ---- Fotos: cámara del teléfono o archivo de la computadora ----------------------------

    // Reduce la imagen a 1280 px por lado como máximo y la devuelve en JPG (Base64, sin prefijo)
    function reducir(archivo) {
        return new Promise(function (resolver, rechazar) {
            const url = URL.createObjectURL(archivo);
            const img = new Image();
            img.onload = function () {
                const escala = Math.min(1, LADO_MAXIMO / Math.max(img.naturalWidth, img.naturalHeight));
                const lienzo = document.createElement('canvas');
                lienzo.width = Math.round(img.naturalWidth * escala);
                lienzo.height = Math.round(img.naturalHeight * escala);
                const ctx = lienzo.getContext('2d');
                ctx.fillStyle = '#fff';
                ctx.fillRect(0, 0, lienzo.width, lienzo.height);
                ctx.drawImage(img, 0, 0, lienzo.width, lienzo.height);
                URL.revokeObjectURL(url);
                resolver(lienzo.toDataURL('image/jpeg', CALIDAD_JPG).split(',')[1]);
            };
            img.onerror = function () {
                URL.revokeObjectURL(url);
                rechazar(new Error('El archivo no es una imagen válida'));
            };
            img.src = url;
        });
    }

    // camara = true: en el teléfono abre directo la cámara trasera; en la computadora abre el
    // selector de archivos. Devuelve la foto en Base64 o null si la persona canceló.
    window.ecovoltElegirFoto = function (camara) {
        return new Promise(function (resolver, rechazar) {
            const entrada = document.createElement('input');
            entrada.type = 'file';
            entrada.accept = 'image/*';
            if (camara) entrada.setAttribute('capture', 'environment');
            entrada.style.display = 'none';
            document.body.appendChild(entrada);

            let terminado = false;
            function terminar(valor, error) {
                if (terminado) return;
                terminado = true;
                entrada.remove();
                if (error) rechazar(error); else resolver(valor);
            }
            entrada.addEventListener('change', function () {
                const archivo = entrada.files && entrada.files[0];
                if (!archivo) { terminar(null); return; }
                reducir(archivo).then(function (b64) { terminar(b64); }, function (e) { terminar(null, e); });
            });
            entrada.addEventListener('cancel', function () { terminar(null); });
            entrada.click();
        });
    };

    // ---- OCR del medidor con Tesseract.js (se descarga solo la primera vez que se usa) ------

    let cargaTesseract = null;
    function cargarTesseract() {
        if (window.Tesseract) return Promise.resolve();
        if (!cargaTesseract) {
            cargaTesseract = new Promise(function (resolver, rechazar) {
                const s = document.createElement('script');
                s.src = TESSERACT_URL;
                s.onload = resolver;
                s.onerror = function () { cargaTesseract = null; rechazar(new Error('No se pudo descargar el OCR')); };
                document.head.appendChild(s);
            });
        }
        return cargaTesseract;
    }

    // Devuelve el texto leído (solo números y punto) o "" si no se pudo; nunca falla, para que
    // la app pase a "No pudimos leer la foto" y ofrezca la captura manual.
    window.ecovoltLeerTexto = function (base64) {
        const ocr = (async function () {
            await cargarTesseract();
            const trabajador = await window.Tesseract.createWorker('eng');
            try {
                await trabajador.setParameters({ tessedit_char_whitelist: '0123456789.,' });
                const resultado = await trabajador.recognize('data:image/jpeg;base64,' + base64);
                return (resultado && resultado.data && resultado.data.text) || '';
            } finally {
                await trabajador.terminate();
            }
        })();
        const limite = new Promise(function (resolver) { setTimeout(function () { resolver(''); }, LIMITE_OCR_MS); });
        return Promise.race([ocr, limite]).catch(function (e) {
            console.warn('EcoVolt: OCR no disponible', e);
            return '';
        });
    };

    // ---- Descargar un archivo (el CSV del historial) ----------------------------------------

    window.ecovoltDescargar = function (nombre, tipo, contenido) {
        // El BOM hace que Excel reconozca los acentos del CSV (igual que en Android)
        const blob = new Blob(['\ufeff' + contenido], { type: tipo + ';charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = nombre;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
    };

    // ---- Pantalla de carga y errores al arrancar --------------------------------------------

    let appLista = false;

    // La llama Main.kt cuando la app ya se dibujó
    window.ecovoltAppLista = function () {
        appLista = true;
        const cargando = document.getElementById('cargando');
        if (cargando) cargando.remove();
    };

    // Si algo falla antes de que la app aparezca, se muestra el error en lugar de quedarse cargando
    function mostrarError(texto) {
        console.error('EcoVolt:', texto);
        if (appLista) return;
        const cargando = document.getElementById('cargando');
        if (!cargando) return;
        cargando.classList.add('con-error');
        document.getElementById('mensaje').textContent =
            'No se pudo abrir EcoVolt. Copia este error y envíalo al equipo:';
        const detalle = document.getElementById('detalle');
        detalle.style.display = 'block';
        detalle.textContent += (detalle.textContent ? '\n\n' : '') + texto;
    }

    function textoDe(error) {
        if (!error) return 'Error desconocido';
        if (error.stack) return String(error.stack);
        if (error.message) return String(error.message);
        return String(error);
    }

    // Errores de JavaScript/WebAssembly y archivos que no cargaron (por ejemplo, el .wasm)
    window.addEventListener('error', function (e) {
        if (e.error) mostrarError(textoDe(e.error));
        else if (e.message) mostrarError(e.message);
        else if (e.target && (e.target.src || e.target.href)) mostrarError('No se pudo cargar ' + (e.target.src || e.target.href));
    }, true);
    window.addEventListener('unhandledrejection', function (e) {
        mostrarError(textoDe(e.reason));
    });

    document.addEventListener('DOMContentLoaded', function () {
        if (typeof WebAssembly !== 'object') {
            mostrarError('Este navegador no soporta WebAssembly. Usa Chrome, Edge, Firefox o Safari recientes.');
            return;
        }
        setTimeout(function () {
            const cargando = document.getElementById('cargando');
            if (!appLista && cargando && !cargando.classList.contains('con-error')) {
                document.getElementById('mensaje').textContent =
                    'Esto está tardando más de lo normal. Si no aparece, presiona F12 → Console y revisa los errores en rojo.';
            }
        }, 45000);
    });
})();
