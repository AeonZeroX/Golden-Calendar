# ☀️ Golden Calendar for Android, Pixel, Foldables, Pixel Watch & Googlebook

> Created by **[AeonZeroX](https://github.com/AeonZeroX)**

[![Splash Page](https://img.shields.io/badge/Splash%20Page-Live%20Preview-ff5a36?style=for-the-badge)](https://aeonzerox.github.io/Golden-Calendar/)
[![Download APK](https://img.shields.io/badge/Download-Android%20APK-00897b?style=for-the-badge)](https://github.com/AeonZeroX/SunriseCalendar/releases/latest/download/SunriseCalendar-release.apk)
[![Wear OS APK](https://img.shields.io/badge/Pixel%20Watch-Wear%20OS%20APK-5b5fc7?style=for-the-badge)](https://github.com/AeonZeroX/SunriseCalendar/releases/latest/download/SunriseCalendar-wear-release.apk)

![Golden Calendar App Preview](docs/golden-calendar-preview.jpg)

**Golden Calendar** (`com.droid.sunrisecalendar`) — created by **AeonZeroX** — is a modern, native Android & Wear OS calendar built with **Kotlin** and **Jetpack Compose** for **Android Phones (Pixel 10 Pro tuned)**, **Foldables (including Pixel Fold)**, **Tablets**, **Pixel Watch (Wear OS 3–6)**, and **Googlebook (Adaptive Tier 1)**.

- **Showcase Splash Page (GitHub Pages)**: https://aeonzerox.github.io/SunriseCalendar/ (source: [`docs/index.html`](docs/index.html))
- **Latest Phone / Googlebook APK**: https://github.com/AeonZeroX/SunriseCalendar/releases/latest/download/SunriseCalendar-release.apk
- **Latest Pixel Watch (Wear OS) APK**: https://github.com/AeonZeroX/SunriseCalendar/releases/latest/download/SunriseCalendar-wear-release.apk
- **Play Store App Bundles (`.aab`)**: https://github.com/AeonZeroX/SunriseCalendar/releases/latest

---

## ✨ Key Features

- **Unified Cloud & Social Calendar Sync**:
  - **Google Calendar & Google Tasks** (OAuth 2.0 + on-device Android `CalendarContract`).
  - **Microsoft 365 / Outlook** (Calendar, Contacts + Birthdays, Microsoft Teams links & two-way Microsoft To Do).
  - **Facebook Events, Instagram Login & Threads SSO** (full deep-link SSO callback routing, one-tap browser login fallback if an in-app login page stalls, verified login success confirmations, and 1-tap *Connect All Meta Socials*).
- **Live Clickable Social & Calendar Event Links**: Tap any Facebook, Threads, Instagram, Google Calendar, Outlook, or meeting link across Agenda cards, Event Details, the 3rd-pane Inspector, or the Social Drawer to jump straight into the native Android app (or browser fallback).
- **Pixel Watch & Wear OS Integration**: Standalone & paired round OLED Wear OS app with rotating crown scroll, glanceable **Golden Calendar & Weather Tile**, Watch Face Complications (`SHORT_TEXT`, `LONG_TEXT`, daily progress ring), 1-tap wrist RSVP, task check-off, +10m snooze, voice quick-add, and Google Maps navigation.
- **Synced Resizable Home Screen Widgets with `+` Quick-Add**: Agenda, Day, Week, and Month widgets synced with Dark/Light theme, brand accent, Pixel typography, and live hourly weather — tap `+` to create a new event immediately or tap any event row to open it.
- **Crisp Dark Mode, Mode-Aware Hashtags & Continuous Scale Slider**: WCAG-contrast-checked hashtags adapt to Light, Dark, and System modes across every color, paired with full-app high-contrast Dark Mode legibility and a continuous `75%–140%` Display & Font Scale Slider.
- **Unified Settings, Collapsible Non-Social SSO & GitHub Issue Feedback**: High-contrast numbered Settings section headers with a quick-jump navigation bar, social logins front-and-center with non-social SSO logins (`Google` & `Microsoft 365`) neatly collapsed into a dedicated menu, built-in **Bug Reports & Feature Requests** submitting directly to GitHub Issues, two-step typed verification (`PURGE` / `RESET`), Material You Light/Dark/System themes, Pixel typography, 2FA TOTP QR, Passkeys, RFC 5545 `.ics` import/export, and optional PostgreSQL/PostgREST sync.
- **Collapsible Panels Menu & Pixel Fold 3rd-Panel Docking**: Panels toolbar stays neatly tucked away (`PANELS ▾`) until needed, with drag/stepper resizing across Calendar View, Main Events View, and Event Descriptor — plus Bottom, Under-Calendar (Left), or Right-Side 3rd-panel docking on foldables.
- **Auto-Resolved Google Maps Mini-Maps & Hourly Live Weather**: Any Google Maps link or venue automatically renders an interactive Mini-Map; one-click Auto-Locate updates weather via GPS/network or IP geolocation with automatic hourly refreshes.
- **One-Tap App & Google Calendar / iCal Sharing**: Share Golden Calendar links, export your schedule as `.ics`, or subscribe to Google Calendar & iCal (`webcal://` / `.ics`) feeds with an in-app guide.

---

## 💻 Local Build & Test

```bash
./gradlew :app:testDebugUnitTest :wear:testDebugUnitTest :app:lintDebug :wear:lintDebug \
  :app:assembleRelease :app:bundleRelease :wear:assembleRelease :wear:bundleRelease \
  --no-watch-fs \
  --project-cache-dir="$HOME/.cache/projects/$(basename "$PWD")-$(pwd -P | sha1sum | cut -c1-8)/gradle"
```

---

## 🚀 Publishing Releases & Splash Page

This repository is connected to `origin` (`https://github.com/AeonZeroX/SunriseCalendar.git`) with:
- `.github/workflows/deploy-pages.yml` — deploys [`docs/index.html`](docs/index.html) to **GitHub Pages** automatically on push to `main`.
- `.github/workflows/android-ci.yml` — runs unit tests + lint on every push, and automatically publishes signed APKs + Play Store `.aab` bundles on `v*` version tags.
- `scripts/publish-github-release.sh` — one-command helper to push `main`, ensure GitHub Pages is active, tag a release, and upload the signed Phone & Wear OS APKs and Play Store `.aab` bundles.

```bash
# 1. Authenticate GitHub CLI once (if not already signed in)
gh auth login --web -h github.com -p https

# 2. Push main, update GitHub Pages, and publish a tagged release
cd /storage/emulated/10/Documents/SunriseCalendar
./scripts/publish-github-release.sh v2.15.0
```

> **Optional CI Play Store Signing**: To let GitHub Actions sign future tagged releases with your upload keystore, add these repository secrets under **Settings → Secrets and variables → Actions**:
> `ANDROID_UPLOAD_KEYSTORE_BASE64`, `ANDROID_UPLOAD_KEYSTORE_PASSWORD`, `ANDROID_UPLOAD_KEY_ALIAS`, and `ANDROID_UPLOAD_KEY_PASSWORD`.
