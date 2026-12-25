package com.rustym.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * SearchRepository implementation using Rustym's existing Yt/Ytm data layer.
 * Mirrors Limusic's search pattern with parallel all/songs/videos queries.
 */
internal class SearchRepositoryImpl : SearchRepository {

    private companion object {
        const val ALBUM_FILTER_PARAMS = "EgWKAQIYAWoKEAkQChAFEAMQBA=="
        const val ARTIST_FILTER_PARAMS = "EgWKAQIgAWoKEAkQChAFEAMQBA=="
        const val COMMUNITY_PLAYLIST_FILTER_PARAMS = "EgeKAQQoAEABagoQAxAEEAoQCRAF"
        const val PODCAST_FILTER_PARAMS = "EgWKAQJQAWoIEBAQERADEBU%3D%3D"
    }

    override fun searchAll(query: String): Flow<SearchAll> = flow {
        emit(runCatching { Ytm.searchAll(query) }.getOrDefault(SearchAll()))
    }.flowOn(Dispatchers.IO)

    override fun searchSongs(query: String): Flow<List<Track>> = flow {
        emit(runCatching { Ytm.searchSongs(query) }.getOrDefault(emptyList<Track>()))
    }.flowOn(Dispatchers.IO)

    override fun searchVideos(query: String): Flow<List<Track>> = flow {
        emit(runCatching { Ytm.searchVideos(query) }.getOrDefault(emptyList<Track>()))
    }.flowOn(Dispatchers.IO)

    override fun searchAlbums(query: String): Flow<List<SearchCard>> = flow {
        emit(runCatching { Ytm.searchCards(query, ALBUM_FILTER_PARAMS, "Album") }.getOrDefault(emptyList<SearchCard>()))
    }.flowOn(Dispatchers.IO)

    override fun searchArtists(query: String): Flow<List<SearchCard>> = flow {
        emit(runCatching { Ytm.searchCards(query, ARTIST_FILTER_PARAMS, "Artist") }.getOrDefault(emptyList<SearchCard>()))
    }.flowOn(Dispatchers.IO)

    override fun searchPlaylists(query: String): Flow<List<SearchCard>> = flow {
        emit(runCatching { Ytm.searchCards(query, COMMUNITY_PLAYLIST_FILTER_PARAMS, "Playlist") }.getOrDefault(emptyList<SearchCard>()))
    }.flowOn(Dispatchers.IO)

    override fun searchPodcasts(query: String): Flow<List<SearchCard>> = flow {
        emit(runCatching { Ytm.searchCards(query, PODCAST_FILTER_PARAMS, "Podcast") }.getOrDefault(emptyList<SearchCard>()))
    }.flowOn(Dispatchers.IO)

    override fun searchSuggestions(query: String): Flow<SearchSuggestions> = flow {
        emit(runCatching { Ytm.searchSuggestionsRich(query) }.getOrDefault(SearchSuggestions()))
    }.flowOn(Dispatchers.IO)

    override fun moodCategories(): Flow<List<SearchCard>> = flow {
        emit(runCatching { Ytm.moodCategories() }.getOrDefault(emptyList<SearchCard>()))
    }.flowOn(Dispatchers.IO)

    override fun insertSearchHistory(query: String) {
        // Rustym keeps search history in SharedPreferences in the UI layer.
    }

    override fun getSearchHistory(): Flow<List<String>> = flow {
        emit(emptyList<String>())
    }.flowOn(Dispatchers.Main)

    override fun clearSearchHistory() {
        // No-op; UI layer clears SharedPreferences.
    }
}
