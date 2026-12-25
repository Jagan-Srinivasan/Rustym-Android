package com.rustym.mobile.data

import com.rustym.mobile.data.Models.SearchAll
import com.rustym.mobile.data.SearchCard
import com.rustym.mobile.data.SearchSuggestions
import com.rustym.mobile.data.SearchScreenState
import com.rustym.mobile.data.SearchType
import com.rustym.mobile.data.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * SearchViewModel mirroring Limusic's pattern.
 * Handles parallel search queries, caching, and type filtering.
 * All functions block: call from ViewModel scope.
 */
class SearchViewModel(
    private val searchRepository: SearchRepository,
) {
    // Core state - kept in ViewModel so switching tabs never reloads the search page.
    @Volatile private var _searchScreenState = SearchScreenState()
    val searchScreenState: MutableStateFlow<SearchScreenState> = _searchScreenState

    // UI state for loading/error states
    @Volatile private var _searchScreenUIState = sealedclass SearchScreenUIState.Empty
    val searchScreenUIState: MutableStateFlow<SearchScreenUIState> = _searchScreenUIState

    // Search history (simple in-memory + prefs could be added later)
    private val searchHistory = ConcurrentHashMap<String, Boolean>()
    private var historySize = 0

    init {
        // Reset state on new ViewModel creation (app restart)
        _searchScreenState.value = SearchScreenState()
        _searchScreenUIState = sealedclass SearchScreenUIState.Empty
    }

    /** Initiate a search query - mirrors Limusic's search() */
    fun search(query: String) {
        if (query.isBlank()) return

        // Cancel any in-flight search
        // (ViewModel scope handles this on reset)

        // Update UI to loading
        _searchScreenUIState = sealedclass SearchScreenUIState.Loading

        // Launch parallel searches in IO dispatcher
        launch(Dispatchers.IO) {
            // 1. Search All (top result + all sections)
            val allResult = runCatching {
                searchRepository.searchAll(query).firstOrNull()?.data
            }.getOrDefault(SearchAll())

            // 2. Search Songs
            val songsResult = runCatching {
                searchRepository.searchSongs(query).firstOrNull()?.data ?: emptyList()
            }.getOrEmpty()

            // 3. Search Videos
            val videosResult = runCatching {
                searchRepository.searchVideos(query).firstOrNull()?.data ?: emptyList()
            }.getOrEmpty()

            // 4. Search Albums
            val albumsResult = runCatching {
                searchRepository.searchAlbums(query).firstOrNull()?.data ?: emptyList()
            }.getOrEmpty()

            // 5. Search Artists
            val artistsResult = runCatching {
                searchRepository.searchArtists(query).firstOrNull()?.data ?: emptyList()
            }.getOrEmpty()

            // 6. Search Playlists
            val playlistsResult = runCatching {
                searchRepository.searchPlaylists(query).firstOrNull()?.data ?: emptyList()
            }.getOrEmpty()

            // 7. Search Podcasts
            val podcastsResult = runCatching {
                searchRepository.searchPodcasts(query).firstOrNull()?.data ?: emptyList()
            }.getOrEmpty()

            // 8. Search suggestions
            val suggestionsResult = runCatching {
                searchRepository.searchSuggestions(query).firstOrNull()?.data ?: SearchSuggestions()
            }.getOrDefault(SearchSuggestions())

            // 9. Mood categories
            val moodResult = runCatching {
                searchRepository.moodCategories().firstOrNull() ?: emptyList()
            }.getOrEmpty()

            // Update UI state on Main dispatcher
            withContext(Dispatchers.Main) {
                _searchScreenState = _searchScreenState.copy(
                    // All search types
                    top = allResult?.takeIf { it.tracks.isNotEmpty() },
                    topSongs = allResult?.topSongs?.take(3) ?: emptyList(),
                    searchSongsResult = songsResult,
                    searchVideosResult = videosResult,
                    searchAlbumsResult = albumsResult,
                    searchArtistsResult = artistsResult,
                    searchPlaylistsResult = playlistsResult,
                    searchPodcastsResult = podcastsResult,
                    suggestQueries = suggestionsResult.queries,
                    suggestYTItems = suggestionsResult.items,

                    // Track loaded types for caching
                    loadedCategories = mutableSetOf()
                )

                _searchScreenUIState = sealedclass SearchScreenUIState.Success
            }
        }
    }

    /** Filter search results to a specific type - mirrors Limusic's setSearchType */
    fun setSearchType(type: SearchType) {
        _searchScreenState = _searchScreenState.copy(searchType = type)
    }

    /** Get filtered results based on current searchType - mirrors Limusic's hasResults()/rowTracks() */
    fun getFilteredTracks(): List<Track> = when (_searchScreenState.value.searchType) {
        SearchType.ALL -> {
            val allSongs = _searchScreenState.value.topSongs +
                _searchScreenState.value.searchSongsResult.take(5)
            allSongs.map { it }
        }
        SearchType.SONGS -> _searchScreenState.value.searchSongsResult
        SearchType.VIDEOS -> _searchScreenState.value.searchVideosResult
        SearchType.ALBUMS -> emptyList() // Display as SearchCard tiles
        SearchType.ARTISTS -> emptyList() // Display as SearchCard tiles
        SearchType.PLAYLISTS -> emptyList()
        SearchType.PODCASTS -> emptyList()
        else -> emptyList()
    }

    /** Insert query into search history */
    fun insertSearchHistory(query: String) {
        searchHistory.put(query, System.currentTimeMillis())
        if (searchHistory.size > 20) {
            // Remove oldest
            val oldest = searchHistory.entries.minBy { it.value }?.key
            searchHistory.remove(oldest)
        }
    }

    /** Get search history */
    fun getSearchHistory(): List<String> = searchHistory.keys.toList()

    /** Clear search history */
    fun clearSearchHistory() {
        searchHistory.clear()
    }

    /** Refresh the search - called from pull-to-refresh */
    fun refreshSearch(query: String) {
        _searchScreenUIState = sealedclass SearchScreenUIState.Loading
        search(query)
    }

    /** Sealed UI state classes */
    sealed class SearchScreenUIState {
        object Empty : SearchScreenUIState()
        object Loading : SearchScreenUIState()
        object Success : SearchScreenUIState()
        object Error : SearchScreenUIState()
    }
}