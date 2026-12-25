# Rustym v1.1.1 🎵

**Auto-update now completes on Xiaomi HyperOS instead of showing an install error.**

---

## 📲 Auto-update fix

- **Fixed "Install didn't finish" on HyperOS:** Xiaomi blocks quiet self-updates and answers with `INSTALL_FAILED_ABORTED: Permission denied`. Rustym now asks Android for the normal update dialog on Xiaomi, POCO and Redmi phones, so the update installs after you confirm it.
- **Retry with the dialog on other phones:** if a phone refuses a quiet install, Rustym retries once with Android's update dialog instead of showing an error.
- **Clearer result messages:** closing the dialog now says "Update cancelled - nothing was changed" instead of an install failure.
- **Cleanup:** failed or cancelled install sessions and the downloaded APK are removed.

## 📝 Good to know

- On Xiaomi HyperOS, every update shows Android's one-tap confirmation. Google Play Protect can also ask to scan the new APK; choose **Install without scanning** to continue without a scan.
- Rustym does not change your app data, settings or sign-in during an update.

---

## 📲 Install

1. Download **Rustym.apk** below and install it (allow "Install unknown apps" once).
2. Future updates can install from Settings → App updates → **Auto-update & install**.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.0...v1.1.1
