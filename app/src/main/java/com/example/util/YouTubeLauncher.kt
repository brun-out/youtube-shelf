package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

object YouTubeLauncher {
  fun openVideo(context: Context, videoId: String, watchUrl: String): Boolean {
    val isPlaylist = YouTubeUrlParser.isPlaylistStorageId(videoId)
    val appIntent =
      if (isPlaylist) {
        Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)).apply {
          setPackage("com.google.android.youtube")
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      } else {
        Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$videoId")).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      }

    try {
      context.startActivity(appIntent)
      return true
    } catch (_: ActivityNotFoundException) {
      // Fall back to default browser or URL chooser
    } catch (_: SecurityException) {
      // Fall back to HTTPS URL
    }

    val webIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return try {
      context.startActivity(webIntent)
      true
    } catch (_: Exception) {
      false
    }
  }
}
