/**
 * Tatsuyo Anti Browser - Main Electron Process
 * Professional Anti-Detection Browser Profile Manager
 */

const { app, BrowserWindow, ipcMain, dialog, shell, Menu, Tray, nativeImage } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');

// Import modules
const Database = require('./database');
const ProxyManager = require('./proxy');
const FingerprintEngine = require('./fingerprint');
const BrowserLauncher = require('./browser');

let mainWindow = null;
let tray = null;
let db = null;
let proxyMgr = null;
let fingerprintEngine = null;
let browserLauncher = null;

// App data paths
const APP_DATA = path.join(app.getPath('userData'), 'data');
const PROFILES_DIR = path.join(APP_DATA, 'profiles');
const ASSETS_DIR = path.join(APP_DATA, 'assets');
const DB_PATH = path.join(APP_DATA, 'tatsuyo.db');

// Ensure directories exist
function ensureDirectories() {
  [APP_DATA, PROFILES_DIR, ASSETS_DIR].forEach(dir => {
    if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });
  });
}

// Create main window
function createMainWindow() {
  mainWindow = new BrowserWindow({
    width: 1400,
    height: 900,
    minWidth: 1100,
    minHeight: 700,
    title: 'Tatsuyo Anti Browser',
    icon: path.join(__dirname, 'assets', 'icon.png'),
    backgroundColor: '#0a0e17',
    frame: true,
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false,
      webSecurity: true
    }
  });

  mainWindow.loadFile(path.join(__dirname, 'pages', 'index.html'));

  mainWindow.on('close', async (e) => {
    e.preventDefault();
    const activeSessions = (browserLauncher && typeof browserLauncher.getActiveSessionCount === 'function') ? browserLauncher.getActiveSessionCount() : 0;
    if (activeSessions > 0) {
      const result = await dialog.showMessageBox(mainWindow, {
        type: 'warning',
        title: 'Confirm Exit',
        message: `You have ${activeSessions} active browser session(s).`,
        detail: 'Closing will terminate all active sessions. Continue?',
        buttons: ['Cancel', 'Exit Anyway'],
        defaultId: 0,
        cancelId: 0
      });
      if (result.response === 0) return;
      await browserLauncher.killAllSessions();
    }
    mainWindow.destroy();
    app.quit();
  });

  mainWindow.on('closed', () => { mainWindow = null; });
}

// System tray
function createTray() {
  const iconPath = path.join(__dirname, 'assets', 'icon.png');
  if (!fs.existsSync(iconPath)) return;
  const trayIcon = nativeImage.createFromPath(iconPath).resize({ width: 16, height: 16 });
  tray = new Tray(trayIcon);
  const contextMenu = Menu.buildFromTemplate([
    { label: 'Open Tatsuyo Anti', click: () => mainWindow?.show() },
    { type: 'separator' },
    { label: 'Quick Launch', click: () => mainWindow?.webContents.send('quick-launch') },
    { type: 'separator' },
    { label: 'Quit', click: () => { app.quit(); } }
  ]);
  tray.setToolTip('Tatsuyo Anti Browser');
  tray.setContextMenu(contextMenu);
  tray.on('double-click', () => mainWindow?.show());
}

// Initialize all modules
async function initializeModules() {
  ensureDirectories();
  db = new Database(DB_PATH);
  await db.initialize();
  proxyMgr = new ProxyManager(db);
  fingerprintEngine = new FingerprintEngine(db);
  browserLauncher = new BrowserLauncher(db, proxyMgr, fingerprintEngine);
}

// ============ IPC HANDLERS ============

