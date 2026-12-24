#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
VERSION="1.0.0"
OUT="$ROOT/dist/bigid-$VERSION"

rm -rf "$ROOT/dist"
mkdir -p "$OUT/backend" "$OUT/frontend" "$OUT/deploy"

mvn -f "$ROOT/pom.xml" -B -DskipTests package
cp "$ROOT/backend/gateway/target/gateway.jar" "$OUT/backend/"
cp "$ROOT/backend/identity-service/target/identity-service.jar" "$OUT/backend/"
cp "$ROOT/backend/content-service/target/content-service.jar" "$OUT/backend/"
cp "$ROOT/backend/social-service/target/social-service.jar" "$OUT/backend/"
cp "$ROOT/backend/notification-service/target/notification-service.jar" "$OUT/backend/"

npm --prefix "$ROOT/frontend" ci || npm --prefix "$ROOT/frontend" install
npm --prefix "$ROOT/frontend" run build
mkdir -p "$OUT/frontend/dist" "$OUT/frontend/src"
cp -R "$ROOT/frontend/dist/." "$OUT/frontend/dist/"
cp -R "$ROOT/frontend/src/." "$OUT/frontend/src/"
cp "$ROOT/frontend/package.json" "$ROOT/frontend/vite.config.ts" "$OUT/frontend/"

cp -R "$ROOT/deploy/." "$OUT/deploy/"
cp "$ROOT/README.md" "$ROOT/Jenkinsfile" "$ROOT/.env.example" "$OUT/"
mkdir -p "$OUT/.github"
cp -R "$ROOT/.github/." "$OUT/.github/"
cp -R "$ROOT/scripts" "$OUT/scripts"

tar -czf "$ROOT/dist/bigid-$VERSION.tar.gz" -C "$ROOT/dist" "bigid-$VERSION"
echo "Packaged $ROOT/dist/bigid-$VERSION.tar.gz"
