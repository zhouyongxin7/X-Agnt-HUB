'use strict';
const { contextBridge, ipcRenderer } = require('electron');

// Narrow, explicit bridge. The renderer has no Node access
// (contextIsolation: true, nodeIntegration: false, sandbox: true).
contextBridge.exposeInMainWorld('hub', {
  loadState: () => ipcRenderer.invoke('state:load'),
  saveState: (state) => ipcRenderer.invoke('state:save', state),
  openExternal: (url) => ipcRenderer.invoke('shell:openExternal', url),
  testConnection: (endpoint) => ipcRenderer.invoke('model:test', endpoint),
  complete: (request) => ipcRenderer.invoke('model:complete', request),
  startStream: (request) => ipcRenderer.invoke('model:streamStart', request),
  cancelStream: (id) => ipcRenderer.invoke('model:streamCancel', id),
  onStreamEvent: (callback) => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on('model:streamEvent', listener);
    return () => ipcRenderer.removeListener('model:streamEvent', listener);
  }
});
