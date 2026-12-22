#!/usr/bin/env bash
# Manage the local database: up | stop | reset
. "$(dirname "$0")/lib.sh"
docker_running || die "Docker is not running"

sql() { compose exec -T postgres psql -U plomba -d plomba -qtA -v ON_ERROR_STOP=1 -c "$1" 2>/dev/null; }

# postgres:17 and the PostGIS image ship different collation versions. After switching
# between them on the same volume, text indexes must be rebuilt.
fix_collation() {
  if [ "$(sql "SELECT datcollversion IS DISTINCT FROM pg_database_collation_actual_version(oid)
      FROM pg_database WHERE datname = 'plomba'")" = t ]; then
    info "Database image changed, rebuilding indexes"
    sql "REINDEX DATABASE plomba" && sql "ALTER DATABASE plomba REFRESH COLLATION VERSION" ||
      info "Could not rebuild them (going back from PostGIS?). For a clean database run: just reset-db"
  fi
}

case "${1:-}" in
  up)
    if [ -z "$(compose ps -q --status running postgres)" ] && port_busy 5432; then
      die "port 5432 is taken, probably by another PostgreSQL. Stop it and try again"
    fi
    compose up -d postgres
    info "Waiting for the database"
    for _ in $(seq 60); do
      # -h: during first-time setup Postgres listens on the socket only
      if compose exec -T postgres pg_isready -q -h 127.0.0.1 -U plomba -d plomba 2>/dev/null; then fix_collation; exit 0; fi
      sleep 1
    done
    die "database did not start, check: docker compose -f PLOMBA/plomba/compose.yaml logs postgres"
    ;;
  stop) compose stop postgres ;;
  reset) compose rm --stop --force postgres && docker volume rm -f plomba_plomba-pgdata ;;
  *) die "usage: db.sh up|stop|reset" ;;
esac
