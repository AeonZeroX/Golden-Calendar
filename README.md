# 🌅 Sunrise Calendar for Android, Foldables, Tablets & Googlebook (`v1.3.0`)

A modern, native Android tribute to the classic **Sunrise Calendar** app (`com.droid.sunrisecalendar`), built with **Kotlin** and **Jetpack Compose**, featuring an animated **Sunrise Intro Splash Screen**, a **3-Step Onboarding Wizard (Username/Password + Google, Facebook & Threads SSO)**, **Google Calendar**, **Facebook Events**, **Threads**, **Birthdays**, and **Sunrise Tasks** integrations, a **Multi-View Customizable Sunrise Home Screen Widget (Agenda, Day, Week & Month)**, and responsive layouts for **Android Foldables (Dual-Pane)**, **Tablets**, and **Googlebook**.

---

## ✨ Key Features

1. **Animated Sunrise Intro Splash Screen (`SunriseSplashScreen`)**
   - Warm dawn gradient with an animated rising sun crest, live morning weather & date badge, and instant entry into your schedule (with replay support anytime from Settings or Onboarding).

2. **3-Step Onboarding & SSO Sign-On Wizard (`SunriseOnboardingScreen`)**
   - **Step 1 — Account & SSO Login**: Sign in or register with a **Sunrise Username, Email & Password** (with password visibility toggle) or use **One-Tap Single Sign-On (SSO)** for **Google SSO**, **Facebook SSO**, and **Threads SSO**.
   - **Step 2 — Social & Calendar Feeds**: Interactive connection cards and plain-English prompts for **Google Calendar**, **Facebook Events**, **Threads**, **Birthdays & Celebrations**, and **Sunrise Tasks**.
   - **Step 3 — App, Foldable & Widget Setup**: Configure display scaling, app theme accents, temperature units (`°F`/`°C`), week start day (`Sunday`/`Monday`), and default widget view & theme.

3. **Four Complete Calendar Views + Signature Sunrise UX**
   - **Agenda View**: Chronological Sunrise stream with sticky day headers, 3-part daily weather forecasts (`🌅`, `☀️`, `🌙`), duration pills, attendee initials, and checkable tasks.
   - **Daily View**: 24-hour timeline with Morning/Afternoon/Evening weather strip, all-day banners, and the Sunrise coral current-time indicator line.
   - **Weekly View**: 7-day multi-column schedule grid (`Sun–Sat` or `Mon–Sun`).
   - **Monthly View**: 6-week × 7-day month grid with color-coded event pills and a split selected-day agenda drawer.
   - **Collapsible Sunrise Mini-Month Scrubber**: Expandable 2-week / 6-week date scrubber with color-coded event dots.

4. **Multi-View Sunrise Home Screen Widget & User Customizations**
   - **All 4 Views Supported in the Widget (`WidgetViewMode`)**:
     - **Agenda View (`AGENDA`)**: Chronological list of upcoming events with color bars and social badges.
     - **Daily View (`DAY`)**: Morning/Noon/Evening weather strip + today's hourly timeline inside the widget.
     - **Weekly View (`WEEK`)**: 7-day horizontal strip with daily event indicator dots + weekly highlights.
     - **Monthly View (`MONTH`)**: Compact month calendar grid with event dots + upcoming events footer.
   - **Widget & App Customizations**:
     - **Widget Themes**: `Sunrise Translucent Dark`, `Sunrise Warm Cream`, `Coral Dawn Gradient`, `Minimal Crisp White`.
     - **Widget Controls**: Configurable max events (`3`, `5`, `8`), compact row spacing, weather header toggle, and social badge toggle.
     - **App Customizations**: Brand accent presets (`Sunrise Coral`, `Morning Gold`, `Pacific Horizon`, `Creator Violet`), Celsius/Fahrenheit toggle, and Monday/Sunday week start toggle.

5. **Adaptive Display Scaling for Foldables, Tablets & Googlebook**
   - **Phone (`< 600dp`)**: Classic Sunrise single-pane view with Bottom Navigation Bar.
   - **Foldable Dual-Pane (`600dp–899dp`)**: Left `NavigationRail` + split dual-pane posture with hinge-safe divider.
   - **Tablet & Googlebook (`>= 900dp`)**: 3-column desktop workspace adding an inline right-hand **Event Inspector** dock for instant RSVPs and edits.
   - **UI Display Scaling**: Switch between `90% (Googlebook High Density)`, `100% (Standard)`, `110% (Foldable/Tablet Comfortable)`, and `125% (Large)`.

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
