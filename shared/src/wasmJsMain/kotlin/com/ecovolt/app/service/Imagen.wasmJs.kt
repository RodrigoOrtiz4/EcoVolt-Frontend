package com.ecovolt.app.service

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image

// Convierte los bytes de una foto (JPG o PNG) en una imagen que Compose puede dibujar
actual fun ByteArray.aImagen(): ImageBitmap? =
    try {
        Image.makeFromEncoded(this).toComposeImageBitmap()
    } catch (e: Throwable) {
        null
    }
