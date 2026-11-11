# 🌅 Sunrise Calendar for Android, Foldables, Tablets & Googlebook

A modern, native Android tribute to the classic **Sunrise Calendar** app (`com.droid.sunrisecalendar`), built with **Kotlin** and **Jetpack Compose**, featuring **Google Calendar**, **Facebook Events**, **Threads**, **Birthdays**, and **Sunrise Tasks** integrations, a **Sunrise Home Screen Agenda Widget**, and responsive layouts for **Android Foldables (Dual-Pane)**, **Tablets**, and **Googlebook**.

---

## ✨ Key Features

1. **Four Complete Calendar Views + Signature Sunrise UX**
   - **Agenda View**: Chronological Sunrise stream with sticky day headers, 3-part daily weather forecasts (`🌅`, `☀️`, `🌙`), duration pills, attendee initials, and checkable tasks.
   - **Daily View**: 24-hour timeline with Morning/Afternoon/Evening weather strip, all-day banners, and the Sunrise coral current-time indicator line.
   - **Weekly View**: 7-day multi-column schedule grid (`Sun–Sat`).
   - **Monthly View**: 6-week × 7-day month grid with color-coded event pills and a split selected-day agenda drawer.
   - **Collapsible Sunrise Mini-Month Scrubber**: Expandable 2-week / 6-week date scrubber with color-coded event dots.

2. **First-Launch Social Media & Calendar Sign-In Wizard**
   - Friendly step-by-step prompts to sign in to **Google Calendar**, **Facebook Events**, **Threads**, **Birthdays & Celebrations**, and **Sunrise Tasks** on first launch (and re-accessible anytime via the **Social Sign-In** button).

3. **Adaptive Display Scaling for Foldables, Tablets & Googlebook**
   - **Phone (`< 600dp`)**: Classic Sunrise single-pane view with Bottom Navigation Bar.
   - **Foldable Dual-Pane (`600dp–899dp`)**: Left `NavigationRail` + split dual-pane posture with hinge-safe divider (6-week mini-month, weather card, and connected accounts on the left; active calendar view on the right).
   - **Tablet & Googlebook (`>= 900dp`)**: 3-column desktop workspace adding an inline right-hand **Event Inspector** dock for instant RSVPs and edits.
   - **UI Display Scaling**: Switch between `90% (Googlebook High Density)`, `100% (Standard)`, `110% (Foldable/Tablet Comfortable)`, and `125% (Large)`.

4. **Sunrise Home Screen Agenda Widget**
   - Native Android `AppWidgetProvider` (`SunriseWidgetProvider`) + in-app **Widget Preview & Customizer** tab.

---

## 💻 Local Build & Deployment on Googlebook / Android Laptop

Run the included deployment script:

```bash
./scripts/deploy-local-googlebook.sh
```

Or run Gradle directly with local `ext4` cache redirection:

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease \
  --project-cache-dir="$HOME/.cache/projects/$(basename "$PWD")-$(pwd -P | sha1sum | cut -c1-8)/gradle"
```

The signed APKs are automatically copied to `/storage/emulated/10/Documents/`:
- `/storage/emulated/10/Documents/SunriseCalendar-release.apk` (R8-minified & resource-shrunk production build)
- `/storage/emulated/10/Documents/SunriseCalendar-debug.apk` (Debug build)

---

## 🚀 Deploying to Your Personal GitHub

This project is initialized as a clean Git repository with `.gitignore` (protecting keystores and local SDK paths) and a GitHub Actions workflow (`.github/workflows/android-ci.yml`).

To push to your personal GitHub repository:

```bash
cd /storage/emulated/10/Documents/SunriseCalendar
git remote add origin https://github.com/<YOUR_GITHUB_USERNAME>/sunrise-calendar.git
git branch -M main
git push -u origin main
```
