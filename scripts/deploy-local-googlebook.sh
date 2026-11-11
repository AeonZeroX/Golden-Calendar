#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"

CACHE_DIR="$HOME/.cache/projects/$(basename "$PWD")-$(pwd -P | sha1sum | cut -c1-8)/gradle"

echo "🌅 Building & Testing Sunrise Calendar v1.3.0 for Googlebook & Pixel 10 Pro..."
./gradlew testDebugUnitTest assembleDebug assembleRelease --max-workers=2 --project-cache-dir="$CACHE_DIR"

cp -f app/build/outputs/apk/debug/SunriseCalendar-debug.apk /storage/emulated/10/Documents/SunriseCalendar-debug.apk
cp -f app/build/outputs/apk/release/SunriseCalendar-release.apk /storage/emulated/10/Documents/SunriseCalendar-release.apk
cp -f app/build/outputs/apk/release/SunriseCalendar-release.apk /storage/emulated/10/Download/SunriseCalendar-release.apk 2>/dev/null || true

echo "✅ Local Googlebook Deployment Artifacts Ready:"
echo "   • Release APK: /storage/emulated/10/Documents/SunriseCalendar-release.apk"
echo "   • Debug APK:   /storage/emulated/10/Documents/SunriseCalendar-debug.apk"

if command -v adb >/dev/null 2>&1; then
  CONNECTED_SERIALS=$(adb devices | awk 'NR>1 && $2=="device" {print $1}')
  if [ -n "$CONNECTED_SERIALS" ]; then
    for SERIAL in $CONNECTED_SERIALS; do
      echo "📲 Installing Sunrise Calendar v1.3.0 onto connected device ($SERIAL)..."
      adb -s "$SERIAL" install -r app/build/outputs/apk/release/SunriseCalendar-release.apk
      adb -s "$SERIAL" shell am start -n com.droid.sunrisecalendar/.MainActivity
      echo "✅ Installed & launched on $SERIAL!"
    done
  else
    echo "ℹ️  No active ADB device detected yet. For Pixel 10 Pro wireless/USB deployment:"
    echo "   adb connect <PIXEL_10_PRO_IP>:<PORT> && adb install -r /storage/emulated/10/Documents/SunriseCalendar-release.apk"
  fi
fi
