package com.ecovolt.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.ecovolt.app.model.Usuario
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

// Código específico de Android: recuerda la sesión en SharedPreferences (privado de la app).
// El token de la API se guarda cifrado con una llave del Android Keystore, que nunca sale
// del teléfono. Nunca se guarda la contraseña.
class SharedPrefsSesionStorage(context: Context) : SesionStorage {

    private val prefs = context.getSharedPreferences("ecovolt_sesion", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun guardar(usuario: Usuario, token: String, expiraEn: String) {
        prefs.edit()
            .putString(KEY_USUARIO, json.encodeToString(usuario))
            .putString(KEY_TOKEN, CifradoToken.cifrar(token))
            .putString(KEY_EXPIRA, expiraEn)
            .apply()
    }

    override fun actualizarUsuario(usuario: Usuario) {
        prefs.edit().putString(KEY_USUARIO, json.encodeToString(usuario)).apply()
    }

    override fun obtener(): Usuario? {
        val texto = prefs.getString(KEY_USUARIO, null) ?: return null
        return try {
            json.decodeFromString<Usuario>(texto)
        } catch (e: Exception) {
            null   // sesión de una versión anterior de la app: se pide iniciar de nuevo
        }
    }

    override fun obtenerToken(): String? = prefs.getString(KEY_TOKEN, null)?.let(CifradoToken::descifrar)

    override fun obtenerExpiracion(): String? = prefs.getString(KEY_EXPIRA, null)

    override fun cerrar() {
        prefs.edit().remove(KEY_USUARIO).remove(KEY_TOKEN).remove(KEY_EXPIRA).apply()
    }

    private companion object {
        const val KEY_USUARIO = "usuario"
        const val KEY_TOKEN = "token_cifrado"
        const val KEY_EXPIRA = "expira_en"
    }
}

// AES-GCM con una llave del Android Keystore. El texto guardado es "iv:datos" en Base64.
private object CifradoToken {
    private const val ALIAS = "ecovolt_token"
    private const val TRANSFORMACION = "AES/GCM/NoPadding"

    fun cifrar(texto: String): String {
        val cipher = Cipher.getInstance(TRANSFORMACION)
        cipher.init(Cipher.ENCRYPT_MODE, llave())
        val datos = cipher.doFinal(texto.toByteArray(Charsets.UTF_8))
        return b64(cipher.iv) + ":" + b64(datos)
    }

    // null si no se puede descifrar (por ejemplo, la llave se borró al restaurar el teléfono)
    fun descifrar(guardado: String): String? = try {
        val (iv, datos) = guardado.split(':', limit = 2)
        val cipher = Cipher.getInstance(TRANSFORMACION)
        cipher.init(Cipher.DECRYPT_MODE, llave(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
        String(cipher.doFinal(Base64.decode(datos, Base64.NO_WRAP)), Charsets.UTF_8)
    } catch (e: Exception) {
        null
    }

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun llave(): SecretKey {
        val almacen = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (almacen.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generador.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return generador.generateKey()
    }
}
