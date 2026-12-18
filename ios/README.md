# Golden Calendar for iOS (Native SwiftUI + WidgetKit)

Created by **[AeonZeroX](https://github.com/AeonZeroX)** · iOS 17.0+ (iPhone & iPad)

## Included Native Apple Integrations
- **SwiftUI Universal App (`NavigationSplitView`)**: Sidebar displays your primary **Google / Gmail** email right beneath the top **Golden Calendar** golden sun header, paired with a synced Mini-Month Calendar, Agenda/Day/Week/Month switcher, and `Today` button.
- **Native Apple EventKit (`EKEventStore`)**: Syncs existing iCloud, Google, and Microsoft Outlook calendars configured in iOS Settings and writes new events directly back to Apple Calendar.
- **Native Passkeys (`AuthenticationServices`)**: Built on `ASAuthorizationPlatformPublicKeyCredentialProvider` for **Apple Passkeys (iCloud Keychain)**, **Google Passkeys**, and **1Password Passkeys** with 4-step first-time setup guides (`webcredentials:aeonzerox.github.io`).
- **Home Screen & Lock Screen Widget (`WidgetKit`)**: `systemSmall`, `systemMedium`, `systemLarge`, and `accessoryRectangular` widgets powered by App Groups (`group.com.droid.sunrisecalendar.shared`).
- **Live Hourly Weather & RFC 5545 `.ics` Engine**: Key-free Open-Meteo weather + Apple/Google `.ics` import/export.

## Building in Xcode (macOS)

```bash
cd ios
brew install xcodegen
xcodegen generate
open GoldenCalendar.xcodeproj
```

1. Select your **Apple Developer Team** in Signing & Capabilities for both `GoldenCalendar` and `GoldenCalendarWidget`.
2. Replace `TEAMID` in [`docs/.well-known/apple-app-site-association`](../docs/.well-known/apple-app-site-association) with your 10-character Apple Team ID so iOS verifies `webcredentials:aeonzerox.github.io` for Passkeys.
3. Build & Run (`Cmd+R`) on any iOS 17+ iPhone, iPad, or Simulator!

> Every push to `ios/` is also automatically generated, compiled, and unit-tested on GitHub's `macos-latest` Xcode CI runner via [`.github/workflows/ios-ci.yml`](../.github/workflows/ios-ci.yml).
