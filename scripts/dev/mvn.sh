#!/usr/bin/env bash
# Run Maven for the backend with the right JDK and local config.
. "$(dirname "$0")/lib.sh"

JAVA_HOME="$(find_java_home)" || die "JDK $JAVA_VERSION not found, run: just install"
export JAVA_HOME
load_env

# Use the team Nexus when it is reachable, Maven Central otherwise.
export NEXUS_URL="${NEXUS_URL:-http://localhost:8081}"
settings=()
if curl -fs -m 3 -o /dev/null "$NEXUS_URL/service/rest/v1/status"; then
  settings=(-s "$ROOT/maven-settings.xml")
else
  info "Nexus is not reachable at $NEXUS_URL, using Maven Central"
fi

cd "$BACKEND"
exec sh mvnw -ntp ${settings[@]+"${settings[@]}"} "$@"
