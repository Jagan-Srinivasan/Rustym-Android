# Rustym v1.1.8 🎵

**New in this fixed v1.1.8: the app opens again, albums look right, Home loads much faster, and Library can import YouTube playlists.**

---

## 🛠️ Launch crash fix

- **App opens again:** The first v1.1.8 build crashed at startup on some phones. The cause was reading the imported-playlist list before it existed. It now loads at the right time. Install this build over any earlier version.

---

## 💿 Albums and thumbnails

- **Album covers everywhere:** Songs opened from an album now show their cover image in the song list. YouTube Music sends no per-song image for album tracks, so Rustym builds it from the song ID.
- **Better album grid:** Album and playlist cards in Search now have covers that fill the tile width, with titles under the cover.
- **Album page header:** The opened album page now shows the cover, title and artist at the top.

---

## ⚡ Faster Home

- **Opens with content:** Home saves your last picks, shelves and Trending on the phone, so they show at once on the next app open. Fresh content loads in the background.
- **More parallel work:** Mood search, the home feed and discovery shelves now load at the same time instead of one after another.
- **Less waiting:** One extra home page request was removed, and the recommendation cache no longer holds a lock during network calls.

---

## 🔎 Search

- **New tab order:** All → Songs → Playlists → Videos → Albums → Artists → Podcasts.

---

## 🎧 Sound effects

- **One 8D effect:** The five 8D style chips are gone. Rustym now uses one best 8D effect: an 8-second orbit around your head with equal-power panning, a small ear-to-ear delay, soft high-cut on the far ear and light room reverb.
- **More room for the equalizer:** The Sound effects card is now larger and scrolls inside, so the equalizer sliders have enough space.

---

## 📚 Library playlists

- **Import YouTube playlist:** A new card in Library → Playlists reads a YouTube or YouTube Music playlist link and saves the songs on this device.
- **Share and delete:** Imported playlists now have Share and Delete buttons, and the opened playlist header has them too. Imported playlists remember their original link for sharing.
- **YouTube Music playlists:** Share and Remove buttons were added. Remove deletes a playlist you own, or removes a saved one from your library.

---

## 👋 Adaptive Home greeting

- **Long names fit:** The "Hi, name" greeting shrinks its font, wraps to two rows, or uses your first name so it stays inside the same title space.

---

## 📲 Install

1. Download **Rustym.apk** below and install it (allow "Install unknown apps" once).
2. Future updates can install from Settings → App updates → **Auto-update & install**.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.7...v1.1.8
