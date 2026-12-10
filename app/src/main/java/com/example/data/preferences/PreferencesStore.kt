package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "watchshelf_prefs")

class PreferencesStore(private val context: Context) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val VIEW_LAYOUT_MODE = stringPreferencesKey("view_layout_mode")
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

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setViewLayoutMode(mode: ViewLayoutMode) {
    context.dataStore.edit { prefs -> prefs[Keys.VIEW_LAYOUT_MODE] = mode.name }
  }
}
