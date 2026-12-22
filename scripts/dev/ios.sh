#!/usr/bin/env bash
# Build and run the app in the iOS simulator. Metro uses 8090 because Nexus takes 8081.
. "$(dirname "$0")/lib.sh"
is_mac || die "the iOS simulator needs macOS"
has pod || die "CocoaPods not found, run: just install"
[ -f "$MOBILE/.env" ] || die "no mobile/.env file, run: just install"
export LANG="${LANG:-en_US.UTF-8}"

refresh_native ios
exec npx expo run:ios --port 8090
