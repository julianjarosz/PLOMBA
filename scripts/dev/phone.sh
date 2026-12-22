#!/usr/bin/env bash
# Build and run the app on a phone connected by cable: phone.sh [ios|android]
. "$(dirname "$0")/lib.sh"
[ -f "$MOBILE/.env" ] || die "no mobile/.env file, run: just install"

if sdk="$(find_android_sdk)"; then
  export ANDROID_HOME="$sdk"
  PATH="$PATH:$sdk/platform-tools"
fi
# Serial numbers of connected Android devices in the given state.
android_devices() { if has adb; then adb devices | tr -d '\r' | awk -v s="$1" 'NR > 1 && $2 == s { print $1 }'; fi; }

platform="${1:-}"
if [ -z "$platform" ]; then
  if is_mac && [ -z "$(android_devices device)" ]; then platform=ios; else platform=android; fi
fi

curl -s -m 5 -o /dev/null http://localhost:8080 || info "The API is not running, start it in another terminal: just dev"

case "$platform" in
  ios)
    is_mac || die "building for iPhone needs a Mac"
    has pod || die "CocoaPods not found, run: just install"
    if security find-identity -v -p codesigning | grep -q ' 0 valid identities'; then
      die "no Apple certificate. In Xcode > Settings > Accounts add your Apple ID, then Manage Certificates > + > Apple Development"
    fi
    if port_busy 8090; then die "port 8090 is taken, stop 'just ios' or 'just web' first"; fi
    export LANG="${LANG:-en_US.UTF-8}"
    # On the phone localhost is the phone itself, so use the Mac's network name.
    export EXPO_PUBLIC_API_URL="${PHONE_API_URL:-http://$(scutil --get LocalHostName).local:8080}"
    info "The phone will use $EXPO_PUBLIC_API_URL (it must be on the same Wi-Fi)"
    refresh_native ios
    cd "$MOBILE"
    exec npx expo run:ios --device --port 8090
    ;;
  android)
    has adb || die "Android SDK not found. Install Android Studio and open it once to finish its setup"
    if [ -n "$(android_devices unauthorized)" ]; then die "unlock the phone, accept 'Allow USB debugging' and try again"; fi
    devices="$(android_devices device)"
    [ -n "$devices" ] || die "no phone found. Connect it by USB and turn on Developer options > USB debugging"
    # Send the phone's localhost:8080 through the cable, so Wi-Fi and firewalls do not matter.
    for serial in $devices; do adb -s "$serial" reverse tcp:8080 tcp:8080 >/dev/null; done
    export EXPO_PUBLIC_API_URL=http://localhost:8080
    if java_home="$(find_android_java_home)"; then export JAVA_HOME="$java_home"; fi
    refresh_native android
    cd "$MOBILE"
    choose=()
    if [ "$(printf '%s\n' "$devices" | wc -l)" -gt 1 ]; then choose=(--device); fi
    exec npx expo run:android --port 8090 ${choose[@]+"${choose[@]}"}
    ;;
  *) die "usage: just phone [ios|android]" ;;
esac
