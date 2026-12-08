#!/usr/bin/env bash
# One-shot: build the Linux arm64 zip/deb/rpm, then the Arch (aarch64) package.
set -euo pipefail
cd "$(dirname "$0")"
./docker-build-linux.sh arm64
./docker-build-arch.sh arm64
