package com.rustym.mobile.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Switch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwipeDown
import androidx.compose.material.icons.filled.SwipeLeft
import androidx.compose.material.icons.filled.SwipeRight
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Divider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.rustym.mobile.data.PlaylistCard
import com.rustym.mobile.data.SearchScreenState
import com.rustym.mobile.data.SearchType
import com.rustym.mobile.data.SearchViewModel
import androidx.media3.common.Player
import com.rustym.mobile.AutoUpdater
import com.rustym.mobile.Updater
import com.rustym.mobile.data.Track
import com.rustym.mobile.playback.AudioCache
import com.rustym.mobile.playback.AudioFx
import com.rustym.mobile.data.SearchAll
import com.rustym.mobile.data.SearchCard
import com.rustym.mobile.data.Yt
import com.rustym.mobile.data.Ytm
import com.rustym.mobile.data.thumbnailFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sin

// ---------------------------------------------------------------- Home

@Composable
fun HomeScreen(vm: PlayerVM, onLogin: () -> Unit, onOpenSettings: () -> Unit = {}) {
    var showLiked by remember { mutableStateOf(false) }
    // Home data lives in the ViewModel: switching tabs reuses it, and only a fresh app open or a
    // pull-to-refresh starts a new load.
    val mood = vm.homeMood
    val picks = vm.homePicks
    val shelves = vm.homeShelves
    val trending = vm.homeTrending
    val failed = vm.homeFailed

    // The accent already follows the last played song (app-wide artwork tint).
    val tint = Accent

    Box(Modifier.fillMaxSize()) {
    PullToRefreshBox(
        isRefreshing = vm.homeRefreshing,
        onRefresh = vm::refreshHome,
        modifier = Modifier.fillMaxSize(),
    ) {
    LazyColumn(Modifier.fillMaxSize()) {
        // ---- greeting header, tinted with the last played song
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    GreetingTitle(vm.account?.name, tint)
                    Text(
                        when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
                            in 5..11 -> "Good morning. Start the day with music."
                            in 12..16 -> "Good afternoon. Your music is waiting."
                            in 17..21 -> "Good evening. Unwind with a few songs."
                            else -> "Up late? Nights sound better with music."
                        },
                        color = Dim,
                    )
                }
                AccountButton(vm, onLogin, onOpenSettings)
            }
        }
        // ---- mood filter chips
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeMoods.keys.forEach { m ->
                    FilterChip(
                        selected = mood == m,
                        onClick = { vm.selectHomeMood(m) },
                        label = { Text(m) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Surface2,
                            labelColor = MaterialTheme.colorScheme.onBackground,
                            selectedContainerColor = tint,
                            selectedLabelColor = OnAccent,
                        ),
                    )
                }
            }
        }
        // ---- liked songs + trending + your playlists (two-column tiles)
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val playlists = vm.localPlaylists
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeLikedTile(vm, Modifier.weight(1f)) { showLiked = true }
                    val tr = trending
                    if (tr.isNullOrEmpty()) Box(Modifier.weight(1f))
                    else HomePlaylistTile("Trending", tr, Modifier.weight(1f), subtitle = "What's hot now") { vm.play(tr, 0) }
                }
                // Show the newest imported playlists on Home; the Library holds the full list.
                playlists.take(4).chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (name, tracks) ->
                            HomePlaylistTile(name, tracks, Modifier.weight(1f)) { vm.play(tracks, 0) }
                        }
                        if (row.size == 1) Box(Modifier.weight(1f))
                    }
                }
            }
        }
        // ---- quick picks: large artwork cards
        item {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Quick picks", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                val p = picks
                if (p != null && p.isNotEmpty()) TextButton(onClick = { vm.play(p.take(12).shuffled(), 0) }) { Text("Play all", color = tint) }
            }
        }
        item {
            val p = picks
            when {
                failed -> Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text("Couldn't load picks. Check your connection.", color = Dim)
                    TextButton(onClick = vm::refreshHome) { Text("Retry", color = tint) }
                }
                p == null -> Box(Modifier.fillMaxWidth().height(150.dp), Alignment.Center) { CircularProgressIndicator(color = tint) }
                p.isEmpty() -> EmptyNote("Nothing here yet - try another mood.")
                else -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(p.take(12), key = { i, t -> "qp-$i-${t.id}" }) { i, t ->
                        Column(
                            Modifier
                                .width(144.dp)
                                .clickable {
                                    val list = p.take(12)
                                    vm.play(list, list.indexOfFirst { it.id == t.id }.coerceAtLeast(0))
                                },
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Surface1),
                            ) {
                                coil.compose.AsyncImage(
                                    model = t.thumb.thumbnailFor(288),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                )
                            }
                            Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(t.artist, color = Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        // ---- home shelves from YouTube Music (signed in)
        shelves?.forEach { shelf ->
            item { SectionTitle(shelf.title) }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(shelf.tracks.take(12), key = { i, t -> "sh-${shelf.title}-$i-${t.id}" }) { i, t ->
                        Column(
                            Modifier
                                .width(144.dp)
                                .clickable {
                                    val list = shelf.tracks.take(12)
                                    vm.play(list, list.indexOfFirst { it.id == t.id }.coerceAtLeast(0))
                                },
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Surface1),
                            ) {
                                coil.compose.AsyncImage(
                                    model = t.thumb.thumbnailFor(288),
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                )
                            }
                            Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(t.artist, color = Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // ---- recently played
        if (vm.recent.isNotEmpty()) {
            item { SectionTitle("Recently played") }
            val list = vm.recent.take(8)
            itemsIndexed(list, key = { _, t -> "r" + t.id }) { i, t ->
                TrackRow(t, vm.current?.id == t.id, vm.isFavorite(t.id), { vm.play(list, i) }, { vm.toggleFavorite(t) })
            }
        }
        item { Box(Modifier.size(24.dp)) }
        }
    }
    if (showLiked) LikedSongsOverlay(vm) { showLiked = false }
    }
}


/** Greeting that shrinks the user name to fit: one line, then two lines in the same height, then first name only. */
@Composable
private fun GreetingTitle(name: String?, tint: Color) {
    val base = MaterialTheme.typography.headlineMedium
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val titleHeight = if (base.lineHeight.isSpecified) base.lineHeight else base.fontSize * 1.25f
    val titleHeightDp = with(density) { titleHeight.toDp() }
    val userName = name?.trim()?.takeIf { it.isNotEmpty() && it != "Signed in" }
    BoxWithConstraints(Modifier.fillMaxWidth().height(titleHeightDp)) {
        val maxWidthPx = constraints.maxWidth
        val maxHeightPx = with(density) { titleHeight.toPx() }
        val layout = remember(userName, maxWidthPx, maxHeightPx, base, density) {
            resolveGreeting(userName, maxWidthPx, maxHeightPx, base, measurer, density)
        }
        Text(
            layout.text,
            style = layout.style,
            color = tint,
            maxLines = layout.maxLines,
            softWrap = layout.maxLines > 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class GreetingLayout(val text: String, val style: TextStyle, val maxLines: Int)

private fun resolveGreeting(
    name: String?,
    maxWidthPx: Int,
    maxHeightPx: Float,
    base: TextStyle,
    measurer: TextMeasurer,
    density: Density,
): GreetingLayout {
    if (name == null) return GreetingLayout("Rustym", base, 1)
    val full = "Hi, $name"
    val short = "Hi, ${name.substringBefore(' ')}"
    val unitHeight = base.lineHeight
    fun oneLine(text: String, scale: Float): GreetingLayout? {
        val style = base.copy(fontSize = base.fontSize * scale, lineHeight = unitHeight * scale)
        val result = measurer.measure(AnnotatedString(text), style = style, maxLines = 1, softWrap = false, density = density)
        return if (result.size.width <= maxWidthPx) GreetingLayout(text, style, 1) else null
    }
    fun twoLines(text: String, scale: Float): GreetingLayout? {
        // Two rows share the single-line height: each row gets half of it.
        val style = base.copy(fontSize = base.fontSize * scale, lineHeight = unitHeight * 0.5f)
        val result = measurer.measure(
            AnnotatedString(text),
            style = style,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = maxWidthPx, maxHeight = maxHeightPx.toInt()),
            density = density,
        )
        return if (!result.hasVisualOverflow && result.lineCount <= 2) GreetingLayout(text, style, 2) else null
    }
    // 1. Full name on one line, shrinking the font as needed.
    for (scale in listOf(1f, 0.92f, 0.84f, 0.78f, 0.72f)) oneLine(full, scale)?.let { return it }
    // 2. Full name in two rows, smaller font, inside the same title height.
    for (scale in listOf(0.62f, 0.56f, 0.50f, 0.45f)) twoLines(full, scale)?.let { return it }
    // 3. Name still too long: first name alone, with the same fitting steps.
    if (short != full) {
        for (scale in listOf(1f, 0.92f, 0.84f, 0.78f, 0.72f)) oneLine(short, scale)?.let { return it }
        for (scale in listOf(0.62f, 0.56f, 0.50f, 0.45f)) twoLines(short, scale)?.let { return it }
    }
    // 4. Last resort: first name on one line, ellipsis if a single word is still too wide.
    val fallback = base.copy(fontSize = base.fontSize * 0.72f, lineHeight = unitHeight * 0.72f)
    return GreetingLayout(short, fallback, 1)
}

/** Rounded "Liked songs" tile with the signature gradient heart artwork. */
@Composable
private fun HomeLikedTile(vm: PlayerVM, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val liked = vm.favorites
    Surface(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Surface2,
    ) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF9C89FF), Color(0xFF4C63F2)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Favorite, "Liked songs", tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("Liked songs", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${liked.size} songs", color = Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Rounded playlist tile: artwork of the first track + playlist name. */
@Composable
private fun HomePlaylistTile(name: String, tracks: List<Track>, modifier: Modifier = Modifier, subtitle: String? = null, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Surface2,
    ) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(Surface1), contentAlignment = Alignment.Center) {
                val thumb = tracks.firstOrNull()?.thumb
                if (!thumb.isNullOrBlank()) {
                    coil.compose.AsyncImage(
                        model = thumb.thumbnailFor(192),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    )
                } else {
                    Icon(Icons.Filled.QueueMusic, "Playlist", tint = Dim, modifier = Modifier.size(24.dp))
                }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle ?: "${tracks.size} songs", color = Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Full-screen liked-songs playlist, opened from the Home tile. */
@Composable
private fun LikedSongsOverlay(vm: PlayerVM, onClose: () -> Unit) {
    val liked = vm.favorites
    // System Back closes the overlay instead of leaving the app.
    BackHandler(onBack = onClose)
    // Block touches on empty areas so they do not reach the Home screen behind.
    Box(Modifier.fillMaxSize().background(Bg).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, "Close", Modifier.size(30.dp)) }
                Column(Modifier.weight(1f)) {
                    Text("Liked songs", style = MaterialTheme.typography.titleLarge)
                    Text("${liked.size} songs", color = Dim, style = MaterialTheme.typography.bodySmall)
                }
                if (liked.isNotEmpty()) TextButton(onClick = { vm.play(liked.shuffled(), 0) }) { Text("Shuffle", color = Accent) }
            }
            if (liked.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Text("Tap the heart on any song to like it", color = Dim) }
            } else {
                LazyColumn(Modifier.weight(1f)) {
                    itemsIndexed(liked, key = { _, t -> t.id }) { i, t ->
                        TrackRow(t, vm.current?.id == t.id, vm.isFavorite(t.id), { vm.play(liked, i) }, { vm.toggleFavorite(t) })
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Search

private val ExploreMoods = listOf(
    "Trending hits", "Punjabi hits", "Telugu hits", "Tamil hits", "Bollywood 2000s",
    "Love songs", "Workout", "Chill lo-fi", "Party", "Sad songs", "Road trip", "Classics",
)

private val SearchPlaceholders = listOf(
    "Search songs…", "Search artists…", "Search albums…", "Search playlists…",
    "Search videos…", "Search podcasts…",
)

private val BrowseIcons = listOf(
    Icons.Filled.PlayArrow, Icons.Filled.Headphones, Icons.Filled.Favorite,
    Icons.Filled.QueueMusic, Icons.Filled.BarChart, Icons.Filled.Tune,
    Icons.Filled.Shuffle, Icons.Filled.PlaylistAdd, Icons.Filled.ThumbUp,
    Icons.Filled.FavoriteBorder, Icons.Filled.History, Icons.Filled.Search,
)

data class SearchTab(val label: String)

private val SearchTabAll = SearchTab("All")
private val SearchTabSongs = SearchTab("Songs")
private val SearchTabVideos = SearchTab("Videos")
private val SearchTabAlbums = SearchTab("Albums")
private val SearchTabArtists = SearchTab("Artists")
private val SearchTabPlaylists = SearchTab("Playlists")
private val SearchTabPodcasts = SearchTab("Podcasts")

private val allSearchTabs = listOf(SearchTabAll, SearchTabSongs, SearchTabVideos, SearchTabAlbums, SearchTabArtists, SearchTabPlaylists, SearchTabPodcasts)

/** Compact section header with the same accent dot as SectionTitle, plus an optional action. */
@Composable
private fun SearchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 32.dp).padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(Accent, CircleShape))
        Text(
            title,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (action != null) {
            Spacer(Modifier.weight(1f))
            action()
        }
    }
}

/** Text action used on search section headers (See all, Clear, Show less). */
@Composable
private fun SearchHeaderAction(text: String, color: Color = Accent, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        modifier = Modifier.height(30.dp),
    ) { Text(text, color = color, style = MaterialTheme.typography.labelLarge) }
}

