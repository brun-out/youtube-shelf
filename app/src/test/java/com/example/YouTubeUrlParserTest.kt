package com.example

import com.example.util.YouTubeUrlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
      YouTubeUrlParser.extractVideoId("Check this out: https://youtu.be/dQw4w9WgXcQ?si=xyz123&t=42"),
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
  fun stripsExtraQueryParamsFromWatchUrlWithPlaylistContext() {
    val parsed =
      YouTubeUrlParser.parseInput(
        "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PL1234567890ABCDEF&index=3&si=shareToken&pp=ygUI"
      )
    assertNotNull(parsed)
    assertFalse(parsed!!.isPlaylist)
    assertEquals("dQw4w9WgXcQ", parsed.storageId)
    assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", parsed.watchUrl)
  }

  @Test
  fun parsesPureYouTubePlaylistUrlsAndStripsExtraParams() {
    val parsed =
      YouTubeUrlParser.parseInput(
        "https://www.youtube.com/playlist?list=PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf&si=abcDEF123"
      )
    assertNotNull(parsed)
    assertTrue(parsed!!.isPlaylist)
    assertEquals("PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", parsed.rawId)
    assertEquals("playlist:PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf", parsed.storageId)
    assertEquals(
      "https://www.youtube.com/playlist?list=PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf",
      parsed.watchUrl,
    )
    assertTrue(YouTubeUrlParser.isPlaylistStorageId(parsed.storageId))

    val mobileParsed =
      YouTubeUrlParser.parseInput(
        "https://m.youtube.com/playlist?feature=shared&list=PL_1234567890abcdef"
      )
    assertNotNull(mobileParsed)
    assertTrue(mobileParsed!!.isPlaylist)
    assertEquals("PL_1234567890abcdef", mobileParsed.rawId)
  }

  @Test
  fun returnsNullForNonYouTubeOrMalformedPlaylistInput() {
    assertNull(YouTubeUrlParser.parseInput("https://example.com/video/12345"))
    assertNull(YouTubeUrlParser.parseInput("https://www.youtube.com/playlist?si=onlyToken"))
    assertNull(YouTubeUrlParser.parseInput("   "))
  }
}
