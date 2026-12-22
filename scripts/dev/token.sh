#!/usr/bin/env bash
# Create a local test user and print an access token signed with the local JWT_SECRET.
. "$(dirname "$0")/lib.sh"

role="${1:-CITIZEN}"
case "$role" in CITIZEN | MANAGER | ADMIN) ;; *) die "role must be CITIZEN, MANAGER or ADMIN" ;; esac
load_env
docker_running || die "Docker is not running"

sql() { compose exec -T postgres psql -U plomba -d plomba -qtA -v ON_ERROR_STOP=1 -c "$1"; }

[ "$(sql "SELECT to_regclass('public.users') IS NOT NULL" 2>/dev/null)" = t ] ||
  die "database is not ready, run: just dev"

USER_ID="$(sql "INSERT INTO users (id, google_id, email, name, role, created_at)
  VALUES (gen_random_uuid(), 'local-$role', 'local-$role@example.org', 'Local $role', '$role', now())
  ON CONFLICT (google_id) DO UPDATE SET role = EXCLUDED.role RETURNING id")"

# Same claims as AuthService.issueTokens, but valid for 12 hours.
USER_ID="$USER_ID" ROLE="$role" node -e '
  const { createHmac } = require("crypto");
  const part = (o) => Buffer.from(JSON.stringify(o)).toString("base64url");
  const now = Math.floor(Date.now() / 1000);
  const { USER_ID, ROLE, JWT_SECRET } = process.env;
  const body = part({ alg: "HS256" }) + "." + part({
    iss: "plomba", sub: USER_ID, iat: now, exp: now + 12 * 3600,
    email: `local-${ROLE}@example.org`, roles: [ROLE],
  });
  console.log(body + "." + createHmac("sha256", JWT_SECRET).update(body).digest("base64url"));
'