/** Search input with intrinsic height, so text, cursor and placeholder never clip. */
@Composable
private fun SearchInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    panelOpen: Boolean,
    horizontal: Dp,
    focusRequester: FocusRequester,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(24.dp)
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontal, vertical = 8.dp).heightIn(min = 48.dp),
        shape = shape,
        color = Surface2,
        border = BorderStroke(1.dp, if (focused) Accent else Color.Transparent),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(Accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            interactionSource = interaction,
            decorationBox = { innerTextField ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .padding(start = 6.dp, end = if (value.isNotEmpty()) 2.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (panelOpen) {
                        IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Filled.ArrowBack, null, Modifier.size(20.dp), tint = Dim)
                        }
                    } else {
                        Box(Modifier.size(38.dp), Alignment.Center) {
                            Icon(Icons.Filled.Search, null, Modifier.size(20.dp), tint = if (value.isNotEmpty()) Accent else Dim)
                        }
                    }
                    Box(
                        Modifier.weight(1f).padding(start = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (value.isEmpty()) {
                            AnimatedContent(targetState = placeholder, contentKey = { it }, label = "placeholder") { label ->
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Dim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        innerTextField()
                    }
                    if (value.isNotEmpty()) {
                        IconButton(onClick = onClear, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Filled.Clear, "Clear", Modifier.size(18.dp), tint = Dim)
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun SearchChip(text: String, onClick: () -> Unit, onForget: (() -> Unit)? = null) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Surface2,
    ) {
        Row(
            Modifier.height(34.dp).padding(start = 10.dp, end = if (onForget != null) 2.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Filled.History, null, Modifier.size(14.dp), tint = Dim)
            Text(
                text,
                Modifier.widthIn(max = 150.dp),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onForget != null) {
                IconButton(onClick = onForget, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Filled.Clear, "Forget", Modifier.size(12.dp), tint = Dim)
                }
            }
        }
    }
}

@Composable
private fun BrowseTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    thumb: String = "",
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(60.dp),
        shape = RoundedCornerShape(16.dp),
        color = Surface2,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (thumb.isNotEmpty()) {
                Art(thumb, 42.dp, corner = 12.dp, thumbPx = 160)
            } else {
                Box(
                    Modifier.size(42.dp).background(Accent.copy(alpha = 0.13f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, Modifier.size(20.dp), tint = Accent)
                }
            }
            Text(
                label,
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Compact track row for the Trending Now list: aligned thumbnail, text and actions. */
@Composable
private fun TrendingRow(
    t: Track,
    isCurrent: Boolean,
    isFav: Boolean,
    onClick: () -> Unit,
    onFav: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) Accent.copy(alpha = 0.10f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(42.dp)) {
            Art(t.thumb, 42.dp, corner = 8.dp, thumbPx = 144)
            if (isCurrent) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(8.dp)))
                PlayingBars(Modifier.align(Alignment.Center).size(16.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                t.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isCurrent) Accent else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                listOfNotNull(t.artist.ifBlank { null }, if (t.durationSec > 0) fmtTime(t.durationSec * 1000) else null).joinToString(" • "),
                color = Dim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        IconButton(onClick = onQueue, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.PlaylistAdd, "Add to queue", Modifier.size(18.dp), tint = Dim)
        }
        IconButton(onClick = onFav, modifier = Modifier.size(32.dp)) {
            Icon(
                if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                if (isFav) "Remove from favourites" else "Add to favourites",
                Modifier.size(18.dp),
                tint = if (isFav) Accent else Dim,
            )
        }
    }
}

@Composable
private fun SearchTabChip(label: String, tab: SearchTab, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Surface2,
            labelColor = MaterialTheme.colorScheme.onBackground,
            selectedContainerColor = Accent,
            selectedLabelColor = OnAccent,
        ),
        border = null,
    )
}

@Composable
private fun TopSongRow(
    t: Track,
    isCurrent: Boolean,
    isFav: Boolean,
    onClick: () -> Unit,
    onFav: () -> Unit,
    onPlayNext: () -> Unit,
    onQueue: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(36.dp)) {
            Art(t.thumb, 36.dp, corner = 6.dp, thumbPx = 120)
            if (isCurrent) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(6.dp)))
                PlayingBars(Modifier.align(Alignment.Center).size(16.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, color = if (isCurrent) Accent else MaterialTheme.colorScheme.onSurface, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately).focusable())
            Text(t.artist, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately).focusable())
        }
        if (t.durationSec > 0) {
            Text(fmtTime(t.durationSec * 1000), color = Dim, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onPlayNext, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.SkipNext, "Play next", Modifier.size(18.dp), tint = Dim)
        }
        IconButton(onClick = onQueue, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Filled.PlaylistAdd, "Add to queue", Modifier.size(18.dp), tint = Dim)
        }
        IconButton(onClick = onFav, modifier = Modifier.size(32.dp)) {
            Icon(
                if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                if (isFav) "Remove from favourites" else "Add to favourites",
                Modifier.size(18.dp),
                tint = if (isFav) Accent else Dim,
            )
        }
    }
}

/** Swipe-to-queue wrapper adapted from Limusic. */
@Composable
internal fun SwipeToQueueBox(
    enabled: Boolean,
    onAddToQueue: (() -> Unit)?,
    onPlayNext: (() -> Unit)?,
    iconTint: Color,
    modifier: Modifier = Modifier,
    rowModifier: Modifier = Modifier,
    content: @Composable (BoxScope.() -> Unit),
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxOffset = with(density) { 130.dp.toPx() }
    val currentOnAddToQueue by rememberUpdatedState(onAddToQueue)
    val currentOnPlayNext by rememberUpdatedState(onPlayNext)
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val offsetX = remember { Animatable(0f) }
    var heightDp by remember { mutableStateOf(0.dp) }

    Box(modifier = modifier) {
        Crossfade(offsetX.value >= maxOffset / 2) { shouldShowAddToQueue ->
            if (shouldShowAddToQueue) {
                Box(
                    modifier = Modifier
                        .height(heightDp)
                        .aspectRatio(1f)
                        .padding(start = 15.dp)
                        .align(Alignment.CenterStart),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tint = iconTint,
                        imageVector = Icons.Filled.QueueMusic,
                        contentDescription = "Add to queue",
                    )
                }
            }
        }
        Crossfade(
            offsetX.value <= -maxOffset / 2,
            modifier = Modifier.align(Alignment.CenterEnd),
        ) { shouldShowPlayNext ->
            if (shouldShowPlayNext) {
                Box(
                    modifier = Modifier
                        .height(heightDp)
                        .aspectRatio(1f)
                        .padding(end = 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tint = iconTint,
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Play next",
                    )
                }
            }
        }
        val swipeActions = if (!enabled) emptyList() else listOfNotNull(
            onAddToQueue?.let { action ->
                CustomAccessibilityAction("Add to queue") { action(); true }
            },
            onPlayNext?.let { action ->
                CustomAccessibilityAction("Play next") { action(); true }
            },
        )
        Box(
            modifier = modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .then(rowModifier)
                .semantics { if (swipeActions.isNotEmpty()) customActions = swipeActions }
                .pointerInput(enabled, onAddToQueue != null, onPlayNext != null, isRtl) {
                    val canAddToQueue = onAddToQueue != null
                    val canPlayNext = onPlayNext != null
                    if (enabled && (canAddToQueue || canPlayNext)) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                val towardsEnd = if (isRtl) -dragAmount else dragAmount
                                val next = offsetX.value + towardsEnd
                                if ((next > 0 && canAddToQueue) || (next < 0 && canPlayNext)) {
                                    change.consume()
                                    coroutineScope.launch {
                                        offsetX.snapTo((offsetX.value + towardsEnd).coerceIn(-maxOffset, maxOffset))
                                    }
                                }
                            },
                            onDragEnd = {
                                if (offsetX.value >= maxOffset) {
                                    currentOnAddToQueue?.invoke()
                                } else if (offsetX.value <= -maxOffset) {
                                    currentOnPlayNext?.invoke()
                                }
                                coroutineScope.launch { offsetX.animateTo(0f) }
                            },
                            onDragCancel = {
                                coroutineScope.launch { offsetX.animateTo(0f) }
                            },
                        )
                    }
                }
                .onGloballyPositioned { coordinates ->
                    with(density) { heightDp = coordinates.size.height.toDp() }
                },
            content = content,
        )
    }
}

/** Animated bars shown on the thumbnail of the currently playing song. */
@Composable
private fun PlayingBars(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "playing")
    val h1 by transition.animateFloat(0.35f, 1f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "h1")
    val h2 by transition.animateFloat(0.6f, 1f, infiniteRepeatable(tween(360, delayMillis = 80), RepeatMode.Reverse), label = "h2")
    val h3 by transition.animateFloat(0.25f, 0.9f, infiniteRepeatable(tween(500, delayMillis = 40), RepeatMode.Reverse), label = "h3")
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(Modifier.width(3.dp).height((14 * h1).dp).background(Color.White, RoundedCornerShape(2.dp)))
        Box(Modifier.width(3.dp).height((14 * h2).dp).background(Color.White, RoundedCornerShape(2.dp)))
        Box(Modifier.width(3.dp).height((14 * h3).dp).background(Color.White, RoundedCornerShape(2.dp)))
    }
}

