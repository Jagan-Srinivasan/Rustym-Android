# Rustym v1.1.3 🎵

**Safer, smarter updates - plus a smaller install.**

---

## 📲 Auto-update

- **Daily check:** Rustym checks for new releases at start, and again when it returns to the screen (at most once a day).
- **Verified download:** the downloaded APK must match the size and SHA-256 fingerprint of the release file before it installs.
- **Retries:** a failed download retries up to 3 times and tells you why it failed.
- **Cleanup:** update APK files are removed after every run (success, cancel or fail).
- **Status-bar notification:** update progress shows in the notification bar, with percent and a "Show" button that opens the progress box again.
- **Interrupted updates:** if Android kills Rustym during an update, the next start clears the leftover install session and tells you to try again.

---

## 🔧 Fixes and quality

- **Crash report sharing:** Settings → About now has a "Share crash report" button when a crash report is saved on the phone.
- **Fewer GitHub requests:** the release list is cached and revalidated with an ETag, so repeat checks use less of the hourly limit.
- **Smaller APK:** the release build is now shrunk with R8.
- **Android 16 ready:** built and targeted for API 36.
- **Unit tests:** version comparison and queue rules now have tests that run in CI on every build.

---

## 📲 Install

1. Download **Rustym.apk** below and install it (allow "Install unknown apps" once).
2. Future updates can install from Settings → App updates → **Auto-update & install**.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.2...v1.1.3
