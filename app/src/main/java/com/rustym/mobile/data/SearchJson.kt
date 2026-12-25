package com.rustym.mobile.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Exact JSON port of Limusic's search response parsers (kotlinYtmusicScraper: YouTube.search,
 * YouTube.searchAll, SearchPage, SearchSummaryPage, SearchSuggestionPage, YouTube.searchSuggestions).
 * Field checks, fallbacks, index choices and order follow Limusic's kotlinx.serialization models
 * line by line, so the same query returns the same items in the same order.
 */
internal sealed interface LmItem

internal data class LmArtist(val name: String, val id: String?)
internal data class LmAlbum(val name: String, val id: String)

internal data class LmSongItem(
    val id: String,
    val title: String,
    val artists: List<LmArtist>,
    val album: LmAlbum?,
    val durationSec: Long?,
    val thumbnail: String,
    val explicit: Boolean,
    val musicVideoType: String?,
) : LmItem

internal data class LmArtistItem(
    val id: String,
    val title: String,
    val thumbnail: String,
    val shufflePlaylistId: String?,
    val radioPlaylistId: String?,
) : LmItem

internal data class LmAlbumItem(
    val browseId: String,
    val playlistId: String,
    val title: String,
    val artists: List<LmArtist>,
    val year: Int?,
    val thumbnail: String,
    val explicit: Boolean,
) : LmItem

internal data class LmPlaylistItem(
    val id: String,
    val title: String,
    val author: LmArtist,
    val songCountText: String,
    val thumbnail: String,
) : LmItem

internal data class LmPodcastItem(
    val id: String,
    val title: String,
    val author: LmArtist,
    val thumbnail: String,
)

internal data class LmTopPage(
    val top: LmItem?,
    val topSubtitle: String?,
    val topSongs: List<LmSongItem>,
    val items: List<LmItem>,
)

internal object SearchJson {
    private const val MUSIC_PAGE_TYPE_ALBUM = "MUSIC_PAGE_TYPE_ALBUM"
    private const val MUSIC_PAGE_TYPE_AUDIOBOOK = "MUSIC_PAGE_TYPE_AUDIOBOOK"
    private const val MUSIC_PAGE_TYPE_PLAYLIST = "MUSIC_PAGE_TYPE_PLAYLIST"
    private const val MUSIC_PAGE_TYPE_ARTIST = "MUSIC_PAGE_TYPE_ARTIST"

    // ------------------------------------------------------------ JSON helpers

