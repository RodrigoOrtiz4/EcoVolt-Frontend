package com.ecovolt.app.service

import kotlinx.coroutines.flow.StateFlow

// Avisa cuándo el teléfono tiene red. Al volver la conexión se envían los pendientes (guía 7.8).
// Tener red no garantiza que el servidor conteste: la API decide al final.
interface MonitorRed {
    val conectado: StateFlow<Boolean>
}
