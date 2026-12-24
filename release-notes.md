# Rustym 1.1.1

## Crossfade and silence skipping
- Crossfade is now built in. The volume fades out at the end of each song and fades in at the start of the next one.
- The crossfade duration can be set from 1 to 10 seconds. It is off by default.
- New "Skip silence" switch. Silent parts inside songs are skipped during playback. It is off by default.
- Crossfade and skip silence run in the playback service, so they keep working while the app is closed.
- Pausing, seeking or skipping cancels a running fade and restores your volume.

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

Full changelog: https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.0...v1.1.1