    private fun str(o: JSONObject?, key: String): String? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        return o.opt(key) as? String
    }

    private fun obj(o: JSONObject?, key: String): JSONObject? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        return o.opt(key) as? JSONObject
    }

    private fun arr(o: JSONObject?, key: String): JSONArray? {
        if (o == null || !o.has(key) || o.isNull(key)) return null
        return o.opt(key) as? JSONArray
    }

    private fun objs(a: JSONArray?): List<JSONObject> =
        if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }

    /** Limusic utils/Utils.kt: parseTime (":" parts, else "." parts). */
    private fun parseTime(t: String?): Long? {
        if (t == null) return null
        return try {
            val parts = (if (t.contains(":")) t.split(":") else t.split(".")).map { it.trim().toInt() }
            when (parts.size) {
                2 -> (parts[0] * 60 + parts[1]).toLong()
                3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]).toLong()
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    // ------------------------------------------------------------ runs

    /** Runs object: { "runs": [ {"text": ..., "navigationEndpoint": ...} ] }. */
    private fun runsIn(node: JSONObject?): List<JSONObject>? {
        val a = arr(node, "runs") ?: return null
        return objs(a)
    }

    private fun runText(run: JSONObject): String = str(run, "text") ?: ""

    /** models/Runs.kt: splitBySeparator on text == " • ". */
    private fun splitBySeparator(runs: List<JSONObject>): List<List<JSONObject>> {
        val res = ArrayList<List<JSONObject>>()
        var tmp = ArrayList<JSONObject>()
        for (run in runs) {
            if (runText(run) == " • ") {
                res.add(tmp)
                tmp = ArrayList()
            } else {
                tmp.add(run)
            }
        }
        res.add(tmp)
        return res
    }

    /** models/Runs.kt: oddElements (indices 0, 2, 4 ...). */
    private fun odd(runs: List<JSONObject>): List<JSONObject> = runs.filterIndexed { i, _ -> i % 2 == 0 }

    private fun browseIdOf(run: JSONObject): String? =
        str(obj(obj(run, "navigationEndpoint"), "browseEndpoint"), "browseId")

    // ------------------------------------------------------------ rows

    /** flexColumns[i].musicResponsiveListItemFlexColumnRenderer.text.runs, null when absent. */
    private fun flexRuns(row: JSONObject, i: Int): List<JSONObject>? {
        val col = arr(row, "flexColumns")?.optJSONObject(i) ?: return null
        val renderer = obj(col, "musicResponsiveListItemFlexColumnRenderer") ?: return null
        val text = obj(renderer, "text") ?: return null
        return runsIn(text)
    }

    private fun columnTitle(row: JSONObject): String? =
        flexRuns(row, 0)?.firstOrNull()?.let(::runText)

    private fun nav(row: JSONObject): JSONObject? = obj(row, "navigationEndpoint")

    private fun pageTypeOfBrowse(browse: JSONObject?): String? =
        str(
            obj(obj(browse, "browseEndpointContextSupportedConfigs"), "browseEndpointContextMusicConfig"),
            "pageType",
        )

    private fun rowPageType(row: JSONObject): String? = pageTypeOfBrowse(obj(nav(row), "browseEndpoint"))

    private fun watchMusicType(watch: JSONObject?): String? =
        str(
            obj(obj(watch, "watchEndpointMusicSupportedConfigs"), "watchEndpointMusicConfig"),
            "musicVideoType",
        )

    /** MusicResponsiveListItemRenderer.isVideo: only navigationEndpoint.watchEndpoint. */
    private fun isVideoRow(row: JSONObject): Boolean = watchMusicType(obj(nav(row), "watchEndpoint")) != null

    /** MusicResponsiveListItemRenderer.isSong. */
    private fun isSongRow(row: JSONObject): Boolean {
        val n = nav(row) ?: return true
        return obj(n, "watchEndpoint") != null || obj(n, "watchPlaylistEndpoint") != null
    }

    private fun isArtistRow(row: JSONObject): Boolean = rowPageType(row) == MUSIC_PAGE_TYPE_ARTIST

    private fun isAlbumRow(row: JSONObject): Boolean {
        val p = rowPageType(row)
        return p == MUSIC_PAGE_TYPE_ALBUM || p == MUSIC_PAGE_TYPE_AUDIOBOOK
    }

    private fun isPlaylistRow(row: JSONObject): Boolean = rowPageType(row) == MUSIC_PAGE_TYPE_PLAYLIST

    private fun playEndpoint(row: JSONObject): JSONObject? =
        obj(obj(obj(obj(row, "overlay"), "musicItemThumbnailOverlayRenderer"), "content"), "musicPlayButtonRenderer")
            ?.let { obj(it, "playNavigationEndpoint") }

    /** MusicResponsiveListItemRenderer.videoId fallback chain. */
    private fun rowVideoId(row: JSONObject): String? {
        val pid = obj(row, "playlistItemData")
        if (pid != null) {
            val v = str(pid, "videoId")
            if (v != null) return v
        }
        str(obj(obj(playEndpoint(row), "watchEndpoint"), "videoId"))?.let { return it }
        return str(obj(obj(flexRuns(row, 0)?.firstOrNull(), "navigationEndpoint"), "watchEndpoint"), "videoId")
    }

    /** MusicResponsiveListItemRenderer.playlistId: watchPlaylistEndpoint, else watchEndpoint (2026 web). */
    private fun rowPlaylistId(row: JSONObject): String? {
        val play = playEndpoint(row) ?: return null
        str(obj(play, "watchPlaylistEndpoint"), "playlistId")?.let { return it }
        return str(obj(play, "watchEndpoint"), "playlistId")
    }

    /** MusicResponsiveListItemRenderer.musicVideoType fallback chain. */
    private fun rowMusicVideoType(row: JSONObject): String? {
        watchMusicType(obj(nav(row), "watchEndpoint"))?.let { return it }
        watchMusicType(obj(playEndpoint(row), "watchEndpoint"))?.let { return it }
        return watchMusicType(obj(obj(flexRuns(row, 0)?.firstOrNull(), "navigationEndpoint"), "watchEndpoint"))
    }

    /** ThumbnailRenderer.musicThumbnailRenderer (aliased croppedSquareThumbnailRenderer)?.getThumbnailUrl(). */
    private fun thumbUrl(renderer: JSONObject?): String? {
        if (renderer == null) return null
        val m = obj(renderer, "musicThumbnailRenderer") ?: obj(renderer, "croppedSquareThumbnailRenderer") ?: return null
        val list = arr(obj(m, "thumbnail"), "thumbnails") ?: return null
        if (list.length() == 0) return null
        return str(list.optJSONObject(list.length() - 1), "url")
    }

    private fun rowThumb(row: JSONObject): String? = thumbUrl(obj(row, "thumbnail"))

    private fun hasExplicit(badges: JSONArray?): Boolean =
        objs(badges).any { b ->
            str(obj(obj(b, "musicInlineBadgeRenderer"), "icon"), "iconType") == "MUSIC_EXPLICIT_BADGE"
        }

    /** First menu item with [iconType]; its navigationEndpoint.watchPlaylistEndpoint. */
    private fun menuWatch(row: JSONObject, iconType: String): JSONObject? {
        val items = objs(arr(obj(obj(row, "menu"), "menuRenderer"), "items"))
        val hit =
            items.firstOrNull { item ->
                str(obj(obj(item, "menuNavigationItemRenderer"), "icon"), "iconType") == iconType
            } ?: return null
        val mni = obj(hit, "menuNavigationItemRenderer") ?: return null
        return obj(obj(mni, "navigationEndpoint"), "watchPlaylistEndpoint")
    }

    private fun albumFromRun(run: JSONObject?): LmAlbum? {
        if (run == null) return null
        val browse = obj(obj(run, "navigationEndpoint"), "browseEndpoint") ?: return null
        return LmAlbum(runText(run), str(browse, "browseId") ?: return null)
    }

    private fun linkedArtists(segment: List<JSONObject>?): List<LmArtist>? {
        if (segment == null) return null
        return odd(segment).map { LmArtist(runText(it), browseIdOf(it)) }
    }

    // ------------------------------------------------------------ SearchPage.toYTItem

    private fun ytSong(row: JSONObject): LmSongItem? {
        val secondary = flexRuns(row, 1)?.let(::splitBySeparator) ?: return null
        val id = rowVideoId(row) ?: return null
        val title = columnTitle(row) ?: return null
        val artists = linkedArtists(secondary.firstOrNull()) ?: return null
        val album = albumFromRun(secondary.getOrNull(1)?.firstOrNull())
        val duration = parseTime(secondary.lastOrNull()?.firstOrNull()?.let(::runText))
        val thumb = rowThumb(row) ?: return null
        return LmSongItem(
            id = id,
            title = title,
            artists = artists,
            album = album,
            durationSec = duration,
            thumbnail = thumb,
            explicit = hasExplicit(arr(row, "badges")),
            musicVideoType = rowMusicVideoType(row),
        )
    }

    private fun ytArtist(row: JSONObject): LmArtistItem? {
        val id = str(obj(nav(row), "browseEndpoint"), "browseId") ?: return null
        val title = columnTitle(row) ?: return null
        val thumb = rowThumb(row) ?: return null
        val shuffle = menuWatch(row, "MUSIC_SHUFFLE") ?: return null
        val radio = menuWatch(row, "MIX") ?: return null
        return LmArtistItem(id, title, thumb, str(shuffle, "playlistId"), str(radio, "playlistId"))
    }

    private fun ytAlbum(row: JSONObject, summary: Boolean): LmAlbumItem? {
        val browseId = str(obj(nav(row), "browseEndpoint"), "browseId") ?: return null
        val playlistId =
            if (summary) str(obj(playEndpoint(row), "watchPlaylistEndpoint"), "playlistId")
            else rowPlaylistId(row)
        val pid = playlistId ?: return null
        val title = columnTitle(row) ?: return null
        val secondary = flexRuns(row, 1)?.let(::splitBySeparator) ?: return null
        val artists = linkedArtists(secondary.getOrNull(1)) ?: return null
        val year = secondary.getOrNull(2)?.firstOrNull()?.let { runText(it).toIntOrNull() }
        val thumb = rowThumb(row) ?: return null
        return LmAlbumItem(browseId, pid, title, artists, year, thumb, hasExplicit(arr(row, "badges")))
    }

    private fun ytPlaylist(row: JSONObject, summary: Boolean): LmPlaylistItem? {
        val id = str(obj(nav(row), "browseEndpoint"), "browseId")?.removePrefix("VL") ?: return null
        val title = columnTitle(row) ?: return null
        val secondary = flexRuns(row, 1)?.let(::splitBySeparator) ?: return null
        val authorIndex = if (summary) 1 else 0
        val authorRun = secondary.getOrNull(authorIndex)?.firstOrNull() ?: return null
        val author = LmArtist(runText(authorRun), browseIdOf(authorRun))
        val songCount = flexRuns(row, 1)?.lastOrNull()?.let(::runText) ?: return null
        val thumb = rowThumb(row) ?: return null
        obj(playEndpoint(row), "watchPlaylistEndpoint") ?: return null
        menuWatch(row, "MUSIC_SHUFFLE") ?: return null
        menuWatch(row, "MIX") ?: return null
        return LmPlaylistItem(id, title, author, songCount, thumb)
    }

    /** SearchPage.toYTItem: Song, Artist, Album, Playlist in that test order. */
    fun toYTItem(row: JSONObject): LmItem? =
        when {
            isSongRow(row) -> ytSong(row)
            isArtistRow(row) -> ytArtist(row)
            isAlbumRow(row) -> ytAlbum(row, summary = false)
            isPlaylistRow(row) -> ytPlaylist(row, summary = false)
            else -> null
        }

    /** SearchSummaryPage.fromMusicResponsiveListItemRenderer: same test order, summary index rules. */
    private fun fromSummaryRow(row: JSONObject): LmItem? =
        when {
            isSongRow(row) -> summarySong(row)
            isArtistRow(row) -> ytArtist(row)
            isAlbumRow(row) -> ytAlbum(row, summary = true)
            isPlaylistRow(row) -> ytPlaylist(row, summary = true)
            else -> null
        }

    private fun summarySong(row: JSONObject): LmSongItem? {
        val secondary = flexRuns(row, 1)?.let(::splitBySeparator) ?: return null
        val id = rowVideoId(row) ?: return null
        val title = columnTitle(row) ?: return null
        val artists = linkedArtists(secondary.getOrNull(1)) ?: return null
        val album = albumFromRun(secondary.getOrNull(2)?.firstOrNull())
        val duration = parseTime(secondary.lastOrNull()?.firstOrNull()?.let(::runText))
        val thumb = rowThumb(row) ?: return null
        return LmSongItem(
            id = id,
            title = title,
            artists = artists,
            album = album,
            durationSec = duration,
            thumbnail = thumb,
            explicit = hasExplicit(arr(row, "badges")),
            musicVideoType = rowMusicVideoType(row),
        )
    }

    // ------------------------------------------------------------ SearchPage.toPodcast

    /** SearchPage.toPodcast(renderer). Note the author comes from the LAST flex column. */
    fun toPodcast(row: JSONObject): LmPodcastItem? {
        val id = str(obj(nav(row), "browseEndpoint"), "browseId") ?: return null
        val title = flexRuns(row, 0)?.firstOrNull()?.let(::runText) ?: return null
        val count = arr(row, "flexColumns")?.length() ?: 0
        val lastRun = flexRuns(row, count - 1)?.firstOrNull() ?: return null
        val authorName = runText(lastRun)
        val authorId = browseIdOf(lastRun) ?: return null
        val thumb = rowThumb(row) ?: return null
        return LmPodcastItem(id, title, LmArtist(authorName, authorId), thumb)
    }

    // ------------------------------------------------------------ sections / filtered results

    private fun responseSections(resp: JSONObject): JSONArray? {
        val contents = obj(resp, "contents") ?: return null
        val tabs = arr(obj(contents, "tabbedSearchResultsRenderer"), "tabs") ?: return null
        val firstTab = tabs.optJSONObject(0) ?: return null
        val content = obj(obj(firstTab, "tabRenderer"), "content") ?: return null
        return arr(obj(content, "sectionListRenderer"), "contents")
    }

    /** YouTube.search filtered: rows of the LAST section's musicShelfRenderer, mapped by toYTItem. */
    fun filteredItems(resp: JSONObject): List<LmItem> {
        val sections = responseSections(resp) ?: return emptyList()
        if (sections.length() == 0) return emptyList()
        val last = sections.optJSONObject(sections.length() - 1)
        val shelf = obj(last, "musicShelfRenderer") ?: return emptyList()
        return objs(arr(shelf, "contents"))
            .mapNotNull { obj(it, "musicResponsiveListItemRenderer") }
            .mapNotNull(::toYTItem)
    }

    /** YouTube.search filtered for podcasts: same rows, mapped by toPodcast. */
    fun filteredPodcasts(resp: JSONObject): List<LmPodcastItem> {
        val sections = responseSections(resp) ?: return emptyList()
        if (sections.length() == 0) return emptyList()
        val last = sections.optJSONObject(sections.length() - 1)
        val shelf = obj(last, "musicShelfRenderer") ?: return emptyList()
        return objs(arr(shelf, "contents"))
            .mapNotNull { obj(it, "musicResponsiveListItemRenderer") }
            .mapNotNull(::toPodcast)
    }

    // ------------------------------------------------------------ SearchSummaryPage + toSearchAllPage

    private fun buttonWatch(card: JSONObject, iconType: String): JSONObject? {
        val hit =
            objs(arr(card, "buttons")).firstOrNull { b ->
                val br = obj(b, "buttonRenderer") ?: return@firstOrNull false
                str(obj(br, "icon"), "iconType") == iconType
            } ?: return null
        val br = obj(hit, "buttonRenderer") ?: return null
        return obj(obj(br, "command"), "watchPlaylistEndpoint")
    }

    /** SearchSummaryPage.fromMusicCardShelfRenderer. */
    private fun fromCard(card: JSONObject): LmItem? {
        val subtitle = runsIn(obj(card, "subtitle"))?.let(::splitBySeparator)
        val onTap = obj(card, "onTap")
        val watch = obj(onTap, "watchEndpoint")
        if (watch != null) {
            val id = str(watch, "videoId") ?: return null
            val title = runsIn(obj(card, "title"))?.firstOrNull()?.let(::runText) ?: return null
            val artists = linkedArtists(subtitle?.getOrNull(1)) ?: return null
            val album = albumFromRun(subtitle?.getOrNull(2)?.firstOrNull())
            val duration = parseTime(subtitle?.lastOrNull()?.firstOrNull()?.let(::runText))
            val thumb = thumbUrl(obj(card, "thumbnail")) ?: return null
            return LmSongItem(
                id = id,
                title = title,
                artists = artists,
                album = album,
                durationSec = duration,
                thumbnail = thumb,
                explicit = hasExplicit(arr(card, "subtitleBadges")),
                musicVideoType = watchMusicType(watch),
            )
        }
        val browse = obj(onTap, "browseEndpoint") ?: return null
        val pageType = pageTypeOfBrowse(browse)
        if (pageType == MUSIC_PAGE_TYPE_ARTIST) {
            val id = str(browse, "browseId") ?: return null
            val title = runsIn(obj(card, "title"))?.firstOrNull()?.let(::runText) ?: return null
            val thumb = thumbUrl(obj(card, "thumbnail")) ?: return null
            val shuffle = buttonWatch(card, "MUSIC_SHUFFLE") ?: return null
            val radio = buttonWatch(card, "MIX") ?: return null
            return LmArtistItem(id, title, thumb, str(shuffle, "playlistId"), str(radio, "playlistId"))
        }
        if (pageType == MUSIC_PAGE_TYPE_ALBUM) {
            val browseId = str(browse, "browseId") ?: return null
            val firstButton = objs(arr(card, "buttons")).firstOrNull()
            val playlistId =
                str(obj(obj(obj(firstButton, "buttonRenderer"), "command"), "watchPlaylistEndpoint"), "playlistId")
                    ?: return null
            val title = runsIn(obj(card, "title"))?.firstOrNull()?.let(::runText) ?: return null
            val artists = linkedArtists(subtitle?.getOrNull(1)) ?: return null
            val thumb = thumbUrl(obj(card, "thumbnail")) ?: return null
            return LmAlbumItem(
                browseId = browseId,
                playlistId = playlistId,
                title = title,
                artists = artists,
                year = null,
                thumbnail = thumb,
                explicit = hasExplicit(arr(card, "subtitleBadges")),
            )
        }
        return null
    }

    /** SearchResponse.toSearchAllPage. */
    fun toSearchAllPage(resp: JSONObject): LmTopPage {
        val sections = responseSections(resp)
        val sectionList = objs(sections)
        val card = sectionList.firstNotNullOfOrNull { obj(it, "musicCardShelfRenderer") }
        val top = card?.let(::fromCard)
        val topArtists = (top as? LmArtistItem)?.let { listOf(LmArtist(it.title, it.id)) } ?: emptyList()
        val topSongs =
            objs(arr(card, "contents"))
                .mapNotNull { obj(it, "musicResponsiveListItemRenderer") }
                .mapNotNull { fromSummaryRow(it) as? LmSongItem }
                .filter { it.musicVideoType != "MUSIC_VIDEO_TYPE_PODCAST_EPISODE" }
                .map { song -> song.copy(artists = song.artists.filter { it.id != null }.ifEmpty { topArtists }) }
                .take(3)
        val items =
            sectionList.flatMap { section ->
                val itemRows =
                    objs(arr(obj(section, "itemSectionRenderer"), "contents"))
                        .mapNotNull { obj(it, "musicResponsiveListItemRenderer") }
                val shelfRows =
                    objs(arr(obj(section, "musicShelfRenderer"), "contents"))
                        .mapNotNull { obj(it, "musicResponsiveListItemRenderer") }
                itemRows + shelfRows
            }.mapNotNull(::fromSummaryRow)
        val topSubtitle = runsIn(obj(card, "subtitle"))?.joinToString("") { runText(it) }
        return LmTopPage(top, topSubtitle, topSongs, items)
    }

    // ------------------------------------------------------------ suggestions

    /** YouTube.getYTMusicSearchSuggestions: contents[0] text suggestions, in server order. */
    fun suggestionQueries(resp: JSONObject): List<String> {
        val contents = arr(resp, "contents") ?: return emptyList()
        val section = obj(contents.optJSONObject(0), "searchSuggestionsSectionRenderer") ?: return emptyList()
        return objs(arr(section, "contents")).mapNotNull { entry ->
            val s = obj(entry, "searchSuggestionRenderer") ?: return@mapNotNull null
            val runs = runsIn(obj(s, "suggestion")) ?: return@mapNotNull null
            runs.joinToString("") { runText(it) }
        }
    }

    /** YouTube.getYTMusicSearchSuggestions: contents[1] items via SearchSuggestionPage, as (kind, item). */
    fun suggestionItems(resp: JSONObject): List<Pair<String, LmItem>> {
        val contents = arr(resp, "contents") ?: return emptyList()
        val section = obj(contents.optJSONObject(1), "searchSuggestionsSectionRenderer") ?: return emptyList()
        return objs(arr(section, "contents")).mapNotNull { entry ->
            obj(entry, "musicResponsiveListItemRenderer")?.let(::suggestionRow)
        }
    }

    /** SearchSuggestionPage.fromMusicResponsiveListItemRenderer. */
    private fun suggestionRow(row: JSONObject): Pair<String, LmItem>? {
        if (isVideoRow(row)) {
            val id = rowVideoId(row) ?: return null
            val title = columnTitle(row) ?: return null
            val thumb = rowThumb(row) ?: return null
            val secondary = flexRuns(row, 1)?.let(::splitBySeparator) ?: return null
            val artists = linkedArtists(secondary.getOrNull(1)) ?: return null
            val albumResult = albumFromSuggestion(row)
            if (!albumResult.ok) return null
            val song = LmSongItem(
                id = id,
                title = title,
                artists = artists,
                album = albumResult.album,
                durationSec = null,
                thumbnail = thumb,
                explicit = hasExplicit(arr(row, "badges")),
                musicVideoType = rowMusicVideoType(row),
            )
            return "Video" to song
        }
        if (isSongRow(row)) {
            val id = rowVideoId(row) ?: return null
            val title = columnTitle(row) ?: return null
            val secondary = flexRuns(row, 1)?.let(::splitBySeparator) ?: return null
            val artists = linkedArtists(secondary.getOrNull(1)) ?: return null
            val albumResult = albumFromSuggestion(row)
            if (!albumResult.ok) return null
            val thumb = rowThumb(row) ?: return null
            val song = LmSongItem(
                id = id,
                title = title,
                artists = artists,
                album = albumResult.album,
                durationSec = null,
                thumbnail = thumb,
                explicit = hasExplicit(arr(row, "badges")),
                musicVideoType = rowMusicVideoType(row),
            )
            return "Song" to song
        }
        if (isArtistRow(row)) {
            val id = str(obj(nav(row), "browseEndpoint"), "browseId") ?: return null
            val title = columnTitle(row) ?: return null
            val thumb = rowThumb(row) ?: return null
            val shuffle = menuWatch(row, "MUSIC_SHUFFLE")
            val radio = menuWatch(row, "MIX")
            return "Artist" to LmArtistItem(id, title, thumb, str(shuffle, "playlistId"), str(radio, "playlistId"))
        }
        if (isAlbumRow(row)) {
            val secondary = flexRuns(row, 1)?.let(::splitBySeparator) ?: return null
            val browseId = str(obj(nav(row), "browseEndpoint"), "browseId") ?: return null
            val shuffle = menuWatch(row, "MUSIC_SHUFFLE") ?: return null
            val playlistId = str(shuffle, "playlistId") ?: return null
            val title = columnTitle(row) ?: return null
            val artists = linkedArtists(secondary.getOrNull(1)) ?: return null
            val year = secondary.lastOrNull()?.firstOrNull()?.let { runText(it).toIntOrNull() }
            val thumb = rowThumb(row) ?: return null
            return "Album" to LmAlbumItem(browseId, playlistId, title, artists, year, thumb, hasExplicit(arr(row, "badges")))
        }
        return null
    }

    private data class AlbumResult(val ok: Boolean, val album: LmAlbum?)

    /**
     * In the suggestion song/video branch, flexColumns[2].runs.firstOrNull() builds Album(name,
     * browseId ?: return null). No column or no run means no album (ok, null); a run without a
     * browse endpoint fails the row (not ok).
     */
    private fun albumFromSuggestion(row: JSONObject): AlbumResult {
        val run = flexRuns(row, 2)?.firstOrNull() ?: return AlbumResult(true, null)
        val id = browseIdOf(run) ?: return AlbumResult(false, null)
        return AlbumResult(true, LmAlbum(runText(run), id))
    }
}