/** Compact, polished song row used in search results. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchSongRow(
    t: Track,
    isCurrent: Boolean,
    isFav: Boolean,
    onClick: () -> Unit,
    onFav: () -> Unit,
    onQueue: (() -> Unit)? = null,
    onPlayNext: (() -> Unit)? = null,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    SwipeToQueueBox(
        enabled = !isCurrent && !selected,
        onAddToQueue = onQueue,
        onPlayNext = onPlayNext,
        iconTint = Dim,
        modifier = Modifier.fillMaxWidth(),
        rowModifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) Accent.copy(alpha = 0.10f) else if (selected) Accent.copy(alpha = 0.16f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(44.dp)) {
                Art(t.thumb, 44.dp, corner = 10.dp, thumbPx = 144)
                if (isCurrent) {
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(10.dp)))
                    PlayingBars(Modifier.align(Alignment.Center))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    t.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCurrent) Accent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        animationMode = MarqueeAnimationMode.Immediately,
                    ).focusable(),
                )
                Text(
                    t.artist,
                    color = Dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        animationMode = MarqueeAnimationMode.Immediately,
                    ).focusable(),
                )
            }
            if (t.durationSec > 0) {
                Text(fmtTime(t.durationSec * 1000), color = Dim, style = MaterialTheme.typography.bodySmall)
            }
            if (onPlayNext != null) {
                IconButton(onClick = onPlayNext, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.SkipNext, "Play next", Modifier.size(18.dp), tint = Dim)
                }
            }
            if (onQueue != null) {
                IconButton(onClick = onQueue, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.PlaylistAdd, "Add to queue", Modifier.size(18.dp), tint = Dim)
                }
            }
            IconButton(onClick = onFav, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (isFav) "Remove from favourites" else "Add to favourites",
                    Modifier.size(18.dp),
                    tint = if (isFav) Accent else Dim,
                )
            }
        }
    }
}

@Composable
private fun TopSearchResultCard(
    card: SearchCard,
    subtitle: String = card.subtitle,
    songs: List<Track> = emptyList(),
    onClick: (SearchCard) -> Unit,
    onPlay: ((SearchCard) -> Unit)? = null,
    onPlaySong: (Track) -> Unit = {},
    onPlayNextSong: (Track) -> Unit = {},
    onQueueSong: (Track) -> Unit = {},
    onFavSong: (Track) -> Unit = {},
    isFavSong: (Track) -> Boolean = { false },
    isCurrentSong: (Track) -> Boolean = { false },
) {
    val shape = RoundedCornerShape(20.dp)
    val coverShape = if (card.kind == "Artist") CircleShape else RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(shape)
            .background(Surface2)
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f), shape),
    ) {
        if (card.thumb.isNotBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AsyncImage(
                model = card.thumb.thumbnailFor(120),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = 1.25f
                        scaleY = 1.25f
                        alpha = 0.6f
                    }
                    .blur(40.dp),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Surface2.copy(alpha = 0.30f),
                            0.5f to Surface2.copy(alpha = 0.75f),
                            1f to Surface2,
                        ),
                    ),
            )
        }
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onClick(card) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.shadow(10.dp, coverShape).clip(coverShape)) {
                    Art(card.thumb, 88.dp, corner = if (card.kind == "Artist") 44.dp else 12.dp, thumbPx = 240)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        card.title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = if (card.title.length > 28) 18.sp else 22.sp,
                            lineHeight = if (card.title.length > 28) 22.sp else 26.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            color = Dim,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                FilledIconButton(
                    onClick = { (onPlay ?: onClick)(card) },
                    modifier = Modifier.size(48.dp).shadow(6.dp, CircleShape),
                    colors = androidx.compose.material3.IconButtonDefaults.filledIconButtonColors(
                        containerColor = Accent,
                        contentColor = OnAccent,
                    ),
                ) {
                    Icon(Icons.Filled.PlayArrow, "Play", Modifier.size(26.dp))
                }
            }
            if (songs.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)))
                Column(Modifier.padding(vertical = 4.dp)) {
                    songs.forEach { t ->
                        TopSongRow(
                            t,
                            isCurrent = isCurrentSong(t),
                            isFav = isFavSong(t),
                            onClick = { onPlaySong(t) },
                            onFav = { onFavSong(t) },
                            onPlayNext = { onPlayNextSong(t) },
                            onQueue = { onQueueSong(t) },
                        )
                    }
                }
            }
        }
    }
}

/** 16:9 video card matching Limusic's VideoCard, cropping YouTube's 4:3 hqdefault letterbox. */
@Composable
private fun SearchVideoCard(
    track: Track,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .width(220.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Surface2),
        ) {
            if (track.thumb.isNotEmpty()) {
                AsyncImage(
                    model = track.thumb.thumbnailFor(480),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            track.title,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (track.artist.isNotBlank()) {
            Text(
                track.artist,
                color = Dim,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchVideoShelf(
    title: String,
    videos: List<Track>,
    onClick: (Track) -> Unit,
    onSeeAll: () -> Unit,
) {
    SearchSectionHeader(title, Modifier.padding(horizontal = 16.dp)) {
        SearchHeaderAction("See all", onClick = onSeeAll)
    }
    LazyRow(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(videos, key = { i, t -> "vid-$i-${t.id}" }) { _, t ->
            SearchVideoCard(t) { onClick(t) }
        }
    }
}

@Composable
private fun SearchCardTile(
    card: SearchCard,
    onClick: () -> Unit,
    circular: Boolean = false,
    modifier: Modifier = Modifier,
) {
    // The cover fills the tile width, so the grid looks like YouTube Music instead of
    // small centred icons with empty space around them.
    val shape = if (circular) CircleShape else RoundedCornerShape(12.dp)
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(6.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(Surface1),
            contentAlignment = Alignment.Center,
        ) {
            if (card.thumb.isBlank()) {
                Icon(Icons.Filled.MusicNote, null, tint = Dim, modifier = Modifier.size(40.dp))
            } else {
                AsyncImage(
                    model = card.thumb.thumbnailFor(360),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            card.title,
            modifier = Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (card.subtitle.isNotBlank()) {
            Text(
                card.subtitle,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
                color = Dim,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchShelf(
    title: String,
    cards: List<SearchCard>,
    onClick: (SearchCard) -> Unit,
    onSeeAll: () -> Unit,
) {
    SearchSectionHeader(title, Modifier.padding(horizontal = 16.dp)) {
        SearchHeaderAction("See all", onClick = onSeeAll)
    }
    LazyRow(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(cards.distinctBy { it.kind to it.id }, key = { "${it.kind}-${it.id}" }) { card ->
            SearchCardTile(
                card,
                { onClick(card) },
                circular = card.kind == "Artist",
                modifier = Modifier.width(132.dp),
            )
        }
    }
}

@Composable
private fun SuggestItemRow(
    card: SearchCard,
    isFav: Boolean,
    isCurrent: Boolean,
    onClick: () -> Unit,
    onFav: () -> Unit,
    onQueue: ((Track) -> Unit)? = null,
    onPlayNext: ((Track) -> Unit)? = null,
) {
    val playable = card.kind == "Song" || card.kind == "Video"
    val track = card.asTrack
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp)) {
            Art(card.thumb, 40.dp, corner = if (card.kind == "Artist") 20.dp else 4.dp, thumbPx = 120)
            if (playable && isCurrent) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(if (card.kind == "Artist") 20.dp else 4.dp)))
                PlayingBars(Modifier.align(Alignment.Center).size(18.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                card.title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately).focusable(),
            )
            if (card.subtitle.isNotBlank()) {
                Text(
                    card.subtitle,
                    color = Dim,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, animationMode = MarqueeAnimationMode.Immediately).focusable(),
                )
            }
        }
        if (playable && onPlayNext != null) {
            IconButton(onClick = { onPlayNext(track) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.SkipNext, "Play next", Modifier.size(18.dp), tint = Dim)
            }
        }
        if (playable && track.durationSec > 0) {
            Text(fmtTime(track.durationSec * 1000), color = Dim, style = MaterialTheme.typography.bodySmall)
        }
        if (playable && onQueue != null) {
            IconButton(onClick = { onQueue(track) }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.PlaylistAdd, "Add to queue", Modifier.size(18.dp), tint = Dim)
            }
        }
        if (playable) {
            IconButton(onClick = onFav, modifier = Modifier.size(32.dp)) {
                Icon(
                    if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    if (isFav) "Remove from favourites" else "Add to favourites",
                    Modifier.size(18.dp),
                    tint = if (isFav) Accent else Dim,
                )
            }
        }
        Icon(Icons.Filled.Search, null, Modifier.size(16.dp), tint = Dim)
    }
}

@Composable
private fun SearchPlaceholder(rows: Int = 8) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
        items(rows) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
                Column(Modifier.weight(1f)) {
                    Box(
                        Modifier.fillMaxWidth(0.72f).height(14.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier.fillMaxWidth(0.42f).height(10.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchSelectionBar(
    count: Int,
    onClear: () -> Unit,
    onPlay: () -> Unit,
    onQueue: () -> Unit,
) {
    Surface(color = Surface2, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("$count selected", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            TextButton(onClick = onClear) { Text("Clear", color = Dim) }
            TextButton(onClick = onQueue) { Text("Queue") }
            Button(onClick = onPlay, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) { Text("Play") }
        }
    }
}

@Composable
fun SearchScreen(vm: PlayerVM, searchVm: SearchViewModel = viewModel()) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rustym_settings", android.content.Context.MODE_PRIVATE) }
    val state by searchVm.searchScreenState.collectAsStateWithLifecycle()
    val uiState by searchVm.searchScreenUIState.collectAsStateWithLifecycle()
    val browseCards by searchVm.browseCards.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    fun clearSearchFocus() {
        focusManager.clearFocus()
        keyboard?.hide()
    }
    var placeholderIndex by remember { mutableIntStateOf(0) }
    val selectedIds = remember { mutableStateMapOf<String, Boolean>() }
    var browseExpanded by remember { mutableStateOf(false) }
    val resultsListState = rememberLazyListState()
    val resultsGridState = rememberLazyGridState()
    // Recent searches are stored as JSON, so any text (including "|") is safe.
    var recent by remember {
        mutableStateOf(
            runCatching {
                val raw = prefs.getString("recent_searches", "") ?: ""
                if (raw.trimStart().startsWith("[")) {
                    val arr = org.json.JSONArray(raw)
                    (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
                } else raw.split("|").filter { it.isNotBlank() }
            }.getOrDefault(emptyList())
        )
    }
    var trending by remember { mutableStateOf<List<Track>?>(null) }

    fun saveRecent(q: String) {
        val key = q.lowercase()
        val list = (listOf(q) + recent.filter { it.lowercase() != key }).take(20)
        recent = list
        prefs.edit().putString("recent_searches", org.json.JSONArray(list).toString()).apply()
    }

    fun forgetRecent(q: String) {
        val list = recent.filterNot { it == q }
        recent = list
        prefs.edit().putString("recent_searches", org.json.JSONArray(list).toString()).apply()
    }

    fun clearRecent() {
        recent = emptyList()
        prefs.edit().remove("recent_searches").apply()
    }

    fun onQueryChange(text: String) {
        val changed = text != query
        query = text
        if (!changed) return
        selectedIds.clear()
        if (text.isBlank()) {
            submittedQuery = ""
            searchVm.clearResults()
        } else {
            searchVm.suggest(text)
        }
    }

    fun dismissSearch() {
        keyboard?.hide()
        if (query.trim() != submittedQuery) {
            selectedIds.clear()
            if (submittedQuery.isEmpty()) {
                query = ""
                searchVm.clearResults()
            } else {
                query = submittedQuery
            }
        }
    }

    fun clearSearch() {
        query = ""
        submittedQuery = ""
        selectedIds.clear()
        searchVm.clearResults()
        focusRequester.requestFocus()
    }

    fun toggleSelected(t: Track) {
        if (selectedIds[t.id] == true) selectedIds.remove(t.id) else selectedIds[t.id] = true
    }

    fun doSearch(q: String = query) {
        if (q.isEmpty()) return
        query = q
        submittedQuery = q
        clearSearchFocus()
        selectedIds.clear()
        saveRecent(q)
        searchVm.search(q)
        scope.launch {
            resultsListState.scrollToItem(0)
            resultsGridState.scrollToItem(0)
        }
    }

    fun selectTab(type: SearchType) {
        selectedIds.clear()
        searchVm.setSearchType(type)
        scope.launch {
            resultsListState.scrollToItem(0)
            resultsGridState.scrollToItem(0)
        }
    }

    fun onCardClick(card: SearchCard) {
        when (card.kind) {
            "Song", "Video" -> { clearSearchFocus(); vm.playOne(card.asTrack) }
            "Album", "Playlist", "Podcast" -> { clearSearchFocus(); vm.openPlaylist(card.asPlaylist) }
            // Search the artist and show the All tab, so the result is not the same Artists grid again.
            "Artist" -> { selectTab(SearchType.ALL); doSearch(card.title) }
            "Mood" -> doSearch(card.title)
        }
    }

    // Prefetch first few tracks when search results arrive.
    LaunchedEffect(uiState, state.topSongs, state.searchSongsResult) {
        if (uiState is SearchViewModel.SearchScreenUIState.Success) {
            val prefetch = (state.topSongs + state.searchSongsResult.take(2)).distinctBy { it.id }
            if (prefetch.isNotEmpty()) vm.prefetchTracks(prefetch)
        }
    }

    // After rotation, repeat the last search if ViewModel is empty.
    LaunchedEffect(Unit) {
        if (submittedQuery.isNotBlank() && searchVm.activeQuery != submittedQuery && uiState is SearchViewModel.SearchScreenUIState.Empty) {
            doSearch(submittedQuery)
        }
    }

    // Close an opened album/playlist when the user leaves Search.
    DisposableEffect(Unit) { onDispose { vm.closePlaylist() } }

    // Clear focus when the app goes to the background, so the keyboard does not reopen on return.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) clearSearchFocus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real YouTube Music mood/genre categories for the browse grid.
    LaunchedEffect(Unit) {
        searchVm.loadMoodCategoriesIfNeeded()
    }

    // Trending picks for the idle/explore state.
    LaunchedEffect(Unit) {
        if (trending == null) {
            trending = withContext(Dispatchers.IO) { runCatching { Yt.search("top songs this week").take(12) }.getOrNull() }
        }
    }

    // Cycle the placeholder text while idle.
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            if (query.isBlank()) placeholderIndex = (placeholderIndex + 1) % SearchPlaceholders.size
        }
    }

    val isLoading = uiState is SearchViewModel.SearchScreenUIState.Loading
    val errorMsg = (uiState as? SearchViewModel.SearchScreenUIState.Error)?.message

    Box(Modifier.fillMaxSize()) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val browseCols = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }
        val horizontal = if (wide) 24.dp else 16.dp

        Column(Modifier.fillMaxSize().background(Bg)) {
            val panelOpen = query.isNotBlank() && query != submittedQuery
            val showResults = submittedQuery.isNotBlank() && !panelOpen
            SearchInputField(
                value = query,
                onValueChange = { onQueryChange(it) },
                placeholder = SearchPlaceholders[placeholderIndex],
                panelOpen = panelOpen,
                horizontal = horizontal,
                focusRequester = focusRequester,
                onBack = { dismissSearch() },
                onClear = { clearSearch() },
                onSubmit = { doSearch() },
            )
            if (isLoading && showResults) LinearProgressIndicator(Modifier.fillMaxWidth().height(3.dp), color = Accent)

            when {
                panelOpen -> Box(Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(state.suggestYTItems.distinctBy { it.kind to it.id }, key = { "${it.kind}-${it.id}" }) { card ->
                            val playable = card.kind == "Song" || card.kind == "Video"
                            SuggestItemRow(
                                card,
                                isFav = if (playable) vm.isFavorite(card.asTrack.id) else false,
                                isCurrent = if (playable) vm.current?.id == card.asTrack.id else false,
                                onClick = { onCardClick(card) },
                                onFav = { if (playable) vm.toggleFavorite(card.asTrack) },
                                onQueue = if (playable) { { vm.addToQueue(card.asTrack) } } else null,
                                onPlayNext = if (playable) { { vm.playNext(card.asTrack) } } else null,
                            )
                        }
                        item {
                            Spacer(Modifier.height(8.dp))
                        }
                        items(state.suggestQueries, key = { "s-$it" }) { suggestion ->
                            Row(
                                Modifier.fillMaxWidth().clickable { doSearch(suggestion) }.padding(horizontal = horizontal, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Search, null, Modifier.size(20.dp), tint = Dim)
                                Text(suggestion, Modifier.weight(1f).padding(start = 12.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                IconButton(onClick = { query = suggestion; searchVm.suggest(suggestion); focusRequester.requestFocus() }) {
                                    Icon(Icons.Filled.ArrowOutward, "Use suggestion", Modifier.size(16.dp), tint = Dim)
                                }
                            }
                        }
                        if (state.suggestYTItems.isEmpty() && state.suggestQueries.isEmpty()) {
                            item {
                                Row(
                                    Modifier.fillMaxWidth().clickable { doSearch() }.padding(horizontal = horizontal, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Search, null, Modifier.size(20.dp), tint = Accent)
                                    Text("Search for \"$query\"", Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge, color = Accent)
                                }
                            }
                        }
                    }
                }
                showResults -> {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = horizontal, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchType.entries.forEach { type ->
                            SearchTabChip(type.label, SearchTab(type.label), type == state.searchType) { selectTab(type) }
                        }
                    }
                    PullToRefreshBox(
                        isRefreshing = isLoading,
                        onRefresh = { doSearch(submittedQuery) },
                        modifier = Modifier.weight(1f),
                    ) {
                        when {
                            isLoading -> SearchPlaceholder()
                            errorMsg != null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    EmptyNote("Search failed: $errorMsg")
                                    TextButton(onClick = { doSearch(submittedQuery) }) { Text("Retry", color = Accent) }
                                }
                            }
                            !state.hasResults() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                                EmptyNote("Nothing found for \"$submittedQuery\".")
                            }
                            state.searchType == SearchType.ALL -> {
                                val selectionActive = selectedIds.isNotEmpty()
                                val selectedTracks = state.rowTracks().filter { selectedIds[it.id] == true }
                                LazyColumn(
                                    state = resultsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                ) {
                                    if (selectionActive) item {
                                        SearchSelectionBar(
                                            selectedTracks.size,
                                            onClear = { selectedIds.clear() },
                                            onPlay = { clearSearchFocus(); vm.play(selectedTracks, 0); selectedIds.clear() },
                                            onQueue = { selectedTracks.forEach { vm.addToQueue(it) }; selectedIds.clear() },
                                        )
                                    }
                                    val top = state.top
                                    if (top != null && (top.kind == "Song" || top.kind == "Album" || top.kind == "Artist")) item {
                                        TopSearchResultCard(
                                            top,
                                            subtitle = state.topSubtitle.ifEmpty { top.subtitle },
                                            songs = state.topSongs,
                                            onClick = { onCardClick(it) },
                                            onPlay = { c ->
                                                when (c.kind) {
                                                    "Song" -> { clearSearchFocus(); vm.playOne(c.asTrack) }
                                                    "Album" -> { clearSearchFocus(); vm.openPlaylist(c.asPlaylist) }
                                                    "Artist" -> if (state.topSongs.isNotEmpty()) { clearSearchFocus(); vm.play(state.topSongs, 0) } else onCardClick(c)
                                                    else -> onCardClick(c)
                                                }
                                            },
                                            onPlaySong = { clearSearchFocus(); vm.playOne(it) },
                                            onPlayNextSong = { vm.playNext(it) },
                                            onQueueSong = { vm.addToQueue(it) },
                                            onFavSong = { vm.toggleFavorite(it) },
                                            isFavSong = { t -> vm.isFavorite(t.id) },
                                            isCurrentSong = { t -> vm.current?.id == t.id },
                                        )
                                    }
                                    val allSongs = state.searchSongsResult.take(SearchScreenState.ALL_SONGS)
                                    if (allSongs.isNotEmpty()) {
                                        item {
                                            SearchSectionHeader("Songs", Modifier.padding(horizontal = horizontal)) {
                                                SearchHeaderAction("See all") { selectTab(SearchType.SONGS) }
                                            }
                                        }
                                        itemsIndexed(allSongs, key = { i, t -> "all-song-$i-${t.id}" }) { i, t ->
                                            val selected = selectedIds[t.id] == true
                                            SearchSongRow(
                                                t,
                                                vm.current?.id == t.id,
                                                vm.isFavorite(t.id),
                                                onClick = { if (selectionActive) toggleSelected(t) else { clearSearchFocus(); vm.play(state.searchSongsResult, i) } },
                                                onFav = { vm.toggleFavorite(t) },
                                                onQueue = { vm.addToQueue(t) },
                                                onPlayNext = { vm.playNext(t) },
                                                selected = selected,
                                                onLongClick = { toggleSelected(t) },
                                            )
                                        }
                                    }
                                    if (state.searchAlbumsResult.isNotEmpty()) item {
                                        SearchShelf("Albums", state.searchAlbumsResult, ::onCardClick) { selectTab(SearchType.ALBUMS) }
                                    }
                                    if (state.searchArtistsResult.isNotEmpty()) item {
                                        SearchShelf("Artists", state.searchArtistsResult, ::onCardClick) { selectTab(SearchType.ARTISTS) }
                                    }
                                    if (state.searchVideosResult.isNotEmpty()) item {
                                        SearchVideoShelf("Videos", state.searchVideosResult, { clearSearchFocus(); vm.playOne(it) }) { selectTab(SearchType.VIDEOS) }
                                    }
                                    if (state.searchPlaylistsResult.isNotEmpty()) item {
                                        SearchShelf("Playlists", state.searchPlaylistsResult, ::onCardClick) { selectTab(SearchType.PLAYLISTS) }
                                    }
                                }
                            }
                            state.searchType == SearchType.SONGS -> {
                                val selectionActive = selectedIds.isNotEmpty()
                                val selectedTracks = state.searchSongsResult.filter { selectedIds[it.id] == true }
                                LazyColumn(
                                    state = resultsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                ) {
                                    if (selectionActive) item {
                                        SearchSelectionBar(
                                            selectedTracks.size,
                                            onClear = { selectedIds.clear() },
                                            onPlay = { clearSearchFocus(); vm.play(selectedTracks, 0); selectedIds.clear() },
                                            onQueue = { selectedTracks.forEach { vm.addToQueue(it) }; selectedIds.clear() },
                                        )
                                    }
                                    itemsIndexed(state.searchSongsResult, key = { i, t -> "song-$i-${t.id}" }) { i, t ->
                                        val selected = selectedIds[t.id] == true
                                        SearchSongRow(
                                            t,
                                            vm.current?.id == t.id,
                                            vm.isFavorite(t.id),
                                            onClick = { if (selectionActive) toggleSelected(t) else { clearSearchFocus(); vm.play(state.searchSongsResult, i) } },
                                            onFav = { vm.toggleFavorite(t) },
                                            onQueue = { vm.addToQueue(t) },
                                            onPlayNext = { vm.playNext(t) },
                                            selected = selected,
                                            onLongClick = { toggleSelected(t) },
                                        )
                                    }
                                }
                            }
                            state.searchType == SearchType.VIDEOS -> {
                                val selectionActive = selectedIds.isNotEmpty()
                                val selectedTracks = state.searchVideosResult.filter { selectedIds[it.id] == true }
                                LazyColumn(
                                    state = resultsListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                ) {
                                    if (selectionActive) item {
                                        SearchSelectionBar(
                                            selectedTracks.size,
                                            onClear = { selectedIds.clear() },
                                            onPlay = { clearSearchFocus(); vm.play(selectedTracks, 0); selectedIds.clear() },
                                            onQueue = { selectedTracks.forEach { vm.addToQueue(it) }; selectedIds.clear() },
                                        )
                                    }
                                    itemsIndexed(state.searchVideosResult, key = { i, t -> "vid-$i-${t.id}" }) { i, t ->
                                        val selected = selectedIds[t.id] == true
                                        SearchSongRow(
                                            t,
                                            vm.current?.id == t.id,
                                            vm.isFavorite(t.id),
                                            onClick = { if (selectionActive) toggleSelected(t) else { clearSearchFocus(); vm.play(state.searchVideosResult, i) } },
                                            onFav = { vm.toggleFavorite(t) },
                                            onQueue = { vm.addToQueue(t) },
                                            onPlayNext = { vm.playNext(t) },
                                            selected = selected,
                                            onLongClick = { toggleSelected(t) },
                                        )
                                    }
                                }
                            }
                            else -> {
                                val cards = when (state.searchType) {
                                    SearchType.ALBUMS -> state.searchAlbumsResult
                                    SearchType.ARTISTS -> state.searchArtistsResult
                                    SearchType.PLAYLISTS -> state.searchPlaylistsResult
                                    SearchType.PODCASTS -> state.searchPodcastsResult
                                    else -> emptyList()
                                }
                                val cols = state.searchType.gridColumns(wide)
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(cols),
                                    state = resultsGridState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = horizontal, vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    gridItems(cards.distinctBy { it.kind to it.id }, key = { "${it.kind}-${it.id}" }) { card ->
                                        SearchCardTile(card, { onCardClick(card) }, circular = card.kind == "Artist", modifier = Modifier.fillMaxWidth())
                                    }
                                }
                            }
                        }
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    if (recent.isNotEmpty()) {
                        item(key = "recent-header") {
                            SearchSectionHeader("Recent searches", Modifier.padding(horizontal = horizontal)) {
                                SearchHeaderAction("Clear", color = Dim, onClick = { clearRecent() })
                            }
                        }
                        item(key = "recent-row") {
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = horizontal),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(recent, key = { "recent-$it" }) { q ->
                                    SearchChip(q, { doSearch(q) }, { forgetRecent(q) })
                                }
                            }
                        }
                    }
                    item(key = "browse-header") {
                        SearchSectionHeader("Browse", Modifier.padding(horizontal = horizontal)) {
                            if (browseCards.size > browseCols * 2) {
                                SearchHeaderAction(if (browseExpanded) "Show less" else "See all") { browseExpanded = !browseExpanded }
                            }
                        }
                    }
                    item(key = "browse-grid") {
                        val cols = browseCols
                        val limit = browseCols * 2
                        val cards = if (browseExpanded) browseCards else browseCards.take(limit)
                        if (cards.isNotEmpty()) {
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = horizontal),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                cards.chunked(cols).forEachIndexed { rowIndex, rowCards ->
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        rowCards.forEachIndexed { colIndex, card ->
                                            val index = rowIndex * cols + colIndex
                                            BrowseTile(
                                                label = card.title,
                                                icon = BrowseIcons[index % BrowseIcons.size],
                                                thumb = card.thumb,
                                                onClick = { doSearch(card.title) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(cols - rowCards.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "trending-header") {
                        SearchSectionHeader("Trending now", Modifier.padding(horizontal = horizontal))
                    }
                    val tr = trending
                    if (tr == null) {
                        item(key = "trending-loading") {
                            Box(Modifier.fillMaxWidth().padding(20.dp), Alignment.Center) {
                                CircularProgressIndicator(color = Accent, modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                            }
                        }
                    } else {
                        itemsIndexed(tr, key = { i, t -> "tr-$i-${t.id}" }) { i, t ->
                            TrendingRow(
                                t,
                                isCurrent = vm.current?.id == t.id,
                                isFav = vm.isFavorite(t.id),
                                onClick = { vm.play(tr, i) },
                                onFav = { vm.toggleFavorite(t) },
                                onQueue = { vm.addToQueue(t) },
                            )
                        }
                    }
                }
            }
        }
    }
    if (vm.openedPlaylist != null) SearchPlaylistOverlay(vm) { vm.closePlaylist() }
    }
}

/** Full-screen album / playlist page opened from a Search result, with its tracks. */
@Composable
private fun SearchPlaylistOverlay(vm: PlayerVM, onClose: () -> Unit) {
    val p = vm.openedPlaylist ?: return
    BackHandler(onBack = onClose)
    // Block touches on empty areas so they do not reach the Search screen behind.
    Box(Modifier.fillMaxSize().background(Bg).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, "Back", Modifier.size(28.dp)) }
                Text(
                    if (p.browseId.startsWith("MPRE")) "Album" else "Playlist",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.shadow(10.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))) {
                    Art(p.thumb, 104.dp, corner = 14.dp, thumbPx = 360)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        p.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (p.sub.isNotBlank()) {
                        Text(p.sub, color = Dim, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            YtState(vm, vm.openedTracks, retry = { vm.openPlaylist(p) }) { list ->
                TrackList(vm, list, "This playlist is empty.", sourceId = p.browseId, sourceName = p.title)
            }
        }
    }
}

// ---------------------------------------------------------------- Account

@Composable
fun AccountButton(vm: PlayerVM, onLogin: () -> Unit, onOpenSettings: () -> Unit = {}) {
    val acc = vm.account
    if (acc == null) {
        TextButton(onClick = onLogin) { Text("Sign in", color = Accent) }
    } else {
        Art(acc.photo, 40.dp, modifier = Modifier.clickable { onOpenSettings() }, corner = 20.dp)
    }
}

// ---------------------------------------------------------------- Library

data class LibTab(val label: String, val icon: ImageVector)

private val LibTabFavourites = LibTab("Liked songs", Icons.Filled.Favorite)
private val LibTabRecent = LibTab("Recent", Icons.Filled.History)
private val LibTabPlaylists = LibTab("Playlists", Icons.Filled.QueueMusic)
private val LibTabStats = LibTab("Stats", Icons.Filled.BarChart)

private val allLibTabs = listOf(LibTabFavourites, LibTabRecent, LibTabPlaylists, LibTabStats)

/** A tappable card for one Library section. The selected card is tinted with the accent colour. */
@Composable
private fun LibTabCard(label: String, icon: ImageVector, sub: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .width(124.dp)
            .clip(shape)
            .background(if (selected) Accent.copy(alpha = 0.14f) else Surface1)
            .border(1.5.dp, if (selected) Accent else Surface2, shape)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier.size(36.dp).background(if (selected) Accent else Surface2, CircleShape),
            Alignment.Center,
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = if (selected) OnAccent else Dim)
        }
        Text(
            label, Modifier.padding(top = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) Accent else MaterialTheme.colorScheme.onSurface,
        )
        Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Dim, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun LibraryScreen(vm: PlayerVM) {
    val context = LocalContext.current
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    val entries = allLibTabs
    val tab = entries[tabIndex.coerceIn(0, entries.size - 1)]
    var pendingDelete by remember { mutableStateOf<String?>(null) }
    var pendingYtDelete by remember { mutableStateOf<PlaylistCard?>(null) }

    LaunchedEffect(tab, vm.account) {
        if (tab == LibTabFavourites) vm.loadLiked()
        if (tab == LibTabPlaylists) { vm.loadPlaylists(); vm.loadLocalPlaylists() }
    }
    // leaving the Playlists tab closes an opened playlist
    LaunchedEffect(tab) { if (tab != LibTabPlaylists) { vm.closePlaylist(); vm.closeLocalPlaylist() } }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Library", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        }
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val tabs = entries
            tabs.forEach { it ->
                val (label, icon, sub) = when {
                    it == LibTabFavourites -> Triple("Liked songs", Icons.Filled.Favorite, "${vm.favorites.size} songs")
                    it == LibTabRecent -> Triple("Recent", Icons.Filled.History, "${vm.recent.size} songs")
                    it == LibTabPlaylists -> Triple("Playlists", Icons.Filled.QueueMusic, vm.playlists?.let { l -> "${l.size} playlists" } ?: "YouTube Music")
                    it == LibTabStats -> Triple("Stats", Icons.Filled.BarChart, "Your listening")
                    else -> Triple("Library", Icons.Filled.Favorite, "")
                }
                LibTabCard(label, icon, sub, selected = tab == it) { tabIndex = entries.indexOf(it) }
            }
        }

        when {
            tab == LibTabFavourites -> if (vm.account == null) {
                TrackList(vm, vm.favorites, "Songs you like show up here. Sign in from Settings to sync YouTube Music likes.")
            } else {
                YtState(vm, vm.liked, retry = { vm.loadLiked(force = true) }) { _ ->
                    TrackList(vm, vm.favorites, "Songs you like show up here. Sign in from Settings to sync YouTube Music likes.")
                }
            }
            tab == LibTabRecent -> TrackList(vm, vm.recent, "Songs you play show up here.", clearable = true)
            tab == LibTabStats -> StatsPanel(vm)
            tab == LibTabPlaylists -> when {
                vm.localOpenedName != null -> {
                    Column(Modifier.fillMaxSize()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                            IconButton(onClick = vm::closeLocalPlaylist) { Icon(Icons.Filled.KeyboardArrowDown, "Back", Modifier.rotate(90f)) }
                            Text(vm.localOpenedName.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { shareLocalPlaylist(context, vm, vm.localOpenedName.orEmpty()) }) {
                                Icon(Icons.Filled.Share, "Share playlist", tint = Dim)
                            }
                            IconButton(onClick = { pendingDelete = vm.localOpenedName.orEmpty() }) {
                                Icon(Icons.Filled.Delete, "Delete playlist", tint = Dim)
                            }
                        }
                        TrackList(vm, vm.localOpenedTracks, "No songs from this playlist matched - try another.")
                    }
                }
                vm.account == null -> SpotifyPlaylistsView(vm, signedIn = false, onDeleteRequest = { pendingDelete = it }, onYtDeleteRequest = { pendingYtDelete = it }, onShareLocal = { shareLocalPlaylist(context, vm, it) })
                vm.openedPlaylist != null -> {
                    val p = vm.openedPlaylist!!
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                        IconButton(onClick = vm::closePlaylist) { Icon(Icons.Filled.KeyboardArrowDown, "Back", Modifier.rotate(90f)) }
                        Text(p.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { shareYoutubePlaylist(context, p) }) {
                            Icon(Icons.Filled.Share, "Share playlist", tint = Dim)
                        }
                        IconButton(onClick = { pendingYtDelete = p }) {
                            Icon(Icons.Filled.Delete, "Remove playlist", tint = Dim)
                        }
                    }
                    YtState(vm, vm.openedTracks, retry = { vm.openPlaylist(p) }) { list ->
                        TrackList(vm, list, "This playlist is empty.", sourceId = p.browseId, sourceName = p.title)
                    }
                }
                else -> SpotifyPlaylistsView(vm, signedIn = true, onDeleteRequest = { pendingDelete = it }, onYtDeleteRequest = { pendingYtDelete = it }, onShareLocal = { shareLocalPlaylist(context, vm, it) })
            }
        }
    }
    pendingDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete playlist?") },
            text = { Text("\"$name\" will be removed from this device. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteLocalPlaylist(name); pendingDelete = null }) {
                    Text("Delete", color = Accent)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = Dim) } },
        )
    }
    pendingYtDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingYtDelete = null },
            title = { Text("Remove playlist?") },
            text = { Text("\"${card.title}\" will be deleted from your YouTube Music library if you own it, or removed from your library if it is saved from someone else.") },
            confirmButton = {
                TextButton(onClick = { vm.deleteYoutubePlaylist(card); pendingYtDelete = null }) {
                    Text("Remove", color = Accent)
                }
            },
            dismissButton = { TextButton(onClick = { pendingYtDelete = null }) { Text("Cancel", color = Dim) } },
        )
    }
}

