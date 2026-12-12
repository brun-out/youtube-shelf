package com.example

import com.example.data.local.FolderEntity
import com.example.data.local.VideoEntity
import com.example.model.LockAuthType
import com.example.model.SecurityConfig
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import com.example.util.BackupExporter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupExporterTest {
  @Test
  fun writesValidZipWithVideosFoldersAndNonSensitivePreferences() {
    val tempWallpaper = File.createTempFile("test_wallpaper", ".jpg")
    tempWallpaper.writeBytes(byteArrayOf(1, 2, 3, 4))

    try {
      val folders =
        listOf(
          FolderEntity(
            id = 1L,
            name = "Unsorted",
            colorHex = 0xFFE85D1A,
            isDefault = true,
            sortOrder = 0,
            createdAt = 1000L,
          )
        )
      val videos =
        listOf(
          VideoEntity(
            id = 10L,
            videoId = "playlist:PL1234567890",
            title = "Saved \"Playlist\" & Notes\nLine 2",
            channelName = "Creator",
            thumbnailUrl = "https://i.ytimg.com/vi/abc/hqdefault.jpg",
            watchUrl = "https://www.youtube.com/playlist?list=PL1234567890",
            folderId = 1L,
            isWatched = false,
            createdAt = 2000L,
          )
        )
      val securityConfig =
        SecurityConfig(
          isEnabled = true,
          hasCredential = true,
          authType = LockAuthType.PIN_4,
          lockOnResume = true,
          confirmationStep = false,
          wallpaperBlur = 7,
          hapticFeedbackEnabled = true,
          customWallpaperPath = tempWallpaper.absolutePath,
        )

      val baos = ByteArrayOutputStream()
      val success =
        BackupExporter.writeBackupZipStream(
          outputStream = baos,
          folders = folders,
          videos = videos,
          themeMode = ThemeMode.WARM_CREAM,
          viewLayoutMode = ViewLayoutMode.COMPACT_LIST,
          securityConfig = securityConfig,
        )
      assertTrue(success)

      val entries = LinkedHashMap<String, ByteArray>()
      ZipInputStream(ByteArrayInputStream(baos.toByteArray())).use { zis ->
        var entry = zis.nextEntry
        while (entry != null) {
          entries[entry.name] = zis.readBytes()
          zis.closeEntry()
          entry = zis.nextEntry
        }
      }

      assertTrue(entries.containsKey("watchshelf_backup.json"))
      assertTrue(entries.containsKey("custom_wallpaper.jpg"))
      assertEquals(4, entries["custom_wallpaper.jpg"]!!.size)

      val jsonText = entries["watchshelf_backup.json"]!!.toString(Charsets.UTF_8)
      assertTrue(jsonText.contains("\"schemaVersion\": 1"))
      assertTrue(jsonText.contains("\"playlist:PL1234567890\""))
      assertTrue(jsonText.contains("Saved \\\"Playlist\\\" & Notes\\nLine 2"))
      assertTrue(jsonText.contains("\"themeMode\": \"WARM_CREAM\""))
      assertTrue(jsonText.contains("\"wallpaperBlur\": 7"))
      assertTrue(jsonText.contains("\"hasCustomWallpaper\": true"))
      assertFalse(jsonText.contains("secret_salt"))
      assertFalse(jsonText.contains("secret_hash"))
    } finally {
      tempWallpaper.delete()
    }
  }
}
