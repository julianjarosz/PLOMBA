#!/usr/bin/env bash
# Run the backend build and tests. PostGIS tests are skipped by Maven unless they get
# a database, so give each suite a fresh, temporary one next to the development data.
. "$(dirname "$0")/lib.sh"

if [ -z "$(find "$BACKEND/src/test" -name 'PostgisMigrationTests.java')" ]; then
  exec "$ROOT/scripts/dev/mvn.sh" clean verify
fi

"$ROOT/scripts/dev/db.sh" up
drop() {
  for db in plomba_test_migration plomba_test_report; do
    compose exec -T postgres dropdb -U plomba --if-exists --force "$db"
  done
}
drop
trap drop EXIT
for db in plomba_test_migration plomba_test_report; do
  compose exec -T postgres createdb -U plomba -T template0 "$db"
done

# Git Bash would treat these URLs as file paths.
export MSYS2_ENV_CONV_EXCL="MIGRATION_TEST_URL;REPORT_TEST_URL"
for suite in MIGRATION REPORT; do
  name="plomba_test_$(printf '%s' "$suite" | tr '[:upper:]' '[:lower:]')"
  export "${suite}_TEST_URL=jdbc:postgresql://localhost:5432/$name"
  export "${suite}_TEST_USER=plomba" "${suite}_TEST_PASSWORD=plomba"
done
"$ROOT/scripts/dev/mvn.sh" clean verify
