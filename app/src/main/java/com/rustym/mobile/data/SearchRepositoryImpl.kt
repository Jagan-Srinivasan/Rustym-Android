package com.rustym.mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * SearchRepository implementation using Rustym's Ytm InnerTube client.
 * Mirrors Limusic's one-page-per-search strategy on Dispatchers.IO.
 */
internal class SearchRepositoryImpl : SearchRepository {

    private companion object {
        // Same strings Limusic's YouTube.SearchFilter holds (percent-encoded exactly).
        const val ALBUM_FILTER_PARAMS = "EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D"
        const val ARTIST_FILTER_PARAMS = "EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D"
        const val COMMUNITY_PLAYLIST_FILTER_PARAMS = "EgeKAQQoAEABagoQAxAEEAoQCRAF"
        const val PODCAST_FILTER_PARAMS = "EgWKAQJQAWoIEBAQERADEBU%3D"
    }

    override fun searchAll(query: String): Flow<Result<SearchAll>> = flow {
        emit(runCatching { Ytm.searchAll(query) })
    }.flowOn(Dispatchers.IO)

    override fun searchSongs(query: String): Flow<Result<List<Track>>> = flow {
        emit(runCatching { Ytm.searchSongs(query) })
    }.flowOn(Dispatchers.IO)

    override fun searchVideos(query: String): Flow<Result<List<Track>>> = flow {
        emit(runCatching { Ytm.searchVideos(query) })
    }.flowOn(Dispatchers.IO)

    override fun searchAlbums(query: String): Flow<Result<List<SearchCard>>> = flow {
        emit(runCatching { Ytm.searchCards(query, ALBUM_FILTER_PARAMS, "Album") })
    }.flowOn(Dispatchers.IO)

    override fun searchArtists(query: String): Flow<Result<List<SearchCard>>> = flow {
        emit(runCatching { Ytm.searchCards(query, ARTIST_FILTER_PARAMS, "Artist") })
    }.flowOn(Dispatchers.IO)

    override fun searchPlaylists(query: String): Flow<Result<List<SearchCard>>> = flow {
        emit(runCatching { Ytm.searchCards(query, COMMUNITY_PLAYLIST_FILTER_PARAMS, "Playlist") })
    }.flowOn(Dispatchers.IO)

    override fun searchPodcasts(query: String): Flow<Result<List<SearchCard>>> = flow {
        emit(runCatching { Ytm.searchCards(query, PODCAST_FILTER_PARAMS, "Podcast") })
    }.flowOn(Dispatchers.IO)

    override fun searchSuggestions(query: String): Flow<Result<SearchSuggestions>> = flow {
        emit(runCatching { Ytm.searchSuggestionsRich(query) })
    }.flowOn(Dispatchers.IO)

    override fun moodCategories(): Flow<Result<List<SearchCard>>> = flow {
        emit(runCatching { Ytm.moodCategories() })
    }.flowOn(Dispatchers.IO)
}
