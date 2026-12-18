#!/usr/bin/env bash
set -euo pipefail

REPO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION_TAG="${1:-v2.17.0}"
DOCS_DIR="/storage/emulated/10/Documents"
REPO_SLUG="AeonZeroX/Golden-Calendar"

cd "$REPO_DIR"

echo "=== Golden Calendar GitHub Launch Helper ($VERSION_TAG) ==="

if ! command -v gh >/dev/null 2>&1; then
  echo "Error: GitHub CLI (gh) is not installed."
  exit 1
fi

if ! gh auth status >/dev/null 2>&1; then
  echo "You are not logged in to GitHub CLI yet."
  echo "Run: gh auth login --web -h github.com -p https"
  echo "Then re-run: ./scripts/publish-github-release.sh $VERSION_TAG"
  exit 1
fi

echo "1/4 Pushing main branch to origin..."
git push -u origin main

echo "2/4 Enabling GitHub Pages (GitHub Actions deployment from docs/)..."
gh api --method POST "repos/$REPO_SLUG/pages" -f build_type=workflow >/dev/null 2>&1 || \
  gh api --method PUT "repos/$REPO_SLUG/pages" -f build_type=workflow >/dev/null 2>&1 || \
  echo "Note: Enable Pages in GitHub -> Settings -> Pages -> Source: GitHub Actions"

echo "3/4 Tagging $VERSION_TAG and pushing tag..."
if ! git rev-parse "$VERSION_TAG" >/dev/null 2>&1; then
  git tag -a "$VERSION_TAG" -m "Golden Calendar $VERSION_TAG"
fi
git push origin "$VERSION_TAG"

echo "4/4 Creating/updating GitHub Release $VERSION_TAG with signed APK & Play Store AAB..."
ASSETS=()
for f in \
  "$DOCS_DIR/Golden-Calendar-release.apk" \
  "$DOCS_DIR/Golden-Calendar-release.aab" \
  "$DOCS_DIR/Golden-Calendar-wear-release.apk" \
  "$DOCS_DIR/Golden-Calendar-wear-release.aab" \
  "$DOCS_DIR/Golden-Calendar-debug.apk"; do
  if [ -f "$f" ]; then
    ASSETS+=("$f")
  fi
done

if gh release view "$VERSION_TAG" --repo "$REPO_SLUG" >/dev/null 2>&1; then
  if [ "${#ASSETS[@]}" -gt 0 ]; then
    gh release upload "$VERSION_TAG" "${ASSETS[@]}" --repo "$REPO_SLUG" --clobber
  fi
else
  gh release create "$VERSION_TAG" "${ASSETS[@]}" \
    --repo "$REPO_SLUG" \
    --title "Golden Calendar $VERSION_TAG" \
    --notes "Signed Android Release APK, Play Store App Bundle (.aab), Wear OS Pixel Watch APK/AAB, and Debug APK for Golden Calendar $VERSION_TAG." \
    --latest
fi

echo ""
echo "Done! Your Golden Calendar site and downloads are publishing:"
echo "  Splash Page:    https://aeonzerox.github.io/Golden-Calendar/"
echo "  Latest Release: https://github.com/$REPO_SLUG/releases/latest"
echo "  Direct APK:     https://github.com/$REPO_SLUG/releases/latest/download/Golden-Calendar-release.apk"
