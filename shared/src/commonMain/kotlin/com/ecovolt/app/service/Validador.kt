package com.ecovolt.app.service

// Validaciones de los campos de la cuenta, de la lectura del medidor y de los reportes. Devuelven el mensaje de error, o null si todo está bien.
object Validador {

    // ---- Cuenta: mismas reglas que la API central (guía, sección 5.2) ----

    // Caracteres especiales que acepta la API en una contraseña nueva
    const val ESPECIALES = "!@#\$%^&*()_+-=[]{};:'\",.<>/?"

    fun validarCorreo(valor: String): String? {
        val texto = valor.trim()
        val partes = texto.split('@')
        return when {
            texto.isEmpty() -> "Ingresa tu correo."
            texto.length > 50 -> "Debe tener máximo 50 caracteres."
            texto.any { it.isWhitespace() } || partes.size != 2 || partes[0].isEmpty() ||
                !partes[1].contains('.') || partes[1].startsWith('.') || partes[1].endsWith('.') ->
                "Escribe un correo válido, por ejemplo nombre@escuela.edu.mx."
            else -> null
        }
    }

    // Requisitos de una contraseña nueva, para palomearlos mientras se escribe
    fun tieneLargoSeguro(valor: String) = valor.length in 8..72
    fun tieneMayuscula(valor: String) = valor.any { it.isUpperCase() }
    fun tieneNumero(valor: String) = valor.any { it.isDigit() }
    fun tieneEspecial(valor: String) = valor.any { it in ESPECIALES }

    fun validarContrasenaSegura(valor: String): String? = when {
        valor.isEmpty() -> "Escribe la nueva contraseña."
        valor.length < 8 -> "Debe tener al menos 8 caracteres."
        valor.length > 72 -> "Debe tener máximo 72 caracteres."
        !tieneMayuscula(valor) || !tieneNumero(valor) || !tieneEspecial(valor) ->
            "Incluye una mayúscula, un número y un carácter especial."
        else -> null
    }

    // Nombre o apellido: 1 a 30 caracteres
    fun validarNombrePersona(valor: String, queEs: String = "tu nombre"): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Ingresa $queEs."
            texto.length > 30 -> "Debe tener máximo 30 caracteres."
            else -> null
        }
    }

    // Teléfono de 10 dígitos: obligatorio para todos (igual que en la API y la web)
    fun validarTelefono(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Ingresa tu teléfono (10 dígitos)."
            texto.length != 10 || !texto.all { it.isDigit() } -> "Escribe 10 dígitos, sin espacios ni guiones."
            else -> null
        }
    }

    // Lectura del medidor en kWh: número positivo, con punto o coma decimal.
    // El backend repite esta misma revisión (Validators.valorKwh) porque nunca se fía del cliente.
    fun validarLectura(valor: String): String? {
        val texto = valor.trim().replace(',', '.')
        val numero = texto.toDoubleOrNull()
        return when {
            texto.isEmpty() -> "Escribe o elige el número del medidor"
            numero == null || numero.isNaN() -> "Escribe solo números (puedes usar un punto decimal)"
            numero <= 0.0 -> "Debe ser mayor que cero"
            numero >= 100_000_000.0 -> "El valor es demasiado grande."
            else -> null
        }
    }

    // ---- Reportes: descripción de 10 a 500 caracteres, igual que la API ----

    fun validarDescripcion(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Describe lo que viste."
            texto.length < 10 -> "Escribe al menos 10 caracteres para que se entienda."
            texto.length > 500 -> "Debe tener máximo 500 caracteres."
            else -> null
        }
    }
}
