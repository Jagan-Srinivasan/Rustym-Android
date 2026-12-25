package com.rustym.mobile.data

/**
 * Search screen state mirroring Limusic's SearchScreenState.
 * Immutable so Compose tracks changes reliably.
 */
data class SearchScreenState(
    val searchType: SearchType = SearchType.ALL,
    val top: SearchCard? = null,
    val topSubtitle: String = "",
    val topSongs: List<Track> = emptyList(),
    val searchSongsResult: List<Track> = emptyList(),
    val searchVideosResult: List<Track> = emptyList(),
    val searchAlbumsResult: List<SearchCard> = emptyList(),
    val searchArtistsResult: List<SearchCard> = emptyList(),
    val searchPlaylistsResult: List<SearchCard> = emptyList(),
    val searchPodcastsResult: List<SearchCard> = emptyList(),
    val suggestQueries: List<String> = emptyList(),
    val suggestYTItems: List<SearchCard> = emptyList(),
) {
    /** Whether the active chip has anything to show (mirrors Limusic's hasResults). */
    fun hasResults(): Boolean =
        when (searchType) {
            SearchType.ALL ->
                top != null ||
                    searchSongsResult.isNotEmpty() ||
                    searchVideosResult.isNotEmpty() ||
                    searchAlbumsResult.isNotEmpty() ||
                    searchArtistsResult.isNotEmpty() ||
                    searchPlaylistsResult.isNotEmpty()
            SearchType.SONGS -> searchSongsResult.isNotEmpty()
            SearchType.VIDEOS -> searchVideosResult.isNotEmpty()
            SearchType.ALBUMS -> searchAlbumsResult.isNotEmpty()
            SearchType.ARTISTS -> searchArtistsResult.isNotEmpty()
            SearchType.PLAYLISTS -> searchPlaylistsResult.isNotEmpty()
            SearchType.PODCASTS -> searchPodcastsResult.isNotEmpty()
        }

    /** The playable rows on screen for selection mode (mirrors Limusic's rowTracks). */
    fun rowTracks(): List<Track> =
        when (searchType) {
            SearchType.ALL -> topSongs + searchSongsResult.take(ALL_SONGS)
            SearchType.SONGS -> searchSongsResult
            SearchType.VIDEOS -> searchVideosResult
            else -> emptyList()
        }

    companion object {
        const val ALL_SONGS = 5
    }
}

/** Search type filter enum, matching Limusic's SearchType. */
enum class SearchType(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    VIDEOS("Videos"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    PODCASTS("Podcasts");

    /** Grid column count matching Limusic's SearchType.gridColumns(wide). */
    fun gridColumns(wide: Boolean): Int =
        when (this) {
            ALBUMS, PLAYLISTS, PODCASTS -> if (wide) 4 else 2
            ARTISTS -> if (wide) 5 else 3
            else -> 1
        }
}
