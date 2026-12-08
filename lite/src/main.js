// Home Assistant Lite — a bare window around your Home Assistant dashboard.
// No menu bar, no sensors, no tray, no updater. Just the web UI.
const { app, BrowserWindow, Menu, ipcMain, shell } = require('electron');
const fs = require('fs');
const path = require('path');

const configFile = () => path.join(app.getPath('userData'), 'lite-config.json');

function readConfig() {
  try { return JSON.parse(fs.readFileSync(configFile(), 'utf8')); } catch { return {}; }
}
function writeConfig(cfg) {
  fs.writeFileSync(configFile(), JSON.stringify(cfg));
}

function normalizeUrl(input) {
  let s = String(input || '').trim();
  if (!s) return null;
  if (!/^https?:\/\//i.test(s)) s = 'http://' + s;
  try { return new URL(s).origin + new URL(s).pathname.replace(/\/$/, ''); } catch { return null; }
}

let win = null;

function createWindow() {
  const cfg = readConfig();
  win = new BrowserWindow({
    width: cfg.bounds?.width || 1200,
    height: cfg.bounds?.height || 800,
    x: cfg.bounds?.x,
    y: cfg.bounds?.y,
    autoHideMenuBar: true,
    title: 'Home Assistant',
    webPreferences: {
      partition: 'persist:homeassistant',
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      preload: path.join(__dirname, 'preload.js'),
    },
  });
  win.removeMenu?.();
  if (cfg.maximized) win.maximize();

  const save = () => {
    if (!win || win.isDestroyed()) return;
    const c = readConfig();
    c.maximized = win.isMaximized();
    if (!win.isMaximized() && !win.isMinimized()) c.bounds = win.getBounds();
    writeConfig(c);
  };
  win.on('close', save);

  // Links to other sites open in the default browser; HA stays in-window.
  const haOrigin = () => { try { return new URL(readConfig().url).origin; } catch { return null; } };
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https?:/i.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
  win.webContents.on('will-navigate', (e, url) => {
    if (url.startsWith('file:')) return;
    if (new URL(url).origin !== haOrigin()) { e.preventDefault(); shell.openExternal(url); }
  });

  // Ctrl/Cmd+Shift+U → change server URL
  win.webContents.on('before-input-event', (e, input) => {
    if (input.type === 'keyDown' && input.shift && (input.control || input.meta) && input.key.toLowerCase() === 'u') {
      e.preventDefault();
      win.loadFile(path.join(__dirname, 'setup.html'));
    }
  });

  load();
}

function load() {
  const { url } = readConfig();
  if (url) win.loadURL(url);
  else win.loadFile(path.join(__dirname, 'setup.html'));
}

ipcMain.handle('lite-get-url', () => readConfig().url || '');
ipcMain.handle('lite-save-url', (e, input) => {
  const url = normalizeUrl(input);
  if (!url) return false;
  writeConfig({ ...readConfig(), url });
  load();
  return true;
});

app.whenReady().then(() => {
  // macOS needs a menu for Cmd+Q/C/V to work; keep it to the bare roles.
  if (process.platform === 'darwin') {
    Menu.setApplicationMenu(Menu.buildFromTemplate([
      { role: 'appMenu' },
      { role: 'editMenu' },
      { role: 'windowMenu' },
    ]));
  } else {
    Menu.setApplicationMenu(null);
  }
  createWindow();
  app.on('activate', () => { if (!BrowserWindow.getAllWindows().length) createWindow(); });
});

app.on('window-all-closed', () => app.quit());