/** Builds the text to share for an imported playlist: its original link, or its song list. */
private fun shareLocalPlaylist(context: android.content.Context, vm: PlayerVM, name: String) {
    val url = vm.localPlaylistUrl(name)
    val tracks = vm.localPlaylists.firstOrNull { it.first == name }?.second.orEmpty()
    val text = if (url.isNotBlank()) {
        "$name\n$url"
    } else {
        buildString {
            append(name).append('\n')
            tracks.take(50).forEach { t ->
                append(t.title)
                if (t.artist.isNotBlank()) append(" — ${t.artist}")
                if (!t.isLocal) append("\n${com.rustym.mobile.data.WATCH_URL}${t.id}")
                append('\n')
            }
        }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Share playlist")) }
}

/** Shares a YouTube Music playlist link. */
private fun shareYoutubePlaylist(context: android.content.Context, c: PlaylistCard) {
    val id = c.browseId.removePrefix("VL")
    val url = if (c.browseId.startsWith("MPRE")) "https://music.youtube.com/playlist?list=${c.browseId}"
    else "https://music.youtube.com/playlist?list=$id"
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, c.title)
        putExtra(Intent.EXTRA_TEXT, "${c.title}\n$url")
    }
    runCatching { context.startActivity(Intent.createChooser(send, "Share playlist")) }
}

