package com.lonx.lyrico.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lonx.lyrico.data.settings.SettingsRepository
import com.lonx.lyrico.data.song.library.LibraryIndexRepository
import com.lonx.lyrico.data.song.library.SongMetadataFilter
import com.lonx.lyrico.data.song.search.LyricIndexManager
import com.lonx.lyrico.data.song.search.SongSearchRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LocalSearchViewModel(
    private val songSearchRepository: SongSearchRepository,
    private val libraryIndexRepository: LibraryIndexRepository,
    settingsRepository: SettingsRepository,
    lyricIndexManager: LyricIndexManager
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(SongMetadataFilter.ALL)
    private var initialFilterApplied = false

    val searchQuery: StateFlow<String> = query
    val activeFilter: StateFlow<SongMetadataFilter> = filter.asStateFlow()

    // null means the preference has not been read; tabs must not render a guessed disabled state.
    val lyricSearchEnabled: StateFlow<Boolean?> = settingsRepository.lyricIndexEnabled.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        null,
    )

    val uiState: StateFlow<LocalSearchUiState> = combine(
        query.debounce { if (it.isBlank()) 0L else 250L }.distinctUntilChanged(),
        lyricSearchEnabled.filterNotNull(),
        filter
    ) { keyword, enabled, activeFilter -> Triple(keyword, enabled, activeFilter) }
        .flatMapLatest { (keyword, enabled, activeFilter) ->
            if (keyword.isBlank()) {
                flowOf(LocalSearchUiState(query = keyword, lyricSearchEnabled = enabled))
            } else {
                combine(
                    songSearchRepository.searchSongsForLocalSearch(keyword),
                    if (activeFilter.isActive) flowOf(emptyList())
                    else libraryIndexRepository.searchAlbums(keyword),
                    if (activeFilter.isActive) flowOf(emptyList())
                    else libraryIndexRepository.searchArtists(keyword),
                    if (enabled && activeFilter != SongMetadataFilter.NO_LYRICS) {
                        songSearchRepository.searchLyricsForLocalSearch(keyword)
                    } else {
                        flowOf(emptyList())
                    }
                ) { songs, albums, artists, lyricMatches ->
                    val filteredSongs = if (activeFilter.isActive) {
                        songs.filter(activeFilter::matches)
                    } else {
                        songs
                    }
                    val filteredLyrics = if (activeFilter.isActive) {
                        lyricMatches.filter { activeFilter.matchesLyricResultSong(it.song) }
                    } else {
                        lyricMatches
                    }
                    LocalSearchUiState(
                        query = keyword,
                        lyricSearchEnabled = enabled,
                        songs = filteredSongs,
                        albums = albums,
                        artists = artists,
                        lyricMatches = filteredLyrics
                    )
                }
            }
        }
        .combine(lyricIndexManager.state) { results, index -> results.copy(lyricIndex = index) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            LocalSearchUiState()
        )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterChange(value: SongMetadataFilter) {
        filter.value = value
    }

    fun applyInitialFilterIfNeeded(initialFilterName: String?) {
        if (initialFilterApplied) return
        initialFilterApplied = true
        if (!initialFilterName.isNullOrBlank()) {
            filter.value = SongMetadataFilter.fromNameOrAll(initialFilterName)
        }
    }
}
