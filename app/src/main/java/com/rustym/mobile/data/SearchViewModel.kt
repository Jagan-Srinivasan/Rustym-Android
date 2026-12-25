package com.rustym.mobile.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * SearchViewModel mirroring Limusic's search architecture:
 * - Parallel searchAll + searchSongs + searchVideos (3 requests)
 * - Lazy single-page fetch for Albums / Artists / Playlists / Podcasts chips
 * - Preserves selected chip across new searches
 * - Debounced live suggestions
 */
class SearchViewModel(
    private val searchRepository: SearchRepository = SearchRepositoryImpl(),
) : ViewModel() {

    private val _searchScreenState = MutableStateFlow(SearchScreenState())
    val searchScreenState: StateFlow<SearchScreenState> = _searchScreenState.asStateFlow()

    private val _searchScreenUIState = MutableStateFlow<SearchScreenUIState>(SearchScreenUIState.Empty)
    val searchScreenUIState: StateFlow<SearchScreenUIState> = _searchScreenUIState.asStateFlow()

    private val _browseCards = MutableStateFlow<List<SearchCard>>(emptyList())
    val browseCards: StateFlow<List<SearchCard>> = _browseCards.asStateFlow()

    private val cardTypes = setOf(
        SearchType.ALBUMS,
        SearchType.ARTISTS,
        SearchType.PLAYLISTS,
        SearchType.PODCASTS,
    )
    private val loaded = mutableSetOf<SearchType>()

    var activeQuery: String = ""
        private set

    private var searchJob: Job? = null
    private var cardsJob: Job? = null
    private var suggestJob: Job? = null
    private var moodRequested = false

    fun loadMoodCategoriesIfNeeded() {
        if (moodRequested && _browseCards.value.isNotEmpty()) return
        moodRequested = true
        viewModelScope.launch {
            val cats = searchRepository.moodCategories().first().getOrDefault(emptyList())
            if (cats.size >= 6) _browseCards.value = cats
        }
    }

    /**
     * Limusic-style parallel search: unfiltered All (top result, top songs, albums, artists,
     * playlists) + Songs + Videos in parallel. Keeps the active chip selected.
     */
    fun search(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return

        activeQuery = q
        searchJob?.cancel()
        cardsJob?.cancel()
        suggestJob?.cancel()
        loaded.clear()

        _searchScreenUIState.value = SearchScreenUIState.Loading
        _searchScreenState.update {
            it.copy(
                top = null,
                topSongs = emptyList(),
                searchSongsResult = emptyList(),
                searchVideosResult = emptyList(),
                searchAlbumsResult = emptyList(),
                searchArtistsResult = emptyList(),
                searchPlaylistsResult = emptyList(),
                searchPodcastsResult = emptyList(),
                suggestQueries = emptyList(),
                suggestYTItems = emptyList(),
            )
        }

        searchJob = viewModelScope.launch {
            val allDeferred = async { searchRepository.searchAll(q).first() }
            val songsDeferred = async { searchRepository.searchSongs(q).first() }
            val videosDeferred = async { searchRepository.searchVideos(q).first() }

            val allResult = allDeferred.await()
            val songsResult = songsDeferred.await()
            val videosResult = videosDeferred.await()

            if (activeQuery != q) return@launch

            if (allResult.isFailure && songsResult.isFailure && videosResult.isFailure) {
                val err = allResult.exceptionOrNull()
                    ?: songsResult.exceptionOrNull()
                    ?: videosResult.exceptionOrNull()
                _searchScreenUIState.value = SearchScreenUIState.Error(err?.message ?: "network error")
                return@launch
            }

            val a = allResult.getOrNull()
            val s = songsResult.getOrNull().orEmpty()
            val v = videosResult.getOrNull().orEmpty()

            _searchScreenState.update {
                it.copy(
                    top = a?.top,
                    topSongs = a?.topSongs.orEmpty().take(3),
                    searchSongsResult = s.ifEmpty { a?.songs.orEmpty() },
                    searchVideosResult = v.ifEmpty { a?.videos.orEmpty() },
                    searchAlbumsResult = a?.albums.orEmpty(),
                    searchArtistsResult = a?.artists.orEmpty(),
                    searchPlaylistsResult = a?.playlists.orEmpty(),
                    searchPodcastsResult = emptyList(),
                )
            }

            val currentType = _searchScreenState.value.searchType
            if (currentType in cardTypes) {
                loadCards(currentType, q)
            } else {
                _searchScreenUIState.value = SearchScreenUIState.Success
            }
        }
    }

    /** Switch active chip; fetches card-tab results lazily if not yet loaded for [activeQuery]. */
    fun setSearchType(type: SearchType) {
        _searchScreenState.update { it.copy(searchType = type) }
        if (searchJob?.isActive == true) return
        cardsJob?.cancel()
        if (type in cardTypes && type !in loaded && activeQuery.isNotEmpty()) {
            loadCards(type, activeQuery)
        } else if (_searchScreenUIState.value is SearchScreenUIState.Loading) {
            _searchScreenUIState.value = SearchScreenUIState.Success
        }
    }

    private fun loadCards(type: SearchType, query: String) {
        _searchScreenUIState.value = SearchScreenUIState.Loading
        cardsJob = viewModelScope.launch {
            val result = when (type) {
                SearchType.ALBUMS -> searchRepository.searchAlbums(query).first()
                SearchType.ARTISTS -> searchRepository.searchArtists(query).first()
                SearchType.PLAYLISTS -> searchRepository.searchPlaylists(query).first()
                SearchType.PODCASTS -> searchRepository.searchPodcasts(query).first()
                else -> Result.success(emptyList())
            }
            if (activeQuery != query || _searchScreenState.value.searchType != type) return@launch

            result.onSuccess { list ->
                loaded += type
                _searchScreenState.update {
                    when (type) {
                        SearchType.ALBUMS -> it.copy(searchAlbumsResult = list)
                        SearchType.ARTISTS -> it.copy(searchArtistsResult = list)
                        SearchType.PLAYLISTS -> it.copy(searchPlaylistsResult = list)
                        SearchType.PODCASTS -> it.copy(searchPodcastsResult = list)
                        else -> it
                    }
                }
                _searchScreenUIState.value = SearchScreenUIState.Success
            }.onFailure { err ->
                _searchScreenUIState.value = SearchScreenUIState.Error(err.message ?: "network error")
            }
        }
    }

    /** Debounced live suggestions while typing. */
    fun suggest(query: String) {
        val q = query.trim()
        suggestJob?.cancel()
        if (q.isEmpty()) {
            _searchScreenState.update {
                it.copy(suggestQueries = emptyList(), suggestYTItems = emptyList())
            }
            return
        }
        suggestJob = viewModelScope.launch {
            delay(280)
            searchRepository.searchSuggestions(q).first().onSuccess { result ->
                _searchScreenState.update {
                    it.copy(suggestQueries = result.queries, suggestYTItems = result.items)
                }
            }
        }
    }

    /** Clear in-flight search results when returning to browse/empty state. */
    fun clearResults() {
        activeQuery = ""
        searchJob?.cancel()
        cardsJob?.cancel()
        suggestJob?.cancel()
        loaded.clear()
        _searchScreenUIState.value = SearchScreenUIState.Empty
        _searchScreenState.update {
            SearchScreenState(searchType = it.searchType)
        }
    }

    sealed class SearchScreenUIState {
        object Empty : SearchScreenUIState()
        object Loading : SearchScreenUIState()
        object Success : SearchScreenUIState()
        data class Error(val message: String) : SearchScreenUIState()
    }
}
