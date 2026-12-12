package com.example.data.remote

import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class YouTubeMetadata(
  val title: String,
  val authorName: String,
  val thumbnailUrl: String = "",
)

class YouTubeMetadataFetcher {
  private val client =
    OkHttpClient.Builder()
      .connectTimeout(6, TimeUnit.SECONDS)
      .readTimeout(6, TimeUnit.SECONDS)
      .build()

  suspend fun fetchMetadata(watchUrl: String): YouTubeMetadata? =
    withContext(Dispatchers.IO) {
      try {
        val encodedUrl = URLEncoder.encode(watchUrl, Charsets.UTF_8.name())
        val endpoint = "https://www.youtube.com/oembed?url=$encodedUrl&format=json"
        val request =
          Request.Builder()
            .url(endpoint)
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { response ->
          if (!response.isSuccessful) return@withContext null
          val body = response.body?.string() ?: return@withContext null
          val json = JSONObject(body)
          val title = json.optString("title", "").trim()
          val author = json.optString("author_name", "").trim()
          val thumbnail = json.optString("thumbnail_url", "").trim()
          if (title.isEmpty()) return@withContext null
          YouTubeMetadata(title = title, authorName = author, thumbnailUrl = thumbnail)
        }
      } catch (_: Exception) {
        null
      }
    }
}
