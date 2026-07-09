#!/usr/bin/env bash
#
# run.sh — start the Lucky Dip app with one command.
#
# It will:
#   1. check Java is available
#   2. make sure MongoDB is running (and try to start it if not)
#   3. build the jar (only when sources changed)
#   4. launch the app on http://localhost:8080
#
# Usage:
#   ./run.sh                         # just run it
#   PORT=9090 ./run.sh               # run on a different port
#   MONGODB_URI=mongodb://host/db ./run.sh
#   ./run.sh --brahma.draw.payment-window=8s --brahma.draw.sweep-interval=3s
#            ^ any extra args are passed straight through to the app
#
set -euo pipefail

# --- locate ourselves so the script works from any directory -----------------
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
APP_DIR="$SCRIPT_DIR/demo"
JAR="$APP_DIR/target/demo-0.0.1-SNAPSHOT.jar"

# --- config (override via env) -----------------------------------------------
MONGO_PORT="${MONGO_PORT:-27017}"
APP_PORT="${PORT:-8080}"
MONGODB_URI="${MONGODB_URI:-mongodb://localhost:${MONGO_PORT}/brahma}"

# --- pretty logging ----------------------------------------------------------
log()  { printf '\033[1;34m==>\033[0m %s\n' "$*"; }
warn() { printf '\033[1;33m !!\033[0m %s\n' "$*" >&2; }
die()  { printf '\033[1;31m xx\033[0m %s\n' "$*" >&2; exit 1; }

# True if a TCP port is accepting connections (uses bash's /dev/tcp).
port_open() { (exec 3<>"/dev/tcp/127.0.0.1/$1") >/dev/null 2>&1; }

# --- 1. Java -----------------------------------------------------------------
command -v java >/dev/null 2>&1 || die "Java 21+ is required but 'java' was not found on PATH."

# --- 2. MongoDB --------------------------------------------------------------
ensure_mongo() {
  if port_open "$MONGO_PORT"; then
    log "MongoDB already running on port $MONGO_PORT."
    return
  fi

  log "MongoDB not reachable on port $MONGO_PORT — trying to start it..."
  if command -v mongod >/dev/null 2>&1; then
    for cfg in /opt/homebrew/etc/mongod.conf /usr/local/etc/mongod.conf; do
      if [ -f "$cfg" ]; then
        log "Starting mongod --config $cfg"
        mongod --config "$cfg" --fork >/dev/null 2>&1 || true
        break
      fi
    done
  fi
  # Fallback: Homebrew service.
  if ! port_open "$MONGO_PORT" && command -v brew >/dev/null 2>&1; then
    brew services start mongodb-community >/dev/null 2>&1 || true
  fi

  for _ in $(seq 1 30); do
    port_open "$MONGO_PORT" && { log "MongoDB is up."; return; }
    sleep 1
  done
  die "Could not reach MongoDB on port $MONGO_PORT. Start it manually (see demo/README.md) and re-run."
}
ensure_mongo

# --- 3. Build (only if the jar is missing or sources are newer) --------------
cd "$APP_DIR"
if [ ! -f "$JAR" ] || [ -n "$(find src -name '*.java' -newer "$JAR" 2>/dev/null)" ]; then
  log "Building the app (./mvnw package -DskipTests)..."
  ./mvnw -q -DskipTests package
else
  log "Using existing build: $(basename "$JAR")"
fi

# --- 4. Run ------------------------------------------------------------------
if port_open "$APP_PORT"; then
  warn "Port $APP_PORT is already in use — the app may fail to bind. Stop the other process or set PORT=xxxx."
fi

log "Starting Lucky Dip on http://localhost:${APP_PORT}   (Mongo: ${MONGODB_URI})"
log "Press Ctrl+C to stop."
exec java -jar "$JAR" \
  --server.port="$APP_PORT" \
  --spring.data.mongodb.uri="$MONGODB_URI" \
  "$@"
