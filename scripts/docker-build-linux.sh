#!/usr/bin/env bash
# Build Linux packages (deb/rpm/zip) in Docker.
# Usage: scripts/docker-build-linux.sh [arm64|amd64]   (default: host arch)
# Output: out-docker/<arch>/make/...
set -euo pipefail
ARCH="${1:-}"
cd "$(dirname "$0")/.."
PLATFORM_ARG=()
[ -n "$ARCH" ] && PLATFORM_ARG=(--platform "linux/$ARCH")
OUT="out-docker/${ARCH:-native}"
mkdir -p "$OUT"
docker run --rm "${PLATFORM_ARG[@]}" -v "$PWD":/src:ro -v "$PWD/$OUT":/out node:20-bookworm bash -euc '
  apt-get update -qq
  apt-get install -y -qq rpm dpkg fakeroot libsecret-1-dev build-essential python3 zip >/dev/null
  cp -r /src /build && cd /build
  rm -rf node_modules out
  npm install
  npm run make
  cp -r out/make /out/
'
echo "Done -> $OUT/make"
