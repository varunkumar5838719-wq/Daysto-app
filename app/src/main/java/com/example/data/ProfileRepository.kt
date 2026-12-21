package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed interface AuthResult {
    data class Success(val profile: ProfileEntity) : AuthResult
    data class Error(val message: String) : AuthResult
}

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileRepository(
    private val dao: ProfileDao,
    private val appContext: Context
) {
    private val prefs = appContext.getSharedPreferences("daysto_session", Context.MODE_PRIVATE)
    private val activeUserIdFlow = MutableStateFlow(prefs.getLong(KEY_ACTIVE_USER_ID, NO_USER))

    val activeProfile: Flow<ProfileEntity?> = activeUserIdFlow.flatMapLatest { id ->
        if (id == NO_USER) flowOf(null) else dao.observeById(id)
    }

    suspend fun register(
        fullName: String,
        identifier: String,
        authMethod: AuthMethod,
        password: String,
        handle: String,
        photoPath: String?
    ): AuthResult = withContext(Dispatchers.IO) {
        val trimmedName = fullName.trim().take(60)
        if (trimmedName.isEmpty()) {
            return@withContext AuthResult.Error("Please enter your name")
        }
        if (password.length < 6) {
            return@withContext AuthResult.Error("Password must be at least 6 characters")
        }
        val existing = dao.findByIdentifier(identifier)
        if (existing != null) {
            val label = if (authMethod == AuthMethod.EMAIL) "email" else "phone number"
            return@withContext AuthResult.Error("An account with this $label already exists")
        }
        val sanitizedHandle = AuthUtils.sanitizeHandle(handle).ifEmpty {
            AuthUtils.sanitizeHandle(trimmedName.lowercase().replace(" ", "."))
        }
        val profile = ProfileEntity(
            identifier = identifier,
            authMethod = authMethod.name,
            passwordHash = AuthUtils.hashPassword(password),
            fullName = trimmedName,
            handle = sanitizedHandle,
            photoPath = photoPath
        )
        val newId = dao.insert(profile)
        val saved = profile.copy(id = newId)
        setActiveSession(newId)
        AuthResult.Success(saved)
    }

    suspend fun login(
        identifier: String,
        authMethod: AuthMethod,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        if (password.isEmpty()) {
            return@withContext AuthResult.Error("Please enter your password")
        }
        val profile = dao.findByIdentifier(identifier)
            ?: return@withContext AuthResult.Error(
                if (authMethod == AuthMethod.EMAIL) {
                    "No local account found for that email"
                } else {
                    "No local account found for that phone number"
                }
            )
        if (!AuthUtils.verifyPassword(password, profile.passwordHash)) {
            return@withContext AuthResult.Error("Incorrect password")
        }
        setActiveSession(profile.id)
        AuthResult.Success(profile)
    }

    fun signOut() {
        setActiveSession(NO_USER)
    }

    suspend fun updateProfile(updated: ProfileEntity) = withContext(Dispatchers.IO) {
        val safe = updated.copy(
            fullName = updated.fullName.trim().take(60).ifEmpty { "DaysTo Member" },
            handle = AuthUtils.sanitizeHandle(updated.handle),
            bio = updated.bio.trim().take(160)
        )
        dao.update(safe)
    }

    suspend fun copyProfilePhotoToAppStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val dir = File(appContext.filesDir, "profile_photos").apply { mkdirs() }
            val dest = File(dir, "pfp_${UUID.randomUUID()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromName(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name))
    )
    val themeMode: Flow<AppThemeMode> = _themeMode

    private val _accentPreset = MutableStateFlow(
        AccentPreset.fromName(prefs.getString(KEY_ACCENT_PRESET, AccentPreset.CHARCOAL.name))
    )
    val accentPreset: Flow<AccentPreset> = _accentPreset

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setAccentPreset(accent: AccentPreset) {
        prefs.edit().putString(KEY_ACCENT_PRESET, accent.name).apply()
        _accentPreset.value = accent
    }

    fun hasActiveSession(): Boolean =
        prefs.getLong(KEY_ACTIVE_USER_ID, NO_USER) != NO_USER

    fun hasCompletedTutorial(): Boolean =
        prefs.getBoolean(KEY_TUTORIAL_DONE, false)

    fun setTutorialCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_TUTORIAL_DONE, completed).apply()
    }

    suspend fun wipeAllProfilesAndSession() = withContext(Dispatchers.IO) {
        dao.deleteAll()
        try {
            val dir = File(appContext.filesDir, "profile_photos").canonicalFile
            if (dir.exists() && dir.path.startsWith(appContext.filesDir.canonicalPath + File.separator)) {
                dir.deleteRecursively()
            }
        } catch (_: Exception) {
            // Best-effort cleanup
        }
        prefs.edit()
            .remove(KEY_ACTIVE_USER_ID)
            .remove(KEY_TUTORIAL_DONE)
            .apply()
        activeUserIdFlow.value = NO_USER
    }

    private fun setActiveSession(userId: Long) {
        prefs.edit().putLong(KEY_ACTIVE_USER_ID, userId).apply()
        activeUserIdFlow.value = userId
    }

    companion object {
        private const val KEY_ACTIVE_USER_ID = "active_user_id"
        private const val KEY_TUTORIAL_DONE = "tutorial_completed"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_ACCENT_PRESET = "app_accent_preset"
        private const val NO_USER = -1L
    }
}
