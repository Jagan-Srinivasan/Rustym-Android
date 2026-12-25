# Rustym Search Functionality Implementation

## Overview
Implemented Limusic-style search functionality in the Rustym Android app, featuring parallel search queries, type filtering, and suggestions - mirroring Limusic's search architecture while using Rustym's existing Yt/Ytm data layer.

## Files Created

### 1. SearchRepository.kt
**Path:** `app/src/main/java/com/rustym/mobile/data/SearchRepository.kt`

Defines the search repository interface with operations:
- `searchAll(query)` - comprehensive search (top result + all sections)
- `searchSongs(query)` - songs-only search
- `searchVideos(query)` - videos-only search
- `searchAlbums(query)` - albums search
- `searchArtists(query)` - artists search
- `searchPlaylists(query)` - playlists search
- `searchPodcasts(query)` - podcasts search
- `searchSuggestions(query)` - live autocomplete suggestions
- `moodCategories()` - mood/genre categories
- `insertSearchHistory/getSearchHistory/clearSearchHistory` - history management

### 2. SearchRepositoryImpl.kt
**Path:** `app/src/main/java/com/rustym/mobile/data/SearchRepositoryImpl.kt`

Implementation using Rustym's existing `Yt` and `Ytm` objects:
- Wraps `Ytm.searchAll()`, `Ytm.searchSongs()`, `Ytm.searchVideos()`, etc.
- Provides `Resource.Loading/Success/Error` state flow
- Uses `flowOn(Dispatchers.IO)` for background network operations
- Falls back to empty results on exceptions

### 3. SearchScreenState.kt
**Path:** `app/src/main/java/com/rustym/mobile/data/SearchScreenState.kt`

Data class mirroring Limusic's structure:
- `searchType: SearchType` - filter enum (ALL, SONGS, VIDEOS, ALBUMS, ARTISTS, PLAYLISTS, PODCASTS)
- `top: SearchAll?` - top result from All search
- `topSongs: List<Track>` - songs from top result
- `searchSongsResult: List<Track>` - songs tab results
- `searchVideosResult: List<Track>` - videos tab results
- `searchAlbumsResult: List<SearchCard>` - albums results
- `searchArtistsResult: List<SearchCard>` - artists results
- `searchPlaylistsResult: List<SearchCard>` - playlists results
- `searchPodcastsResult: List<SearchCard>` - podcasts results
- `suggestQueries: List<String>` - autocomplete queries
- `suggestYTItems: List<SearchCard>` - YouTube item suggestions
- `loadedCategories: MutableSet` - cached loaded types

### 4. SearchViewModel.kt
**Path:** `app/src/main/java/com/rustym/mobile/data/SearchViewModel.kt`

Core ViewModel mirroring Limusic's pattern:
- `search(query)` - launches parallel searches in Dispatchers.IO:
  - searchAll, searchSongs, searchVideos
  - searchAlbums, searchArtists, searchPlaylists, searchPodcasts
  - searchSuggestions, moodCategories
- `setSearchType(type)` - filter results to specific type
- `getFilteredTracks()` - returns tracks based on current searchType
- `insertSearchHistory/clearSearchHistory` - history management
- `refreshSearch` - pull-to-refresh handler
- `SearchScreenUIState` sealed class (Empty/Loading/Success/Error)

## Key Changes to SearchScreen

### Updated `SearchScreen()` function
**Path:** `app/src/main/java/com/rustym/mobile/ui/Screens.kt`

Modified to use the new ViewModel-based search:
1. **Added `searchRepository` parameter** - defaults to `SearchRepositoryImpl(Yt(), Ytm())`
2. **Replaced manual search state** with `collectAsStateWithLifecycle` from ViewModel:
   - `searchScreenState` - `SearchScreenState` flow
   - `searchScreenUIState` - `SearchScreenUIState` flow
3. **Updated `doSearch(q)`** - now calls `vm.viewModelScope.search(q)` instead of manual network calls
4. **Updated `selectTab(tab)`** - delegates category loading to ViewModel
5. **Updated `loadCategory(tab, q)`** - defers to ViewModel search type filtering
6. **Updated `onQueryChange(text)`** - triggers ViewModel loading state
7. **Updated `clearSearch()`** - calls `vm.viewModelScope.clearSearchHistory()`
8. **Updated history functions** (`saveRecent`, `forgetRecent`, `clearRecent`) - sync with ViewModel

### Updated `selectTab()` logic
- All/Songs/Videos tabs: ViewModel handles filtering automatically
- Other tabs (Albums, Artists, etc.): load via ViewModel when search type is set

### LaunchedEffect updates
- Removed dependency on old `loading`, `allResult`, `categoryLoading` variables
- Now read from `searchScreenUIState` and `searchScreenState` flows

## Search Functionality Features

