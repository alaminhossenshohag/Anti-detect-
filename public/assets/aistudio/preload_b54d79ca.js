/**
 * Tatsuyo Anti Browser - Preload Script
 * IPC Bridge between main and renderer process
 */

const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('tatsuyoAPI', {
  // Dashboard
  getDashboardStats: () => ipcRenderer.invoke('dashboard:stats'),

  // Profiles
  getAllProfiles: () => ipcRenderer.invoke('profiles:getAll'),
  getProfileById: (id) => ipcRenderer.invoke('profiles:getById', id),
  createProfile: (data) => ipcRenderer.invoke('profiles:create', data),
  updateProfile: (id, data) => ipcRenderer.invoke('profiles:update', id, data),
  deleteProfile: (id) => ipcRenderer.invoke('profiles:delete', id),
  duplicateProfile: (id) => ipcRenderer.invoke('profiles:duplicate', id),
  exportProfiles: (ids) => ipcRenderer.invoke('profiles:export', ids),
  importProfiles: () => ipcRenderer.invoke('profiles:import'),
  bulkCreateProfiles: (count, template) => ipcRenderer.invoke('profiles:bulkCreate', count, template),

  // Browser
  launchBrowser: (profileId) => ipcRenderer.invoke('browser:launch', profileId),
  stopBrowser: (sessionId) => ipcRenderer.invoke('browser:stop', sessionId),
  stopAllBrowsers: () => ipcRenderer.invoke('browser:stopAll'),
  getBrowserSessions: () => ipcRenderer.invoke('browser:getSessions'),
  takeScreenshot: (sessionId) => ipcRenderer.invoke('browser:screenshot', sessionId),
  restartBrowser: (sessionId) => ipcRenderer.invoke('browser:restart', sessionId),
  browserHealthCheck: (sessionId) => ipcRenderer.invoke('browser:healthCheck', sessionId),

  // Proxy
  getAllProxies: () => ipcRenderer.invoke('proxy:getAll'),
  addProxy: (data) => ipcRenderer.invoke('proxy:add', data),
  addMultipleProxies: (proxies) => ipcRenderer.invoke('proxy:addMultiple', proxies),
  checkProxy: (id) => ipcRenderer.invoke('proxy:check', id),
  checkAllProxies: () => ipcRenderer.invoke('proxy:checkAll'),
  checkSelectedProxies: (ids) => ipcRenderer.invoke('proxy:checkSelected', ids),
  deleteProxy: (id) => ipcRenderer.invoke('proxy:delete', id),
  createProxyBridge: (id) => ipcRenderer.invoke('proxy:createBridge', id),
  importProxiesTxt: () => ipcRenderer.invoke('proxy:importTxt'),
  exportProxies: () => ipcRenderer.invoke('proxy:export'),
  startProxyRotation: (groupId, interval) => ipcRenderer.invoke('proxy:startRotation', groupId, interval),
  stopProxyRotation: (groupId) => ipcRenderer.invoke('proxy:stopRotation', groupId),
  getProxyGroups: () => ipcRenderer.invoke('proxy:getGroups'),
  createProxyGroup: (data) => ipcRenderer.invoke('proxy:createGroup', data),

  // Fingerprint
  generateFingerprint: (deviceType) => ipcRenderer.invoke('fingerprint:generate', deviceType),
  validateFingerprint: (data) => ipcRenderer.invoke('fingerprint:validate', data),
  testFingerprint: () => ipcRenderer.invoke('fingerprint:test'),

  // Network
  checkIp: (proxyId) => ipcRenderer.invoke('network:checkIp', proxyId),
  dnsLeakTest: (proxyId) => ipcRenderer.invoke('network:dnsLeakTest', proxyId),
  proxyLeakTest: (proxyId) => ipcRenderer.invoke('network:proxyLeakTest', proxyId),

  // Sessions
  getSessionHistory: (limit) => ipcRenderer.invoke('sessions:getHistory', limit),

  // Logs
  getLogs: (limit) => ipcRenderer.invoke('logs:getAll', limit),
  clearLogs: () => ipcRenderer.invoke('logs:clear'),

  // Bookmarks
  getBookmarks: (profileId) => ipcRenderer.invoke('bookmarks:getAll', profileId),
  addBookmark: (data) => ipcRenderer.invoke('bookmarks:add', data),
  deleteBookmark: (id) => ipcRenderer.invoke('bookmarks:delete', id),

  // Notes
  getAllNotes: () => ipcRenderer.invoke('notes:getAll'),
  createNote: (data) => ipcRenderer.invoke('notes:create', data),
  updateNote: (id, data) => ipcRenderer.invoke('notes:update', id, data),
  deleteNote: (id) => ipcRenderer.invoke('notes:delete', id),

  // Scheduler
  getAllScheduledTasks: () => ipcRenderer.invoke('scheduler:getAll'),
  createScheduledTask: (data) => ipcRenderer.invoke('scheduler:create', data),
  updateScheduledTask: (id, data) => ipcRenderer.invoke('scheduler:update', id, data),
  deleteScheduledTask: (id) => ipcRenderer.invoke('scheduler:delete', id),

  // Analytics
  getUsageAnalytics: () => ipcRenderer.invoke('analytics:getUsage'),

  // Settings
  getSettings: () => ipcRenderer.invoke('settings:get'),
  updateSettings: (data) => ipcRenderer.invoke('settings:update', data),

  // Backup
  createBackup: () => ipcRenderer.invoke('backup:create'),
  restoreBackup: () => ipcRenderer.invoke('backup:restore'),

  // Cookies
  importCookies: (profileId, data) => ipcRenderer.invoke('cookies:import', profileId, data),
  exportCookies: (profileId) => ipcRenderer.invoke('cookies:export', profileId),

  // Extensions
  loadExtensions: (profileId) => ipcRenderer.invoke('extensions:load', profileId),

  // App
  checkForUpdate: () => ipcRenderer.invoke('app:checkUpdate'),
  getAppVersion: () => ipcRenderer.invoke('app:getVersion'),
  getAppPath: (name) => ipcRenderer.invoke('app:getPath', name),

  // Shell
  openExternal: (url) => ipcRenderer.invoke('shell:openExternal', url),

  // Window
  minimizeWindow: () => ipcRenderer.invoke('window:minimize'),
  maximizeWindow: () => ipcRenderer.invoke('window:maximize'),
  closeWindow: () => ipcRenderer.invoke('window:close'),

  // Events
  onQuickLaunch: (callback) => ipcRenderer.on('quick-launch', callback)
});
