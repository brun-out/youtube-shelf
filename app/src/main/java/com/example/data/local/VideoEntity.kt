package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "videos",
  foreignKeys =
    [
      ForeignKey(
        entity = FolderEntity::class,
        parentColumns = ["id"],
        childColumns = ["folderId"],
        onDelete = ForeignKey.RESTRICT,
      )
    ],
  indices = [Index(value = ["folderId"]), Index(value = ["videoId"], unique = true)],
)
data class VideoEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val videoId: String,
  val title: String,
  val channelName: String = "",
  val thumbnailUrl: String,
  val watchUrl: String,
  val folderId: Long,
  val isWatched: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)
