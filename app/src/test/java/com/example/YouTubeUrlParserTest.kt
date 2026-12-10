package com.example

import com.example.util.YouTubeUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeUrlParserTest {
  @Test
  fun extractsIdFromStandardWatchUrl() {
    assertEquals(
      "dQw4w9WgXcQ",
      YouTubeUrlParser.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"),
    )
  }

  @Test
  fun extractsIdFromShortLinkAndShareText() {
    assertEquals(
      "dQw4w9WgXcQ",
      YouTubeUrlParser.extractVideoId("Check this out: https://youtu.be/dQw4w9WgXcQ?si=xyz123"),
    )
  }

  @Test
  fun extractsIdFromShortsAndLiveUrls() {
    assertEquals(
      "abcDEF12345",
      YouTubeUrlParser.extractVideoId("https://youtube.com/shorts/abcDEF12345?feature=share"),
    )
    assertEquals(
      "xyz98765432",
      YouTubeUrlParser.extractVideoId("https://www.youtube.com/live/xyz98765432"),
    )
  }

  @Test
  fun returnsNullForNonYouTubeInput() {
    assertNull(YouTubeUrlParser.extractVideoId("https://example.com/video/12345"))
    assertNull(YouTubeUrlParser.extractVideoId("   "))
  }
}
