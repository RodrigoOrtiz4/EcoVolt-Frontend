@file:OptIn(ExperimentalWasmJsInterop::class)

package com.ecovolt.app.service

// Fecha y hora locales del navegador. El formato sueco (sv-SE) da justo "aaaa-mm-dd".
actual fun fechaHoy(): String = js("new Date().toLocaleDateString('sv-SE')")

actual fun horaActual(): String = js("new Date().toTimeString().slice(0, 5)")
