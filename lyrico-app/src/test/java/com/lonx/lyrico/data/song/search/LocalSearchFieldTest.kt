package com.lonx.lyrico.data.song.search

import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.ui.screens.search.LocalSearchTab
import com.lonx.lyrico.ui.screens.search.LocalSearchUiState
import com.lonx.lyrico.ui.screens.search.visibleSongsForTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSearchFieldTest {

    private fun songRow(
        uri: String,
        fileName: String,
        title: String? = null,
        artist: String? = null
    ): SongMetadataRow {
        val listRow = SongListRow(
            id = 1L,
            folderId = 1L,
            mediaId = 1L,
            source = "MEDIA_STORE",
            uri = uri,
            filePath = "/music/$fileName",
            fileName = fileName,
            fileSize = 100L,
            fileExtension = "FLAC",
            title = title,
            artist = artist,
            albumArtist = null,
            album = null,
            discNumber = null,
            trackerNumber = null,
            genre = null,
            date = null,
            durationMilliseconds = 1000,
            bitrate = 320,
            sampleRate = 44_100,
            channels = 2,
            fileLastModified = 0L,
            fileAdded = 0L,
            titleGroupKey = "#",
            artistGroupKey = "#",
            albumGroupKey = "#"
        )
        return SongMetadataRow(
            song = listRow,
            composer = null,
            lyricist = null,
            comment = null,
            language = null,
            copyright = null,
            rating = null,
            replayGainTrackGain = null,
            replayGainTrackPeak = null,
            replayGainAlbumGain = null,
            replayGainAlbumPeak = null,
            replayGainReferenceLoudness = null,
            hasLyrics = false,
            dbUpdateTime = 0L
        )
    }

    @Test
    fun filenameFieldMatchesUntaggedSongCaseInsensitively() {
        val untagged = songRow(uri = "content://1", fileName = "JayChou - SunnyDay.flac")

        assertTrue(LocalSearchField.FILENAME.matches(untagged, "sunnyday"))
        assertTrue(LocalSearchField.FILENAME.matches(untagged, "JayChou"))
        assertFalse(LocalSearchField.TITLE.matches(untagged, "sunnyday"))
        assertFalse(LocalSearchField.FILENAME.matches(untagged, "   "))
    }

    @Test
    fun localSearchAllAndFileNameTabsExposeUntaggedMatches() {
        val untagged = songRow(uri = "content://untagged", fileName = "周杰伦 - 晴天.flac")
        val tagged = songRow(uri = "content://tagged", fileName = "track01.flac", title = "晴天")
        val uiState = LocalSearchUiState(
            query = "晴天",
            songs = listOf(untagged, tagged)
        )

        val allUris = visibleSongsForTab(LocalSearchTab.All, uiState, "晴天").map { it.uri }
        val fileNameUris = visibleSongsForTab(LocalSearchTab.FileName, uiState, "晴天").map { it.uri }
        val titleUris = visibleSongsForTab(LocalSearchTab.Title, uiState, "晴天").map { it.uri }

        assertEquals(listOf("content://tagged", "content://untagged"), allUris)
        assertEquals(listOf("content://untagged"), fileNameUris)
        assertEquals(listOf("content://tagged"), titleUris)
    }
}
