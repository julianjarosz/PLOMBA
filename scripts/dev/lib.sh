# Shared helpers, sourced by the other scripts.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
BACKEND="$ROOT/PLOMBA/plomba"
MOBILE="$ROOT/mobile"
WEB="$ROOT/web"
JAVA_VERSION=25

# Homebrew can install CocoaPods without linking it, so look in its own folder too.
for dir in /opt/homebrew/opt/cocoapods/bin /usr/local/opt/cocoapods/bin; do
  if [ -d "$dir" ]; then PATH="$PATH:$dir"; fi
done
export PATH

ok() { printf '  ok       %s\n' "$*"; }
missing() { printf '  missing  %s\n' "$*"; }
info() { printf '==> %s\n' "$*" >&2; }
die() { printf 'Error: %s\n' "$*" >&2; exit 1; }
has() { command -v "$1" >/dev/null 2>&1; }
is_mac() { [ "$(uname -s)" = Darwin ]; }
is_windows() { case "$(uname -s)" in MINGW* | MSYS* | CYGWIN*) true ;; *) false ;; esac; }

# Expo 58 and React Native 0.88 need Node 22.13+, 24.3+ or 26+.
node_ok() {
  has node && node -e '
    const [major, minor] = process.versions.node.split(".").map(Number);
    process.exit((major === 22 && minor >= 13) || (major === 24 && minor >= 3) || major >= 26 ? 0 : 1)'
}

port_busy() { (exec 3<>"/dev/tcp/127.0.0.1/$1") 2>/dev/null; }

# Print the Android SDK folder, also when ANDROID_HOME is unset or outdated.
find_android_sdk() {
  local dir
  for dir in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Library/Android/sdk" \
    "${LOCALAPPDATA:-}/Android/Sdk" "$HOME/Android/Sdk"; do
    if [ -n "$dir" ] && [ -x "$dir/platform-tools/adb" ]; then
      printf '%s\n' "$dir"
      return 0
    fi
  done
  return 1
}

# Print the JDK bundled with Android Studio, the one Android builds are tested with.
find_android_java_home() {
  local dir
  for dir in "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
    "${PROGRAMFILES:-C:/Program Files}/Android/Android Studio/jbr" \
    /opt/android-studio/jbr "$HOME/android-studio/jbr"; do
    if [ -x "$dir/bin/javac" ]; then
      printf '%s\n' "$dir"
      return 0
    fi
  done
  return 1
}

# mobile/ios and mobile/android are generated from the config, so rebuild them after it changes.
refresh_native() {
  local platform="$1"
  cd "$MOBILE"
  if [ -d "$platform" ] && { [ .env -nt "$platform" ] || [ app.config.ts -nt "$platform" ] || [ package.json -nt "$platform" ]; }; then
    info "Configuration changed, regenerating mobile/$platform"
    CI=1 npx expo prebuild --clean --platform "$platform"
    touch "$platform"
  fi
}

# Print the home of a JDK with the required major version, whatever `java` points to.
find_java_home() {
  local dir
  for dir in \
    "${JAVA_HOME:-}" \
    /opt/homebrew/opt/openjdk@$JAVA_VERSION/libexec/openjdk.jdk/Contents/Home \
    /usr/local/opt/openjdk@$JAVA_VERSION/libexec/openjdk.jdk/Contents/Home \
    /opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home \
    /usr/local/opt/openjdk/libexec/openjdk.jdk/Contents/Home \
    "$(/usr/libexec/java_home -v $JAVA_VERSION 2>/dev/null || true)" \
    "$(has java && java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java\.home = //p' | tr -d '\r' || true)"; do
    if [ -n "$dir" ] && [ -x "$dir/bin/javac" ] &&
      "$dir/bin/javac" -version 2>&1 | grep -q "^javac $JAVA_VERSION\b"; then
      printf '%s\n' "$dir"
      return 0
    fi
  done
  return 1
}

docker_running() { has docker && docker info >/dev/null 2>&1; }

# Docker Compose for the backend. The PostGIS image has no arm64 build, so run it emulated.
compose() {
  if grep -q 'image: postgis/' "$BACKEND/compose.yaml"; then
    export DOCKER_DEFAULT_PLATFORM=linux/amd64
  fi
  COMPOSE_IGNORE_ORPHANS=true docker compose -f "$BACKEND/compose.yaml" "$@"
}

load_env() {
  [ -f "$ROOT/.env" ] || die "no .env file, run: just install"
  set -a
  # shellcheck disable=SC1091
  . "$ROOT/.env"
  set +a
}