/** Import cards (Spotify + YouTube) and locally imported playlists (+ YT playlists when signed in). */
@Composable
private fun SpotifyPlaylistsView(
    vm: PlayerVM,
    signedIn: Boolean,
    onDeleteRequest: (String) -> Unit,
    onYtDeleteRequest: (PlaylistCard) -> Unit,
    onShareLocal: (String) -> Unit,
) {
    val context = LocalContext.current
    LazyColumn(Modifier.fillMaxSize()) {
        item { SpotifyImportCard(vm) }
        item { YouTubeImportCard(vm) }
        if (vm.localPlaylists.isNotEmpty()) {
            item { SectionTitle("Your imported playlists") }
            items(vm.localPlaylists, key = { it.first }) { (name, tracks) ->
                val source = vm.localPlaylistSource(name)
                val origin = when (source) {
                    "Spotify" -> " · imported from Spotify"
                    "YouTube" -> " · imported from YouTube"
                    else -> ""
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp)).background(Surface1)
                        .clickable { vm.openLocalPlaylist(name) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.QueueMusic, null, Modifier.size(40.dp), tint = Accent)
                    Column(Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${tracks.size} songs$origin", color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onShareLocal(name) }) {
                        Icon(Icons.Filled.Share, "Share playlist", tint = Dim)
                    }
                    IconButton(onClick = { onDeleteRequest(name) }) {
                        Icon(Icons.Filled.Delete, "Delete playlist", tint = Dim)
                    }
                }
            }
        }
        if (!signedIn) {
            item { EmptyNote("Sign in with Google in Settings to browse your YouTube Music playlists too.") }
        } else {
            item { SectionTitle("YouTube Music") }
            item {
                YtState(vm, vm.playlists, retry = { vm.loadPlaylists(force = true) }) { list ->
                    if (list.isEmpty()) EmptyNote("No playlists found in your YouTube Music library.")
                    else Column {
                        list.forEach { c ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(16.dp)).background(Surface1)
                                    .clickable { vm.openPlaylist(c) }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Art(c.thumb, 52.dp)
                                Column(Modifier.weight(1f)) {
                                    Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(c.sub, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { shareYoutubePlaylist(context, c) }) {
                                    Icon(Icons.Filled.Share, "Share playlist", tint = Dim)
                                }
                                IconButton(onClick = { onYtDeleteRequest(c) }) {
                                    Icon(Icons.Filled.Delete, "Remove playlist", tint = Dim)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyImportCard(vm: PlayerVM) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    Surface(shape = RoundedCornerShape(18.dp), color = Surface1, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.QueueMusic, null, tint = OnAccent)
            }
            Column(Modifier.weight(1f)) {
                Text("Import Spotify playlist", style = MaterialTheme.typography.titleSmall)
                Text("Paste a share link - songs are matched on YouTube Music", color = Dim, style = MaterialTheme.typography.bodySmall)
                vm.importProgress?.let { p ->
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Accent)
                        Text(p, color = Accent, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            TextButton(onClick = {
                if (vm.importProgress == null) show = true
            }) { Text("Import", color = Accent) }
        }
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text("Import Spotify playlist") },
            text = {
                Column {
                    Text("Paste the playlist link you get from Spotify's Share button.", color = Dim, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        placeholder = { Text("https://open.spotify.com/playlist/…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = link.isNotBlank() && vm.importProgress == null,
                    onClick = { vm.importSpotifyPlaylist(link.trim()); show = false },
                ) { Text("Import", color = Accent) }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text("Cancel", color = Dim) } },
        )
    }
}

@Composable
private fun YouTubeImportCard(vm: PlayerVM) {
    var show by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    Surface(shape = RoundedCornerShape(18.dp), color = Surface1, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Surface2), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlaylistAdd, null, tint = Accent)
            }
            Column(Modifier.weight(1f)) {
                Text("Import YouTube playlist", style = MaterialTheme.typography.titleSmall)
                Text("Paste a YouTube or YouTube Music playlist link", color = Dim, style = MaterialTheme.typography.bodySmall)
                vm.importProgress?.let { p ->
                    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Accent)
                        Text(p, color = Accent, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            TextButton(onClick = { if (vm.importProgress == null) show = true }) { Text("Import", color = Accent) }
        }
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text("Import YouTube playlist") },
            text = {
                Column {
                    Text("Paste a YouTube or YouTube Music playlist link. Songs are saved on this device.", color = Dim, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = link,
                        onValueChange = { link = it },
                        placeholder = { Text("https://music.youtube.com/playlist?list=…") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = link.isNotBlank() && vm.importProgress == null,
                    onClick = { vm.importYoutubePlaylist(link.trim()); show = false },
                ) { Text("Import", color = Accent) }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text("Cancel", color = Dim) } },
        )
    }
}

@Composable
private fun StatsPanel(vm: PlayerVM) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Surface1).padding(16.dp)) {
                    Text("Listening time", color = Dim, style = MaterialTheme.typography.bodySmall)
                    val minutes = vm.totalListeningMs / 60_000L
                    Text(if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m", style = MaterialTheme.typography.headlineSmall, color = Accent)
                }
                Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Surface1).padding(16.dp)) {
                    Text("Tracked songs", color = Dim, style = MaterialTheme.typography.bodySmall)
                    Text("${vm.trackedSongCount}", style = MaterialTheme.typography.headlineSmall, color = Accent)
                }
            }
            SectionTitle("Most played", Modifier.padding(start = 0.dp, top = 12.dp))
        }
        if (vm.topPlayed.isEmpty()) item { EmptyNote("Play some music to build your listening stats.") }
        itemsIndexed(vm.topPlayed, key = { _, item -> item.first.id }) { i, item ->
            val (track, count) = item
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", color = Dim, modifier = Modifier.padding(end = 12.dp))
                Art(track.thumb, 44.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(track.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                }
                Text("$count plays", color = Accent, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Shows loading / error / retry around data fetched from the signed-in account. */
@Composable
private fun <T> YtState(vm: PlayerVM, data: T?, retry: () -> Unit, content: @Composable (T) -> Unit) {
    when {
        data != null -> content(data)
        vm.ytError != null -> Column(Modifier.padding(16.dp)) {
            Text(vm.ytError.orEmpty(), color = Dim)
            TextButton(onClick = retry) { Text("Retry", color = Accent) }
        }
        else -> Box(Modifier.fillMaxWidth().padding(32.dp), Alignment.Center) { CircularProgressIndicator(color = Accent) }
    }
}

@Composable
private fun TrackList(
    vm: PlayerVM,
    list: List<Track>,
    emptyText: String,
    clearable: Boolean = false,
    sourceId: String? = null,
    sourceName: String? = null,
) {
    if (list.isEmpty()) { EmptyNote(emptyText); return }
    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { vm.play(list, 0, sourceId, sourceName) }) { Text("Play all", color = Accent) }
        TextButton(onClick = { vm.play(list.shuffled(), 0, sourceId, sourceName) }) { Text("Shuffle", color = Accent) }
        if (clearable) TextButton(onClick = { vm.clearRecent() }) { Text("Clear", color = Dim) }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(list, key = { i, t -> "$i-${t.id}" }) { i, t ->
            TrackRow(t, vm.current?.id == t.id, vm.isFavorite(t.id), { vm.play(list, i, sourceId, sourceName) }, { vm.toggleFavorite(t) }, { vm.addToQueue(t) })
        }
    }
}

// ---------------------------------------------------------------- Mini player

/** Icon for an audio output-device type. */
private fun outputDeviceIcon(type: Int): ImageVector = when (type) {
    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> Icons.Filled.Bluetooth
    android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
    android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
    android.media.AudioDeviceInfo.TYPE_USB_DEVICE -> Icons.Filled.Headphones
    android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> Icons.Filled.Smartphone
    else -> Icons.Filled.Speaker
}

private fun outputDeviceLabel(type: Int): String = when (type) {
    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
    android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired headphones"
    android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headset"
    android.media.AudioDeviceInfo.TYPE_USB_HEADSET, android.media.AudioDeviceInfo.TYPE_USB_DEVICE -> "USB device"
    android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Phone earpiece"
    else -> "Phone speaker"
}

/** Shown before the Google flow: explains exactly what sign-in is for. */
@Composable
fun SignInNoticeDialog(onProceed: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign in with Google?") },
        text = {
            Column {
                Text("Rustym uses Google sign-in for one thing only:")
                Spacer(Modifier.height(6.dp))
                Text("• Fetching your YouTube Music liked songs", color = Dim)
                Text("• Your playlists and recommendations", color = Dim)
                Spacer(Modifier.height(6.dp))
                Text("No other personal information goes out of this app. Your session is stored encrypted on this device (Android Keystore), is never sent anywhere else, and is never seen by the developer.", color = Dim)
                Spacer(Modifier.height(6.dp))
                Text("You can also use Rustym fully without signing in - search, playback, local music and offline favourites all work.", color = Dim)
            }
        },
        confirmButton = { TextButton(onClick = onProceed) { Text("Continue", color = Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now", color = Dim) } },
    )
}

/** Lists the audio output devices (speaker, wired, Bluetooth, USB) attached to the phone. */
@Composable
private fun OutputDevicesDialog(vm: PlayerVM, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val am = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    fun currentDevices(): List<android.media.AudioDeviceInfo> {
        val wanted = setOf(
            android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
            android.media.AudioDeviceInfo.TYPE_USB_HEADSET,
            android.media.AudioDeviceInfo.TYPE_USB_DEVICE,
            android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            android.media.AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
        )
        return am.getDevices(android.media.AudioManager.GET_DEVICES_OUTPUTS).filter { it.type in wanted }.toList()
    }
    // Update the list live, so a headset connected while the dialog is open shows up.
    var devices by remember { mutableStateOf(currentDevices()) }
    DisposableEffect(am) {
        val callback = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out android.media.AudioDeviceInfo>?) {
                devices = currentDevices()
            }
            override fun onAudioDevicesRemoved(removed: Array<out android.media.AudioDeviceInfo>?) {
                devices = currentDevices()
            }
        }
        am.registerAudioDeviceCallback(callback, null)
        onDispose { am.unregisterAudioDeviceCallback(callback) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Output devices") },
        text = {
            Column {
                Text("Tap a device to route audio there", color = Dim, style = MaterialTheme.typography.bodySmall)
                Row(
                    Modifier.fillMaxWidth().clickable { vm.routeAudioTo(null); onDismiss() }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(outputDeviceIcon(android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER), null, Modifier.size(22.dp), tint = Accent)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text("Default (system)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Follow the system output", color = Dim, style = MaterialTheme.typography.bodySmall)
                    }
                }
                devices.forEach { d ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.routeAudioTo(d); onDismiss() }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(outputDeviceIcon(d.type), null, Modifier.size(22.dp), tint = Accent)
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(d.productName.ifBlank { outputDeviceLabel(d.type) }.toString(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(outputDeviceLabel(d.type), color = Dim, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
                    }
                    onDismiss()
                }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("Bluetooth settings", color = Accent)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = Accent) } },
    )
}

@Composable
fun MiniPlayer(vm: PlayerVM, onOpen: () -> Unit) {
    val t = vm.current ?: return
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(1L) }
    LaunchedEffect(t.id, vm.isPlaying) {
        while (true) {
            pos = vm.positionMs(); dur = vm.durationMs().coerceAtLeast(1L)
            delay(500)
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .pointerInput(vm) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, amount -> drag += amount },
                    onDragEnd = { if (drag < -48f) vm.next() else if (drag > 48f) vm.previous(); drag = 0f },
                    onDragCancel = { drag = 0f },
                )
            }
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(20.dp),
        color = Surface2.copy(alpha = if (ThemeStore.glassEffects) 0.82f else 1f),
        tonalElevation = 2.dp,
    ) {
        Column {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(t.thumb, 46.dp, corner = 12.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                Text(t.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Dim, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = vm::togglePlay) {
                Icon(if (vm.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (vm.isPlaying) "Pause" else "Play")
            }
            IconButton(onClick = vm::next) { Icon(Icons.Filled.SkipNext, "Next") }
        }
        LinearProgressIndicator(
            progress = { (pos.toFloat() / dur).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(2.dp).clip(RoundedCornerShape(2.dp)),
            color = Accent,
            trackColor = Color.Transparent,
            gapSize = 0.dp,
        )
        }
    }
}

// ---------------------------------------------------------------- Now playing

@Composable
private fun LyricsGapDots() {
    val transition = rememberInfiniteTransition(label = "lyrics-gap")
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(520, delayMillis = index * 170), repeatMode = RepeatMode.Reverse),
                label = "dot-$index",
            )
            Box(Modifier.size(7.dp).background(Accent.copy(alpha = alpha), CircleShape))
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun NowPlayingScreen(vm: PlayerVM, onClose: () -> Unit) {
    val t = vm.current
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(1L) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf(0f) }
    var showQueue by remember { mutableStateOf(false) }
    var showOutput by remember { mutableStateOf(false) }
    var showFx by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showAddTo by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Gesture tutorial: shown once per app version (after an update / first install).
    val versionCode = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt() }.getOrDefault(0)
    }
    val tutorialPrefs = remember { context.getSharedPreferences("rustym_settings", android.content.Context.MODE_PRIVATE) }
    var showTutorial by remember { mutableStateOf(!tutorialPrefs.getBoolean("np_tutorial_shown_$versionCode", false)) }
    val finishTutorial = {
        tutorialPrefs.edit().putBoolean("np_tutorial_shown_$versionCode", true).apply()
        showTutorial = false
    }

    LaunchedEffect(t?.id, vm.isPlaying) {
        while (true) {
            if (!dragging) { pos = vm.positionMs(); dur = vm.durationMs().coerceAtLeast(1L) }
            delay(400)
        }
    }

    // Block touches on empty areas so they do not reach the screen behind Now Playing.
    Box(Modifier.fillMaxSize().background(Bg).pointerInput(Unit) { detectTapGestures { } }) {
        if (t != null && t.thumb.isNotBlank()) {
            coil.compose.AsyncImage(model = t.thumb.thumbnailFor(360), contentDescription = null,
                modifier = Modifier.fillMaxSize().blur(80.dp).background(Bg.copy(alpha = 0.55f)),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop, alpha = 0.22f)
        }
        Column(Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = 20.dp)) {
        // Material 3 top app bar: collapse · Now Playing + context · headphones = output devices
        CenterAlignedTopAppBar(
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (showQueue) "Up next" else "Now Playing", color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (showQueue) vm.radioSource ?: "Your queue"
                        else vm.radioSource ?: vm.queue.takeIf { it.size > 1 }?.let { "Track ${vm.queueIndex + 1} of ${it.size}" } ?: "Rustym",
                        color = Dim,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onClose) { Icon(Icons.Filled.KeyboardArrowDown, "Close", Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onBackground) }
            },
            actions = {
                if (showQueue && vm.queue.size > vm.queueIndex + 1) {
                    IconButton(onClick = vm::clearUpNext) {
                        Icon(Icons.Filled.Delete, "Clear up next", Modifier.size(26.dp), tint = Accent)
                    }
                }
                IconButton(onClick = { showOutput = true }) {
                    Icon(Icons.Filled.Headphones, "Output devices", Modifier.size(26.dp), tint = Accent)
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
        )

        if (showQueue) {
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(vm.queue) { i, q ->
                    TrackRow(
                        q,
                        i == vm.queueIndex,
                        vm.isFavorite(q.id),
                        { vm.skipTo(i) },
                        { vm.toggleFavorite(q) },
                        onPlayNext = { vm.playNext(q) },
                        onRemove = if (i == vm.queueIndex) null else ({ vm.removeFromQueue(i) }),
                    )
                }
            }
        } else if (t != null) {
            // Album art scales to the space between the top bar and the song info,
            // so no dead gap is left above the card. Swipe left/right anywhere on the
            // card to change the song; swipe up/down on the art itself for volume.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // Old art size: the fixed 22 dp loading slot below still fits in the 36 dp margin.
                val artSize = minOf(maxWidth, maxHeight) - 36.dp
                var volumePct by remember { mutableStateOf<Int?>(null) }
                // Blink animation for the volume-zero hint (runs only when needed).
                val zeroPulse by rememberInfiniteTransition(label = "vol-zero").animateFloat(
                    initialValue = 0.3f, targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
                    label = "vol-zero-alpha",
                )
                LaunchedEffect(volumePct) {
                    // The zero-volume pill stays until the user swipes back up.
                    if (volumePct != null && volumePct != 0) { delay(1600); volumePct = null }
                }
                Box(
                    Modifier
                        .pointerInput(vm) {
                            var drag = 0f
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, amount -> drag += amount },
                                onDragEnd = {
                                    if (drag < -100f) vm.next() else if (drag > 100f) vm.previous()
                                    drag = 0f
                                },
                                onDragCancel = { drag = 0f },
                            )
                        },
                ) {
                    Box(
                        Modifier
                            .pointerInput(vm) {
                                val span = size.height.toFloat().coerceAtLeast(1f)
                                detectVerticalDragGestures(
                                    onVerticalDrag = { change, amount ->
                                        change.consume()
                                        volumePct = (vm.nudgeVolume(-amount / span * 1.5f) * 100).toInt()
                                    },
                                )
                            },
                    ) {
                        Art(t.thumb, artSize, corner = 26.dp, thumbPx = 800)
                        volumePct?.let { pct ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp)
                                    .graphicsLayer { alpha = if (pct == 0) zeroPulse else 1f },
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        when {
                                            pct == 0 -> Icons.Filled.VolumeOff
                                            pct < 50 -> Icons.Filled.VolumeDown
                                            else -> Icons.Filled.VolumeUp
                                        },
                                        null, Modifier.size(18.dp), tint = Color.White,
                                    )
                                    Text(if (pct == 0) "Volume is 0 · swipe up to increase" else "Volume $pct%", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
            var editLyrics by remember(t.id) { mutableStateOf(false) }
            val lyricLines = remember(vm.lyricsText) { vm.syncedLyricLines() }
            val plainLines = remember(vm.lyricsText) { vm.plainLyrics().lines().filter { it.isNotBlank() } }
            val activeIndex = vm.activeLyricIndex(pos)
            // Plain (unsynced) lyrics still show one line, roughly placed by progress.
            val plainIndex = if (lyricLines.isEmpty() && plainLines.isNotEmpty() && dur > 1L) {
                ((pos.toFloat() / dur).coerceIn(0f, 0.999f) * plainLines.size).toInt()
            } else -1
            val currentLine: String? = when {
                lyricLines.isNotEmpty() -> lyricLines.getOrNull(activeIndex.coerceAtLeast(0))?.second
                plainIndex >= 0 -> plainLines.getOrNull(plainIndex)
                else -> null
            }
            LaunchedEffect(t.id, activeIndex, plainIndex, vm.lyricsText, vm.lyricsSource, vm.lyricsEnabled) {
                vm.syncWidgetLyric(pos)
            }
            if (vm.lyricsEnabled) Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 2.dp, start = 4.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.CenterStart) {
                    when {
                        lyricLines.isNotEmpty() && activeIndex < 0 -> LyricsGapDots()
                        currentLine != null -> Text(
                            currentLine,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.pointerInput(t.id) { detectTapGestures(onLongPress = { editLyrics = true }) },
                        )
                    }
                }
                // Always available, so lyrics can be added to a song that has none.
                IconButton(onClick = { editLyrics = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.Edit, "Edit lyrics", Modifier.size(16.dp), tint = Dim)
                }
            }
            // title + artist on the left, favourite heart on the right (like Spotify / YT Music)
            // Single fixed line: long titles end with "…"; tap the title to scroll the full text.
            val fav = vm.isFavorite(t.id)
            var titleScroll by remember(t.id) { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 2.dp)) {
                    Text(
                        t.title,
                        style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .clickable { titleScroll = !titleScroll }
                            .then(if (titleScroll) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier),
                    )
                    Text(t.artist, color = Dim, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 3.dp))
                }
                IconButton(onClick = { vm.toggleFavorite(t) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        if (fav) "Remove from favourites" else "Add to favourites",
                        Modifier.size(28.dp), tint = if (fav) Accent else Dim,
                    )
                }
                IconButton(onClick = { showMore = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.MoreVert, "More", Modifier.size(24.dp), tint = Dim)
                    DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                        DropdownMenuItem(
                            text = { Text("Share song") },
                            leadingIcon = { Icon(Icons.Filled.Share, null, Modifier.size(20.dp)) },
                            onClick = {
                                showMore = false
                                val s = vm.current ?: return@DropdownMenuItem
                                val text = if (s.isLocal) "${s.title} — ${s.artist}"
                                    else "${s.title} — ${s.artist}\n${com.rustym.mobile.data.WATCH_URL}${s.id}"
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(send, "Share song"))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add to playlist") },
                            leadingIcon = { Icon(Icons.Filled.PlaylistAdd, null, Modifier.size(20.dp)) },
                            onClick = { showMore = false; showAddTo = true },
                        )
                    }
                }
            }
            if (vm.lyricsEnabled && editLyrics) {
                AlertDialog(
                    onDismissRequest = { editLyrics = false },
                    title = { Text("Lyrics") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = vm.lyricsText,
                                onValueChange = vm::saveLyrics,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("Paste plain lyrics or timestamped LRC lyrics…") },
                                minLines = 4, maxLines = 8,
                            )
                            Text("Synced format: [mm:ss.xx] lyric line", color = Dim, style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    confirmButton = { TextButton(onClick = { editLyrics = false }) { Text("Done", color = Accent) } },
                )
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Text("Nothing playing", color = Dim) }
        }

        // seek bar
        Slider(
            value = if (dragging) dragValue else (pos.toFloat() / dur).coerceIn(0f, 1f),
            onValueChange = { dragging = true; dragValue = it },
            onValueChangeFinished = { vm.seekTo((dragValue * dur).toLong()); pos = (dragValue * dur).toLong(); dragging = false },
            // slim, premium slider: hairline track with a small thumb
            thumb = {
                Box(Modifier.size(14.dp).clip(CircleShape).background(Accent))
            },
            track = { state ->
                val frac = state.value.coerceIn(0.004f, 1f)
                Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.CenterStart) {
                    Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Dim.copy(alpha = 0.25f)))
                    Box(Modifier.fillMaxWidth(frac).height(3.dp).clip(CircleShape).background(Accent))
                }
            },
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Text(fmtTime(if (dragging) (dragValue * dur).toLong() else pos), color = Dim, style = MaterialTheme.typography.bodySmall)
            Box(Modifier.weight(1f))
            Text(fmtTime(dur), color = Dim, style = MaterialTheme.typography.bodySmall)
        }

        // transport
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            // Material 3 tonal icon buttons give the pill shape, accent fill and ripple for free.
            FilledIconButton(onClick = vm::previous, modifier = Modifier.size(72.dp, 56.dp), shape = RoundedCornerShape(50)) {
                Icon(Icons.Filled.SkipPrevious, "Previous", Modifier.size(32.dp))
            }
            FilledIconButton(onClick = vm::togglePlay, modifier = Modifier.size(116.dp, 64.dp), shape = RoundedCornerShape(50)) {
                Icon(if (vm.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (vm.isPlaying) "Pause" else "Play", Modifier.size(36.dp))
            }
            FilledIconButton(onClick = vm::next, modifier = Modifier.size(72.dp, 56.dp), shape = RoundedCornerShape(50)) {
                Icon(Icons.Filled.SkipNext, "Next", Modifier.size(32.dp))
            }
        }
        // utility row: shuffle · speed · repeat
        Row(Modifier.fillMaxWidth().padding(top = 4.dp).offset(y = 8.dp), horizontalArrangement = Arrangement.spacedBy(30.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::toggleShuffle) { Icon(Icons.Filled.Shuffle, "Shuffle", tint = if (vm.shuffle) Accent else Dim) }
            IconButton(onClick = { showQueue = !showQueue }) { Icon(Icons.Filled.QueueMusic, "Queue", tint = if (showQueue) Accent else Dim) }
            IconButton(onClick = { showFx = true }, modifier = Modifier.size(26.dp)) { Icon(Icons.Filled.Tune, "Sound effects", Modifier.size(22.dp), tint = Dim) }
            val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
            AssistChip(onClick = { vm.updatePlaybackSpeed(speeds[(speeds.indexOf(vm.playbackSpeed).coerceAtLeast(0) + 1) % speeds.size]) }, label = { Text("${vm.playbackSpeed}x", color = Accent) })
            IconButton(onClick = vm::cycleRepeat) {
                Icon(
                    if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    "Repeat", tint = if (vm.repeatMode == Player.REPEAT_MODE_OFF) Dim else Accent,
                )
            }
        }
        Spacer(Modifier.size(32.dp))
        if (showOutput) OutputDevicesDialog(vm) { showOutput = false }
        if (showFx) SoundFxDialog { showFx = false }
        if (showAddTo) AddToPlaylistDialog(vm) { showAddTo = false }
        }
        if (showTutorial) NowPlayingTutorial(onDone = finishTutorial)
    }
}

