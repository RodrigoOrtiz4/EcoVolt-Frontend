package com.ecovolt.app.service

// Lectura en voz alta para la lectura inmersiva de las lecciones.
// El código compartido solo conoce este contrato; en Android lo resuelve el motor de voz
// del teléfono (androidApp/AndroidLectorVoz, con TextToSpeech). No usa internet ni servicios externos.
interface LectorVoz {
    // Enciende el motor y elige la voz en español. Puede tardar un momento la primera vez.
    suspend fun preparar(): EstadoVoz

    // Lee el texto. alPalabra recibe dónde empieza y termina (sin incluir) la palabra que se está
    // diciendo, para resaltarla; algunos motores no lo avisan y entonces no se llama.
    // alTerminar se llama al acabar de leerlo (no si se detuvo antes).
    fun leer(texto: String, velocidad: Float, alPalabra: (inicio: Int, fin: Int) -> Unit, alTerminar: () -> Unit)

    // Calla la voz de inmediato
    fun detener()

    // Abre la pantalla del teléfono para descargar la voz en español. false si no se pudo abrir.
    fun instalarVoz(): Boolean
}

enum class EstadoVoz {
    PREPARANDO,
    LISTA,
    SIN_VOZ_ESPANOL,   // el motor funciona pero no tiene la voz en español descargada
    NO_DISPONIBLE      // el teléfono no tiene motor de voz
}
