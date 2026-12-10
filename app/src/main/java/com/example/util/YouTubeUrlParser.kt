package com.example.util

object YouTubeUrlParser {
  private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

  private val URL_PATTERNS =
    listOf(
      Regex("""(?:https?://)?(?:www\.|m\.|music\.)?youtu\.be/([A-Za-z0-9_-]{11})"""),
      Regex("""(?:https?://)?(?:www\.|m\.|music\.)?youtube\.com/watch\?(?:[^ \n\r]*&)?v=([A-Za-z0-9_-]{11})"""),
      Regex("""(?:https?://)?(?:www\.|m\.|music\.)?youtube\.com/shorts/([A-Za-z0-9_-]{11})"""),
      Regex("""(?:https?://)?(?:www\.|m\.|music\.)?youtube\.com/live/([A-Za-z0-9_-]{11})"""),
      Regex("""(?:https?://)?(?:www\.|m\.|music\.)?youtube\.com/embed/([A-Za-z0-9_-]{11})"""),
      Regex("""(?:https?://)?(?:www\.|m\.|music\.)?youtube\.com/v/([A-Za-z0-9_-]{11})"""),
    )

  fun extractVideoId(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null

    if (VIDEO_ID_REGEX.matches(trimmed)) {
      return trimmed
    }

    for (pattern in URL_PATTERNS) {
      val match = pattern.find(trimmed)
      if (match != null) {
        return match.groupValues[1]
      }
    }
    return null
  }

  fun thumbnailUrl(videoId: String): String =
    "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

  fun watchUrl(videoId: String): String =
    "https://www.youtube.com/watch?v=$videoId"
}
