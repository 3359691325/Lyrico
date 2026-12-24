package com.lonx.lyrico.data.song.search

import androidx.annotation.StringRes
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongMetadataRow
import com.lonx.lyrico.data.metadata.MetadataFieldTarget

/** Text-searchable built-in metadata and filename fields shown as dedicated local-search tabs. */
enum class LocalSearchField(
    val target: MetadataFieldTarget?,
    @get:StringRes val labelRes: Int,
    private val value: (SongMetadataRow) -> String?
) {
    TITLE(MetadataFieldTarget.TITLE, MetadataFieldTarget.TITLE.labelRes, { it.song.title }),
    FILENAME(null, R.string.search_type_filename, { it.song.fileName }),
    ARTIST(MetadataFieldTarget.ARTIST, MetadataFieldTarget.ARTIST.labelRes, { it.song.artist }),
    ALBUM(MetadataFieldTarget.ALBUM, MetadataFieldTarget.ALBUM.labelRes, { it.song.album }),
    ALBUM_ARTIST(MetadataFieldTarget.ALBUM_ARTIST, MetadataFieldTarget.ALBUM_ARTIST.labelRes, { it.song.albumArtist }),
    DATE(MetadataFieldTarget.DATE, MetadataFieldTarget.DATE.labelRes, { it.song.date }),
    LANGUAGE(MetadataFieldTarget.LANGUAGE, MetadataFieldTarget.LANGUAGE.labelRes, SongMetadataRow::language),
    GENRE(MetadataFieldTarget.GENRE, MetadataFieldTarget.GENRE.labelRes, { it.song.genre }),
    LYRICIST(MetadataFieldTarget.LYRICIST, MetadataFieldTarget.LYRICIST.labelRes, SongMetadataRow::lyricist),
    COMPOSER(MetadataFieldTarget.COMPOSER, MetadataFieldTarget.COMPOSER.labelRes, SongMetadataRow::composer),
    COPYRIGHT(MetadataFieldTarget.COPYRIGHT, MetadataFieldTarget.COPYRIGHT.labelRes, SongMetadataRow::copyright),
    COMMENT(MetadataFieldTarget.COMMENT, MetadataFieldTarget.COMMENT.labelRes, SongMetadataRow::comment);

    fun valueOf(song: SongMetadataRow): String? = value(song)?.takeIf { it.isNotBlank() }

    fun matches(song: SongMetadataRow, query: String): Boolean {
        if (query.isBlank()) return false
        return valueOf(song)?.contains(query, ignoreCase = true) == true
    }
}
