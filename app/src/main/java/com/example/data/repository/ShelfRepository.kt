package com.example.data.repository

import com.example.data.local.FolderEntity
import com.example.data.local.ShelfDao
import com.example.data.local.VideoEntity
import com.example.data.preferences.PreferencesStore
import com.example.data.remote.YouTubeMetadataFetcher
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import com.example.util.YouTubeUrlParser
import kotlinx.coroutines.flow.Flow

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

  suspend fun ensureSeeded() {
    dao.seedDefaultsIfEmpty()
  }

  suspend fun saveVideoFromInput(
    rawInput: String,
    targetFolderId: Long?,
    fallbackTitleProvider: (String) -> String,
  ): SaveVideoResult {
    val videoId = YouTubeUrlParser.extractVideoId(rawInput) ?: return SaveVideoResult.InvalidUrl
    dao.seedDefaultsIfEmpty()

    val resolvedFolder =
      targetFolderId?.let { dao.getFolderById(it) }
        ?: dao.getDefaultFolder()
        ?: return SaveVideoResult.InvalidUrl

    val existing = dao.getVideoByVideoId(videoId)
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

    val watchUrl = YouTubeUrlParser.watchUrl(videoId)
    val thumbnailUrl = YouTubeUrlParser.thumbnailUrl(videoId)
    val entity =
      VideoEntity(
        videoId = videoId,
        title = fallbackTitleProvider(videoId),
        channelName = "",
        thumbnailUrl = thumbnailUrl,
        watchUrl = watchUrl,
        folderId = resolvedFolder.id,
        isWatched = false,
        createdAt = System.currentTimeMillis(),
      )
    val rowId = dao.insertVideo(entity)
    return SaveVideoResult.Saved(entity.copy(id = rowId), resolvedFolder.name)
  }

  suspend fun enrichVideoMetadata(videoId: String, watchUrl: String) {
    val metadata = metadataFetcher.fetchMetadata(watchUrl) ?: return
    dao.updateVideoMetadata(
      videoId = videoId,
      title = metadata.title,
      channelName = metadata.authorName,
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
}
