#!/usr/bin/env bash
# Build an Arch Linux package (.pkg.tar.zst) in Docker from a locally built Linux zip.
# Prerequisite: scripts/docker-build-linux.sh <arch>   (produces the zip)
# Usage: scripts/docker-build-arch.sh [amd64|arm64]    (default: amd64)
# Output: out-docker/<arch>/arch/*.pkg.tar.zst
set -euo pipefail
ARCH="${1:-amd64}"
cd "$(dirname "$0")/.."

case "$ARCH" in
  amd64) IMAGE="archlinux:base-devel"; PKGARCH="x86_64" ;;
  arm64) IMAGE="menci/archlinuxarm:base-devel"; PKGARCH="aarch64" ;;  # community Arch Linux ARM image
  *) echo "Unknown arch: $ARCH (use amd64 or arm64)" >&2; exit 1 ;;
esac

ZIP="$(ls out-docker/"$ARCH"/make/zip/linux/*/*.zip 2>/dev/null | head -n1 || true)"
if [ -z "$ZIP" ]; then
  echo "No zip found in out-docker/$ARCH. Run scripts/docker-build-linux.sh $ARCH first." >&2
  exit 1
fi
VERSION="$(node -p "require('./package.json').version")"
mkdir -p "out-docker/$ARCH/arch"

docker run --rm --platform "linux/$ARCH" \
  -e PKGVER="$VERSION" -e PKGARCH="$PKGARCH" -e ZIPNAME="$(basename "$ZIP")" \
  -v "$PWD/$(dirname "$ZIP")":/zip:ro \
  -v "$PWD/src/assets/logo.png":/icon.png:ro \
  -v "$PWD/out-docker/$ARCH/arch":/out \
  "$IMAGE" bash -euc '
    useradd -m builder
    mkdir /home/builder/pkg && cd /home/builder/pkg
    cp "/zip/$ZIPNAME" ./app.zip
    cp /icon.png ./icon.png
    cat > PKGBUILD <<PKG
pkgname=home-assistant-desktop
pkgver=$PKGVER
pkgrel=1
pkgdesc="A premium desktop client for Home Assistant"
arch=("$PKGARCH")
url="https://github.com/nexos20lv/Home-Assistant-Desktop"
license=("MIT")
depends=("gtk3" "nss" "alsa-lib" "libsecret" "libxss" "libxtst" "xdg-utils")
options=("!strip")
source=("app.zip" "icon.png")
sha256sums=("SKIP" "SKIP")

package() {
  install -d "\$pkgdir/opt/home-assistant-desktop" "\$pkgdir/usr/bin"
  cp -r "\$srcdir"/*/. "\$pkgdir/opt/home-assistant-desktop/"
  chmod 4755 "\$pkgdir/opt/home-assistant-desktop/chrome-sandbox" || true
  ln -s /opt/home-assistant-desktop/home-assistant-desktop "\$pkgdir/usr/bin/home-assistant-desktop"
  install -Dm644 "\$srcdir/icon.png" "\$pkgdir/usr/share/icons/hicolor/256x256/apps/home-assistant-desktop.png"
  install -Dm644 /dev/stdin "\$pkgdir/usr/share/applications/home-assistant-desktop.desktop" <<DESKTOP
[Desktop Entry]
Name=Home Assistant Desktop
Exec=home-assistant-desktop %U
Icon=home-assistant-desktop
Type=Application
Categories=Utility;
DESKTOP
}
PKG
    chown -R builder:builder .
    su builder -c "makepkg -f --noconfirm --nodeps"
    cp ./*.pkg.tar* /out/
  '
echo "Done -> out-docker/$ARCH/arch"
