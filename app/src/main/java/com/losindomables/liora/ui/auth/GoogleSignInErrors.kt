package com.losindomables.liora.ui.auth

import androidx.annotation.StringRes
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.losindomables.liora.R
import java.io.IOException

/**
 * Traduce la excepción de Credential Manager al mensaje que verá el usuario. Cada caso tiene
 * una causa y una solución distintas, así que un "error" genérico no ayudaría a diagnosticar.
 */
@StringRes
fun googleSignInErrorRes(error: Throwable): Int = when (error) {
    // Sin cuentas de Google en el dispositivo, o la app no está registrada en Google Cloud
    // (falta el cliente Android con el SHA-1 de esta firma): Google responde igual en ambos.
    is NoCredentialException -> R.string.google_error_no_credential
    // Google Play Services ausente o desactualizado.
    is GetCredentialProviderConfigurationException -> R.string.google_error_play_services
    is GoogleIdTokenParsingException -> R.string.google_error_invalid_token
    is IOException -> R.string.error_network
    is GetCredentialException -> R.string.google_error_generic
    else -> R.string.google_error_generic
}
