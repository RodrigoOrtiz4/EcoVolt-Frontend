package com.ecovolt.app.service

// Contrato para pedirle a Google la cuenta de la persona (inicio de sesión con Google, migración 012).
// El código compartido solo conoce esto; en Android lo resuelve Credential Manager
// (androidApp/AndroidInicioGoogle), que muestra la hoja "Elige una cuenta".
// Google entrega un ID token firmado; quien lo verifica y abre la sesión es la API.
interface InicioGoogle {
    // clienteWeb: el ID de cliente web de Google Cloud (lo da la API en /auth/google/configuracion)
    suspend fun pedirCuenta(clienteWeb: String): ResultadoGoogle
}

sealed interface ResultadoGoogle {
    // nonce: número de un solo uso que va dentro del token; la API comprueba que coincida.
    // correo, nombre y apellido solo sirven para llenar el registro (la API usa los del token).
    data class Token(
        val idToken: String,
        val nonce: String,
        val correo: String = "",
        val nombre: String = "",
        val apellido: String = ""
    ) : ResultadoGoogle
    data object Cancelado : ResultadoGoogle
    data class Error(val mensaje: String) : ResultadoGoogle
}