/** Pick (or create) a local playlist to save the current song into. */
@Composable
private fun AddToPlaylistDialog(vm: PlayerVM, onDismiss: () -> Unit) {
    val t = vm.current
    if (t == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    LaunchedEffect(t.id) { vm.loadLocalPlaylists() }
    var newName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to playlist") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        placeholder = { Text("New playlist name") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    TextButton(
                        onClick = { vm.addToLocalPlaylist(newName.trim(), t); onDismiss() },
                        enabled = newName.isNotBlank(),
                    ) { Text("Create", color = Accent) }
                }
                if (vm.localPlaylists.isNotEmpty()) {
                    Text("Your playlists", color = Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                    Column(
                        Modifier
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        vm.localPlaylists.forEach { (name, tracks) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { vm.addToLocalPlaylist(name, t); onDismiss() }
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Art(tracks.firstOrNull()?.thumb ?: "", 40.dp, corner = 8.dp)
                                Text(name, modifier = Modifier.weight(1f).padding(start = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tracks.size}", color = Dim, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Accent) } },
    )
}

// ---- Sound effects: equalizer, bass boost, surround, 8D --------------------

private fun fmtDb(mb: Int): String = "%.1f dB".format(mb / 1000f)

/** Vertical slider for the equalizer bands (rotated M3 slider). */
@Composable
private fun VerticalSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            modifier = Modifier.width(150.dp).graphicsLayer { rotationZ = -90f },
        )
    }
}

