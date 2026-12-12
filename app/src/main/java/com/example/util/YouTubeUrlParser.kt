package com.example.util

import java.net.URI

data class YouTubeParsedTarget(
  val storageId: String,
  val rawId: String,
  val isPlaylist: Boolean,
  val watchUrl: String,
  val thumbnailUrl: String,
)

object YouTubeUrlParser {
  private const val PLAYLIST_PREFIX = "playlist:"
  private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
  private val PLAYLIST_ID_REGEX = Regex("^[A-Za-z0-9_-]{10,64}$")
  private val URL_CANDIDATE_REGEX =
    Regex("""(?:https?://)?(?:www\.|m\.|music\.)?(?:youtube\.com|youtu\.be)[^\s<>()\[\]"']*""")

  private val PATH_VIDEO_PATTERNS =
    listOf(
      Regex("""^/(?:shorts|live|embed|v)/([A-Za-z0-9_-]{11})(?:/.*)?$"""),
    )

  fun isPlaylistStorageId(storageId: String): Boolean = storageId.startsWith(PLAYLIST_PREFIX)

  fun parseInput(rawInput: String): YouTubeParsedTarget? {
    val trimmed = rawInput.trim()
    if (trimmed.isEmpty()) return null

    if (VIDEO_ID_REGEX.matches(trimmed)) {
      return videoTarget(trimmed)
    }

    val candidate = URL_CANDIDATE_REGEX.find(trimmed)?.value ?: return null
    val normalizedUrl =
      if (candidate.startsWith("http://", ignoreCase = true) ||
        candidate.startsWith("https://", ignoreCase = true)
      ) {
        candidate
      } else {
        "https://$candidate"
      }

    val uri =
      try {
        URI(normalizedUrl)
      } catch (_: Exception) {
        return null
      }

    val host = uri.host?.lowercase() ?: return null
    val path = uri.path.orEmpty()
    val queryParams = parseQueryParams(uri.rawQuery.orEmpty())

    // Handle youtu.be/<videoId> (ignores extra query params like ?si= or ?t=)
    if (host == "youtu.be" || host == "www.youtu.be") {
      val segment = path.trimStart('/').substringBefore('/')
      if (VIDEO_ID_REGEX.matches(segment)) {
        return videoTarget(segment)
      }
      return null
    }

    val isYouTubeHost =
      host == "youtube.com" ||
        host == "www.youtube.com" ||
        host == "m.youtube.com" ||
        host == "music.youtube.com"
    if (!isYouTubeHost) return null

    // Handle /shorts/<id>, /live/<id>, /embed/<id>, /v/<id>
    for (pattern in PATH_VIDEO_PATTERNS) {
      val match = pattern.matchEntire(path)
      if (match != null) {
        return videoTarget(match.groupValues[1])
      }
    }

    // Strip unnecessary query params; extract strictly v= (for watch) or list= (for playlist)
    val videoIdParam = queryParams["v"]?.trim()
    val listIdParam = queryParams["list"]?.trim()

    if (path == "/playlist" || path.startsWith("/playlist/")) {
      if (listIdParam != null && PLAYLIST_ID_REGEX.matches(listIdParam)) {
        return playlistTarget(listIdParam)
      }
      return null
    }

    if (path == "/watch" || path.startsWith("/watch/")) {
      if (videoIdParam != null && VIDEO_ID_REGEX.matches(videoIdParam)) {
        return videoTarget(videoIdParam)
      }
      if (listIdParam != null && PLAYLIST_ID_REGEX.matches(listIdParam)) {
        return playlistTarget(listIdParam)
      }
    }

    return null
  }

  fun extractVideoId(rawInput: String): String? {
    val parsed = parseInput(rawInput) ?: return null
    return if (parsed.isPlaylist) null else parsed.rawId
  }

  fun extractPlaylistId(rawInput: String): String? {
    val parsed = parseInput(rawInput) ?: return null
    return if (parsed.isPlaylist) parsed.rawId else null
  }

  fun thumbnailUrl(videoId: String): String =
    "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

  fun watchUrl(videoId: String): String =
    "https://www.youtube.com/watch?v=$videoId"

  fun playlistWatchUrl(playlistId: String): String =
    "https://www.youtube.com/playlist?list=$playlistId"

  private fun videoTarget(videoId: String): YouTubeParsedTarget =
    YouTubeParsedTarget(
      storageId = videoId,
      rawId = videoId,
      isPlaylist = false,
      watchUrl = watchUrl(videoId),
      thumbnailUrl = thumbnailUrl(videoId),
    )

  private fun playlistTarget(playlistId: String): YouTubeParsedTarget =
    YouTubeParsedTarget(
      storageId = "$PLAYLIST_PREFIX$playlistId",
      rawId = playlistId,
      isPlaylist = true,
      watchUrl = playlistWatchUrl(playlistId),
      thumbnailUrl = "",
    )

  private fun parseQueryParams(rawQuery: String): Map<String, String> {
    if (rawQuery.isBlank()) return emptyMap()
    val result = LinkedHashMap<String, String>()
    for (pair in rawQuery.split('&')) {
      if (pair.isBlank()) continue
      val idx = pair.indexOf('=')
      if (idx > 0) {
        val key = pair.substring(0, idx)
        val value = pair.substring(idx + 1)
        if ((key == "v" || key == "list") && !result.containsKey(key)) {
          result[key] = value
        }
      }
    }
    return result
  }
}
