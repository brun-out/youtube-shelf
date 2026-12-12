package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.WatchShelfDatabase
import com.example.data.preferences.PreferencesStore
import com.example.data.remote.YouTubeMetadataFetcher
import com.example.data.repository.ShelfRepository
import com.example.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.WatchShelfScreen
import com.example.ui.theme.WatchShelfTheme

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels {
    val db = WatchShelfDatabase.getInstance(applicationContext)
    val prefs = PreferencesStore(applicationContext)
    val metadataFetcher = YouTubeMetadataFetcher()
    val repository =
      ShelfRepository(
        dao = db.shelfDao(),
        preferencesStore = prefs,
        metadataFetcher = metadataFetcher,
      )
    MainViewModel.Factory(
      repository = repository,
      fallbackTitleFormatter = { id, isPlaylist ->
        getString(
          if (isPlaylist) R.string.fallback_playlist_title else R.string.fallback_video_title,
          id,
        )
      },
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleShareIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val securityState by viewModel.securityUiState.collectAsStateWithLifecycle()

      LaunchedEffect(uiState.themeMode) {
        val isDark = uiState.themeMode == ThemeMode.DARK_SHELF
        enableEdgeToEdge(
          statusBarStyle =
            if (isDark) {
              SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
              SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
              )
            },
          navigationBarStyle =
            if (isDark) {
              SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
              SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
              )
            },
        )
      }

      WatchShelfTheme(themeMode = uiState.themeMode) {
        WatchShelfScreen(
          uiState = uiState,
          securityState = securityState,
          viewModel = viewModel,
        )
      }
    }
  }

  override fun onStop() {
    super.onStop()
    if (!isChangingConfigurations) {
      viewModel.onAppBackgrounded()
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleShareIntent(intent)
  }

  private fun handleShareIntent(intent: Intent?) {
    if (intent?.action != Intent.ACTION_SEND) return
    val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
    if (!sharedText.isNullOrBlank()) {
      viewModel.handleSharedText(sharedText)
      intent.removeExtra(Intent.EXTRA_TEXT)
    }
  }
}
