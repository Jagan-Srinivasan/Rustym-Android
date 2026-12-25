# Rustym v1.1.0 🎵

**Songs start faster, the system media controls now have Like, Repeat/Shuffle and seek, and self-updates install without extra prompts on Android 12+.**

---

## ✨ What's new

### 🎛️ System media controls (HyperOS island, lock screen, notification)
- **Like button:** like or unlike the current song straight from the media controls. Local songs work too.
- **Repeat / Shuffle button:** tap to cycle through Repeat all → Repeat one → Shuffle → off. The icon shows the current mode.
- **Seek bar:** the system controls can seek inside the current song, with the song length shown.
- **Tap to open:** tapping the media card opens Rustym.
- **Controls stay in sync:** the buttons refresh on every track, shuffle and repeat change.

### ⚡ Faster music (main change)
- **New song fetch path:** search, related songs, playlists and audio links now come from YouTube Music's own JSON API, like the Limusic app. The old NewPipe method stays as a fallback.
- **Visitor id is saved:** YouTube sometimes refused the fast request with "Sign in to confirm you're not a bot". Rustym now gets a visitor id once and sends it with every player request. This removes extra retries and the slow fallback.
- **Stream links are cached on the phone:** a song's audio link is kept until YouTube's own expiry time, so replaying a song starts at once.
- **Next song is pre-loaded:** when a song starts, Rustym looks up the audio link and downloads the next song in the queue.
- **Shared network connection:** the YouTube Music library and the player use one HTTP connection with Brotli compression. Idle connections are dropped when the network changes.
- **No double work:** two requests for the same song wait for one result instead of both going to the network.

### 📲 Easier updates
- **Auto-update switch:** turn on Settings → App updates → Auto-update & install to check GitHub, download a new version and install it in the background.
- **One-time permission:** allow "Install unknown apps" for Rustym once. The first update shows one system "Update" confirm.
- **No repeated prompts on Android 12+:** after that, self-updates install without the system update prompt or Play Protect scan.
- **Live progress dialog:** when you open the app with an update ready, a dialog shows the current step, download percent and errors.
- **Install checks:** Rustym checks the install permission before downloading, stores the APK in its cache folder and reports install failures.

### 🎨 Player screen fixes
- **Album artwork keeps its old size and position.** It no longer shrinks while a song loads or while you swipe.
- **Play/pause button is steady:** after a song is loaded, the button no longer turns to Play for a moment while the next song buffers during a swipe or skip.
- **No "Loading…" text** over or below the artwork.
- **Accent colour selector removed from Settings.** Material You and cover-art tint still set the colours.
- **Artwork tint is on by default.** The app colours itself from the playing song's cover, with readable fallback colours for dark artwork.

### 🎧 Playback fixes (since v1.0.9)
- **Sleep timer keeps working** when you close or swipe away the app. The timer now runs inside the playback service and is restored when the service restarts.
- **History, play counts and listening time** are saved by the playback service, so they keep counting with the app closed.
- **Autoplay and radio** extend the queue more reliably, including playlist radio for imported playlists.
- **Slow-network retries:** a song is retried up to 4 times before it is skipped. Cached songs are used first.
- **Home widget** repaints with the last known song and state.

### 🔎 Search, library and local music
- **Search is safer:** an old search is cancelled when you type a new one or rotate the phone.
- **Recent searches** are stored safely for any text.
- **Delete playlist** and **sign out** now ask for confirmation first.
- **Local music:** all songs on the phone are listed, also short tracks under 30 seconds.
- **Local permission** is checked again when you return from Android settings.
- **Spotify import:** Spotify playlists are imported in limited batches, and all 10 to 3600 songs in a playlist can be imported.
- **Home:** the newest imported playlists show up on Home.
- **Lyrics editor** is always available, so lyrics can be added to a song that has none.

### 🎛️ Sound and lyrics
- **Equalizer hint:** when no song is playing, Settings says "Play a song to load the equalizer bands" instead of showing empty bands.
- **Bass boost** is checked before it is turned on, so unsupported phones do not crash.
- **Lyrics:** a "no lyrics" result is saved only when every lyrics source was reachable. A temporary network error no longer blocks lyrics for that song. The lyrics card shows only real saved lyrics.
- **Different songs played** is now counted as unique songs.

### 🔒 Privacy and stability
- **Crash logs stay private:** crash files are saved only in the app's private folder. Rustym no longer writes them to the public Downloads folder.
- **Login cookies are encrypted** with the Android Keystore. If the Keystore is broken, login still works.
- **Login check** retries only when the cookies change.
- **Rotation:** the main activity no longer restarts on small configuration changes.
- **Build fixes:** release compile errors in the playback cache and lyrics stats were fixed.

---

## 📲 Install
1. Download **Rustym.apk** below and install it (allow "Install unknown apps" once).
2. Or turn on **Auto-update & install** in Settings → App updates, and let Rustym install future updates by itself.

Updating keeps your favourites, history, settings and caches. Nothing is lost.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.0.9...v1.1.0
