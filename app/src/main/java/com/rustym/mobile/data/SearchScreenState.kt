package com.rustym.mobile.data

/**
 * Search screen state mirroring Limusic's structure.
 * Holds all search result types and UI state.
 */
data class SearchScreenState(
    /** Search type filter (All, Songs, Videos, Albums, Artists, Playlists, Podcasts) */
    var searchType: SearchType = SearchType.ALL,

    /** Top result card from All search */
    var top: SearchCard? = null,

    /** Songs from the All search top result */
    var topSongs: List<Track> = emptyList(),

    /** Songs search results ( Songs tab ) */
    var searchSongsResult: List<Track> = emptyList(),

    /** Videos search results ( Videos tab ) */
    var searchVideosResult: List<Track> = emptyList(),

    /** Albums search results ( Albums tab ) */
    var searchAlbumsResult: List<SearchCard> = emptyList(),

    /** Artists search results ( Artists tab ) */
    var searchArtistsResult: List<SearchCard> = emptyList(),

    /** Playlists search results ( Playlists tab ) */
    var searchPlaylistsResult: List<SearchCard> = emptyList(),

    /** Podcasts search results ( Podcasts tab ) */
    var searchPodcastsResult: List<SearchCard> = emptyList(),

    /** Live search suggestions (shown while typing) */
    var suggestQueries: List<String> = emptyList(),

    /** YouTube item suggestions (shown below search bar) */
    var suggestYTItems: List<SearchCard> = emptyList(),

    /** Currently loaded categories cache */
    var loadedCategories: MutableSet<String> = mutableSetOf(),
)

/** Search type filter enum, matching Limusic's SearchType. */
enum class SearchType {
    ALL,
    SONGS,
    VIDEOS,
    ALBUMS,
    ARTISTS,
    PLAYLISTS,
    PODCASTS,
}
