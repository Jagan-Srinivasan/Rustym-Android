# Rustym v1.1.9 🎵

**This release removes the in-app APK installer to address Google Play Protect warnings. Music playback and all other features are unchanged.**

---

## 🛡️ Safer updates

- **No in-app APK installs:** Rustym no longer downloads or installs update APKs itself. The app no longer asks for the "install unknown apps" permission. This removes the install-package permissions and installer code that Play Protect treats as risky for apps from outside the Play Store.
- **Updates still work:** Rustym still checks GitHub for new releases. When one is found, the update dialog opens the GitHub release page in your browser. Your browser downloads `Rustym.apk`, and Android's installer scans it with Play Protect and asks you to confirm.
- **Settings → App updates:** The switch is now called **Auto-check for updates**. It checks GitHub at startup and when the app returns to the screen. The **Check for updates** button still works.

---

## ✅ Unchanged

- Streaming and playback, local music, playlists, search, lyrics, sound effects and Google sign-in are the same as v1.1.8.

---

## 📲 Install

1. Download **Rustym.apk** below and install it (allow "Install unknown apps" for your browser or file manager once).
2. Future updates: open the update dialog, tap **Open release page**, download the new APK in your browser and install it.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.8...v1.1.9
