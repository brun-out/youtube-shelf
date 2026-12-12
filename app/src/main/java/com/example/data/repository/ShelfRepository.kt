package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.FolderEntity
import com.example.data.local.ShelfDao
import com.example.data.local.VideoEntity
import com.example.data.preferences.PreferencesStore
import com.example.data.remote.YouTubeMetadataFetcher
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import com.example.util.BackupExporter
import com.example.util.YouTubeUrlParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

sealed class SaveVideoResult {
  data class Saved(val video: VideoEntity, val folderName: String) : SaveVideoResult()

  data class AlreadySaved(val video: VideoEntity, val folderName: String) : SaveVideoResult()

  data object InvalidUrl : SaveVideoResult()
}

class ShelfRepository(
  private val dao: ShelfDao,
  private val preferencesStore: PreferencesStore,
  private val metadataFetcher: YouTubeMetadataFetcher,
) {
  val foldersFlow: Flow<List<FolderEntity>> = dao.observeFolders()
  val videosFlow: Flow<List<VideoEntity>> = dao.observeVideos()
  val themeModeFlow: Flow<ThemeMode> = preferencesStore.themeMode
  val viewLayoutModeFlow: Flow<ViewLayoutMode> = preferencesStore.viewLayoutMode
  val securityConfigFlow: Flow<com.example.model.SecurityConfig> = preferencesStore.securityConfig

  suspend fun ensureSeeded() {
    dao.seedDefaultsIfEmpty()
  }

  suspend fun saveVideoFromInput(
    rawInput: String,
    targetFolderId: Long?,
    fallbackTitleProvider: (String, Boolean) -> String,
  ): SaveVideoResult {
    val parsed = YouTubeUrlParser.parseInput(rawInput) ?: return SaveVideoResult.InvalidUrl
    dao.seedDefaultsIfEmpty()

    val resolvedFolder =
      targetFolderId?.let { dao.getFolderById(it) }
        ?: dao.getDefaultFolder()
        ?: return SaveVideoResult.InvalidUrl

    val existing = dao.getVideoByVideoId(parsed.storageId)
    if (existing != null) {
      val destinationFolder =
        if (targetFolderId != null) {
          resolvedFolder
        } else {
          dao.getFolderById(existing.folderId) ?: resolvedFolder
        }
      if (existing.folderId != destinationFolder.id) {
        dao.updateVideoFolder(existing.id, destinationFolder.id)
      }
      val updated = existing.copy(folderId = destinationFolder.id)
      return SaveVideoResult.AlreadySaved(updated, destinationFolder.name)
    }

    val entity =
      VideoEntity(
        videoId = parsed.storageId,
        title = fallbackTitleProvider(parsed.rawId, parsed.isPlaylist),
        channelName = "",
        thumbnailUrl = parsed.thumbnailUrl,
        watchUrl = parsed.watchUrl,
        folderId = resolvedFolder.id,
        isWatched = false,
        createdAt = System.currentTimeMillis(),
      )
    val rowId = dao.insertVideo(entity)
    return SaveVideoResult.Saved(entity.copy(id = rowId), resolvedFolder.name)
  }

  suspend fun enrichVideoMetadata(videoId: String, watchUrl: String) {
    val metadata = metadataFetcher.fetchMetadata(watchUrl) ?: return
    dao.updateVideoMetadataWithThumbnail(
      videoId = videoId,
      title = metadata.title,
      channelName = metadata.authorName,
      thumbnailUrl = metadata.thumbnailUrl,
    )
  }

  suspend fun restoreVideo(video: VideoEntity) {
    val targetFolder = dao.getFolderById(video.folderId) ?: dao.getDefaultFolder() ?: return
    dao.insertVideo(video.copy(id = 0L, folderId = targetFolder.id))
  }

  suspend fun createFolder(name: String, colorHex: Long): Long {
    val trimmed = name.trim()
    val nextOrder = dao.getMaxSortOrder() + 1
    return dao.insertFolder(
      FolderEntity(
        name = trimmed,
        colorHex = colorHex,
        isDefault = false,
        sortOrder = nextOrder,
        createdAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun updateFolder(folder: FolderEntity) {
    dao.updateFolder(folder.copy(name = folder.name.trim()))
  }

  suspend fun deleteFolder(folderId: Long) {
    dao.deleteFolderSafely(folderId)
  }

  suspend fun moveVideoToFolder(videoRowId: Long, folderId: Long) {
    dao.updateVideoFolder(videoRowId, folderId)
  }

  suspend fun setVideoWatched(videoRowId: Long, isWatched: Boolean) {
    dao.updateVideoWatched(videoRowId, isWatched)
  }

  suspend fun deleteVideo(videoRowId: Long) {
    dao.deleteVideoById(videoRowId)
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    preferencesStore.setThemeMode(mode)
  }

  suspend fun setViewLayoutMode(mode: ViewLayoutMode) {
    preferencesStore.setViewLayoutMode(mode)
  }

  suspend fun saveSecurityCredential(
    authType: com.example.model.LockAuthType,
    secret: String,
  ) {
    preferencesStore.saveCredentialAndEnable(authType, secret)
  }

  suspend fun verifySecurityCredential(secret: String): Boolean {
    return preferencesStore.verifyCredential(secret)
  }

  suspend fun setAppLockEnabled(enabled: Boolean) {
    preferencesStore.setAppLockEnabled(enabled)
  }

  suspend fun setLockOnResume(enabled: Boolean) {
    preferencesStore.setLockOnResume(enabled)
  }

  suspend fun setConfirmationStep(enabled: Boolean) {
    preferencesStore.setConfirmationStep(enabled)
  }

  suspend fun setWallpaperBlur(level: Int) {
    preferencesStore.setWallpaperBlur(level)
  }

  suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
    preferencesStore.setHapticFeedbackEnabled(enabled)
  }

  suspend fun saveCustomWallpaper(uri: Uri): Boolean {
    return preferencesStore.saveCustomWallpaperFromUri(uri)
  }

  suspend fun clearCustomWallpaper() {
    preferencesStore.clearCustomWallpaper()
  }

  suspend fun exportBackupZip(context: Context, destinationUri: Uri): Boolean {
    val folders = foldersFlow.first()
    val videos = videosFlow.first()
    val themeMode = themeModeFlow.first()
    val viewLayoutMode = viewLayoutModeFlow.first()
    val securityConfig = securityConfigFlow.first()
    return BackupExporter.exportBackupZip(
      context = context,
      destinationUri = destinationUri,
      folders = folders,
      videos = videos,
      themeMode = themeMode,
      viewLayoutMode = viewLayoutMode,
      securityConfig = securityConfig,
    )
  }
}
