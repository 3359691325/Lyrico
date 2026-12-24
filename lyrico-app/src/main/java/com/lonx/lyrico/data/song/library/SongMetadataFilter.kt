package com.lonx.lyrico.data.song.library

import androidx.annotation.StringRes
import com.lonx.lyrico.R
import com.lonx.lyrico.data.db.dao.SongListRow
import com.lonx.lyrico.data.db.dao.SongMetadataRow

/** 曲库与本地搜索共用的缺失元数据 / 无歌词快捷筛选条件。 */
enum class SongMetadataFilter(@get:StringRes val labelRes: Int) {
    ALL(R.string.song_filter_all),
    MISSING_BASIC_METADATA(R.string.song_filter_missing_basic_metadata),
    NO_METADATA(R.string.song_filter_no_metadata),
    NO_TITLE(R.string.song_filter_no_title),
    NO_ARTIST(R.string.song_filter_no_artist),
    NO_ALBUM(R.string.song_filter_no_album),
    NO_LYRICS(R.string.song_filter_no_lyrics);

    val isActive: Boolean
        get() = this != ALL

    val requiresLyricsTable: Boolean
        get() = this == NO_LYRICS

    fun toSqlCondition(alias: String = "s"): String? = when (this) {
        ALL -> null
        MISSING_BASIC_METADATA ->
            "(NULLIF(TRIM($alias.title), '') IS NULL OR NULLIF(TRIM($alias.artist), '') IS NULL OR NULLIF(TRIM($alias.album), '') IS NULL)"
        NO_METADATA ->
            "(NULLIF(TRIM($alias.title), '') IS NULL AND NULLIF(TRIM($alias.artist), '') IS NULL AND NULLIF(TRIM($alias.album), '') IS NULL)"
        NO_TITLE -> "NULLIF(TRIM($alias.title), '') IS NULL"
        NO_ARTIST -> "NULLIF(TRIM($alias.artist), '') IS NULL"
        NO_ALBUM -> "NULLIF(TRIM($alias.album), '') IS NULL"
        NO_LYRICS ->
            "NOT EXISTS (SELECT 1 FROM song_lyrics AS l WHERE l.songId = $alias.id AND NULLIF(TRIM(l.lyrics), '') IS NOT NULL)"
    }

    fun matches(row: SongMetadataRow): Boolean = when (this) {
        ALL -> true
        MISSING_BASIC_METADATA ->
            row.song.title.isNullOrBlank() || row.song.artist.isNullOrBlank() || row.song.album.isNullOrBlank()
        NO_METADATA ->
            row.song.title.isNullOrBlank() && row.song.artist.isNullOrBlank() && row.song.album.isNullOrBlank()
        NO_TITLE -> row.song.title.isNullOrBlank()
        NO_ARTIST -> row.song.artist.isNullOrBlank()
        NO_ALBUM -> row.song.album.isNullOrBlank()
        NO_LYRICS -> !row.hasLyrics
    }

    fun matchesLyricResultSong(song: SongListRow): Boolean = when (this) {
        ALL -> true
        MISSING_BASIC_METADATA ->
            song.title.isNullOrBlank() || song.artist.isNullOrBlank() || song.album.isNullOrBlank()
        NO_METADATA ->
            song.title.isNullOrBlank() && song.artist.isNullOrBlank() && song.album.isNullOrBlank()
        NO_TITLE -> song.title.isNullOrBlank()
        NO_ARTIST -> song.artist.isNullOrBlank()
        NO_ALBUM -> song.album.isNullOrBlank()
        NO_LYRICS -> false
    }

    companion object {
        fun fromNameOrAll(name: String?): SongMetadataFilter =
            entries.firstOrNull { it.name == name } ?: ALL
    }
}