/** The full sound-effects panel, shared by Settings and the Now Playing popover. */
@Composable
fun SoundControls() {
    val range = AudioFx.bandRange
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Equalizer", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (AudioFx.bandCount > 0) "Shape the sound across ${AudioFx.bandCount} bands"
                    else "Play a song to load the equalizer bands",
                    color = Dim, style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(checked = AudioFx.eqEnabled, onCheckedChange = { AudioFx.setEqualizerEnabled(it) })
        }
        if (AudioFx.eqEnabled && AudioFx.bandGains.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AudioFx.bandGains.forEachIndexed { band, gain ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 2.dp)) {
                        Text(fmtDb(gain), style = MaterialTheme.typography.labelSmall, color = Accent)
                        VerticalSlider(
                            value = gain.toFloat().coerceIn(range.first.toFloat(), range.second.toFloat()),
                            onValueChange = { AudioFx.setBandGain(band, it.toInt()) },
                            valueRange = range.first.toFloat()..range.second.toFloat(),
                            modifier = Modifier.width(44.dp).height(150.dp),
                            onValueChangeFinished = { AudioFx.persist() },
                        )
                        Text(AudioFx.bandLabels.getOrNull(band).orEmpty(), style = MaterialTheme.typography.labelSmall, color = Dim)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Bass boost", style = MaterialTheme.typography.titleSmall)
                Text("Deep low-end punch, up to +12 dB with a smooth limiter", color = Dim, style = MaterialTheme.typography.bodySmall)
            }
            Text("${AudioFx.bassPercent}%", color = Accent, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = AudioFx.bassPercent.toFloat(),
            onValueChange = { AudioFx.setBass(it.toInt()) },
            onValueChangeFinished = { AudioFx.persist() },
            valueRange = 0f..100f,
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Surround sound", style = MaterialTheme.typography.titleSmall)
                Text("Wider stereo with spacious side delay", color = Dim, style = MaterialTheme.typography.bodySmall)
            }
            Text("${AudioFx.surroundPercent}%", color = Accent, style = MaterialTheme.typography.labelLarge)
        }
        Slider(
            value = AudioFx.surroundPercent.toFloat(),
            onValueChange = { AudioFx.setSurround(it.toInt()) },
            onValueChangeFinished = { AudioFx.persist() },
            valueRange = 0f..100f,
        )
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("8D audio", style = MaterialTheme.typography.titleSmall)
                Text("The sound rotates around your head", color = Dim, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = AudioFx.eightD, onCheckedChange = { AudioFx.set8D(it) })
        }
    }
}

@Composable
private fun SoundFxDialog(onDismiss: () -> Unit) {
    // Full custom dialog instead of AlertDialog, so the equalizer and sliders get
    // enough width and height on every screen size. The content scrolls inside.
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.88f),
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Sound effects", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("Done", color = Accent) }
                }
                Column(
                    Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(top = 4.dp),
                ) {
                    SoundControls()
                }
            }
        }
    }
}

/** First-run coach marks for the new Now Playing gestures (once per app version). */
@Composable
private fun NowPlayingTutorial(onDone: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.74f))
            .pointerInput(Unit) { detectTapGestures { onDone() } },
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Welcome to Now Playing", color = Color.White, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text("Two new gestures on this screen", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            NowPlayingHint(Icons.Filled.SwipeLeft, "Swipe the card left / right", "Plays the next or previous song")
            NowPlayingHint(Icons.Filled.SwipeUp, "Swipe up / down on the album art", "Raises or lowers the volume")
            Button(
                onClick = onDone,
                modifier = Modifier.padding(top = 10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = OnAccent),
            ) { Text("Got it") }
        }
    }
}

@Composable
private fun NowPlayingHint(icon: ImageVector, title: String, sub: String) {
    Surface(shape = RoundedCornerShape(16.dp), color = Color.White.copy(alpha = 0.08f)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Accent), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), tint = OnAccent)
            }
            Column {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleSmall)
                Text(sub, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Startup prompt when a newer GitHub release exists. */
@Composable
fun UpdateAvailableDialog(release: Updater.Release, onOpen: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update available") },
        text = {
            Column {
                Text("Rustym ${release.tag.removePrefix("v")} is out. You are running an older version.", color = Dim)
                if (release.notes.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text("What's new:", style = MaterialTheme.typography.titleSmall)
                    Text(plainReleaseNotes(release.notes).take(600), color = Dim, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = onOpen) { Text("Open release page", color = Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Later", color = Dim) } },
    )
}

/** Message box that shows auto-update progress (check, download, install) and the result. */
@Composable
fun AutoUpdateProgressDialog(onClose: () -> Unit) {
    val busy = AutoUpdater.busy
    val message = AutoUpdater.status ?: if (busy) "Checking for updates…" else "Update finished."
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
        title = { Text(if (busy) "Updating Rustym" else "Rustym update") },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Accent)
                Text(message, color = Dim)
            }
        },
        confirmButton = {
            if (busy) {
                TextButton(onClick = onClose) { Text("Hide", color = Dim) }
            } else {
                TextButton(onClick = onClose) { Text("OK", color = Accent) }
            }
        },
    )
}

private val WhatsNewFallback = """
    • Swipe the Now Playing card left or right to change songs
    • Swipe up or down on the album art to change the volume
    • Lyrics can now be turned off in Settings
    • A cleaner Settings page
    • Rustym checks for updates automatically at startup
""".trimIndent()

/** Turns GitHub release markdown into readable dialog text. */
private fun plainReleaseNotes(md: String): String = md
    .replace(Regex("(?m)^#{1,6}\\s*"), "")
    .replace("**", "")
    .replace(Regex("(?m)^-{3,}\\s*$"), "")
    .replace(Regex("(?m)^\\s*\\*\\s*"), "• ")
    .replace("`", "")
    .replace(Regex("\\n{3,}"), "\n\n")
    .trim()

/** Shown once, on the first launch after an app update. */
@Composable
fun WhatsNewDialog(release: Updater.Release?, versionName: String, onDismiss: () -> Unit) {
    val notes = release?.notes?.takeIf { it.isNotBlank() }?.let { plainReleaseNotes(it) } ?: WhatsNewFallback
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What's new in Rustym $versionName") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).heightIn(max = 380.dp)) {
                Text(notes, color = Dim, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Nice!", color = Accent) } },
    )
}

/** Standalone "Updates" card: check GitHub releases + how-to-update instructions. */
@Composable
private fun UpdateCard() {
    val context = LocalContext.current
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull().orEmpty().ifBlank { "unknown" }
    }
    var checking by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var updateUrl by remember { mutableStateOf<String?>(null) }
    var showInfo by remember { mutableStateOf(false) }
    var canInstall by remember { mutableStateOf(context.packageManager.canRequestPackageInstalls()) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstall = context.packageManager.canRequestPackageInstalls()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    SettingsCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("App updates", style = MaterialTheme.typography.titleMedium)
                Text("Installed version: $versionName", color = Dim, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { showInfo = true }) {
                Icon(Icons.Filled.Info, "How to update", Modifier.size(20.dp), tint = Dim)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                if (checking) return@TextButton
                checking = true
                updateStatus = null
                scope.launch {
                    val rel = Updater.releases(1).firstOrNull()
                    checking = false
                    when {
                        rel == null ->
                            updateStatus = "Couldn't check for updates - check your connection."
                        Updater.isNewer(rel.tag, versionName) -> {
                            updateStatus = "New version ${rel.tag} is available!"
                            updateUrl = rel.url.ifBlank { "https://github.com/Jagan-Srinivasan/Rustym-Android/releases/latest" }
                        }
                        else -> updateStatus = "No new release - you're on the latest version ($versionName)."
                    }
                }
            }) { Text("Check for updates", color = Accent) }
            if (checking) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Accent)
            }
        }
        Divider(color = Surface2, thickness = 1.dp)
        // Hands-free updates: flip this on and Rustym checks, downloads and installs
        // every future update in the background.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Auto-update & install", style = MaterialTheme.typography.titleSmall)
                Text("Download and install updates automatically in the background", color = Dim, style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = AutoUpdater.enabled,
                onCheckedChange = { on ->
                    AutoUpdater.setEnabled(context, on)
                    if (on && !AutoUpdater.busy) scope.launch { AutoUpdater.run(context) }
                },
            )
        }
        AutoUpdater.status?.let { st ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (AutoUpdater.busy) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = Accent)
                Text(st, color = Dim, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (AutoUpdater.enabled && !canInstall) {
            TextButton(onClick = {
                runCatching {
                    context.startActivity(Intent(
                        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ))
                }
            }) { Text("Allow app installs", color = Accent) }
        }
        updateStatus?.let { st ->
            Text(st, color = if (st.startsWith("New")) Accent else Dim, style = MaterialTheme.typography.bodySmall)
            updateUrl?.let { url ->
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                }) { Text("Open release page", color = Accent) }
            }
        }
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("How to update Rustym") },
            text = {
                Column {
                    Text("1. Tap \"Check for updates\" above.")
                    Spacer(Modifier.height(4.dp))
                    Text("2. If a new version is found, tap \"Open release page\" - GitHub opens in your browser.")
                    Spacer(Modifier.height(4.dp))
                    Text("3. Download the Rustym.apk attached to that release.")
                    Spacer(Modifier.height(4.dp))
                    Text("4. Open the downloaded file and install it. If Android asks, allow \"Install unknown apps\" for your browser or file manager.")
                    Spacer(Modifier.height(8.dp))
                    Text("Updating keeps your favourites, history, settings and caches - nothing is lost.", color = Dim)
                }
            },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text("Got it", color = Accent) } },
        )
    }
}