### 1. Parallel Search (like Limusic)
When user types a query, three parallel searches occur:
- **All** - comprehensive search with top result + albums/artists/playlists sections
- **Songs** - YouTube Music Songs tab results
- **Videos** - YouTube Music Videos tab results

Additional searches: Albums, Artists, Playlists, Podcasts

### 2. Search Type Filtering
Chips at the bottom filter results by type:
- All - shows top result + all sections
- Songs - shows only songs grid
- Videos - shows only videos grid
- Albums/Artists/Playlists/Podcasts - show respective results

### 3. Live Suggestions
While typing (after 280ms delay), shows:
- `suggestQueries` - autocomplete phrases from YouTube Music
- `suggestYTItems` - recommended search result items (songs/artists/albums)

### 4. Mood/Genre Categories
Shown on the empty search screen (browse mode):
- "All", "Relax", "Sleep", "Energize", "Romance" chips
- Each filters music by mood/genre
- Cover art loaded per category

### 5. Search History
- Stored in SharedPreferences (`recent_searches`)
- Syncs with ViewModel's in-memory history
- Max 20 entries, oldest removed first
- Clearable from UI

### 6. Search History Persistence
```kotlin
// Save history
vm.viewModelScope.insertSearchHistory("query string")

// Get history
val history = vm.viewModelScope.getSearchHistory() // returns List<String>

// Clear history
vm.viewModelScope.clearSearchHistory()
```

## Integration Steps Completed

1. ✅ Created `SearchRepository` interface
2. ✅ Created `SearchRepositoryImpl` using Yt/Ytm
3. ✅ Created `SearchScreenState` data class
4. ✅ Created `SearchViewModel` with parallel search logic
5. ✅ Updated `SearchScreen` to use ViewModel-based search
6. ✅ Updated `doSearch()`, `selectTab()`, `loadCategory()` 
7. ✅ Updated search history management
8. ✅ Updated LaunchedEffects to use new state flows

## Remaining Integration

The following UI components still need to read from the new state flows:

1. **Results grid** - read `searchScreenState.value` based on `searchType`
2. **Filter chips** - read `searchScreenState.value.searchType` 
3. **Suggestions panel** - read `searchScreenState.value.suggestQueries` and `suggestYTItems`
4. **Mood grid** - read from `homeMood` and `homeTrending` (unchanged)
5. **Empty state** - may need adjustment for new state structure

### To complete integration, update these UI sections in SearchScreen:

```kotlin
// Example: Results panel based on new state
when (searchScreenState.value.searchType) {
    SearchType.ALL -> { /* show top result + sections */ }
    SearchType.SONGS -> { /* show searchSongsResult grid */ }
    // ... other types
}

// Example: Filter chips
Chips.forEach { type ->
    isSelected = type == searchScreenState.value.searchType
    onClick = { showChip(type) }
}
```

## Search Type Mapping

| Limusic Type | Rustym Equivalent | UI Display |
|-------------|------------------|------------|
| ALL | SearchType.ALL | Top result + all sections |
| SONGS | SearchType.SONGS | Songs grid |
| VIDEOS | SearchType.VIDEOS | Videos grid |
| ALBUMS | SearchType.ALBUMS | Albums grid |
| ARTISTS | SearchType.ARTISTS | Artists grid |
| PLAYLISTS | SearchType.PLAYLISTS | Playlists grid |
| PODCASTS | SearchType.PODCASTS | Podcasts grid |

## Technical Details

### SearchRepository Implementation
- Uses `kotlinx.coroutines.flow` for reactive search results
- All network operations on `Dispatchers.IO`
- UI updates on `Dispatchers.Main`
- `Resource.Success<T>` / `Resource.Error>` pattern for error handling
- Falls back to empty collections on failures

### SearchViewModel Design
- `@Volatile` state for concurrent access
- `launch(Dispatchers.IO)` for all network operations
- `withContext(Dispatchers.Main)` for UI state updates
- Coroutine cancellation on ViewModel scope reset
- Search history in `ConcurrentHashMap` for thread safety

### Yt/Ytm Integration
- `SearchRepositoryImpl` wraps existing `Yt` and `Ytm` objects
- `searchAll()` → `Ytm.searchAll(query)`
- `searchSongs()` → `Ytm.searchSongs(query)`
- `searchVideos()` → `Ytm.searchVideos(query)`
- `searchSuggestions()` → `Ytm.searchSuggestionsRich(query)`
- `moodCategories()` → `Ytm.moodCategories()`
- All existing YouTube search functionality preserved

## Backward Compatibility

- Default parameters provided (`SearchRepositoryImpl(Yt(), Ytm())`)
- Existing code can continue using old search pattern
- New ViewModel optional - can be injected or created default
- Search history preserved in SharedPreferences
- All existing UI components remain functional