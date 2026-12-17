# 🌅 Sunrise Calendar for Android, Pixel, Foldables & Googlebook (`v2.9.0`)

[![Splash Page](https://img.shields.io/badge/Splash%20Page-Live%20Preview-ff5a36?style=for-the-badge)](https://aeonzerox.github.io/SunriseCalendar/)
[![Download APK](https://img.shields.io/badge/Download-Android%20APK%20v2.9.0-00897b?style=for-the-badge)](https://github.com/AeonZeroX/SunriseCalendar/releases/latest/download/SunriseCalendar-release.apk)

A modern, native Android revival of the classic **Sunrise Calendar** app (`com.droid.sunrisecalendar`), built with **Kotlin** and **Jetpack Compose** for **Android Phones (Pixel 10 Pro tuned)**, **Foldables**, **Tablets**, and **Googlebook (Adaptive Tier 1)**.

- **Showcase Splash Page (GitHub Pages)**: https://aeonzerox.github.io/SunriseCalendar/ (source: [`docs/index.html`](docs/index.html))
- **Latest Download (Signed Release APK)**: https://github.com/AeonZeroX/SunriseCalendar/releases/latest/download/SunriseCalendar-release.apk
- **Play Store App Bundle (`.aab`)**: https://github.com/AeonZeroX/SunriseCalendar/releases/latest/download/SunriseCalendar-release.aab

---

## ✨ Highlights in `v2.9.0`

- **One-Tap App & Calendar Sharing (Google Calendar & iCal)**: Built-in **Share** button in the top bar & drawer lets users invite friends with the splash page / APK download link, share their calendar as a standard `.ics` file or text summary, subscribe to other Google Calendar & iCal (`webcal://` / `.ics`) feeds, and follow an in-app step-by-step sharing guide.

- **Unified Cloud & Social Calendar Sync**:
  - **Google Calendar & Google Tasks** (OAuth 2.0 + on-device Android `CalendarContract`).
  - **Microsoft 365 / Outlook** (Calendar, Contacts + Birthdays, Microsoft Teams links & two-way Microsoft To Do).
  - **Facebook Events** (Events API, in-app WebView calendar sync & quick-add event URLs).
  - **Instagram Login & Threads SSO** (authentic Instagram-gradient login button, fixed Meta Instagram Business Login OAuth & WebView backend, and automatic **Threads SSO** fallback).
- **Collapsible Social Linking Menu**: Auto-hides after onboarding; expand anytime and tap **Facebook**, **Threads**, **Instagram**, **Google**, or **Outlook** to view that network's live events inline.
- **Auto-Resolved Google Maps Mini-Maps**: Any Google Maps link or venue automatically renders an interactive Mini-Map inside Event Details and the Side Pane.
- **One-Click Auto-Locate & Hourly Live Weather**: GPS/network + IP geolocation (ideal for Googlebooks) with an automatic once-per-hour Open-Meteo / OpenWeather live refresh across the app and home screen widgets.
- **User-Resizable 3-Panel Workspace**: Drag splitter handles or use precision steppers to resize the **Calendar View**, **Main Events View**, and **Event Descriptor** across phones, foldables, tablets, and Googlebooks.
- **One Unified Settings & Theming Menu**: Material You Light / Dark / System mode, Android/Pixel typography, brand color palettes, display scaling, foldable posture override, widget settings, 2FA TOTP QR, Passkeys, RFC 5545 `.ics` import/export, and optional PostgreSQL/PostgREST cloud sync.
- **Synced Resizable Android Home Screen Widgets**: Agenda, Day, Week, and Month modes synced with Dark/Light theme, brand accent, Pixel typography, and hourly live weather.

---

## 💻 Local Build & Test

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug assembleRelease bundleRelease \
  --no-watch-fs \
  --project-cache-dir="$HOME/.cache/projects/$(basename "$PWD")-$(pwd -P | sha1sum | cut -c1-8)/gradle"
```

---

## 🚀 Publish Online to GitHub (Splash Page + Releases)

This repository is already connected to `origin` (`https://github.com/AeonZeroX/SunriseCalendar.git`) with:
- `.github/workflows/deploy-pages.yml` — deploys [`docs/index.html`](docs/index.html) to **GitHub Pages** automatically on push to `main`.
- `.github/workflows/android-ci.yml` — runs unit tests + lint on every push, and automatically publishes signed APKs + Play Store `.aab` on `v*` version tags.
- `scripts/publish-github-release.sh` — one-command helper to push `main`, enable GitHub Pages, tag `v2.8.1`, and upload the signed release APK & AAB.

### 2-Step First-Time Publish

```bash
# 1. Authenticate GitHub CLI once (opens browser sign-in)
gh auth login --web -h github.com -p https

# 2. Push main, enable GitHub Pages, and publish v2.9.0 Release + APK/AAB downloads
cd /storage/emulated/10/Documents/SunriseCalendar
./scripts/publish-github-release.sh v2.9.0
```

> **Optional CI Play Store Signing**: To let GitHub Actions sign future tagged releases with your upload keystore, add these repository secrets under **Settings → Secrets and variables → Actions**:
> `ANDROID_UPLOAD_KEYSTORE_BASE64`, `ANDROID_UPLOAD_KEYSTORE_PASSWORD`, `ANDROID_UPLOAD_KEY_ALIAS`, and `ANDROID_UPLOAD_KEY_PASSWORD`.
