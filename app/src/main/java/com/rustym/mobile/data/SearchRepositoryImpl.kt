package com.rustym.mobile.data

import com.rustym.mobile.data.Models.SearchAll
import com.rustym.mobile.data.Models.SearchSuggestions
import com.rustym.mobile.data.Yt
import com.rustym.mobile.data.Ytm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject

/**
 * SearchRepository implementation using Rustym's existing Yt/Ytm data layer.
 * Mirrors Limusic's search pattern with parallel all/songs/videos queries.
 */
internal class SearchRepositoryImpl(
    private val yt: Yt,
    private val ytm: Ytm,
) : SearchRepository {

    // Filter strings that are private in Ytm but needed for search operations
    private const val ALBUM_FILTER_PARAMS = "EgWKAQIYAWoKEAkQChAFEAMQBA=="
    private const val ARTIST_FILTER_PARAMS = "EgWKAQIgAWoKEAkQChAFEAMQBA=="
    private const val COMMUNITY_PLAYLIST_FILTER_PARAMS = "EgeKAQQoAEABagoQAxAEEAoQCRAF"
    private const val PODCAST_FILTER_PARAMS = "EgWKAQJQAWoIEBAQERADEBU%3D%3D"

    override fun searchAll(query: String): Flow<SearchAll> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchAll(query).firstOrNull() ?: SearchAll()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Search failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchSongs(query: String): Flow<List<Track>> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchSongs(query).firstOrNull() ?: emptyList()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Song search failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchVideos(query: String): Flow<List<Track>> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchVideos(query).firstOrNull() ?: emptyList()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Video search failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchAlbums(query: String): Flow<List<SearchCard>> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchCards(query, ALBUM_FILTER_PARAMS, "Album").firstOrNull() ?: emptyList()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Album search failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchArtists(query: String): Flow<List<SearchCard>> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchCards(query, ARTIST_FILTER_PARAMS, "Artist").firstOrNull() ?: emptyList()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Artist search failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchPlaylists(query: String): Flow<List<SearchCard>> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchCards(query, COMMUNITY_PLAYLIST_FILTER_PARAMS, "Playlist").firstOrNull() ?: emptyList()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Playlist search failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchPodcasts(query: String): Flow<List<SearchCard>> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchCards(query, PODCAST_FILTER_PARAMS, "Podcast").firstOrNull() ?: emptyList()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Podcast search failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun searchSuggestions(query: String): Flow<SearchSuggestions> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.searchSuggestionsRich(query).firstOrNull() ?: SearchSuggestions()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Suggestions failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun moodCategories(): Flow<List<SearchCard>> = flow {
        emit(Resource.Loading)
        try {
            val result = ytm.moodCategories().firstOrNull() ?: emptyList()
            emit(Resource.Success(result))
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "Mood categories failed"))
        }
    }.flowOn(Dispatchers.IO)

    override fun insertSearchHistory(query: String) {
        // Rustym doesn't have built-in search history; could be added via Preferences
    }

    override fun getSearchHistory(): Flow<List<String>> = flow {
        emit(emptyList())
    }.flowOn(Dispatchers.Main)

    override fun clearSearchHistory() {
        // No-op for now
    }

    /** Resource state wrapper for search operations. */
    private sealed class Resource<T : Any> {
        object Loading : Resource<Nothing>()
        data class Success<T>(val data: T) : Resource<T>()
        data class Error(val message: String) : Resource<Nothing>()
    }
}