const { contextBridge, ipcRenderer } = require('electron');
// Only exposed to the local setup page (HA pages get nothing meaningful from this).
contextBridge.exposeInMainWorld('lite', {
  getUrl: () => ipcRenderer.invoke('lite-get-url'),
  saveUrl: (u) => ipcRenderer.invoke('lite-save-url', u),
});
