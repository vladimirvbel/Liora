package com.losindomables.liora.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.losindomables.liora.data.local.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val sessionManager: SessionManager
) : ViewModel() {

    val avatarUri: StateFlow<Uri?> = sessionManager.avatarUri
        .map { uriString -> uriString?.let { Uri.parse(it) } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val userName: StateFlow<String> = sessionManager.token
        .map { token ->
            decodeClaim(token, "nombre") ?: decodeClaim(token, "name") ?: "Usuario Liora"
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "Cargando..."
        )

    val userEmail: StateFlow<String> = sessionManager.token
        .map { token ->
            decodeClaim(token, "sub") ?: decodeClaim(token, "email") ?: "correo@ejemplo.com"
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = "Cargando..."
        )

    private fun decodeClaim(token: String?, claim: String): String? {
        if (token == null) return null
        try {
            val parts = token.split(".")
            if (parts.size == 3) {
                val payload = String(android.util.Base64.decode(parts[1], android.util.Base64.URL_SAFE))
                val jsonObject = org.json.JSONObject(payload)
                if (jsonObject.has(claim)) {
                    return jsonObject.getString(claim)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    fun updateAvatar(context: android.content.Context, uri: Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                // Borrar avatars anteriores para no llenar el disco
                context.filesDir.listFiles()?.forEach {
                    if (it.name.startsWith("profile_avatar_")) {
                        it.delete()
                    }
                }

                val inputStream = context.contentResolver.openInputStream(uri)
                val file = java.io.File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                val outputStream = java.io.FileOutputStream(file)
                inputStream?.copyTo(outputStream)
                inputStream?.close()
                outputStream.close()
                // Usamos toURI().toString() para tener un Uri de archivo válido (file://...)
                sessionManager.setAvatarUri(file.toURI().toString())
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    class Factory(private val sessionManager: SessionManager) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(sessionManager) as T
        }
    }
}
