# Golden Calendar for iOS & watchOS (Native SwiftUI + WatchConnectivity + WidgetKit)

Created by **[AeonZeroX](https://github.com/AeonZeroX)** · iOS 17.0+ (iPhone, Apple Foldable & iPad) · watchOS 10.0+ (Apple Watch Companion App)

## Included Native Apple Integrations
- **SwiftUI Universal iOS App (`NavigationSplitView` + Apple Foldable UI)**: Adapts seamlessly across iPhone Compact, Apple Foldable (unfolded dual-pane with dockable 3rd panel), and iPad 3-Column workspaces, with your primary **Google / Gmail** email right beneath the top **Golden Calendar** header, User Profile tab (`PhotosPicker`), synced Mini-Month Calendar, Agenda/Day/Week/Month views, and `Today` button.
- **watchOS Companion App (`GoldenCalendarWatch` + `WatchConnectivity`)**: Embedded inside the iOS app (`WKCompanionAppBundleIdentifier: com.droid.sunrisecalendar.ios`, `WKRunsIndependentlyOfCompanionApp: NO`) with full parity to the Android **Wear OS Companion App**:
  - True-black OLED watchOS UI with Digital Crown scroll & glanceable **Up Next** countdown card.
  - Real-time **WatchConnectivity (`WCSession`)** bidirectional sync of 72-hour events, active tasks, and ZIP/location-linked weather.
  - 1-tap **Wrist RSVP** (Going / Maybe / Decline), **Task Check-Off** toggles, **+10m Snooze**, **Apple Maps Navigation**, and **Dictation / Scribble + 1-Tap Quick-Add Presets** (`+15m Focus Block`, `+30m Quick Meeting`, `+ Quick Wrist Task`).
  - **watchOS WidgetKit Watch Face Complications & Smart Stack** (`GoldenCalendarWatchWidget`): `.accessoryRectangular`, `.accessoryCircular` daily progress ring, `.accessoryCorner`, and `.accessoryInline`.
- **Native Apple EventKit (`EKEventStore`)**: Syncs existing iCloud, Google, and Microsoft Outlook calendars configured in iOS Settings and writes new events directly back to Apple Calendar.
- **Native Passkeys (`AuthenticationServices`)**: Built on `ASAuthorizationPlatformPublicKeyCredentialProvider` for **Apple Passkeys (iCloud Keychain)**, **Google Passkeys**, and **1Password Passkeys** with 4-step first-time setup guides (`webcredentials:aeonzerox.github.io`).
- **Home Screen & Lock Screen Widget (`WidgetKit`)**: `systemSmall`, `systemMedium`, `systemLarge`, and `accessoryRectangular` widgets powered by App Groups (`group.com.droid.sunrisecalendar.shared`).
- **ZIP/Location-Linked 7-Day Live Weather & RFC 5545 `.ics` Engine**: Key-free Zippopotam + Open-Meteo 7-day forecast linked to calendar day-to-day weather + Apple/Google `.ics` import/export.

## Building in Xcode (macOS)

```bash
cd ios
brew install xcodegen
xcodegen generate
open GoldenCalendar.xcodeproj
```

1. Select your **Apple Developer Team** in Signing & Capabilities for `GoldenCalendar`, `GoldenCalendarWidget`, `GoldenCalendarWatch`, and `GoldenCalendarWatchWidget`.
2. Replace `TEAMID` in [`docs/.well-known/apple-app-site-association`](../docs/.well-known/apple-app-site-association) with your 10-character Apple Team ID so iOS verifies `webcredentials:aeonzerox.github.io` for Passkeys.
3. Build & Run (`Cmd+R`) on any iOS 17+ iPhone, iPad, or Simulator — the paired `GoldenCalendarWatch` companion app automatically embeds and installs onto paired Apple Watch / watchOS 10+ Simulators!

> Every push to `ios/` is automatically generated, compiled (both iOS + watchOS Companion), and unit-tested on GitHub's `macos-15` Xcode CI runner via [`.github/workflows/ios-ci.yml`](../.github/workflows/ios-ci.yml).
