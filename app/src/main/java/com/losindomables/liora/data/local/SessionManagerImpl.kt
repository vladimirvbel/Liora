package com.losindomables.liora.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

/**
 * Persiste la sesión del usuario (token JWT y rol) de manera ENCRIPTADA.
 *
 * Se utiliza EncryptedSharedPreferences (Jetpack Security) respaldado por el
 * Android Keystore. Los datos en el dispositivo no pueden ser leídos en texto plano.
 */
class SessionManagerImpl(context: Context) : SessionManager {

    private val masterKey = MasterKey.Builder(context.applicationContext, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences: SharedPreferences = try {
        createEncryptedPrefs(context)
    } catch (e: Exception) {
        // En caso de corrupción o que se pierda la llave en el Android Keystore (AEADBadTagException),
        // borramos el archivo de preferencias corrupto y lo recreamos.
        context.applicationContext.deleteSharedPreferences("liora_secure_session")
        createEncryptedPrefs(context)
    }

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        return EncryptedSharedPreferences.create(
            context.applicationContext,
            "liora_secure_session",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override val token: Flow<String?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            // Cuando se hace un clear(), SharedPreferences emite un key nulo.
            if (key == KEY_TOKEN || key == null) {
                trySend(prefs.getString(KEY_TOKEN, null))
            }
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        // Emitir el valor inicial
        trySend(sharedPreferences.getString(KEY_TOKEN, null))
        awaitClose { sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override val role: Flow<String?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            // Cuando se hace un clear(), SharedPreferences emite un key nulo.
            if (key == KEY_ROLE || key == null) {
                trySend(prefs.getString(KEY_ROLE, null))
            }
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(sharedPreferences.getString(KEY_ROLE, null))
        awaitClose { sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override val isDarkMode: Flow<Boolean?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == KEY_DARK_MODE || key == null) {
                val isDark = if (prefs.contains(KEY_DARK_MODE)) prefs.getBoolean(KEY_DARK_MODE, false) else null
                trySend(isDark)
            }
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        val isDark = if (sharedPreferences.contains(KEY_DARK_MODE)) sharedPreferences.getBoolean(KEY_DARK_MODE, false) else null
        trySend(isDark)
        awaitClose { sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override val avatarUri: Flow<String?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == KEY_AVATAR_URI || key == null) {
                trySend(prefs.getString(KEY_AVATAR_URI, null))
            }
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(sharedPreferences.getString(KEY_AVATAR_URI, null))
        awaitClose { sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override suspend fun saveSession(token: String, role: String) {
        withContext(Dispatchers.IO) {
            sharedPreferences.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_ROLE, role)
                .apply()
        }
    }

    override suspend fun setDarkMode(isDark: Boolean) {
        withContext(Dispatchers.IO) {
            sharedPreferences.edit()
                .putBoolean(KEY_DARK_MODE, isDark)
                .apply()
        }
    }

    override suspend fun setAvatarUri(uri: String) {
        withContext(Dispatchers.IO) {
            sharedPreferences.edit()
                .putString(KEY_AVATAR_URI, uri)
                .apply()
        }
    }

    override suspend fun clearSession() {
        withContext(Dispatchers.IO) {
            // BUG CONOCIDO DE EncryptedSharedPreferences: .clear() a veces no dispara los listeners.
            // Solución: remover las llaves de forma explícita.
            sharedPreferences.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_ROLE)
                .remove(KEY_AVATAR_URI)
                .apply()
        }
    }

    private companion object {
        const val KEY_TOKEN = "auth_token"
        const val KEY_ROLE = "user_role"
        const val KEY_DARK_MODE = "dark_mode"
        const val KEY_AVATAR_URI = "avatar_uri"
    }
}