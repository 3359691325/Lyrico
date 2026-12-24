package com.lonx.lyrico.data.song.library

import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongQueryBuilderTest {

    private fun sampleRow(
        title: String? = "Title",
        artist: String? = "Artist",
        album: String? = "Album",
        hasLyrics: Boolean = true,
        fileName: String = "Artist - Title.flac"
    ): SongMetadataRow {
        val song = SongListRow(
            id = 1L,
            folderId = 10L,
            mediaId = 100L,
            source = "MEDIA_STORE",
            uri = "content://media/audio/100",
            filePath = "/music/$fileName",
            fileName = fileName,
            fileSize = 1024L,
            fileExtension = "FLAC",
            title = title,
            artist = artist,
            albumArtist = null,
            album = album,
            discNumber = null,
            trackerNumber = null,
            genre = null,
            date = null,
            durationMilliseconds = 180_000,
            bitrate = 1000,
            sampleRate = 44_100,
            channels = 2,
            fileLastModified = 1L,
            fileAdded = 1L,
            titleGroupKey = "T",
            artistGroupKey = "A",
            albumGroupKey = "A"
        )
        return SongMetadataRow(
            song = song,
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
            hasLyrics = hasLyrics,
            dbUpdateTime = 1L
        )
    }

    @Test
    fun buildWithoutFilterKeepsDefaultWhereClause() {
        val sql = SongQueryBuilder.build(SongSortInfo(SongSortBy.TITLE, SortOrder.ASC)).sql
        assertTrue(sql.contains("WHERE f.isIgnored = 0"))
        assertFalse(sql.contains("song_lyrics"))
    }

    @Test
    fun buildWithFolderAndMissingBasicMetadataIncludesBothConditions() {
        val sql = SongQueryBuilder.build(
            sortInfo = SongSortInfo(SongSortBy.DATE_MODIFIED, SortOrder.DESC),
            folderId = 42L,
            filter = SongMetadataFilter.MISSING_BASIC_METADATA
        ).sql
        assertTrue(sql.contains("s.folderId = 42"))
        assertTrue(sql.contains("f.isIgnored = 0"))
        assertTrue(sql.contains("NULLIF(TRIM(s.title), '') IS NULL OR NULLIF(TRIM(s.artist), '') IS NULL OR NULLIF(TRIM(s.album), '') IS NULL"))
    }

    @Test
    fun buildWithNoLyricsFilterQueriesSongLyricsTable() {
        val sql = SongQueryBuilder.build(
            sortInfo = SongSortInfo(SongSortBy.TITLE, SortOrder.ASC),
            filter = SongMetadataFilter.NO_LYRICS
        ).sql
        assertTrue(sql.contains("NOT EXISTS (SELECT 1 FROM song_lyrics AS l WHERE l.songId = s.id AND NULLIF(TRIM(l.lyrics), '') IS NOT NULL)"))
        assertTrue(SongMetadataFilter.NO_LYRICS.requiresLyricsTable)
    }

    @Test
    fun filterMatchesHandlesUntaggedPartialAndLyricsCases() {
        val full = sampleRow()
        val untagged = sampleRow(title = null, artist = "  ", album = "", hasLyrics = false)
        val noAlbum = sampleRow(album = null, hasLyrics = true)
        val noLyrics = sampleRow(hasLyrics = false)

        assertTrue(SongMetadataFilter.NO_METADATA.matches(untagged))
        assertFalse(SongMetadataFilter.NO_METADATA.matches(noAlbum))

        assertTrue(SongMetadataFilter.MISSING_BASIC_METADATA.matches(untagged))
        assertTrue(SongMetadataFilter.MISSING_BASIC_METADATA.matches(noAlbum))
        assertFalse(SongMetadataFilter.MISSING_BASIC_METADATA.matches(full))

        assertTrue(SongMetadataFilter.NO_TITLE.matches(untagged))
        assertFalse(SongMetadataFilter.NO_TITLE.matches(noAlbum))

        assertTrue(SongMetadataFilter.NO_ARTIST.matches(untagged))
        assertTrue(SongMetadataFilter.NO_ALBUM.matches(noAlbum))

        assertTrue(SongMetadataFilter.NO_LYRICS.matches(noLyrics))
        assertFalse(SongMetadataFilter.NO_LYRICS.matches(full))
        assertFalse(SongMetadataFilter.NO_LYRICS.matchesLyricResultSong(full.song))
        assertTrue(SongMetadataFilter.NO_ALBUM.matchesLyricResultSong(noAlbum.song))
    }

    @Test
    fun fromNameOrAllFallsBackSafely() {
        assertEquals(SongMetadataFilter.NO_LYRICS, SongMetadataFilter.fromNameOrAll("NO_LYRICS"))
        assertEquals(SongMetadataFilter.ALL, SongMetadataFilter.fromNameOrAll("UNKNOWN"))
        assertEquals(SongMetadataFilter.ALL, SongMetadataFilter.fromNameOrAll(null))
    }
}
