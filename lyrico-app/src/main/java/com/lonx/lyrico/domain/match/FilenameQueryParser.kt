package com.lonx.lyrico.domain.match

data class LyricsSearchFallbackQuery(
    val title: String,
    val artist: String
)

/**
 * 为未写入标题元数据的歌曲提供歌词搜索关键词兜底。
 * 当标题为空时，去除文件扩展名；若符合常见的“歌手 - 歌名”格式且歌手同样为空，则自动拆分。
 */
object FilenameQueryParser {
    private val ARTIST_TITLE_SEPARATORS = listOf(" - ", " – ", " — ")

    fun parseLyricsSearchFallback(
        title: String?,
        artist: String?,
        fileName: String?
    ): LyricsSearchFallbackQuery {
        val cleanTitle = title?.trim().orEmpty()
        val cleanArtist = artist?.trim().orEmpty()
        if (cleanTitle.isNotEmpty()) {
            return LyricsSearchFallbackQuery(title = cleanTitle, artist = cleanArtist)
        }

        val baseName = stripExtension(fileName)
        if (baseName.isEmpty()) {
            return LyricsSearchFallbackQuery(title = "", artist = cleanArtist)
        }

        if (cleanArtist.isEmpty()) {
            for (separator in ARTIST_TITLE_SEPARATORS) {
                val index = baseName.indexOf(separator)
                if (index > 0) {
                    val parsedArtist = baseName.substring(0, index).trim()
                    val parsedTitle = baseName.substring(index + separator.length).trim()
                    if (parsedArtist.isNotEmpty() && parsedTitle.isNotEmpty()) {
                        return LyricsSearchFallbackQuery(title = parsedTitle, artist = parsedArtist)
                    }
                }
            }
        }

        return LyricsSearchFallbackQuery(title = baseName, artist = cleanArtist)
    }

    internal fun stripExtension(fileName: String?): String {
        val trimmed = fileName?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val dotIndex = trimmed.lastIndexOf('.')
        return if (dotIndex > 0) trimmed.substring(0, dotIndex).trim() else trimmed
    }
}
