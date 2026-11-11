#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"

CACHE_DIR="$HOME/.cache/projects/$(basename "$PWD")-$(pwd -P | sha1sum | cut -c1-8)/gradle"

echo "🌅 Building & Testing Sunrise Calendar locally for Googlebook..."
./gradlew testDebugUnitTest assembleDebug assembleRelease --project-cache-dir="$CACHE_DIR"

cp -f app/build/outputs/apk/debug/SunriseCalendar-debug.apk /storage/emulated/10/Documents/SunriseCalendar-debug.apk
cp -f app/build/outputs/apk/release/SunriseCalendar-release.apk /storage/emulated/10/Documents/SunriseCalendar-release.apk

echo "✅ Local Googlebook Deployment Artifacts Ready:"
echo "   • Debug APK:   /storage/emulated/10/Documents/SunriseCalendar-debug.apk"
echo "   • Release APK: /storage/emulated/10/Documents/SunriseCalendar-release.apk"
