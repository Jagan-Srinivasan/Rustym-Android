# Rustym v1.1.8 🎵

**New 8D styles, stronger bass and surround sound, AMOLED as the default theme, and a set of playback, search and stability fixes.**

---

## 🎧 Sound effects

- **5 new 8D styles:** Pick the movement that fits the song — **Orbit** (smooth circle, default), **Fast spin**, **Slow drift**, **Figure 8** (moves left and right twice per loop) and **Wide room** (longer ear delay and a wider feel). The choice is saved and shown as chips in the Sound effects panel.
- **Improved bass boost:** A real low-shelf filter at 100 Hz (up to about +12 dB) with a smooth limiter, so the boost is audible on every phone, not only where the platform BassBoost is supported. It also runs alongside the platform effect.
- **Improved surround sound:** Mid/side stereo widening plus a short delayed side signal for depth. Vocals in the centre stay clear. It also runs alongside the platform Virtualizer.
- **Smoother changes:** Bass, surround and 8D settings fade in and out instead of clicking. 8D no longer clicks on seek or track change, and the full circle is ~6.5 s again.

---

## 🌑 AMOLED as the default theme

- **New installs** start with the **AMOLED** theme (true black background) instead of Midnight.
- **Saved choice kept:** If you picked a theme before, Rustym keeps it. Change it any time in Settings → Theme.

---

## 🐞 Fixes

### Player & playback
- **No more touch-through on Now Playing:** Touches on empty areas of Now Playing no longer reach the song list behind it. The Liked songs page and the Google sign-in page block touches the same way.
- **Crossfade volume:** If the app closes during a crossfade, the volume returns to the normal level instead of staying quiet. Tapping Previous during a fade cancels the fade first.
- **Playback service security:** Rustym's own media-session commands (Like, repeat, sleep timer, output route) are now accepted only from this app and trusted system controllers (lock-screen, notification and Bluetooth controls). Other installed apps can no longer send them.
- **Reconnect:** If the playback service is not ready when the app opens, Rustym now shows a message and retries the connection instead of staying silent.
- **Like when signed out:** The widget Like button no longer changes a local copy for online songs when you are not signed in. It matches the notification button and the in-app rule.

### Search
- **Keyboard stays closed:** After you play a result, submit a search or leave the app, the search field loses focus. The keyboard no longer opens again when you come back.
- **Albums and playlists open:** Tapping an album, playlist or podcast result in Search now opens a full-screen page with its songs, Play and Shuffle. Public albums and playlists open without signing in.
- **Artists open results:** Tapping an artist in the Artists tab switches to the All tab and searches the artist, instead of showing the same Artists grid again.
- **No duplicate-key crash:** Search results, suggestions and shelves remove duplicate cards before drawing.
- **Fewer requests:** Live search suggestions wait 250 ms before each request, so fast typing does not send one call per key.

### Home & startup
- **Faster Trending card:** The Trending tile now loads together with Quick picks, not last after the other shelves.
- **Imported playlists on Home:** Playlists imported from Spotify now show on Home right after an app restart, without opening Library first.
- **Sign-in startup race:** A rare timing bug could stop Home from loading after startup. The account load and the Home load now use one lock.

---

## 📲 Install

1. Download **Rustym.apk** below and install it (allow "Install unknown apps" once).
2. Future updates can install from Settings → App updates → **Auto-update & install**.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.7...v1.1.8
