package com.ecovolt.app

// Versión web (navegador) de la app
class WebPlatform : Platform {
    override val name: String = "Web"
}

actual fun getPlatform(): Platform = WebPlatform()
