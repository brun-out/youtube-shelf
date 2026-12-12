package com.example.data.preferences

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LockAuthType
import com.example.model.SecurityConfig
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import com.example.util.SecurityCryptoHelper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "watchshelf_prefs")

class PreferencesStore(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val VIEW_LAYOUT_MODE = stringPreferencesKey("view_layout_mode")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val LOCK_AUTH_TYPE = stringPreferencesKey("lock_auth_type")
    val LOCK_ON_RESUME = booleanPreferencesKey("lock_on_resume")
    val CONFIRMATION_STEP = booleanPreferencesKey("confirmation_step")
    val WALLPAPER_BLUR = intPreferencesKey("wallpaper_blur")
    val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
    val SECRET_SALT = stringPreferencesKey("secret_salt")
    val SECRET_HASH = stringPreferencesKey("secret_hash")
    val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
  }

  val themeMode: Flow<ThemeMode> =
    context.dataStore.data.map { prefs ->
      when (prefs[Keys.THEME_MODE]) {
        ThemeMode.WARM_CREAM.name -> ThemeMode.WARM_CREAM
        else -> ThemeMode.DARK_SHELF
      }
    }

  val viewLayoutMode: Flow<ViewLayoutMode> =
    context.dataStore.data.map { prefs ->
      when (prefs[Keys.VIEW_LAYOUT_MODE]) {
        ViewLayoutMode.COMPACT_LIST.name -> ViewLayoutMode.COMPACT_LIST
        else -> ViewLayoutMode.GRID
      }
    }

  val securityConfig: Flow<SecurityConfig> =
    context.dataStore.data.map { prefs ->
      val authType =
        when (prefs[Keys.LOCK_AUTH_TYPE]) {
          LockAuthType.PIN_6.name -> LockAuthType.PIN_6
          LockAuthType.PASSWORD.name -> LockAuthType.PASSWORD
          else -> LockAuthType.PIN_4
        }
      val hasCredential =
        !prefs[Keys.SECRET_SALT].isNullOrBlank() && !prefs[Keys.SECRET_HASH].isNullOrBlank()
      val isEnabled = (prefs[Keys.APP_LOCK_ENABLED] ?: false) && hasCredential
      val wallpaperPath =
        prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() && File(it).exists() }
      SecurityConfig(
        isEnabled = isEnabled,
        authType = authType,
        lockOnResume = prefs[Keys.LOCK_ON_RESUME] ?: true,
        confirmationStep = prefs[Keys.CONFIRMATION_STEP] ?: false,
        wallpaperBlur = (prefs[Keys.WALLPAPER_BLUR] ?: 5).coerceIn(0, 10),
        hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK_ENABLED] ?: true,
        hasCredential = hasCredential,
        customWallpaperPath = wallpaperPath,
      )
    }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setViewLayoutMode(mode: ViewLayoutMode) {
    context.dataStore.edit { prefs -> prefs[Keys.VIEW_LAYOUT_MODE] = mode.name }
  }

  suspend fun saveCredentialAndEnable(authType: LockAuthType, secret: String) {
    val salted = withContext(Dispatchers.Default) { SecurityCryptoHelper.createSaltedHash(secret) }
    context.dataStore.edit { prefs ->
      prefs[Keys.LOCK_AUTH_TYPE] = authType.name
      prefs[Keys.SECRET_SALT] = salted.saltHex
      prefs[Keys.SECRET_HASH] = salted.hashHex
      prefs[Keys.APP_LOCK_ENABLED] = true
    }
  }

  suspend fun verifyCredential(secret: String): Boolean {
    val prefs = context.dataStore.data.first()
    val salt = prefs[Keys.SECRET_SALT].orEmpty()
    val hash = prefs[Keys.SECRET_HASH].orEmpty()
    return withContext(Dispatchers.Default) {
      SecurityCryptoHelper.verifySecret(secret = secret, saltHex = salt, expectedHashHex = hash)
    }
  }

  suspend fun setAppLockEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      val hasCredential =
        !prefs[Keys.SECRET_SALT].isNullOrBlank() && !prefs[Keys.SECRET_HASH].isNullOrBlank()
      prefs[Keys.APP_LOCK_ENABLED] = enabled && hasCredential
    }
  }

  suspend fun setLockOnResume(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.LOCK_ON_RESUME] = enabled }
  }

  suspend fun setConfirmationStep(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.CONFIRMATION_STEP] = enabled }
  }

  suspend fun setWallpaperBlur(level: Int) {
    context.dataStore.edit { prefs -> prefs[Keys.WALLPAPER_BLUR] = level.coerceIn(0, 10) }
  }

  suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.HAPTIC_FEEDBACK_ENABLED] = enabled }
  }

  suspend fun saveCustomWallpaperFromUri(uri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      try {
        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val targetFile = File(dir, "wallpaper_${System.currentTimeMillis()}.jpg")
        val copied =
          context.contentResolver.openInputStream(uri)?.use { input ->
            targetFile.outputStream().use { output -> input.copyTo(output) }
            true
          } ?: false
        if (!copied || !targetFile.exists() || targetFile.length() == 0L) {
          targetFile.delete()
          return@withContext false
        }
        val oldPath = context.dataStore.data.first()[Keys.CUSTOM_WALLPAPER_PATH]
        context.dataStore.edit { prefs -> prefs[Keys.CUSTOM_WALLPAPER_PATH] = targetFile.absolutePath }
        if (!oldPath.isNullOrBlank() && oldPath != targetFile.absolutePath) {
          runCatching { File(oldPath).delete() }
        }
        true
      } catch (_: Exception) {
        false
      }
    }

  suspend fun clearCustomWallpaper() {
    val oldPath = context.dataStore.data.first()[Keys.CUSTOM_WALLPAPER_PATH]
    context.dataStore.edit { prefs -> prefs.remove(Keys.CUSTOM_WALLPAPER_PATH) }
    if (!oldPath.isNullOrBlank()) {
      withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
    }
  }
}
