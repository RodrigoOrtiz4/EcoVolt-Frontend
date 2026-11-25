package com.ecovolt.app.service

import com.ecovolt.app.model.LARGO_CODIGO_GRUPO
import com.ecovolt.app.model.PREGUNTAS_SEGURIDAD

// Validaciones de los campos del login, del registro y de la lectura del medidor. Devuelven el mensaje de error, o null si todo está bien.
object Validador {

    fun validarUsuario(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Escribe tu usuario"
            texto.length < 4 -> "Debe tener al menos 4 caracteres"
            texto.length > 20 -> "Debe tener máximo 20 caracteres"
            !texto.all { it.isLetterOrDigit() || it == '.' || it == '_' } ->
                "Solo letras, números, punto y guion bajo"
            else -> null
        }
    }

    fun validarContrasena(valor: String): String? = when {
        valor.isEmpty() -> "Escribe tu contraseña"
        valor.length < 6 -> "Debe tener al menos 6 caracteres"
        valor.length > 32 -> "Debe tener máximo 32 caracteres"
        valor.any { it.isWhitespace() } -> "No puede llevar espacios"
        else -> null
    }

    fun validarNombre(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Escribe tu nombre"
            texto.length < 3 -> "Debe tener al menos 3 caracteres"
            texto.length > 40 -> "Debe tener máximo 40 caracteres"
            !texto.all { it.isLetter() || it == ' ' || it == '.' || it == '\'' || it == '-' } ->
                "Usa solo letras y espacios"
            else -> null
        }
    }

    fun validarConfirmacion(contrasena: String, confirmacion: String): String? = when {
        confirmacion.isEmpty() -> "Repite tu contraseña"
        contrasena != confirmacion -> "Las contraseñas no coinciden"
        else -> null
    }

    // ---- Registro de alumnos: mismas reglas que Validators del backend ----

    // 6 letras (A-Z) o números, sin espacios. Se compara en mayúsculas.
    fun validarCodigoGrupo(valor: String): String? {
        val texto = valor.trim().uppercase()
        return when {
            texto.isEmpty() -> "Escribe el código de tu grupo"
            texto.length != LARGO_CODIGO_GRUPO -> "El código tiene $LARGO_CODIGO_GRUPO caracteres"
            !texto.all { it in 'A'..'Z' || it in '0'..'9' } -> "Solo letras y números, sin espacios"
            else -> null
        }
    }

    fun validarPregunta(valor: String?): String? = when {
        valor.isNullOrBlank() -> "Elige una pregunta de seguridad"
        valor !in PREGUNTAS_SEGURIDAD -> "Elige una de las preguntas de la lista"
        else -> null
    }

    fun validarRespuesta(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Escribe tu respuesta"
            texto.length < 2 -> "Debe tener al menos 2 caracteres"
            texto.length > 40 -> "Debe tener máximo 40 caracteres"
            else -> null
        }
    }

    // Contraseña nueva al recuperarla: igual de estricta que al cambiarla desde Perfil
    fun validarContrasenaNueva(valor: String): String? = when {
        valor.isEmpty() -> "Escribe la nueva contraseña"
        valor.length < 8 -> "Debe tener al menos 8 caracteres"
        valor.length > 32 -> "Debe tener máximo 32 caracteres"
        valor.any { it.isWhitespace() } -> "No puede llevar espacios"
        valor.none { it.isUpperCase() } || valor.none { it.isDigit() } -> "Incluye una mayúscula y un número"
        else -> null
    }

    // Nombre de un grupo que crea el docente ("3° A matutino")
    fun validarNombreGrupo(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Escribe el nombre del grupo"
            texto.length < 2 -> "Debe tener al menos 2 caracteres"
            texto.length > 30 -> "Debe tener máximo 30 caracteres"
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
            numero >= 10_000_000.0 -> "El valor es demasiado grande"
            else -> null
        }
    }

    // ---- Reportes (RFN-19). Mismas reglas que Validators.area y Validators.descripcion del backend ----

    fun validarArea(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Indica el área (por ejemplo: Salón 3B)"
            texto.length < 3 -> "Debe tener al menos 3 caracteres"
            texto.length > 50 -> "Debe tener máximo 50 caracteres"
            else -> null
        }
    }

    fun validarDescripcion(valor: String): String? {
        val texto = valor.trim()
        return when {
            texto.isEmpty() -> "Describe lo que viste"
            texto.length < 10 -> "Escribe al menos 10 caracteres para que se entienda"
            texto.length > 500 -> "Debe tener máximo 500 caracteres"
            else -> null
        }
    }
}
