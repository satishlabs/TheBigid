#!/usr/bin/env bash
set -euo pipefail
source "$(cd "$(dirname "$0")" && pwd)/lib.sh"

if [[ -x /opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home/bin/java ]]; then
  export JAVA_HOME="/opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home"
  export PATH="$JAVA_HOME/bin:$PATH"
fi

require_cmd mvn
require_cmd npm

export TESTCONTAINERS_RYUK_DISABLED="${TESTCONTAINERS_RYUK_DISABLED:-false}"

echo "==> Backend tests"
mvn -f "$ROOT/pom.xml" -B verify

echo "==> Frontend tests and build"
if [[ -f "$ROOT/frontend/package-lock.json" ]]; then
  npm --prefix "$ROOT/frontend" ci
else
  npm --prefix "$ROOT/frontend" install
fi
npm --prefix "$ROOT/frontend" test
npm --prefix "$ROOT/frontend" run build
