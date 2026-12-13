# Home Assistant Lite

Just your Home Assistant dashboard in a window. No menu bar, tray, sensors, updater or extras.

- `npm install && npm start` to run, `npm run make` to build installers.
- First launch asks for your HA URL. Change it later with **Ctrl/Cmd+Shift+U**.
- Window size/position and your login are remembered.

## Linux / Arch builds (Docker)

```
scripts/docker-build-linux.sh arm64     # deb, rpm, zip -> out-docker/arm64/make
scripts/docker-build-arch.sh arm64      # Arch pkg      -> out-docker/arm64/arch
scripts/build-arch-arm64.sh             # both in one go
```
Use `amd64` instead of `arm64` for x86_64. Installs to `/opt/home-assistant-lite`, with a
`home-assistant-lite` command, a "Home Assistant Lite" launcher entry and icon.

## Android (5.0+)

`android/` is a native app (minSdk 21) that bundles its own browser engine, GeckoView 140
(Firefox 140 ESR), so it doesn't depend on the device's outdated System WebView. Same behaviour as
Lite: asks for your HA URL on first launch, menu -> "Change server URL", external links open in the
browser. One APK per CPU architecture (~85-100 MB each, mostly the engine):

```
cd android && ./gradlew assembleArmv7Debug    # most Android 5.0 devices (32-bit ARM)
./gradlew assembleArm64Debug                  # 64-bit ARM
./gradlew assembleX86_64Debug                 # x86_64 emulators / Chromebooks
adb install -r app/build/outputs/apk/armv7/debug/app-armv7-debug.apk
```
GeckoView 145+ requires Android 8, so 140 is pinned in `app/build.gradle`.
