#!/usr/bin/env bash
# Prepare a machine for development. Installs only what is missing and never overwrites config.
. "$(dirname "$0")/lib.sh"

brew_install() {
  has brew || die "$1 is missing. Install it manually, or install Homebrew first: https://brew.sh"
  info "Installing $1"
  # A failed link still leaves a usable install, which lib.sh can find.
  HOMEBREW_NO_INSTALL_UPGRADE=1 brew install "$1" || [ -d "$(brew --prefix "$1")/bin" ]
}

if is_mac; then
  find_java_home >/dev/null || brew_install "openjdk@$JAVA_VERSION"
  has node || brew_install node
else
  tools=()
  find_java_home >/dev/null || tools+=("JDK $JAVA_VERSION (Windows: winget install EclipseAdoptium.Temurin.$JAVA_VERSION.JDK)")
  has node || tools+=("Node.js (Windows: winget install OpenJS.NodeJS.LTS)")
  if [ "${#tools[@]}" -gt 0 ]; then
    for tool in "${tools[@]}"; do missing "$tool"; done
    die "install the tools above, open a new terminal and run: just install"
  fi
fi
node_ok || die "Node $(node -v) is not supported, update it to the current LTS version"
if is_mac && xcodebuild -version >/dev/null 2>&1; then
  has pod || brew_install cocoapods
fi

info "Enabling Git hooks"
git -C "$ROOT" config core.hooksPath .githooks

if ! grep -qs '^JWT_SECRET=.' "$ROOT/.env"; then
  info "Creating a local JWT_SECRET in .env"
  printf 'JWT_SECRET=%s\n' "$(node -p 'require("crypto").randomBytes(32).toString("hex")')" >>"$ROOT/.env"
fi

if [ ! -f "$MOBILE/.env" ]; then
  info "Creating mobile/.env"
  web_client="$(sed -n 's/^plomba.auth.google-client-ids=//p' "$BACKEND/src/main/resources/application.properties" | tr -d '\r' | cut -d, -f1)"
  cat >"$MOBILE/.env" <<EOF
# Keep localhost, also for phones: "just phone" sets their address.
EXPO_PUBLIC_API_URL=http://localhost:8080
EXPO_PUBLIC_GOOGLE_WEB_CLIENT_ID=$web_client
# Needed for Google sign-in on iOS. Ask the Google Cloud project owner.
EXPO_PUBLIC_GOOGLE_IOS_CLIENT_ID=
EXPO_PUBLIC_GOOGLE_IOS_URL_SCHEME=
# Only for "just phone" on an iPhone, when Apple says pl.warszawa.plomba is not available.
PLOMBA_IOS_BUNDLE_ID=
EOF
fi

info "Installing mobile packages"
(cd "$MOBILE" && npm ci --no-audit --no-fund)

info "Installing web panel packages"
(cd "$WEB" && npm ci --no-audit --no-fund)

info "Downloading backend dependencies and compiling"
"$ROOT/scripts/dev/mvn.sh" -q test-compile

if docker_running; then
  info "Downloading the database image"
  compose pull -q postgres
fi

echo
"$ROOT/scripts/dev/doctor.sh"
