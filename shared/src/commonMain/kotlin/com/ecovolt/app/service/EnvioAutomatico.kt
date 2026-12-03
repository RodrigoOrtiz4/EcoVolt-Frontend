package com.ecovolt.app.service

import com.ecovolt.app.data.repository.ResumenEnvio

// Envío de la cola sin conexión cuando la app no está abierta (la plataforma lo implementa;
// en Android, con WorkManager y la condición "hay red").
interface EnvioAutomatico {
    // Enviar los pendientes en cuanto vuelva la red, aunque la app esté cerrada
    fun programar()

    // Avisar con una notificación que los pendientes se enviaron solos
    fun avisar(resumen: ResumenEnvio)

    // Para pruebas y plataformas sin esta función
    object Ninguno : EnvioAutomatico {
        override fun programar() {}
        override fun avisar(resumen: ResumenEnvio) {}
    }
}
