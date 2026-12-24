package com.lonx.lyrico.domain.match

import org.junit.Assert.assertEquals
import org.junit.Test

class FilenameQueryParserTest {

    @Test
    fun keepsExistingTitleAndArtistWhenPresent() {
        val result = FilenameQueryParser.parseLyricsSearchFallback(
            title = "晴天",
            artist = "周杰伦",
            fileName = "ignored - file.flac"
        )
        assertEquals(LyricsSearchFallbackQuery(title = "晴天", artist = "周杰伦"), result)
    }

    @Test
    fun splitsArtistAndTitleFromStandardFilenameWhenBothBlank() {
        val result = FilenameQueryParser.parseLyricsSearchFallback(
            title = null,
            artist = " ",
            fileName = "周杰伦 - 晴天.flac"
        )
        assertEquals(LyricsSearchFallbackQuery(title = "晴天", artist = "周杰伦"), result)
    }

    @Test
    fun keepsExistingArtistAndUsesStrippedFilenameAsTitle() {
        val result = FilenameQueryParser.parseLyricsSearchFallback(
            title = "",
            artist = "周杰伦",
            fileName = "晴天 (Live).mp3"
        )
        assertEquals(LyricsSearchFallbackQuery(title = "晴天 (Live)", artist = "周杰伦"), result)
    }

    @Test
    fun fallsBackToRawBaseNameWithoutSeparatorOrExtension() {
        val result = FilenameQueryParser.parseLyricsSearchFallback(
            title = null,
            artist = null,
            fileName = "DemoTrack01"
        )
        assertEquals(LyricsSearchFallbackQuery(title = "DemoTrack01", artist = ""), result)
    }
}
