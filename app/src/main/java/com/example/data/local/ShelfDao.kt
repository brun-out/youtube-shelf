package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShelfDao {
  @Query("SELECT * FROM folders ORDER BY isDefault DESC, sortOrder ASC, createdAt ASC")
  fun observeFolders(): Flow<List<FolderEntity>>

  @Query("SELECT * FROM videos ORDER BY createdAt DESC")
  fun observeVideos(): Flow<List<VideoEntity>>

  @Query("SELECT * FROM folders WHERE isDefault = 1 LIMIT 1")
  suspend fun getDefaultFolder(): FolderEntity?

  @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
  suspend fun getFolderById(id: Long): FolderEntity?

  @Query("SELECT COUNT(*) FROM folders")
  suspend fun getFolderCount(): Int

  @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM folders")
  suspend fun getMaxSortOrder(): Int

  @Query("SELECT * FROM videos WHERE videoId = :videoId LIMIT 1")
  suspend fun getVideoByVideoId(videoId: String): VideoEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: FolderEntity): Long

  @Update suspend fun updateFolder(folder: FolderEntity)

  @Query("DELETE FROM folders WHERE id = :folderId")
  suspend fun deleteFolderById(folderId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertVideo(video: VideoEntity): Long

  @Query("UPDATE videos SET title = :title, channelName = :channelName WHERE videoId = :videoId")
  suspend fun updateVideoMetadata(videoId: String, title: String, channelName: String)

  @Query(
    "UPDATE videos SET title = :title, channelName = :channelName, " +
      "thumbnailUrl = CASE WHEN :thumbnailUrl != '' THEN :thumbnailUrl ELSE thumbnailUrl END " +
      "WHERE videoId = :videoId"
  )
  suspend fun updateVideoMetadataWithThumbnail(
    videoId: String,
    title: String,
    channelName: String,
    thumbnailUrl: String,
  )

  @Query("UPDATE videos SET folderId = :folderId WHERE id = :id")
  suspend fun updateVideoFolder(id: Long, folderId: Long)

  @Query("UPDATE videos SET isWatched = :isWatched WHERE id = :id")
  suspend fun updateVideoWatched(id: Long, isWatched: Boolean)

  @Query("DELETE FROM videos WHERE id = :id")
  suspend fun deleteVideoById(id: Long)

  @Query("UPDATE videos SET folderId = :toFolderId WHERE folderId = :fromFolderId")
  suspend fun moveVideosToFolder(fromFolderId: Long, toFolderId: Long)

  @Transaction
  suspend fun deleteFolderSafely(folderId: Long) {
    val target = getFolderById(folderId) ?: return
    if (target.isDefault) return
    val defaultFolder = getDefaultFolder() ?: return
    moveVideosToFolder(fromFolderId = folderId, toFolderId = defaultFolder.id)
    deleteFolderById(folderId)
  }

  @Transaction
  suspend fun seedDefaultsIfEmpty() {
    if (getFolderCount() == 0) {
      val now = System.currentTimeMillis()
      insertFolder(
        FolderEntity(
          name = "Unsorted",
          colorHex = 0xFF6B7280,
          isDefault = true,
          sortOrder = 0,
          createdAt = now,
        )
      )
      insertFolder(
        FolderEntity(
          name = "Watch Later",
          colorHex = 0xFF3B82F6,
          isDefault = false,
          sortOrder = 1,
          createdAt = now + 1,
        )
      )
      insertFolder(
        FolderEntity(
          name = "Rewatch",
          colorHex = 0xFFEAB308,
          isDefault = false,
          sortOrder = 2,
          createdAt = now + 2,
        )
      )
    }
  }
}
