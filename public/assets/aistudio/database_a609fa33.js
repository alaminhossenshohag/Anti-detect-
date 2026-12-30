/**
 * Tatsuyo Anti Browser - Database Module
 * SQLite storage with auto-creation (better-sqlite3 is SYNCHRONOUS)
 */

const Database = require('better-sqlite3');
const path = require('path');
const fs = require('fs');
const { v4: uuidv4 } = require('uuid');

class TatsuyoDatabase {
  constructor(dbPath) {
    this.dbPath = dbPath;
    this.db = null;
  }

  async initialize() {
    // Ensure directory exists
    const dir = path.dirname(this.dbPath);
    if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true });

    this.db = new Database(this.dbPath);
    this.db.pragma('journal_mode = WAL');
    this.db.pragma('foreign_keys = ON');

    this._createTables();
    this._runMigrations();
    console.log('[Database] Initialized at:', this.dbPath);
  }

  _createTables() {
    this.db.exec(`
      -- Profiles table
      CREATE TABLE IF NOT EXISTS profiles (
        id TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        browser_type TEXT DEFAULT 'chrome',
        device_type TEXT DEFAULT 'desktop',
        device_name TEXT DEFAULT '',
        user_agent TEXT DEFAULT '',
        proxy_type TEXT DEFAULT 'none',
        proxy_host TEXT DEFAULT '',
        proxy_port TEXT DEFAULT '',
        proxy_username TEXT DEFAULT '',
        proxy_password TEXT DEFAULT '',
        proxy_rotation INTEGER DEFAULT 0,
        timezone TEXT DEFAULT 'America/New_York',
        language TEXT DEFAULT 'en-US',
        resolution TEXT DEFAULT '1920x1080',
        canvas_noise INTEGER DEFAULT 0,
        webgl_enabled INTEGER DEFAULT 1,
        audio_noise INTEGER DEFAULT 0,
        font_masking INTEGER DEFAULT 0,
        webrtc_policy TEXT DEFAULT 'default',
        geolocation TEXT DEFAULT '',
        cpu_cores INTEGER DEFAULT 4,
        ram_size INTEGER DEFAULT 8,
        touch_support INTEGER DEFAULT 0,
        mobile_emulation INTEGER DEFAULT 0,
        startup_url TEXT DEFAULT 'about:blank',
        notes TEXT DEFAULT '',
        fingerprint TEXT DEFAULT '{}',
        tags TEXT DEFAULT '[]',
        extensions TEXT DEFAULT '[]',
        cookies TEXT DEFAULT '[]',
        profile_password TEXT DEFAULT '',
        last_used TEXT DEFAULT '',
        created_at TEXT DEFAULT (datetime('now')),
        updated_at TEXT DEFAULT (datetime('now'))
      );

      -- Proxies table
      CREATE TABLE IF NOT EXISTS proxies (
        id TEXT PRIMARY KEY,
        type TEXT DEFAULT 'http',
        host TEXT NOT NULL,
        port TEXT NOT NULL,
        username TEXT DEFAULT '',
        password TEXT DEFAULT '',
        status TEXT DEFAULT 'unchecked',
        latency INTEGER DEFAULT 0,
        country TEXT DEFAULT '',
        city TEXT DEFAULT '',
        isp TEXT DEFAULT '',
        real_ip TEXT DEFAULT '',
        group_id TEXT DEFAULT '',
        last_checked TEXT DEFAULT '',
        success_count INTEGER DEFAULT 0,
        fail_count INTEGER DEFAULT 0,
        created_at TEXT DEFAULT (datetime('now')),
        updated_at TEXT DEFAULT (datetime('now'))
      );

      -- Proxy groups
      CREATE TABLE IF NOT EXISTS proxy_groups (
        id TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        rotation_interval INTEGER DEFAULT 300,
        rotation_active INTEGER DEFAULT 0,
        created_at TEXT DEFAULT (datetime('now'))
      );

      -- Sessions log
      CREATE TABLE IF NOT EXISTS sessions (
        id TEXT PRIMARY KEY,
        profile_id TEXT,
        profile_name TEXT,
        session_id TEXT,
        proxy_used TEXT DEFAULT '',
        started_at TEXT DEFAULT (datetime('now')),
        ended_at TEXT DEFAULT '',
        duration INTEGER DEFAULT 0,
        status TEXT DEFAULT 'active',
        notes TEXT DEFAULT ''
      );

      -- Logs table
      CREATE TABLE IF NOT EXISTS logs (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        level TEXT DEFAULT 'info',
        message TEXT,
        profile_id TEXT DEFAULT '',
        created_at TEXT DEFAULT (datetime('now'))
      );

      -- Bookmarks
      CREATE TABLE IF NOT EXISTS bookmarks (
        id TEXT PRIMARY KEY,
        profile_id TEXT DEFAULT '',
        title TEXT NOT NULL,
        url TEXT NOT NULL,
        created_at TEXT DEFAULT (datetime('now'))
      );

      -- Notes
      CREATE TABLE IF NOT EXISTS notes (
        id TEXT PRIMARY KEY,
        title TEXT NOT NULL,
        content TEXT DEFAULT '',
        color TEXT DEFAULT '#64ffda',
        pinned INTEGER DEFAULT 0,
        created_at TEXT DEFAULT (datetime('now')),
        updated_at TEXT DEFAULT (datetime('now'))
      );

      -- Scheduled tasks
      CREATE TABLE IF NOT EXISTS scheduled_tasks (
        id TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        profile_id TEXT,
        action TEXT DEFAULT 'launch',
        schedule_type TEXT DEFAULT 'once',
        schedule_value TEXT DEFAULT '',
        enabled INTEGER DEFAULT 1,
        last_run TEXT DEFAULT '',
        next_run TEXT DEFAULT '',
        created_at TEXT DEFAULT (datetime('now'))
      );

      -- Settings
      CREATE TABLE IF NOT EXISTS settings (
        key TEXT PRIMARY KEY,
        value TEXT DEFAULT ''
      );

      -- Usage analytics
      CREATE TABLE IF NOT EXISTS analytics (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        event_type TEXT NOT NULL,
        event_data TEXT DEFAULT '{}',
        created_at TEXT DEFAULT (datetime('now'))
      );

      -- Create indexes
      CREATE INDEX IF NOT EXISTS idx_profiles_tags ON profiles(tags);
      CREATE INDEX IF NOT EXISTS idx_proxies_status ON proxies(status);
      CREATE INDEX IF NOT EXISTS idx_proxies_group ON proxies(group_id);
      CREATE INDEX IF NOT EXISTS idx_sessions_profile ON sessions(profile_id);
      CREATE INDEX IF NOT EXISTS idx_logs_level ON logs(level);
      CREATE INDEX IF NOT EXISTS idx_logs_created ON logs(created_at);
      CREATE INDEX IF NOT EXISTS idx_analytics_type ON analytics(event_type);
      CREATE INDEX IF NOT EXISTS idx_analytics_created ON analytics(created_at);
    `);

    // Insert default settings if not exists
    const defaultSettings = {
      'theme': 'dark',
      'chromedriver_path': '',
      'auto_backup': '1',
      'backup_interval': '24',
      'proxy_timeout': '10000',
      'check_update_on_start': '1',
      'close_to_tray': '1',
      'default_browser': 'chrome',
      'default_device': 'desktop',
      'default_proxy_type': 'none',
      'default_resolution': '1920x1080',
      'default_timezone': 'America/New_York',
      'default_language': 'en-US',
      'brand_name': 'Tatsuyo Anti',
      'brand_color': '#64ffda',
      'max_concurrent_sessions': '10'
    };

    const insertSetting = this.db.prepare('INSERT OR IGNORE INTO settings (key, value) VALUES (?, ?)');
    for (const [key, value] of Object.entries(defaultSettings)) {
      insertSetting.run(key, value);
    }
  }

  _runMigrations() {
    // Future migration logic
  }

  // ============ PROFILES ============
  // NOTE: better-sqlite3 is synchronous, but we wrap in async for consistency
  // with the IPC handler pattern used in main.js

  async getAllProfiles() {
    return this.db.prepare('SELECT * FROM profiles ORDER BY updated_at DESC').all();
  }

  async getProfileById(id) {
    return this.db.prepare('SELECT * FROM profiles WHERE id = ?').get(id);
  }

  async createProfile(data) {
    const id = uuidv4();
    this.db.prepare(`
      INSERT INTO profiles (id, name, browser_type, device_type, device_name, user_agent, proxy_type,
        proxy_host, proxy_port, proxy_username, proxy_password, proxy_rotation, timezone, language,
        resolution, canvas_noise, webgl_enabled, audio_noise, font_masking, webrtc_policy, geolocation,
        cpu_cores, ram_size, touch_support, mobile_emulation, startup_url, notes, fingerprint, tags,
        extensions, cookies, profile_password)
      VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    `).run(id, data.name || 'Untitled', data.browser_type || 'chrome', data.device_type || 'desktop',
      data.device_name || '', data.user_agent || '', data.proxy_type || 'none',
      data.proxy_host || '', data.proxy_port || '', data.proxy_username || '',
      data.proxy_password || '', data.proxy_rotation || 0, data.timezone || 'America/New_York',
      data.language || 'en-US', data.resolution || '1920x1080', data.canvas_noise || 0,
      data.webgl_enabled ?? 1, data.audio_noise || 0, data.font_masking || 0,
      data.webrtc_policy || 'default', data.geolocation || '', data.cpu_cores || 4,
      data.ram_size || 8, data.touch_support || 0, data.mobile_emulation || 0,
      data.startup_url || 'about:blank', data.notes || '',
      typeof data.fingerprint === 'object' ? JSON.stringify(data.fingerprint) : (data.fingerprint || '{}'),
      typeof data.tags === 'object' ? JSON.stringify(data.tags) : (data.tags || '[]'),
      typeof data.extensions === 'object' ? JSON.stringify(data.extensions) : (data.extensions || '[]'),
      typeof data.cookies === 'object' ? JSON.stringify(data.cookies) : (data.cookies || '[]'),
      data.profile_password || '');
    this._trackEvent('profile_created');
    return id;
  }

  async updateProfile(id, data) {
    const fields = [];
    const values = [];
    const allowedFields = ['name', 'browser_type', 'device_type', 'device_name', 'user_agent',
      'proxy_type', 'proxy_host', 'proxy_port', 'proxy_username', 'proxy_password',
      'proxy_rotation', 'timezone', 'language', 'resolution', 'canvas_noise', 'webgl_enabled',
      'audio_noise', 'font_masking', 'webrtc_policy', 'geolocation', 'cpu_cores', 'ram_size',
      'touch_support', 'mobile_emulation', 'startup_url', 'notes', 'fingerprint', 'tags',
      'extensions', 'cookies', 'profile_password'];

    for (const field of allowedFields) {
      if (data[field] !== undefined) {
        fields.push(`${field} = ?`);
        values.push(typeof data[field] === 'object' ? JSON.stringify(data[field]) : data[field]);
      }
    }
    if (fields.length === 0) return;
    fields.push("updated_at = datetime('now')");
    values.push(id);
    this.db.prepare(`UPDATE profiles SET ${fields.join(', ')} WHERE id = ?`).run(...values);
  }

  async updateProfileLastUsed(id) {
    this.db.prepare("UPDATE profiles SET last_used = datetime('now'), updated_at = datetime('now') WHERE id = ?").run(id);
  }

  async deleteProfile(id) {
    this.db.prepare('DELETE FROM profiles WHERE id = ?').run(id);
  }

  // ============ PROXIES ============
  async getAllProxies() {
    return this.db.prepare('SELECT * FROM proxies ORDER BY updated_at DESC').all();
  }

  async getProxyById(id) {
    return this.db.prepare('SELECT * FROM proxies WHERE id = ?').get(id);
  }

  async addProxy(data) {
    const id = uuidv4();
    this.db.prepare(`
      INSERT INTO proxies (id, type, host, port, username, password, group_id)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(id, data.type || 'http', data.host || '', data.port || '',
      data.username || '', data.password || '', data.group_id || '');
    this._trackEvent('proxy_added');
    return id;
  }

  async updateProxy(id, data) {
    const fields = [];
    const values = [];
    const allowedFields = ['type', 'host', 'port', 'username', 'password', 'status', 'latency',
      'country', 'city', 'isp', 'real_ip', 'group_id', 'last_checked', 'success_count', 'fail_count'];

    for (const field of allowedFields) {
      if (data[field] !== undefined) {
        fields.push(`${field} = ?`);
        values.push(data[field]);
      }
    }
    if (fields.length === 0) return;
    fields.push("updated_at = datetime('now')");
    values.push(id);
    this.db.prepare(`UPDATE proxies SET ${fields.join(', ')} WHERE id = ?`).run(...values);
  }

  async deleteProxy(id) {
    this.db.prepare('DELETE FROM proxies WHERE id = ?').run(id);
  }

  // ============ PROXY GROUPS ============
  async getProxyGroups() {
    return this.db.prepare('SELECT * FROM proxy_groups ORDER BY created_at DESC').all();
  }

  async createProxyGroup(data) {
    const id = uuidv4();
    this.db.prepare('INSERT INTO proxy_groups (id, name, rotation_interval) VALUES (?, ?, ?)')
      .run(id, data.name, data.rotation_interval || 300);
    return id;
  }

  // ============ SESSIONS ============
  async createSession(data) {
    const id = uuidv4();
    this.db.prepare(`
      INSERT INTO sessions (id, profile_id, profile_name, session_id, proxy_used, status)
      VALUES (?, ?, ?, ?, ?, ?)
    `).run(id, data.profile_id, data.profile_name, data.session_id, data.proxy_used || '', 'active');
    this._trackEvent('session_started');
    return id;
  }

  async endSession(sessionId) {
    this.db.prepare(`
      UPDATE sessions SET ended_at = datetime('now'), status = 'ended',
      duration = CAST((julianday('now') - julianday(started_at)) * 86400 AS INTEGER)
      WHERE session_id = ?
    `).run(sessionId);
  }

  async getSessionHistory(limit = 50) {
    return this.db.prepare('SELECT * FROM sessions ORDER BY started_at DESC LIMIT ?').all(limit);
  }

  // ============ RECENT LAUNCHES ============
  async getRecentLaunches(limit = 10) {
    return this.db.prepare(`
      SELECT s.*, p.name as profile_name FROM sessions s
      LEFT JOIN profiles p ON s.profile_id = p.id
      ORDER BY s.started_at DESC LIMIT ?
    `).all(limit);
  }

  // ============ LOGS ============
  async addLog(level, message, profileId = '') {
    this.db.prepare('INSERT INTO logs (level, message, profile_id) VALUES (?, ?, ?)')
      .run(level, message, profileId);
  }

  async getLogs(limit = 100) {
    return this.db.prepare('SELECT * FROM logs ORDER BY created_at DESC LIMIT ?').all(limit);
  }

  async clearLogs() {
    this.db.prepare('DELETE FROM logs').run();
  }

  // ============ BOOKMARKS ============
  async getBookmarks(profileId) {
    if (profileId) {
      return this.db.prepare('SELECT * FROM bookmarks WHERE profile_id = ? ORDER BY created_at DESC').all(profileId);
    }
    return this.db.prepare('SELECT * FROM bookmarks ORDER BY created_at DESC').all();
  }

  async addBookmark(data) {
    const id = uuidv4();
    this.db.prepare('INSERT INTO bookmarks (id, profile_id, title, url) VALUES (?, ?, ?, ?)')
      .run(id, data.profile_id || '', data.title, data.url);
    return id;
  }

  async deleteBookmark(id) {
    this.db.prepare('DELETE FROM bookmarks WHERE id = ?').run(id);
  }

  // ============ NOTES ============
  async getAllNotes() {
    return this.db.prepare('SELECT * FROM notes ORDER BY pinned DESC, updated_at DESC').all();
  }

  async createNote(data) {
    const id = uuidv4();
    this.db.prepare('INSERT INTO notes (id, title, content, color) VALUES (?, ?, ?, ?)')
      .run(id, data.title, data.content || '', data.color || '#64ffda');
    return id;
  }

  async updateNote(id, data) {
    const fields = [];
    const values = [];
    for (const field of ['title', 'content', 'color', 'pinned']) {
      if (data[field] !== undefined) { fields.push(`${field} = ?`); values.push(data[field]); }
    }
    if (fields.length === 0) return;
    fields.push("updated_at = datetime('now')");
    values.push(id);
    this.db.prepare(`UPDATE notes SET ${fields.join(', ')} WHERE id = ?`).run(...values);
  }

  async deleteNote(id) {
    this.db.prepare('DELETE FROM notes WHERE id = ?').run(id);
  }

  // ============ SCHEDULER ============
  async getAllScheduledTasks() {
    return this.db.prepare('SELECT * FROM scheduled_tasks ORDER BY created_at DESC').all();
  }

  async createScheduledTask(data) {
    const id = uuidv4();
    this.db.prepare(`
      INSERT INTO scheduled_tasks (id, name, profile_id, action, schedule_type, schedule_value, enabled)
      VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(id, data.name, data.profile_id || '', data.action || 'launch',
      data.schedule_type || 'once', data.schedule_value || '', data.enabled ?? 1);
    return id;
  }

  async updateScheduledTask(id, data) {
    const fields = [];
    const values = [];
    for (const field of ['name', 'profile_id', 'action', 'schedule_type', 'schedule_value', 'enabled', 'last_run', 'next_run']) {
      if (data[field] !== undefined) { fields.push(`${field} = ?`); values.push(data[field]); }
    }
    if (fields.length === 0) return;
    values.push(id);
    this.db.prepare(`UPDATE scheduled_tasks SET ${fields.join(', ')} WHERE id = ?`).run(...values);
  }

  async deleteScheduledTask(id) {
    this.db.prepare('DELETE FROM scheduled_tasks WHERE id = ?').run(id);
  }

  // ============ SETTINGS ============
  async getSettings() {
    const rows = this.db.prepare('SELECT key, value FROM settings').all();
    const settings = {};
    rows.forEach(row => { settings[row.key] = row.value; });
    return settings;
  }

  async updateSettings(data) {
    const stmt = this.db.prepare('INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)');
    for (const [key, value] of Object.entries(data)) {
      stmt.run(key, String(value));
    }
  }

  // ============ ANALYTICS ============
  _trackEvent(eventType, eventData = {}) {
    try {
      this.db.prepare('INSERT INTO analytics (event_type, event_data) VALUES (?, ?)')
        .run(eventType, JSON.stringify(eventData));
    } catch (e) { /* silent */ }
  }

  async getUsageAnalytics() {
    const totalLaunches = this.db.prepare("SELECT COUNT(*) as count FROM analytics WHERE event_type = 'session_started'").get();
    const profileCreated = this.db.prepare("SELECT COUNT(*) as count FROM analytics WHERE event_type = 'profile_created'").get();
    const proxyChecked = this.db.prepare("SELECT COUNT(*) as count FROM analytics WHERE event_type = 'proxy_checked'").get();
    const todayLaunches = this.db.prepare(`
      SELECT COUNT(*) as count FROM analytics
      WHERE event_type = 'session_started' AND date(created_at) = date('now')
    `).get();
    const recentEvents = this.db.prepare(`
      SELECT event_type, event_data, created_at FROM analytics ORDER BY created_at DESC LIMIT 50
    `).all();

    return {
      totalLaunches: totalLaunches.count,
      profileCreated: profileCreated.count,
      proxyChecked: proxyChecked.count,
      todayLaunches: todayLaunches.count,
      recentEvents
    };
  }

  // ============ COOKIES ============
  async importCookies(profileId, cookieData) {
    const profile = await this.getProfileById(profileId);
    if (!profile) throw new Error('Profile not found');
    let cookies;
    try { cookies = JSON.parse(profile.cookies || '[]'); } catch (e) { cookies = []; }
    const newCookies = Array.isArray(cookieData) ? cookieData : [cookieData];
    cookies.push(...newCookies);
    await this.updateProfile(profileId, { cookies: JSON.stringify(cookies) });
  }

  async exportCookies(profileId) {
    const profile = await this.getProfileById(profileId);
    if (!profile) throw new Error('Profile not found');
    try { return JSON.parse(profile.cookies || '[]'); } catch (e) { return []; }
  }

  // ============ EXTENSIONS ============
  async saveExtensions(profileId, paths) {
    const profile = await this.getProfileById(profileId);
    if (!profile) throw new Error('Profile not found');
    let exts;
    try { exts = JSON.parse(profile.extensions || '[]'); } catch (e) { exts = []; }
    exts.push(...paths);
    await this.updateProfile(profileId, { extensions: JSON.stringify(exts) });
  }

  // ============ BACKUP ============
  async createBackup() {
    const profiles = this.db.prepare('SELECT * FROM profiles').all();
    const proxies = this.db.prepare('SELECT * FROM proxies').all();
    const proxyGroups = this.db.prepare('SELECT * FROM proxy_groups').all();
    const bookmarks = this.db.prepare('SELECT * FROM bookmarks').all();
    const notes = this.db.prepare('SELECT * FROM notes').all();
    const settings = this.db.prepare('SELECT * FROM settings').all();
    const scheduledTasks = this.db.prepare('SELECT * FROM scheduled_tasks').all();

    return {
      version: '1.0.0',
      timestamp: new Date().toISOString(),
      data: { profiles, proxies, proxyGroups, bookmarks, notes, settings, scheduledTasks }
    };
  }

  async restoreBackup(backup) {
    if (!backup.data) throw new Error('Invalid backup format');

    // Clear existing data
    this.db.prepare('DELETE FROM profiles').run();
    this.db.prepare('DELETE FROM proxies').run();
    this.db.prepare('DELETE FROM proxy_groups').run();
    this.db.prepare('DELETE FROM bookmarks').run();
    this.db.prepare('DELETE FROM notes').run();
    this.db.prepare('DELETE FROM scheduled_tasks').run();

    // Restore profiles
    if (backup.data.profiles && backup.data.profiles.length > 0) {
      const stmt = this.db.prepare(`
        INSERT INTO profiles (id, name, browser_type, device_type, device_name, user_agent, proxy_type,
          proxy_host, proxy_port, proxy_username, proxy_password, proxy_rotation, timezone, language,
          resolution, canvas_noise, webgl_enabled, audio_noise, font_masking, webrtc_policy, geolocation,
          cpu_cores, ram_size, touch_support, mobile_emulation, startup_url, notes, fingerprint, tags,
          extensions, cookies, profile_password, last_used, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const p of backup.data.profiles) {
        try {
          stmt.run(p.id, p.name, p.browser_type, p.device_type, p.device_name, p.user_agent,
            p.proxy_type, p.proxy_host, p.proxy_port, p.proxy_username, p.proxy_password,
            p.proxy_rotation, p.timezone, p.language, p.resolution, p.canvas_noise, p.webgl_enabled,
            p.audio_noise, p.font_masking, p.webrtc_policy, p.geolocation, p.cpu_cores, p.ram_size,
            p.touch_support, p.mobile_emulation, p.startup_url, p.notes, p.fingerprint, p.tags,
            p.extensions, p.cookies, p.profile_password, p.last_used, p.created_at, p.updated_at);
        } catch (e) { console.error('[DB] Restore profile error:', e.message); }
      }
    }

    // Restore proxies
    if (backup.data.proxies && backup.data.proxies.length > 0) {
      const stmt = this.db.prepare(`
        INSERT INTO proxies (id, type, host, port, username, password, status, latency, country, city, isp, real_ip, group_id, last_checked, success_count, fail_count, created_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
      `);
      for (const p of backup.data.proxies) {
        try {
          stmt.run(p.id, p.type, p.host, p.port, p.username, p.password, p.status, p.latency,
            p.country, p.city, p.isp, p.real_ip, p.group_id, p.last_checked, p.success_count,
            p.fail_count, p.created_at, p.updated_at);
        } catch (e) { console.error('[DB] Restore proxy error:', e.message); }
      }
    }

    // Restore bookmarks
    if (backup.data.bookmarks && backup.data.bookmarks.length > 0) {
      const stmt = this.db.prepare('INSERT INTO bookmarks (id, profile_id, title, url, created_at) VALUES (?, ?, ?, ?, ?)');
      for (const b of backup.data.bookmarks) {
        try { stmt.run(b.id, b.profile_id, b.title, b.url, b.created_at); }
        catch (e) { /* skip */ }
      }
    }

    // Restore notes
    if (backup.data.notes && backup.data.notes.length > 0) {
      const stmt = this.db.prepare('INSERT INTO notes (id, title, content, color, pinned, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?)');
      for (const n of backup.data.notes) {
        try { stmt.run(n.id, n.title, n.content, n.color, n.pinned, n.created_at, n.updated_at); }
        catch (e) { /* skip */ }
      }
    }

    // Restore scheduled tasks
    if (backup.data.scheduledTasks && backup.data.scheduledTasks.length > 0) {
      const stmt = this.db.prepare('INSERT INTO scheduled_tasks (id, name, profile_id, action, schedule_type, schedule_value, enabled, last_run, next_run, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)');
      for (const t of backup.data.scheduledTasks) {
        try { stmt.run(t.id, t.name, t.profile_id, t.action, t.schedule_type, t.schedule_value, t.enabled, t.last_run, t.next_run, t.created_at); }
        catch (e) { /* skip */ }
      }
    }

    // Restore settings
    if (backup.data.settings && backup.data.settings.length > 0) {
      const stmt = this.db.prepare('INSERT OR REPLACE INTO settings (key, value) VALUES (?, ?)');
      for (const s of backup.data.settings) {
        try { stmt.run(s.key, s.value); } catch (e) { /* skip */ }
      }
    }

    console.log('[Database] Backup restored successfully');
  }

  close() {
    if (this.db) this.db.close();
  }
}

module.exports = TatsuyoDatabase;
