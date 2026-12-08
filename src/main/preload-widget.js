const { contextBridge, ipcRenderer } = require('electron');

// Minimal, explicit surface for the Quick Controls widget (no Node in the renderer).
contextBridge.exposeInMainWorld('widgetAPI', {
    close: () => ipcRenderer.send('toggle-widget'),
    openMainWindow: () => ipcRenderer.send('open-main-window'),
    triggerAction: (type) => ipcRenderer.send('trigger-widget-action', { type: String(type) })
});
