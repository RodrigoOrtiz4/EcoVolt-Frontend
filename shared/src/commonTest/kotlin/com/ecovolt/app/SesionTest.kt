package com.ecovolt.app

import com.ecovolt.app.data.remote.ConfigGoogle
import com.ecovolt.app.data.remote.LoginDatos
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

// Sesión y cuenta (29/11/2026): ya no hay contraseña temporal ni pregunta de seguridad, y las
// cuentas creadas con Google no tienen contraseña (migración 013).
class SesionTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun unaCuentaCreadaConGoogleNoTieneContrasena() {
        val texto = """{"token":"abc","expiraEn":"2026-11-29T10:00:00-06:00",
            "usuario":{"id":2040,"nombre":"Luis","apellido":"Google","correo":"luis@gmail.com",
            "rol":"ALUMNO","googleCorreo":"luis@gmail.com","tieneContrasena":false},"grupo":{"id":1,"nombre":"1° A"}}"""
        val datos = json.decodeFromString(LoginDatos.serializer(), texto)
        assertFalse(datos.usuario.tieneContrasena)
        assertEquals("luis@gmail.com", datos.usuario.googleCorreo)
    }

    @Test
    fun unaSesionGuardadaAntesDelCambioSiTieneContrasena() {
        // Usuarios guardados en el teléfono antes de la migración 013 no traen el campo (y los
        // campos que ya no existen, como debeCambiarContrasena, se ignoran)
        val texto = """{"id":1,"nombre":"Ana","correo":"ana@escuela.edu.mx","rol":"ALUMNO","debeCambiarContrasena":false,"tienePreguntaSeguridad":true}"""
        val usuario = json.decodeFromString(com.ecovolt.app.model.Usuario.serializer(), texto)
        assertTrue(usuario.tieneContrasena)
    }

    // Inicio de sesión con Google (migración 012)
    @Test
    fun configuracionDeGoogleYCuentaVinculada() {
        val apagado = json.decodeFromString(ConfigGoogle.serializer(), """{"habilitado":false,"clienteWeb":null}""")
        assertFalse(apagado.habilitado)
        assertNull(apagado.clienteWeb)
        val encendido = json.decodeFromString(ConfigGoogle.serializer(), """{"habilitado":true,"clienteWeb":"123-abc.apps.googleusercontent.com"}""")
        assertEquals("123-abc.apps.googleusercontent.com", encendido.clienteWeb)

        val usuario = json.decodeFromString(com.ecovolt.app.model.Usuario.serializer(),
            """{"id":1,"nombre":"Ana","correo":"ana@escuela.edu.mx","rol":"DOCENTE","googleCorreo":"ana.personal@gmail.com"}""")
        assertEquals("ana.personal@gmail.com", usuario.googleCorreo)
    }
}
