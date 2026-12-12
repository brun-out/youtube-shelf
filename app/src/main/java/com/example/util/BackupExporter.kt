package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.local.FolderEntity
import com.example.data.local.VideoEntity
import com.example.model.SecurityConfig
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BackupExporter {
  suspend fun exportBackupZip(
    context: Context,
    destinationUri: Uri,
    folders: List<FolderEntity>,
    videos: List<VideoEntity>,
    themeMode: ThemeMode,
    viewLayoutMode: ViewLayoutMode,
    securityConfig: SecurityConfig,
  ): Boolean =
    withContext(Dispatchers.IO) {
      try {
        context.contentResolver.openOutputStream(destinationUri)?.use { outputStream ->
          writeBackupZipStream(
            outputStream = outputStream,
            folders = folders,
            videos = videos,
            themeMode = themeMode,
            viewLayoutMode = viewLayoutMode,
            securityConfig = securityConfig,
          )
        } ?: false
      } catch (_: Exception) {
        false
      }
    }

  fun writeBackupZipStream(
    outputStream: OutputStream,
    folders: List<FolderEntity>,
    videos: List<VideoEntity>,
    themeMode: ThemeMode,
    viewLayoutMode: ViewLayoutMode,
    securityConfig: SecurityConfig,
  ): Boolean {
    return try {
      val jsonText =
        buildBackupJsonString(
          folders = folders,
          videos = videos,
          themeMode = themeMode,
          viewLayoutMode = viewLayoutMode,
          securityConfig = securityConfig,
        )
      ZipOutputStream(outputStream).use { zip ->
        zip.putNextEntry(ZipEntry("watchshelf_backup.json"))
        zip.write(jsonText.toByteArray(Charsets.UTF_8))
        zip.closeEntry()

        val wallpaperPath = securityConfig.customWallpaperPath
        if (!wallpaperPath.isNullOrBlank()) {
          val wallpaperFile = File(wallpaperPath)
          if (wallpaperFile.exists() && wallpaperFile.isFile) {
            zip.putNextEntry(ZipEntry("custom_wallpaper.jpg"))
            wallpaperFile.inputStream().use { input -> input.copyTo(zip) }
            zip.closeEntry()
          }
        }
      }
      true
    } catch (_: Exception) {
      false
    }
  }

  fun buildBackupJsonString(
    folders: List<FolderEntity>,
    videos: List<VideoEntity>,
    themeMode: ThemeMode,
    viewLayoutMode: ViewLayoutMode,
    securityConfig: SecurityConfig,
  ): String {
    val sb = StringBuilder()
    sb.append("{\n")
    sb.append("  \"schemaVersion\": 1,\n")
    sb.append("  \"exportedAt\": ").append(System.currentTimeMillis()).append(",\n")

    sb.append("  \"folders\": [")
    if (folders.isNotEmpty()) sb.append('\n')
    folders.forEachIndexed { index, folder ->
      sb.append("    {\n")
      sb.append("      \"id\": ").append(folder.id).append(",\n")
      sb.append("      \"name\": ").append(jsonString(folder.name)).append(",\n")
      sb.append("      \"colorHex\": ").append(folder.colorHex).append(",\n")
      sb.append("      \"isDefault\": ").append(folder.isDefault).append(",\n")
      sb.append("      \"sortOrder\": ").append(folder.sortOrder).append(",\n")
      sb.append("      \"createdAt\": ").append(folder.createdAt).append('\n')
      sb.append("    }")
      if (index < folders.lastIndex) sb.append(',')
      sb.append('\n')
    }
    sb.append(if (folders.isNotEmpty()) "  ],\n" else "],\n")

    sb.append("  \"videos\": [")
    if (videos.isNotEmpty()) sb.append('\n')
    videos.forEachIndexed { index, video ->
      sb.append("    {\n")
      sb.append("      \"id\": ").append(video.id).append(",\n")
      sb.append("      \"videoId\": ").append(jsonString(video.videoId)).append(",\n")
      sb.append("      \"title\": ").append(jsonString(video.title)).append(",\n")
      sb.append("      \"channelName\": ").append(jsonString(video.channelName)).append(",\n")
      sb.append("      \"thumbnailUrl\": ").append(jsonString(video.thumbnailUrl)).append(",\n")
      sb.append("      \"watchUrl\": ").append(jsonString(video.watchUrl)).append(",\n")
      sb.append("      \"folderId\": ").append(video.folderId).append(",\n")
      sb.append("      \"isWatched\": ").append(video.isWatched).append(",\n")
      sb.append("      \"createdAt\": ").append(video.createdAt).append('\n')
      sb.append("    }")
      if (index < videos.lastIndex) sb.append(',')
      sb.append('\n')
    }
    sb.append(if (videos.isNotEmpty()) "  ],\n" else "],\n")

    sb.append("  \"preferences\": {\n")
    sb.append("    \"themeMode\": ").append(jsonString(themeMode.name)).append(",\n")
    sb.append("    \"viewLayoutMode\": ").append(jsonString(viewLayoutMode.name)).append(",\n")
    sb.append("    \"wallpaperBlur\": ").append(securityConfig.wallpaperBlur).append(",\n")
    sb.append("    \"lockOnResume\": ").append(securityConfig.lockOnResume).append(",\n")
    sb.append("    \"confirmationStep\": ").append(securityConfig.confirmationStep).append(",\n")
    sb.append("    \"hapticFeedbackEnabled\": ").append(securityConfig.hapticFeedbackEnabled).append(",\n")
    sb.append("    \"hasCustomWallpaper\": ").append(!securityConfig.customWallpaperPath.isNullOrBlank()).append('\n')
    sb.append("  }\n")
    sb.append("}")
    return sb.toString()
  }

  private fun jsonString(value: String): String {
    val out = StringBuilder(value.length + 2)
    out.append('"')
    for (ch in value) {
      when (ch) {
        '"' -> out.append("\\\"")
        '\\' -> out.append("\\\\")
        '\b' -> out.append("\\b")
        '\u000C' -> out.append("\\f")
        '\n' -> out.append("\\n")
        '\r' -> out.append("\\r")
        '\t' -> out.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            out.append(String.format("\\u%04x", ch.code))
          } else {
            out.append(ch)
          }
        }
      }
    }
    out.append('"')
    return out.toString()
  }
}
