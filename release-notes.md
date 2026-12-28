# Rustym v1.1.9 🎵

**Fixes the v1.1.8 launch crash, and the Home greeting now fits long account names cleanly.**

---

## 🛠️ Launch crash fix (v1.1.8)

- **App opens again:** Rustym v1.1.8 crashed at startup on some phones. The cause was reading the imported-playlist list before it existed. It now loads at the right time. If you skipped v1.1.8, install this version directly.

---

## 👋 Adaptive Home greeting

- **One line, smaller font:** When your Google account name is long, the "Hi, name" greeting now shrinks its font size step by step to stay on one line.
- **Two rows, same space:** If the name still does not fit, Rustym wraps it into two rows with a smaller font inside the same title height, so the rest of Home does not jump down.
- **First name only:** If the full name is still too long even on two rows, the greeting shows only your first name, using the same fitting steps.
- **No overflow:** In the rare case that a single first name is still wider than the screen, the text ends with an ellipsis instead of spilling over the account button.
- **Same look:** Greeting size, colour and position are unchanged for short names. "Rustym" still shows when you are not signed in.

---

## 📲 Install

1. Download **Rustym.apk** below and install it (allow "Install unknown apps" once).
2. Future updates can install from Settings → App updates → **Auto-update & install**.

---

**Full changelog:** https://github.com/Jagan-Srinivasan/Rustym-Android/compare/v1.1.8...v1.1.9
