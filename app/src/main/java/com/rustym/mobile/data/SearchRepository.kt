package com.rustym.mobile.data

import com.rustym.mobile.data.Models.SearchCard
import com.rustym.mobile.data.Models.SearchAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository for YouTube Music search operations.
 * Mirrors Limusic's SearchRepository pattern with parallel search types.
 */
interface SearchRepository {
    /** Search all types: top result + songs + videos + albums + artists + playlists */
    fun searchAll(query: String): Flow<SearchAll>

    /** Search songs only (YouTube Music Songs tab filter) */
    fun searchSongs(query: String): Flow<List<Track>>

    /** Search videos only (YouTube Music Videos tab filter) */
    fun searchVideos(query: String): Flow<List<Track>>

    /** Search albums */
    fun searchAlbums(query: String): Flow<List<SearchCard>>

    /** Search artists */
    fun searchArtists(query: String): Flow<List<SearchCard>>

    /** Search playlists */
    fun searchPlaylists(query: String): Flow<List<SearchCard>>

    /** Search podcasts */
    fun searchPodcasts(query: String): Flow<List<SearchCard>>

    /** Get live search suggestions (queries + recommended items) */
    fun searchSuggestions(query: String): Flow<SearchSuggestions>

    /** Get mood/genre categories */
    fun moodCategories(): Flow<List<SearchCard>>

    /** Insert search history */
    fun insertSearchHistory(query: String)

    /** Get search history */
    fun getSearchHistory(): Flow<List<String>>

    /** Clear search history */
    fun clearSearchHistory()
}

/** Search suggestions from YouTube Music. */
data class SearchSuggestions(
    val queries: List<String> = emptyList(),
    val items: List<SearchCard> = emptyList()
)