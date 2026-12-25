package com.rustym.mobile.data

import kotlinx.coroutines.flow.Flow

/**
 * Repository for YouTube Music search operations.
 * Mirrors Limusic's SearchRepository pattern with single-page filtered & unfiltered searches.
 */
interface SearchRepository {
    /** Search all types: top result + top songs + albums + artists + playlists (+ fallback rows) */
    fun searchAll(query: String): Flow<Result<SearchAll>>

    /** Search songs only (YouTube Music Songs tab filter) */
    fun searchSongs(query: String): Flow<Result<List<Track>>>

    /** Search videos only (YouTube Music Videos tab filter) */
    fun searchVideos(query: String): Flow<Result<List<Track>>>

    /** Search albums */
    fun searchAlbums(query: String): Flow<Result<List<SearchCard>>>

    /** Search artists */
    fun searchArtists(query: String): Flow<Result<List<SearchCard>>>

    /** Search playlists */
    fun searchPlaylists(query: String): Flow<Result<List<SearchCard>>>

    /** Search podcasts */
    fun searchPodcasts(query: String): Flow<Result<List<SearchCard>>>

    /** Get live search suggestions (queries + recommended items) */
    fun searchSuggestions(query: String): Flow<Result<SearchSuggestions>>

    /** Get mood/genre categories */
    fun moodCategories(): Flow<Result<List<SearchCard>>>
}