// ---------------------------------------------------------------- Settings

/** Material 3 elevated card used for every settings section. */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = Surface1,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** Material 3 filter chips: pick-one options with native selection styling. */
@Composable
private fun SettingsChips(options: List<String>, selected: Int, enabled: Boolean = true, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, label ->
            FilterChip(
                selected = selected == i,
                enabled = enabled,
                onClick = { onSelect(i) },
                label = { Text(label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Surface2,
                    labelColor = MaterialTheme.colorScheme.onBackground,
                    selectedContainerColor = Accent,
                    selectedLabelColor = OnAccent,
                ),
            )
        }
    }
}

/** A settings row: title + subtitle on the left, a switch on the right. */
@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (enabled) MaterialTheme.colorScheme.onBackground else Dim)
            Text(subtitle, color = Dim, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
fun SettingsScreen(vm: PlayerVM, onLogin: () -> Unit) {
    val context = LocalContext.current
    var cacheSize by remember { mutableLongStateOf(0L) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var songStats by remember { mutableStateOf(0 to 0L) }
    var lyricStats by remember { mutableStateOf(0 to 0L) }
    val scope = rememberCoroutineScope()
    // Cache walks and SimpleCache queries are disk work - never do them on the main thread.
    fun measureCache() {
        scope.launch(Dispatchers.IO) {
            val dir = context.cacheDir
            fun size(f: java.io.File): Long = if (f.isDirectory) f.listFiles()?.sumOf(::size) ?: 0L else f.length()
            val temp = runCatching { size(dir) }.getOrDefault(0L)
            val songs = runCatching { AudioCache.cachedSongs() to AudioCache.cachedBytes() }.getOrDefault(0 to 0L)
            val lyrics = vm.lyricsStats()
            withContext(Dispatchers.Main) {
                cacheSize = temp
                songStats = songs
                lyricStats = lyrics
            }
        }
    }
    LaunchedEffect(Unit) { measureCache() }
    fun fmtBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
        else -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    }
    fun fmtListening(ms: Long): String {
        val mins = ms / 60_000
        val h = mins / 60
        val m = mins % 60
        return when {
            h > 0 -> "${h} h ${m} m"
            mins > 0 -> "$m min"
            else -> "Under a minute"
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(Modifier.padding(top = 24.dp, bottom = 4.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, color = Accent)
                Text("Make Rustym yours", color = Dim)
            }
        }

        // ---- Account ----
        item { SectionTitle("Account") }
        item {
            SettingsCard {
                val acc = vm.account
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (acc != null) {
                        Art(acc.photo, 48.dp, corner = 24.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(acc.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                            Text("YouTube Music connected", color = Dim, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { confirmSignOut = true }) { Text("Sign out", color = Dim) }
                    } else {
                        Icon(Icons.Filled.AccountCircle, null, Modifier.size(48.dp), tint = Accent)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text("Sign in with Google", style = MaterialTheme.typography.titleMedium)
                            Text("Sync your liked songs and playlists from YouTube Music", color = Dim, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = onLogin) { Text("Sign in", color = Accent) }
                    }
                }
            }
        }

        // ---- Appearance ----
        item { SectionTitle("Appearance") }
        item {
            SettingsCard {
                val dynamic = ThemeStore.useDynamicColors && android.os.Build.VERSION.SDK_INT >= 31
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                SettingsChips(AllPalettes.map { it.name }, AllPalettes.indexOfFirst { it.name == ThemeStore.palette.name }, enabled = !dynamic) { i -> ThemeStore.select(AllPalettes[i]) }
                if (dynamic) {
                    Text("Material You takes the theme and accent colours from your wallpaper. Turn it off to pick your own.", color = Dim, style = MaterialTheme.typography.bodySmall)
                }
                SettingsSwitchRow(
                    "Tint from cover art",
                    "Use the playing song's cover colour across the app",
                    ThemeStore.artworkTint,
                    ThemeStore::updateArtworkTint,
                )
                SettingsSwitchRow("Glass effects", "Use translucent player surfaces", ThemeStore.glassEffects, ThemeStore::updateGlassEffects)
                SettingsSwitchRow(
                    "Material You colours",
                    "Colours from your wallpaper (Android 12+)",
                    ThemeStore.useDynamicColors,
                    { ThemeStore.updateDynamicColors(it) },
                    enabled = android.os.Build.VERSION.SDK_INT >= 31,
                )
                SettingsSwitchRow(
                    "Violet Heart font",
                    "Use the Violet Heart font theme in Rustym (font by ${ThemeStore.VIOLET_HEART_FONT_CREATOR})",
                    ThemeStore.violetHeartFont,
                    ThemeStore::updateVioletHeartFont,
                )
                Text(
                    "Font: ${ThemeStore.VIOLET_HEART_FONT_NAME} · Creator: ${ThemeStore.VIOLET_HEART_FONT_CREATOR}",
                    color = Dim,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        // ---- Playback ----
        item { SectionTitle("Playback") }
        item {
            SettingsCard {
                SettingsSwitchRow(
                    "Autoplay",
                    "Keep the queue going with songs from YouTube radio",
                    vm.autoplay,
                    vm::updateAutoplay,
                )
                SettingsSwitchRow(
                    "Stop the music and close the app on exit",
                    "Closing Rustym stops playback instead of playing in the background",
                    vm.stopOnExit,
                    vm::updateStopOnExit,
                )
                Text("Playback speed", style = MaterialTheme.typography.titleMedium)
                val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
                SettingsChips(speeds.map { "${it}x" }, speeds.indexOfFirst { it == vm.playbackSpeed }.coerceAtLeast(0)) { i -> vm.updatePlaybackSpeed(speeds[i]) }
                Text("Skip fade: ${vm.crossfadeSeconds}s", color = Dim, style = MaterialTheme.typography.bodySmall)
                Slider(value = vm.crossfadeSeconds.toFloat(), onValueChange = { vm.setCrossfade(it.toInt()) }, onValueChangeFinished = { vm.saveCrossfade() }, valueRange = 0f..8f)
                Text("Sleep timer", style = MaterialTheme.typography.titleMedium)
                val sleep = listOf(0, 15, 30, 45, 60)
                SettingsChips(sleep.map { if (it == 0) "Off" else "${it}m" }, sleep.indexOf(vm.sleepTimerMinutes).coerceAtLeast(0)) { i -> vm.setSleepTimer(sleep[i]) }
                Text("Start screen", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                Text("Choose where Rustym opens", color = Dim, style = MaterialTheme.typography.bodySmall)
                val tabs = listOf("Home", "Search", "Device", "Library")
                SettingsChips(tabs, vm.startTab.coerceIn(0, tabs.lastIndex)) { i -> vm.chooseStartTab(i) }
            }
        }

        // ---- Lyrics ----
        item { SectionTitle("Lyrics") }
        item {
            SettingsCard {
                SettingsSwitchRow(
                    "Show lyrics",
                    "Fetch and display lyrics on the Now Playing screen",
                    vm.lyricsEnabled,
                    vm::updateLyricsEnabled,
                )
                Text("Sources: Unison, Better Lyrics, KuGou, LRCLIB, NetEase and Lyrics.ovh.", color = Dim, style = MaterialTheme.typography.bodySmall)
            }
        }

        // ---- Sound ----
        item { SectionTitle("Sound") }
        item {
            SettingsCard { SoundControls() }
        }

        // ---- Stats ----
        item { SectionTitle("Your stats") }
        item {
            SettingsCard {
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("${vm.trackedSongCount}", style = MaterialTheme.typography.headlineSmall, color = Accent)
                        Text("Different songs played", color = Dim, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(fmtListening(vm.totalListeningMs), style = MaterialTheme.typography.headlineSmall, color = Accent)
                        Text("Listening time", color = Dim, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Your most played songs live in Library > Stats.", color = Dim, style = MaterialTheme.typography.bodySmall)
            }
        }

        // ---- Data & storage ----
        item { SectionTitle("Data & storage") }
        item {
            SettingsCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Temporary cache", style = MaterialTheme.typography.titleMedium)
                        Text(fmtBytes(cacheSize), color = Accent, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        scope.launch(Dispatchers.IO) {
                            runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                            withContext(Dispatchers.Main) { measureCache() }
                        }
                    }) { Text("Clear", color = Accent) }
                    TextButton(onClick = { measureCache() }) { Text("Refresh", color = Dim) }
                }
                Divider(color = Surface2, thickness = 1.dp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Cached songs", style = MaterialTheme.typography.titleMedium)
                        Text("${songStats.first} songs · ${fmtBytes(songStats.second)} downloaded for offline",
                            color = if (songStats.first > 0) Accent else Dim, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = {
                        scope.launch(Dispatchers.IO) {
                            runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                            AudioCache.clear(keepKey = vm.current?.takeIf { !it.isLocal }?.id)
                            withContext(Dispatchers.Main) { measureCache() }
                        }
                    }) { Text("Clear", color = Accent) }
                }
                Divider(color = Surface2, thickness = 1.dp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Saved lyrics", style = MaterialTheme.typography.titleMedium)
                        Text("${lyricStats.first} lyrics cached · ${fmtBytes(lyricStats.second)} saved",
                            color = if (lyricStats.first > 0) Accent else Dim, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { vm.clearLyricsCache(); measureCache() }) { Text("Clear", color = Accent) }
                }
                Divider(color = Surface2, thickness = 1.dp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Listening history", style = MaterialTheme.typography.titleMedium)
                        Text("${vm.recent.size} recent songs on this device", color = Dim, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { vm.clearRecent() }) { Text("Clear", color = Dim) }
                }
                Divider(color = Surface2, thickness = 1.dp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Play statistics", style = MaterialTheme.typography.titleMedium)
                        Text("Play counts and total listening time", color = Dim, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { confirmReset = true }) { Text("Reset", color = Dim) }
                }
            }
        }

        // ---- About ----
        item { SectionTitle("About") }
        item {
            SettingsCard {
                Text("Rustym for Android", style = MaterialTheme.typography.titleMedium)
                val versionName = remember {
                    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
                        .getOrNull().orEmpty().ifBlank { "unknown" }
                }
                Text("Version $versionName · Music, without distractions.", color = Dim, style = MaterialTheme.typography.bodySmall)
                Text("Developed by Jagan Srinivasan", color = Dim, style = MaterialTheme.typography.bodySmall)

                val repo = "https://github.com/Jagan-Srinivasan/Rustym-Android"
                Text("github.com/Jagan-Srinivasan/Rustym-Android",
                    color = Accent,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(repo)))
                            }
                        })
                Text("How Rustym works: audio streams from YouTube Music; lyrics come from Unison, Better Lyrics, KuGou, LRCLIB, NetEase and Lyrics.ovh. Nothing is uploaded anywhere - the app only reads public content and your own library.", color = Dim, style = MaterialTheme.typography.bodySmall)
                Text("Google sign-in is used only to fetch your liked songs, playlists and recommendations. Your session is stored encrypted on this device and no personal information leaves the app.", color = Dim, style = MaterialTheme.typography.bodySmall)

                // Crash reports stay on the phone; the user decides whether to share one.
                var crashReport by remember { mutableStateOf(com.rustym.mobile.CrashReporter.latest(context)) }
                if (crashReport != null) {
                    Divider(color = Surface2, thickness = 1.dp)
                    Text("Crash report", style = MaterialTheme.typography.titleSmall)
                    Text("The last crash was saved on this device. Share it to help fix the problem.", color = Dim, style = MaterialTheme.typography.bodySmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            val report = crashReport ?: return@TextButton
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Rustym crash report")
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            runCatching { context.startActivity(Intent.createChooser(send, "Share crash report")) }
                        }) { Text("Share crash report", color = Accent) }
                        TextButton(onClick = {
                            com.rustym.mobile.CrashReporter.clear(context)
                            crashReport = null
                        }) { Text("Clear", color = Dim) }
                    }
                }
            }
        }
        // ---- Updates ----
        item { SectionTitle("Updates") }
        item { UpdateCard() }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset play statistics?") },
            text = { Text("Your per-song play counts and total listening time will be erased. This cannot be undone.") },
            confirmButton = { TextButton(onClick = { vm.resetPlayStats(); confirmReset = false }) { Text("Reset", color = Accent) } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel", color = Dim) } },
        )
    }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out of YouTube Music?") },
            text = { Text("Your liked songs and playlists from YouTube Music are removed from this device. Songs stored on the phone stay.") },
            confirmButton = { TextButton(onClick = { vm.signOut(); confirmSignOut = false }) { Text("Sign out", color = Accent) } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel", color = Dim) } },
        )
    }
}