// --- Dashboard ---
ipcMain.handle('dashboard:stats', async () => {
  try {
    const profiles = await db.getAllProfiles();
    const activeSessions = browserLauncher.getActiveSessions();
    const proxies = await db.getAllProxies();
    const workingProxies = proxies.filter(p => p.status === 'working');
    const recentLaunches = await db.getRecentLaunches(10);
    const cpuUsage = os.cpus();
    const totalMem = os.totalmem();
    const freeMem = os.freemem();
    return {
      success: true,
      data: {
        totalProfiles: profiles.length,
        activeSessions: activeSessions.length,
        workingProxies: workingProxies.length,
        totalProxies: proxies.length,
        recentLaunches,
        systemInfo: {
          cpuModel: cpuUsage[0]?.model || 'Unknown',
          cpuCores: cpuUsage.length,
          totalMemory: Math.round(totalMem / 1024 / 1024 / 1024 * 100) / 100,
          usedMemory: Math.round((totalMem - freeMem) / 1024 / 1024 / 1024 * 100) / 100,
          memoryUsagePercent: Math.round((1 - freeMem / totalMem) * 100),
          platform: os.platform(),
          uptime: Math.round(os.uptime() / 3600 * 10) / 10
        }
      }
    };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Profiles ---
ipcMain.handle('profiles:getAll', async () => {
  try {
    const profiles = await db.getAllProfiles();
    return { success: true, data: profiles };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:getById', async (_, id) => {
  try {
    const profile = await db.getProfileById(id);
    return { success: true, data: profile };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:create', async (_, profileData) => {
  try {
    const id = await db.createProfile(profileData);
    await db.addLog('info', `Profile created: ${profileData.name}`, id);
    return { success: true, data: { id } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:update', async (_, id, profileData) => {
  try {
    await db.updateProfile(id, profileData);
    await db.addLog('info', `Profile updated: ${profileData.name || id}`, id);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:delete', async (_, id) => {
  try {
    await db.deleteProfile(id);
    await db.addLog('info', `Profile deleted: ${id}`);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:duplicate', async (_, id) => {
  try {
    const profile = await db.getProfileById(id);
    if (!profile) throw new Error('Profile not found');
    profile.name = `${profile.name} (Copy)`;
    delete profile.id;
    const newId = await db.createProfile(profile);
    return { success: true, data: { id: newId } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:export', async (_, ids) => {
  try {
    const profiles = [];
    for (const id of ids) {
      const p = await db.getProfileById(id);
      if (p) profiles.push(p);
    }
    const { filePath } = await dialog.showSaveDialog(mainWindow, {
      defaultPath: 'tatsuyo-profiles-export.json',
      filters: [{ name: 'JSON', extensions: ['json'] }]
    });
    if (filePath) {
      fs.writeFileSync(filePath, JSON.stringify(profiles, null, 2));
      return { success: true, data: { path: filePath } };
    }
    return { success: false, error: 'Export cancelled' };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:import', async () => {
  try {
    const { filePaths } = await dialog.showOpenDialog(mainWindow, {
      filters: [{ name: 'JSON', extensions: ['json'] }],
      properties: ['openFile', 'multiSelections']
    });
    if (!filePaths || filePaths.length === 0) return { success: false, error: 'Import cancelled' };
    let imported = 0;
    for (const fp of filePaths) {
      const data = JSON.parse(fs.readFileSync(fp, 'utf8'));
      const profiles = Array.isArray(data) ? data : [data];
      for (const p of profiles) {
        delete p.id;
        await db.createProfile(p);
        imported++;
      }
    }
    return { success: true, data: { imported } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('profiles:bulkCreate', async (_, count, template) => {
  try {
    const ids = [];
    for (let i = 0; i < count; i++) {
      const fp = fingerprintEngine.generateFingerprint(template.deviceType || 'desktop');
      const profileData = {
        ...template,
        name: `${template.name || 'Profile'} #${i + 1}`,
        fingerprint: JSON.stringify(fp),
        userAgent: fp.userAgent,
        resolution: fp.screenResolution
      };
      const id = await db.createProfile(profileData);
      ids.push(id);
    }
    return { success: true, data: { ids, count: ids.length } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Browser Launch ---
ipcMain.handle('browser:launch', async (_, profileId) => {
  try {
    const profile = await db.getProfileById(profileId);
    if (!profile) throw new Error('Profile not found');
    const result = await browserLauncher.launch(profile);
    await db.addLog('info', `Browser launched: ${profile.name}`, profileId);
    await db.updateProfileLastUsed(profileId);
    return { success: true, data: result };
  } catch (err) {
    await db.addLog('error', `Browser launch failed: ${err.message}`, profileId);
    return { success: false, error: err.message };
  }
});

ipcMain.handle('browser:stop', async (_, sessionId) => {
  try {
    await browserLauncher.stopSession(sessionId);
    await db.addLog('info', `Browser session stopped: ${sessionId}`);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('browser:stopAll', async () => {
  try {
    await browserLauncher.killAllSessions();
    await db.addLog('info', 'All browser sessions stopped');
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('browser:getSessions', async () => {
  try {
    const sessions = browserLauncher.getActiveSessions();
    return { success: true, data: sessions };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('browser:screenshot', async (_, sessionId) => {
  try {
    const screenshotPath = await browserLauncher.takeScreenshot(sessionId);
    return { success: true, data: { path: screenshotPath } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('browser:restart', async (_, sessionId) => {
  try {
    const result = await browserLauncher.restartSession(sessionId);
    return { success: true, data: result };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('browser:healthCheck', async (_, sessionId) => {
  try {
    const health = await browserLauncher.healthCheck(sessionId);
    return { success: true, data: health };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Proxy ---
ipcMain.handle('proxy:getAll', async () => {
  try {
    const proxies = await db.getAllProxies();
    return { success: true, data: proxies };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:add', async (_, proxyData) => {
  try {
    const id = await db.addProxy(proxyData);
    return { success: true, data: { id } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:addMultiple', async (_, proxies) => {
  try {
    const ids = [];
    for (const p of proxies) {
      const id = await db.addProxy(p);
      ids.push(id);
    }
    return { success: true, data: { ids, count: ids.length } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:check', async (_, proxyId) => {
  try {
    const proxy = await db.getProxyById(proxyId);
    if (!proxy) throw new Error('Proxy not found');
    const result = await proxyMgr.checkProxy(proxy);
    await db.updateProxy(proxyId, {
      status: result.working ? 'working' : 'failed',
      latency: result.latency,
      country: result.country,
      city: result.city,
      isp: result.isp,
      realIp: result.realIp,
      lastChecked: new Date().toISOString()
    });
    return { success: true, data: result };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:checkAll', async () => {
  try {
    const proxies = await db.getAllProxies();
    const results = [];
    for (const proxy of proxies) {
      try {
        const result = await proxyMgr.checkProxy(proxy);
        await db.updateProxy(proxy.id, {
          status: result.working ? 'working' : 'failed',
          latency: result.latency,
          country: result.country,
          city: result.city,
          isp: result.isp,
          realIp: result.realIp,
          lastChecked: new Date().toISOString()
        });
        results.push({ id: proxy.id, ...result });
      } catch (err) {
        results.push({ id: proxy.id, working: false, error: err.message });
      }
    }
    return { success: true, data: results };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:checkSelected', async (_, ids) => {
  try {
    const results = [];
    for (const id of ids) {
      const proxy = await db.getProxyById(id);
      if (!proxy) continue;
      try {
        const result = await proxyMgr.checkProxy(proxy);
        await db.updateProxy(id, {
          status: result.working ? 'working' : 'failed',
          latency: result.latency,
          country: result.country,
          city: result.city,
          isp: result.isp,
          realIp: result.realIp,
          lastChecked: new Date().toISOString()
        });
        results.push({ id, ...result });
      } catch (err) {
        results.push({ id, working: false, error: err.message });
      }
    }
    return { success: true, data: results };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:delete', async (_, id) => {
  try {
    await db.deleteProxy(id);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:createBridge', async (_, proxyId) => {
  try {
    const proxy = await db.getProxyById(proxyId);
    if (!proxy) throw new Error('Proxy not found');
    const bridge = await proxyMgr.createLocalhostBridge(proxy);
    return { success: true, data: bridge };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:importTxt', async () => {
  try {
    const { filePaths } = await dialog.showOpenDialog(mainWindow, {
      filters: [{ name: 'Text', extensions: ['txt'] }],
      properties: ['openFile', 'multiSelections']
    });
    if (!filePaths || filePaths.length === 0) return { success: false, error: 'Import cancelled' };
    let imported = 0;
    for (const fp of filePaths) {
      const content = fs.readFileSync(fp, 'utf8');
      const lines = content.split('\n').filter(l => l.trim());
      for (const line of lines) {
        const parsed = proxyMgr.parseProxyLine(line.trim());
        if (parsed) {
          await db.addProxy(parsed);
          imported++;
        }
      }
    }
    return { success: true, data: { imported } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:export', async () => {
  try {
    const proxies = await db.getAllProxies();
    const { filePath } = await dialog.showSaveDialog(mainWindow, {
      defaultPath: 'tatsuyo-proxies-export.txt',
      filters: [{ name: 'Text', extensions: ['txt'] }]
    });
    if (filePath) {
      const content = proxies.map(p => proxyMgr.formatProxyLine(p)).join('\n');
      fs.writeFileSync(filePath, content);
      return { success: true, data: { path: filePath } };
    }
    return { success: false, error: 'Export cancelled' };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:startRotation', async (_, groupId, interval) => {
  try {
    const result = proxyMgr.startRotation(groupId, interval);
    return { success: true, data: result };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:stopRotation', async (_, groupId) => {
  try {
    proxyMgr.stopRotation(groupId);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:getGroups', async () => {
  try {
    const groups = await db.getProxyGroups();
    return { success: true, data: groups };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('proxy:createGroup', async (_, groupData) => {
  try {
    const id = await db.createProxyGroup(groupData);
    return { success: true, data: { id } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Fingerprint ---
ipcMain.handle('fingerprint:generate', async (_, deviceType) => {
  try {
    const fp = fingerprintEngine.generateFingerprint(deviceType || 'desktop');
    return { success: true, data: fp };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('fingerprint:validate', async (_, fingerprintData) => {
  try {
    const validation = fingerprintEngine.validateFingerprint(fingerprintData);
    return { success: true, data: validation };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('fingerprint:test', async () => {
  try {
    const result = await fingerprintEngine.runFingerprintTest();
    return { success: true, data: result };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- IP / DNS Check ---
ipcMain.handle('network:checkIp', async (_, proxyId) => {
  try {
    const result = await proxyMgr.checkCurrentIp(proxyId);
    return { success: true, data: result };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('network:dnsLeakTest', async (_, proxyId) => {
  try {
    const result = await proxyMgr.dnsLeakTest(proxyId);
    return { success: true, data: result };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('network:proxyLeakTest', async (_, proxyId) => {
  try {
    const result = await proxyMgr.proxyLeakTest(proxyId);
    return { success: true, data: result };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Sessions ---
ipcMain.handle('sessions:getHistory', async (_, limit) => {
  try {
    const sessions = await db.getSessionHistory(limit || 50);
    return { success: true, data: sessions };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Logs ---
ipcMain.handle('logs:getAll', async (_, limit) => {
  try {
    const logs = await db.getLogs(limit || 100);
    return { success: true, data: logs };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('logs:clear', async () => {
  try {
    await db.clearLogs();
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Bookmarks ---
ipcMain.handle('bookmarks:getAll', async (_, profileId) => {
  try {
    const bookmarks = await db.getBookmarks(profileId);
    return { success: true, data: bookmarks };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('bookmarks:add', async (_, data) => {
  try {
    const id = await db.addBookmark(data);
    return { success: true, data: { id } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('bookmarks:delete', async (_, id) => {
  try {
    await db.deleteBookmark(id);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Notes ---
ipcMain.handle('notes:getAll', async () => {
  try {
    const notes = await db.getAllNotes();
    return { success: true, data: notes };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('notes:create', async (_, data) => {
  try {
    const id = await db.createNote(data);
    return { success: true, data: { id } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('notes:update', async (_, id, data) => {
  try {
    await db.updateNote(id, data);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('notes:delete', async (_, id) => {
  try {
    await db.deleteNote(id);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Scheduler ---
ipcMain.handle('scheduler:getAll', async () => {
  try {
    const tasks = await db.getAllScheduledTasks();
    return { success: true, data: tasks };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('scheduler:create', async (_, data) => {
  try {
    const id = await db.createScheduledTask(data);
    return { success: true, data: { id } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('scheduler:update', async (_, id, data) => {
  try {
    await db.updateScheduledTask(id, data);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('scheduler:delete', async (_, id) => {
  try {
    await db.deleteScheduledTask(id);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Analytics ---
ipcMain.handle('analytics:getUsage', async () => {
  try {
    const analytics = await db.getUsageAnalytics();
    return { success: true, data: analytics };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Settings ---
ipcMain.handle('settings:get', async () => {
  try {
    const settings = await db.getSettings();
    return { success: true, data: settings };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('settings:update', async (_, settings) => {
  try {
    await db.updateSettings(settings);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Backup ---
ipcMain.handle('backup:create', async () => {
  try {
    const { filePath } = await dialog.showSaveDialog(mainWindow, {
      defaultPath: `tatsuyo-backup-${Date.now()}.json`,
      filters: [{ name: 'JSON', extensions: ['json'] }]
    });
    if (filePath) {
      const backup = await db.createBackup();
      fs.writeFileSync(filePath, JSON.stringify(backup, null, 2));
      return { success: true, data: { path: filePath } };
    }
    return { success: false, error: 'Backup cancelled' };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('backup:restore', async () => {
  try {
    const { filePaths } = await dialog.showOpenDialog(mainWindow, {
      filters: [{ name: 'JSON', extensions: ['json'] }],
      properties: ['openFile']
    });
    if (!filePaths || filePaths.length === 0) return { success: false, error: 'Restore cancelled' };
    const data = JSON.parse(fs.readFileSync(filePaths[0], 'utf8'));
    await db.restoreBackup(data);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Cookies ---
ipcMain.handle('cookies:import', async (_, profileId, cookieData) => {
  try {
    await db.importCookies(profileId, cookieData);
    return { success: true };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('cookies:export', async (_, profileId) => {
  try {
    const cookies = await db.exportCookies(profileId);
    return { success: true, data: cookies };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Extensions ---
ipcMain.handle('extensions:load', async (_, profileId) => {
  try {
    const { filePaths } = await dialog.showOpenDialog(mainWindow, {
      properties: ['openDirectory', 'multiSelections'],
      title: 'Select Extension Directory'
    });
    if (filePaths && filePaths.length > 0) {
      await db.saveExtensions(profileId, filePaths);
      return { success: true, data: { paths: filePaths } };
    }
    return { success: false, error: 'No extensions selected' };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

// --- Auto Update ---
ipcMain.handle('app:checkUpdate', async () => {
  try {
    return { success: true, data: { currentVersion: app.getVersion(), updateAvailable: false } };
  } catch (err) {
    return { success: false, error: err.message };
  }
});

ipcMain.handle('app:getVersion', () => app.getVersion());

ipcMain.handle('app:getPath', (_, name) => app.getPath(name));

// --- Open external ---
ipcMain.handle('shell:openExternal', (_, url) => {
  shell.openExternal(url);
});

// --- Window controls ---
ipcMain.handle('window:minimize', () => mainWindow?.minimize());
ipcMain.handle('window:maximize', () => {
  if (mainWindow?.isMaximized()) mainWindow.unmaximize();
  else mainWindow?.maximize();
});
ipcMain.handle('window:close', () => mainWindow?.close());

// App lifecycle
app.whenReady().then(async () => {
  await initializeModules();
  createMainWindow();
  createTray();

  app.on('activate', () => {
    if (BrowserWindow.getAllWindows().length === 0) createMainWindow();
    else mainWindow?.show();
  });
});

app.on('window-all-closed', () => {
  if (process.platform !== 'darwin') app.quit();
});
