package com.ecovolt.app

import androidx.activity.ComponentActivity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.ecovolt.app.service.InicioGoogle
import com.ecovolt.app.service.ResultadoGoogle
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import java.security.SecureRandom
import android.util.Base64

// Inicio de sesión con Google en Android (migración 012) con Credential Manager.
// Muestra la hoja del sistema "Elige una cuenta" y devuelve el ID token que Google emite para
// nuestro ID de cliente web (serverClientId). La app no ve contraseñas de Google; la API
// verifica el token. Para que Google acepte la app, en Google Cloud debe existir un ID de cliente
// "Android" con el paquete com.ecovolt.app y la huella SHA-1 de la llave con que se firma.
class AndroidInicioGoogle(private val actividad: ComponentActivity) : InicioGoogle {

    private val credenciales = CredentialManager.create(actividad)

    override suspend fun pedirCuenta(clienteWeb: String): ResultadoGoogle {
        val nonce = Base64.encodeToString(ByteArray(24).also { SecureRandom().nextBytes(it) }, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val opcion = GetSignInWithGoogleOption.Builder(clienteWeb).setNonce(nonce).build()
        val peticion = GetCredentialRequest.Builder().addCredentialOption(opcion).build()
        return try {
            val credencial = credenciales.getCredential(actividad, peticion).credential
            if (credencial is CustomCredential && credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val google = GoogleIdTokenCredential.createFrom(credencial.data)
                ResultadoGoogle.Token(
                    idToken = google.idToken,
                    nonce = nonce,
                    correo = google.id,
                    nombre = google.givenName ?: google.displayName.orEmpty(),
                    apellido = google.familyName.orEmpty()
                )
            } else {
                ResultadoGoogle.Error("Google respondió algo que no esperábamos. Intenta de nuevo.")
            }
        } catch (e: GetCredentialCancellationException) {
            ResultadoGoogle.Cancelado
        } catch (e: NoCredentialException) {
            ResultadoGoogle.Error("No hay una cuenta de Google en este teléfono. Agrégala en Ajustes o entra con tu correo y contraseña.")
        } catch (e: GetCredentialException) {
            ResultadoGoogle.Error("Google no pudo completar el inicio de sesión. Revisa tu conexión e intenta de nuevo.")
        } catch (e: GoogleIdTokenParsingException) {
            ResultadoGoogle.Error("Google respondió algo que no esperábamos. Intenta de nuevo.")
        }
    }
}
