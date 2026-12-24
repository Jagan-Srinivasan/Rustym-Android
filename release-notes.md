# Rustym 1.1.2

## Cleaner playback
- Crossfade has been removed. Songs now play straight through, with no volume fade or fade settings.
- "Skip silence" is still in Settings and keeps working with the app closed.
- Shuffle and repeat are now available in the notification and lock-screen controls, alongside play/pause and skip.
- Tapping the playback notification opens Rustym.

## Faster and smoother updates
- Auto-update is on by default. Rustym checks GitHub, downloads the new version and installs it in the background.
- A live progress dialog shows the current step and download percent when you open the app with an update ready.
- On Android 12 and newer, self-updates skip the system "Update this app?" prompt and the Play Protect scan. You still allow "Install unknown apps" once.
- The first install from a browser still asks for that permission once.

## Player and library
- Tint from cover art is on by default. The app colours itself from the playing song's cover.
- Playback, history, play counts and the sleep timer keep working with the app closed.
- Stream links are cached on the phone and the next song is pre-loaded.

## Privacy and storage
- Crash logs stay in the private app folder. Login cookies are stored encrypted.
- The offline audio cache keeps your downloaded songs. You can clear it from Settings.

## Install
- Download `Rustym.apk` from this release and open it. Allow "Install unknown apps" for your browser or file manager if Android asks.
- Updating keeps your favourites, history, settings and caches. Nothing is lost.

Full changelog: https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.1...v1.1.2
