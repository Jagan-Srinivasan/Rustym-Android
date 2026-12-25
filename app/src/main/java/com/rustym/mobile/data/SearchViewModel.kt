package com.rustym.mobile.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * SearchViewModel mirroring Limusic's pattern.
 * Handles parallel search queries, caching, and type filtering.
 */
class SearchViewModel(
    private val searchRepository: SearchRepository = SearchRepositoryImpl(),
) : ViewModel() {

    private val _searchScreenState = MutableStateFlow(SearchScreenState())
    val searchScreenState: StateFlow<SearchScreenState> = _searchScreenState.asStateFlow()

    private val _searchScreenUIState = MutableStateFlow<SearchScreenUIState>(SearchScreenUIState.Empty)
    val searchScreenUIState: StateFlow<SearchScreenUIState> = _searchScreenUIState.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<String>>(emptyList())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private var searchJob: Job? = null
    private var categoryJob: Job? = null
    private var suggestJob: Job? = null

    /** Initiate a search query - mirrors Limusic's search() */
    fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return

        searchJob?.cancel()
        categoryJob?.cancel()
        suggestJob?.cancel()

        _searchScreenUIState.value = SearchScreenUIState.Loading
        _searchScreenState.value = SearchScreenState()
        insertSearchHistory(q)

        searchJob = viewModelScope.launch {
            val all = runCatching { searchRepository.searchAll(q).first() }.getOrDefault(SearchAll())
            val songs = runCatching { searchRepository.searchSongs(q).first() }.getOrDefault(emptyList())
            val videos = runCatching { searchRepository.searchVideos(q).first() }.getOrDefault(emptyList())

            _searchScreenState.value = _searchScreenState.value.copy(
                top = all.top,
                topSongs = all.topSongs.take(3).ifEmpty { songs.take(3) },
                searchSongsResult = songs.ifEmpty { all.songs },
                searchVideosResult = videos.ifEmpty { all.videos },
                searchAlbumsResult = all.albums,
                searchArtistsResult = all.artists,
                searchPlaylistsResult = all.playlists,
            )
            _searchScreenUIState.value = SearchScreenUIState.Success
        }
    }

    /** Filter search results to a specific type - mirrors Limusic's setSearchType */
    fun setSearchType(type: SearchType) {
        _searchScreenState.value = _searchScreenState.value.copy(searchType = type)
        // Category loading is triggered by the UI with the current query.
    }

    /** Load the results for one category tab when it is first shown. */
    fun loadCategory(type: SearchType, query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val key = "$q|${type.name}"
        if (_searchScreenState.value.loadedCategories.contains(key)) return

        categoryJob?.cancel()
        _searchScreenUIState.value = SearchScreenUIState.CategoryLoading
        categoryJob = viewModelScope.launch {
            val cards = when (type) {
                SearchType.ALBUMS -> runCatching { searchRepository.searchAlbums(q).first() }.getOrDefault(emptyList())
                SearchType.ARTISTS -> runCatching { searchRepository.searchArtists(q).first() }.getOrDefault(emptyList())
                SearchType.PLAYLISTS -> runCatching { searchRepository.searchPlaylists(q).first() }.getOrDefault(emptyList())
                SearchType.PODCASTS -> runCatching { searchRepository.searchPodcasts(q).first() }.getOrDefault(emptyList())
                else -> emptyList()
            }
            val state = _searchScreenState.value
            val loaded = state.loadedCategories.toMutableSet().apply { add(key) }
            _searchScreenState.value = when (type) {
                SearchType.ALBUMS -> state.copy(searchAlbumsResult = cards, loadedCategories = loaded)
                SearchType.ARTISTS -> state.copy(searchArtistsResult = cards, loadedCategories = loaded)
                SearchType.PLAYLISTS -> state.copy(searchPlaylistsResult = cards, loadedCategories = loaded)
                SearchType.PODCASTS -> state.copy(searchPodcastsResult = cards, loadedCategories = loaded)
                else -> state
            }
            _searchScreenUIState.value = SearchScreenUIState.Success
        }
    }

    /** Live suggestions while typing, debounced like the old screen. */
    fun suggest(query: String) {
        val q = query.trim()
        suggestJob?.cancel()
        if (q.isEmpty()) {
            _searchScreenState.value = _searchScreenState.value.copy(
                suggestQueries = emptyList(),
                suggestYTItems = emptyList(),
            )
            return
        }
        suggestJob = viewModelScope.launch {
            delay(280)
            val result = runCatching { searchRepository.searchSuggestions(q).first() }.getOrNull()
            if (result != null) {
                _searchScreenState.value = _searchScreenState.value.copy(
                    suggestQueries = result.queries,
                    suggestYTItems = result.items,
                )
            }
        }
    }

    /** Get filtered results based on current searchType - mirrors Limusic's hasResults()/rowTracks() */
    fun getFilteredTracks(): List<Track> {
        val state = _searchScreenState.value
        return when (state.searchType) {
            SearchType.ALL -> state.topSongs + state.searchSongsResult.take(5)
            SearchType.SONGS -> state.searchSongsResult
            SearchType.VIDEOS -> state.searchVideosResult
            else -> emptyList()
        }
    }

    /** Insert query into search history */
    fun insertSearchHistory(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        val current = _searchHistory.value.filterNot { it.equals(q, ignoreCase = true) }
        _searchHistory.value = (listOf(q) + current).take(20)
    }

    /** Get search history */
    fun getSearchHistory(): List<String> = _searchHistory.value

    /** Clear search history */
    fun clearSearchHistory() {
        _searchHistory.value = emptyList()
    }

    /** Refresh the search - called from pull-to-refresh */
    fun refreshSearch(query: String) {
        _searchScreenUIState.value = SearchScreenUIState.Loading
        search(query)
    }

    /** Sealed UI state classes */
    sealed class SearchScreenUIState {
        object Empty : SearchScreenUIState()
        object Loading : SearchScreenUIState()
        object CategoryLoading : SearchScreenUIState()
        object Success : SearchScreenUIState()
        data class Error(val message: String) : SearchScreenUIState()
    }
}
