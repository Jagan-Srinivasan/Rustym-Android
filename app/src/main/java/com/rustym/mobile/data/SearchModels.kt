package com.rustym.mobile.data

/** A playable or browsable YouTube Music search entity (song, video, album, artist, playlist, mood). */
data class SearchCard(
    val kind: String,
    val id: String,
    val title: String,
    val subtitle: String = "",
    val thumb: String = "",
) {
    val asTrack: Track get() = Track(id, title, subtitle, thumb, 0L)
    val asPlaylist: PlaylistCard get() = PlaylistCard(id, title, subtitle, thumb)
}

/** YouTube Music's unfiltered "All" search response, in the server's own order. */
data class SearchAll(
    val top: SearchCard? = null,
    val topSongs: List<Track> = emptyList(),
    val songs: List<Track> = emptyList(),
    val albums: List<SearchCard> = emptyList(),
    val artists: List<SearchCard> = emptyList(),
    val playlists: List<SearchCard> = emptyList(),
    val videos: List<Track> = emptyList(),
)

/** Live suggestions: text queries plus the entity rows YouTube Music shows above them. */
data class SearchSuggestions(
    val queries: List<String> = emptyList(),
    val items: List<SearchCard> = emptyList(),
)
