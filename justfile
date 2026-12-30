# Local development commands. Run `just` to list them.

# `sh` and not `bash`: on Windows `bash` can start WSL instead of Git Bash.
set shell := ["sh", "-euc"]

# List available commands
default:
    @just --list --unsorted

# Install missing tools and dependencies, create local config (safe to re-run)
install:
    @scripts/dev/install.sh

# Show what is installed and what is missing
doctor:
    @scripts/dev/doctor.sh

# Start the database and the API on http://localhost:8080
dev: db
    @scripts/dev/mvn.sh spring-boot:run

# Start only the database
db:
    @scripts/dev/db.sh up

# Build and open the app in the iOS simulator
ios:
    @scripts/dev/ios.sh

# Build and open the app on a phone connected by cable (ios or android, detected when omitted)
phone platform="":
    @scripts/dev/phone.sh {{ quote(platform) }}

# Start the admin and manager web panel on http://localhost:5173 (needs `just dev` in another terminal)
[doc("Start the admin and manager web panel on http://localhost:5173")]
panel:
    cd web && npm run dev

# Preview the app in a browser (UI only, Google sign-in does not work there)
web:
    cd mobile && npx expo start --web --port 8090

# Run all tests
test: test-backend test-mobile test-web

# Run backend tests, including the PostGIS ones when the branch has them
test-backend:
    @scripts/dev/test-backend.sh

# Run mobile tests and the type check
# Watchman hangs on macOS when it may not read the project folder (e.g. on the Desktop).
[doc("Run mobile tests and the type check")]
test-mobile:
    cd mobile && npm test -- --no-watchman && npm run typecheck

# Run web panel tests and the type check
test-web:
    cd web && npm test && npm run typecheck

# Format Java code
fmt:
    @scripts/dev/mvn.sh spotless:apply

# Print an access token for a local test user (CITIZEN, MANAGER or ADMIN)
token role="CITIZEN":
    @scripts/dev/token.sh {{ quote(role) }}

# Stop the database, keep its data
stop:
    @scripts/dev/db.sh stop

# Delete all local database data
[confirm("Delete all data in the local Plomba database? [y/N]")]
reset-db:
    @scripts/dev/db.sh reset
