package com.rustym.mobile.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Mirrors Limusic's SearchViewModel:
 * - search() runs the unfiltered All search plus Songs and Videos in parallel (three requests),
 *   one page each, in Limusic's order (no local sorting, filtering, dedupe or fallback lists)
 * - Albums / Artists / Playlists / Podcasts chips fetch their own page lazily on open
 * - suggestions update from each keystroke (no debounce)
 * - the selected chip stays put across new searches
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

    /** Limusic search(query): All + Songs + Videos in parallel; other chips load lazily. */
    fun search(query: String) {
        if (query.isEmpty()) return
        activeQuery = query
        searchJob?.cancel()
        cardsJob?.cancel()
        suggestJob?.cancel()
        loaded.clear()
        _searchScreenUIState.value = SearchScreenUIState.Loading
        searchJob =
            viewModelScope.launch {
                val allDeferred = async { searchRepository.searchAll(query).first() }
                val songsDeferred = async { searchRepository.searchSongs(query).first() }
                val videosDeferred = async { searchRepository.searchVideos(query).first() }
                val allResult = allDeferred.await()
                val songsResult = songsDeferred.await()
                val videosResult = videosDeferred.await()
                val a = allResult.getOrNull()
                val s = songsResult.getOrNull()
                val v = videosResult.getOrNull()
                if (a == null && s == null && v == null) {
                    val msg =
                        allResult.exceptionOrNull()?.message
                            ?: songsResult.exceptionOrNull()?.message
                            ?: videosResult.exceptionOrNull()?.message
                            ?: "network error"
                    _searchScreenUIState.value = SearchScreenUIState.Error(msg)
                    return@launch
                }
                _searchScreenState.update {
                    it.copy(
                        top = a?.top,
                        topSubtitle = a?.topSubtitle.orEmpty(),
                        topSongs = a?.topSongs.orEmpty(),
                        searchSongsResult = s.orEmpty(),
                        searchVideosResult = v.orEmpty(),
                        searchAlbumsResult = a?.albums.orEmpty(),
                        searchArtistsResult = a?.artists.orEmpty(),
                        searchPlaylistsResult = a?.playlists.orEmpty(),
                        searchPodcastsResult = emptyList(),
                    )
                }
                val type = _searchScreenState.value.searchType
                if (type in cardTypes) loadCards(type, query) else _searchScreenUIState.value = SearchScreenUIState.Success
            }
    }

    /** Limusic setSearchType: the search in flight opens whichever chip is current when it lands. */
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
        cardsJob =
            viewModelScope.launch {
                val result =
                    when (type) {
                        SearchType.ALBUMS -> searchRepository.searchAlbums(query).first()
                        SearchType.ARTISTS -> searchRepository.searchArtists(query).first()
                        SearchType.PLAYLISTS -> searchRepository.searchPlaylists(query).first()
                        SearchType.PODCASTS -> searchRepository.searchPodcasts(query).first()
                        else -> Result.success(emptyList())
                    }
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

    /** Live suggestions, with a short delay so fast typing does not send a request per keystroke. */
    fun suggest(query: String) {
        suggestJob?.cancel()
        if (query.isEmpty()) {
            _searchScreenState.update {
                it.copy(suggestQueries = emptyList(), suggestYTItems = emptyList())
            }
            return
        }
        suggestJob =
            viewModelScope.launch {
                delay(250)
                searchRepository.searchSuggestions(query).first().onSuccess { result ->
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
