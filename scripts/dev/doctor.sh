#!/usr/bin/env bash
# Report what is ready. Exits with 1 when something required is missing.
. "$(dirname "$0")/lib.sh"
failed=0
need() { missing "$*"; failed=1; }

echo "Backend"
if home="$(find_java_home)"; then ok "JDK $JAVA_VERSION ($home)"; else need "JDK $JAVA_VERSION"; fi
if docker_running; then ok "Docker"; else need "Docker (install it or start it)"; fi
if [ -f "$ROOT/.env" ] && grep -q '^JWT_SECRET=.' "$ROOT/.env"; then ok ".env"; else need ".env with JWT_SECRET"; fi
if [ "$(git -C "$ROOT" config core.hooksPath || true)" = .githooks ]; then ok "Git hooks"; else need "Git hooks"; fi

echo "Mobile"
if node_ok && has npm; then ok "Node $(node -v)"; else need "Node.js 22.13+, 24.3+ or 26+"; fi
if [ -d "$MOBILE/node_modules" ]; then ok "npm packages"; else need "npm packages"; fi
if [ -f "$MOBILE/.env" ]; then ok "mobile/.env"; else need "mobile/.env"; fi

echo "Web panel"
if [ -d "$WEB/node_modules" ]; then ok "npm packages"; else need "npm packages"; fi

if is_mac; then
  echo "iOS simulator (optional)"
  if xcodebuild -version >/dev/null 2>&1; then ok "Xcode"; else missing "Xcode (App Store)"; fi
  if xcrun simctl list runtimes 2>/dev/null | grep -q '^iOS'; then ok "iOS simulator"; else
    missing "iOS simulator (Xcode > Settings > Components)"
  fi
  if has pod; then ok "CocoaPods"; else missing "CocoaPods"; fi
  for key in EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID EXPO_PUBLIC_GOOGLE_IOS_URL_SCHEME; do
    if grep -q "^$key=." "$MOBILE/.env" 2>/dev/null; then ok "$key"; else
      missing "$key in mobile/.env (ask the Google Cloud project owner, needed to sign in)"
    fi
  done
fi

echo "Android phone (optional)"
if sdk="$(find_android_sdk)"; then ok "Android SDK ($sdk)"; else missing "Android SDK (install Android Studio and open it once)"; fi
if find_android_java_home >/dev/null; then ok "Android Studio JDK"; else missing "Android Studio JDK"; fi
if is_windows && [ "${#ROOT}" -gt 25 ]; then
  missing "short project path: Android builds can exceed the Windows path limit, clone to C:/dev/plomba"
fi

if [ "$failed" = 1 ]; then echo "Something is missing, run: just install"; exit 1; fi
echo "Ready. Next: just dev"
