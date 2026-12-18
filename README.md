<p align="center">
  <img src="docs/golden-calendar-icon.svg" alt="Golden Calendar Modern Gradient Sun Icon" width="108" height="108" />
</p>

# Golden Calendar for Android, Wear OS, iOS, watchOS, Web (PWA) & Googlebook

> Created by **[AeonZeroX](https://github.com/AeonZeroX)**

[![Launch Web PWA](https://img.shields.io/badge/Web%20App%20(PWA)-Launch%20in%20Browser-f59e0b?style=for-the-badge)](https://aeonzerox.github.io/Golden-Calendar/app/)
[![Splash Page](https://img.shields.io/badge/Splash%20Page-Live%20Preview-ff5a36?style=for-the-badge)](https://aeonzerox.github.io/Golden-Calendar/)
[![Download APK](https://img.shields.io/badge/Download-Android%20APK-00897b?style=for-the-badge)](https://github.com/AeonZeroX/Golden-Calendar/releases/latest/download/Golden-Calendar-release.apk)
[![Wear OS Companion APK](https://img.shields.io/badge/Wear%20OS-Companion%20APK-5b5fc7?style=for-the-badge)](https://github.com/AeonZeroX/Golden-Calendar/releases/latest/download/Golden-Calendar-wear-release.apk)

![Golden Calendar App Preview](docs/golden-calendar-preview.jpg)

**Golden Calendar** (`com.droid.sunrisecalendar`) — created by **AeonZeroX** — is a modern multi-platform calendar built for **Android Phones & Foldables**, **Tablets**, **Wear OS Companion Watches (Wear OS 3–6)**, **Googlebook (Adaptive Tier 1)**, **Web Browsers (Installable Offline-First PWA)**, and **iOS + watchOS Companion (Native SwiftUI + EventKit + WatchConnectivity + WidgetKit — Coming Soon)**.

- **Launch Live Web App (PWA — Chrome, Edge, Safari & iOS Home Screen)**: https://aeonzerox.github.io/Golden-Calendar/app/ (source: [`pwa/`](pwa/))
- **Native SwiftUI iOS & watchOS Companion App (iPhone, Foldable, iPad & Apple Watch)**: [`ios/`](ios/) (CI: [`.github/workflows/ios-ci.yml`](.github/workflows/ios-ci.yml))
- **Showcase Splash Page (GitHub Pages)**: https://aeonzerox.github.io/Golden-Calendar/ (source: [`docs/index.html`](docs/index.html))
- **App Icon Vector & 512px PNG**: [`docs/golden-calendar-icon.svg`](docs/golden-calendar-icon.svg) · [`docs/golden-calendar-icon.png`](docs/golden-calendar-icon.png)
- **Latest Phone / Googlebook APK**: https://github.com/AeonZeroX/Golden-Calendar/releases/latest/download/Golden-Calendar-release.apk
- **Latest Wear OS Companion APK**: https://github.com/AeonZeroX/Golden-Calendar/releases/latest/download/Golden-Calendar-wear-release.apk
- **Play Store App Bundles (`.aab`)**: https://github.com/AeonZeroX/Golden-Calendar/releases/latest

---

## ✨ Key Features

- **Native Android Passkeys (Google · 1Password · Apple iCloud Keychain)**:
  - Powered by **Android Jetpack Credential Manager** (W3C WebAuthn / FIDO2) + Digital Asset Links ([`docs/.well-known/assetlinks.json`](docs/.well-known/assetlinks.json)).
  - Works with **Google Password Manager**, **1Password** (Android 14+ Credential Provider), and **Apple Passkeys / iCloud Keychain** (Cross-Device FIDO2 Hybrid QR + Bluetooth).
  - Includes built-in **First-Time User Setup Steps** in Onboarding & Settings (Section 5) plus a 1-tap shortcut to Android's system *Passwords & Passkeys* settings.
- **Primary Account / Google Gmail Email in Sidebar**: Displays your connected primary email (prioritizing Google / Gmail with a provider badge) directly beneath the top **Golden Calendar** header in both the Navigation Drawer and the Dual-Pane Sidebar.

- **Unified Cloud & Social Calendar Sync**:
  - **Google Calendar & Google Tasks** (OAuth 2.0 + on-device Android `CalendarContract`).
  - **Microsoft 365 / Outlook** (Calendar, Contacts + Birthdays, Microsoft Teams links & two-way Microsoft To Do).
  - **Facebook Events, Instagram Login & Threads SSO** (full deep-link SSO callback routing, one-tap browser login fallback if an in-app login page stalls, verified login success confirmations, and 1-tap *Connect All Meta Socials*).
- **Live Clickable Social & Calendar Event Links**: Tap any Facebook, Threads, Instagram, Google Calendar, Outlook, or meeting link across Agenda cards, Event Details, the 3rd-pane Inspector, or the Social Drawer to jump straight into the native Android app (or browser fallback).
- **Wear OS & watchOS Companion Apps**: Dedicated paired wearable companion apps on both platforms — **Wear OS** (for Android via Wearable Data Layer, `com.google.android.wearable.standalone=false`) and **watchOS** (embedded companion for iOS via `WatchConnectivity`, `WKRunsIndependentlyOfCompanionApp=NO`) — featuring OLED Digital Crown/rotary agenda, glanceable **Golden Calendar & Weather Tile** / **WidgetKit Watch Face Complications** (`SHORT_TEXT`/`LONG_TEXT`/daily progress ring & Rectangular/Circular/Corner/Inline), 1-tap wrist RSVP, task check-off, +10m snooze, voice/scribble quick-add, and Maps navigation.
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

This repository is connected to `origin` (`https://github.com/AeonZeroX/Golden-Calendar.git`) with:
- `.github/workflows/deploy-pages.yml` — deploys [`docs/index.html`](docs/index.html) to **GitHub Pages** automatically on push to `main`.
- `.github/workflows/android-ci.yml` — runs unit tests + lint on every push, and automatically publishes signed APKs + Play Store `.aab` bundles on `v*` version tags.
- `scripts/publish-github-release.sh` — one-command helper to push `main`, ensure GitHub Pages is active, tag a release, and upload the signed Phone & Wear OS APKs and Play Store `.aab` bundles.

```bash
# 1. Authenticate GitHub CLI once (if not already signed in)
gh auth login --web -h github.com -p https

# 2. Push main, update GitHub Pages, and publish a tagged release
cd /storage/emulated/10/Documents/Golden-Calendar
./scripts/publish-github-release.sh v2.19.0
```

> **Optional CI Play Store Signing**: To let GitHub Actions sign future tagged releases with your upload keystore, add these repository secrets under **Settings → Secrets and variables → Actions**:
> `ANDROID_UPLOAD_KEYSTORE_BASE64`, `ANDROID_UPLOAD_KEYSTORE_PASSWORD`, `ANDROID_UPLOAD_KEY_ALIAS`, and `ANDROID_UPLOAD_KEY_PASSWORD`.
