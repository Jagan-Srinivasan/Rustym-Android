# Rustym v1.0.9 🎵

**Home recommendations now refresh like they should.** Pull-to-refresh (or changing a mood) brings genuinely fresh picks instead of repeating the same results, with richer discovery shelves inspired by how YouTube Music surfaces music.

---

## ✨ What's new

### 🏠 Fresh home recommendations (main fix)
- **Real refresh variety:** home refresh and mood changes now pick randomized mood/trending queries and mix multiple search sources, so you get new tracks and shelves instead of the same fixed search results every time.
- **Richer unsigned discovery:** Quick Picks are blended from multiple varied mood searches (fetched in parallel), then shuffled/deduped for a fresher mix.
- **More discovery shelves:** adds "Fresh for you", "Discover something new" / mood-specific picks, "More like &lt;artist&gt;" (from your listening history), "Because you played…" radio shelves, playlist-mix shelves, and varied trending results.
- **Smoother refresh behavior:** pull-to-refresh keeps your current home content visible while loading; if a refresh fails, the existing picks stay and Rustym shows a message instead of wiping the page.
- **Signed-in home:** when signed in, the Home tab still uses YouTube Music home shelves, but refresh reshuffles picks/shelves and adds varied discovery/trending so it feels less static.

### 📻 Discovery, queue & home (since v1.0.6)
- **YouTube Music home shelves and radio recommendations** for a more YT-Music-like home feed.
- **Smarter discovery/queue/autoplay** (Limusic-inspired): better related-song discovery, improved queue handling, and autoplay continuation.
- **Home loads once per app open** (no repeated reloads when switching tabs), with pull-to-refresh when you want new picks.
- **Duplicate filtering:** avoids repeated tracks across Quick Picks and home shelves.

### 🔎 Search & playback
- **Improved search results** and **parallel track prefetching** for smoother playback/startup.

### 🎨 UI polish
- **Smaller, square home cards** in a music-app-style layout.
- **Dynamic theme accents/icons stay readable**, with fallback handling when artwork colors are too dark.
- **Updated app icon**.
- **Now Playing layout tweak:** utility row moved slightly down; the Start Radio button was removed from Now Playing.

### 🛠️ Fixes / performance
- Faster home/liked thumbnail loading.
- Release/build fixes (compile errors, JVM signature clash, missing/duplicate imports).

---

## 📲 Install
1. Download **Rustym.apk** below and install it (allow "Install unknown apps" once).
2. Or let the app do it: if you already have **Auto-update & install** switched on, the update arrives by itself.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.0.6...v1.0.9
