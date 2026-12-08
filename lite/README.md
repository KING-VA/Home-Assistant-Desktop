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
