/**
 * Tatsuyo Anti Browser - Renderer (UI Logic)
 * All page logic, IPC handlers, button actions
 */

// ============ NAVIGATION ============
let currentPage = 'dashboard';
let allProfiles = [];
let allProxies = [];
let profileViewMode = 'grid';
let selectedProfiles = new Set();
let editingProfileId = null;

function navigateTo(page) {
  document.querySelectorAll('.page').forEach(p => p.style.display = 'none');
  document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));

  const pageEl = document.getElementById(`page-${page}`);
  if (pageEl) pageEl.style.display = 'block';

  const navItem = document.querySelector(`.nav-item[data-page="${page}"]`);
  if (navItem) navItem.classList.add('active');

  currentPage = page;

  // Load page data
  switch (page) {
    case 'dashboard': refreshDashboard(); break;
    case 'profiles': loadProfiles(); break;
    case 'create-profile': initCreateProfilePage(); break;
    case 'proxy-manager': loadProxies(); break;
    case 'sessions': refreshSessions(); break;
    case 'bookmarks': refreshBookmarks(); break;
    case 'notes': refreshNotes(); break;
    case 'scheduler': refreshScheduler(); break;
    case 'analytics': refreshAnalytics(); break;
    case 'logs': refreshLogs(); break;
    case 'settings': loadSettings(); break;
  }
}

// ============ NOTIFICATIONS ============
function notify(message, type = 'info') {
  const container = document.getElementById('notification-container');
  const notif = document.createElement('div');
  notif.className = `notification notification-${type}`;
  const icons = {
    success: '&#10003;', error: '&#10007;', warning: '&#9888;', info: '&#8505;'
  };
  notif.innerHTML = `<span>${icons[type] || ''}</span><span>${message}</span>`;
  container.appendChild(notif);
  setTimeout(() => {
    notif.classList.add('notification-exit');
    setTimeout(() => notif.remove(), 300);
  }, 4000);
}

// ============ MODALS ============
function openModal(id) {
  document.getElementById(id)?.classList.add('active');
}

function closeModal(id) {
  document.getElementById(id)?.classList.remove('active');
}

// ============ DASHBOARD ============
async function refreshDashboard() {
  try {
    const result = await tatsuyoAPI.getDashboardStats();
    if (result.success) {
      const d = result.data;
      document.getElementById('stat-total-profiles').textContent = d.totalProfiles;
      document.getElementById('stat-active-sessions').textContent = d.activeSessions;
      document.getElementById('stat-working-proxies').textContent = d.workingProxies;
      document.getElementById('stat-uptime').textContent = `${d.systemInfo.uptime}h`;
      document.getElementById('stat-cpu-cores').textContent = d.systemInfo.cpuCores;
      document.getElementById('stat-memory').textContent = `${d.systemInfo.memoryUsagePercent}%`;

      // Update sidebar badges
      document.getElementById('profiles-count').textContent = d.totalProfiles;
      document.getElementById('sessions-count').textContent = d.activeSessions;

      // Recent launches
      const tbody = document.getElementById('recent-launches-body');
      if (d.recentLaunches && d.recentLaunches.length > 0) {
        tbody.innerHTML = d.recentLaunches.map(s => `
          <tr>
            <td>${s.profile_name || 'Unknown'}</td>
            <td style="font-family:monospace;font-size:12px;">${s.proxy_used || 'Direct'}</td>
            <td>${formatTime(s.started_at)}</td>
            <td><span class="badge-status badge-${s.status === 'active' ? 'active' : 'ended'}">${s.status}</span></td>
          </tr>
        `).join('');
      }
    }
  } catch (e) {
    console.error('Dashboard refresh error:', e);
  }
}

// ============ PROFILES ============
async function loadProfiles() {
  try {
    const result = await tatsuyoAPI.getAllProfiles();
    if (result.success) {
      allProfiles = result.data;
      renderProfiles();
    }
  } catch (e) {
    console.error('Load profiles error:', e);
  }
}

function renderProfiles() {
  const searchTerm = document.getElementById('profile-search')?.value?.toLowerCase() || '';
  const filtered = allProfiles.filter(p =>
    p.name.toLowerCase().includes(searchTerm) ||
    (p.tags && p.tags.toLowerCase().includes(searchTerm)) ||
    (p.device_type && p.device_type.toLowerCase().includes(searchTerm))
  );

  if (profileViewMode === 'grid') {
    document.getElementById('profiles-grid').style.display = 'grid';
    document.getElementById('profiles-list').style.display = 'none';
    renderProfileGrid(filtered);
  } else {
    document.getElementById('profiles-grid').style.display = 'none';
    document.getElementById('profiles-list').style.display = 'block';
    renderProfileList(filtered);
  }
}

function renderProfileGrid(profiles) {
  const grid = document.getElementById('profiles-grid');
  if (profiles.length === 0) {
    grid.innerHTML = `
      <div class="empty-state" style="grid-column:1/-1;">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
        <h3>No Profiles Yet</h3>
        <p>Create your first browser profile to get started</p>
        <button class="btn btn-primary" onclick="navigateTo('create-profile')">Create Profile</button>
      </div>
    `;
    return;
  }

  grid.innerHTML = profiles.map(p => {
    const colors = ['#64ffda', '#7c3aed', '#f59e0b', '#ef4444', '#3b82f6', '#10b981'];
    const color = colors[Math.abs(hashCode(p.id)) % colors.length];
    const tags = safeJsonParse(p.tags, []);
    const tagHtml = Array.isArray(tags) ? tags.slice(0, 3).map(t => `<span class="tag">${t}</span>`).join('') : '';

    return `
      <div class="profile-card ${selectedProfiles.has(p.id) ? 'selected' : ''}" data-id="${p.id}">
        <div class="profile-card-header">
          <div class="profile-avatar" style="background:${color};">${(p.name || '?')[0].toUpperCase()}</div>
          <div class="profile-card-info">
            <div class="profile-card-name">${escapeHtml(p.name)}</div>
            <div class="profile-card-meta">${p.device_type || 'Desktop'} &bull; ${p.resolution || '1920x1080'}</div>
          </div>
          <span class="badge-status badge-${p.proxy_type !== 'none' && p.proxy_host ? 'active' : 'unchecked'}">${p.proxy_type !== 'none' && p.proxy_host ? 'Proxy' : 'Direct'}</span>
        </div>
        <div class="profile-card-tags">${tagHtml}</div>
        <div class="profile-card-actions">
          <button class="btn btn-primary btn-sm" onclick="launchProfile('${p.id}')">Launch</button>
          <button class="btn btn-secondary btn-sm" onclick="editProfile('${p.id}')">Edit</button>
          <button class="btn btn-ghost btn-sm" onclick="duplicateProfile('${p.id}')">Clone</button>
          <button class="btn btn-ghost btn-sm" style="color:var(--accent-danger);" onclick="deleteProfile('${p.id}')">Delete</button>
        </div>
      </div>
    `;
  }).join('');
}

function renderProfileList(profiles) {
  const tbody = document.getElementById('profiles-list-body');
  if (profiles.length === 0) {
    tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:var(--text-muted);padding:20px;">No profiles</td></tr>';
    return;
  }
  tbody.innerHTML = profiles.map(p => `
    <tr>
      <td><input type="checkbox" data-id="${p.id}" ${selectedProfiles.has(p.id) ? 'checked' : ''} onchange="toggleProfileSelect('${p.id}', this.checked)"></td>
      <td style="font-weight:600;">${escapeHtml(p.name)}</td>
      <td>${p.device_type || 'Desktop'}</td>
      <td style="font-family:monospace;font-size:12px;">${p.proxy_type !== 'none' ? `${p.proxy_host}:${p.proxy_port}` : 'Direct'}</td>
      <td>${p.resolution || '-'}</td>
      <td>${p.last_used ? formatTime(p.last_used) : 'Never'}</td>
      <td>
        <button class="btn btn-primary btn-sm" onclick="launchProfile('${p.id}')">Launch</button>
        <button class="btn btn-secondary btn-sm" onclick="editProfile('${p.id}')">Edit</button>
        <button class="btn btn-ghost btn-sm" style="color:var(--accent-danger);" onclick="deleteProfile('${p.id}')">Del</button>
      </td>
    </tr>
  `).join('');
}

function filterProfiles() { renderProfiles(); }

function setProfileView(mode) {
  profileViewMode = mode;
  document.getElementById('view-grid-btn')?.classList.toggle('active', mode === 'grid');
  document.getElementById('view-list-btn')?.classList.toggle('active', mode === 'list');
  renderProfiles();
}

function toggleProfileSelect(id, checked) {
  if (checked) selectedProfiles.add(id);
  else selectedProfiles.delete(id);
}

function toggleAllProfiles(el) {
  const checkboxes = document.querySelectorAll('#profiles-list-body input[type="checkbox"]');
  checkboxes.forEach(cb => {
    cb.checked = el.checked;
    toggleProfileSelect(cb.dataset.id, el.checked);
  });
}

async function launchProfile(id) {
  try {
    notify('Launching browser...', 'info');
    const result = await tatsuyoAPI.launchBrowser(id);
    if (result.success) {
      notify(`Browser launched: ${result.data.profileName}`, 'success');
      refreshDashboard();
    } else {
      notify(`Launch failed: ${result.error}`, 'error');
    }
  } catch (e) {
    notify(`Launch error: ${e.message}`, 'error');
  }
}

async function editProfile(id) {
  editingProfileId = id;
  navigateTo('create-profile');
  const result = await tatsuyoAPI.getProfileById(id);
  if (result.success && result.data) {
    const p = result.data;
    document.getElementById('create-profile-title').textContent = 'Edit Profile';
    document.getElementById('pf-edit-id').value = p.id;
    document.getElementById('pf-name').value = p.name || '';
    document.getElementById('pf-browser-type').value = p.browser_type || 'chrome';
    document.getElementById('pf-device-type').value = p.device_type || 'desktop';
    document.getElementById('pf-useragent').value = p.user_agent || '';
    document.getElementById('pf-proxy-type').value = p.proxy_type || 'none';
    onProxyTypeChange();
    document.getElementById('pf-proxy-host').value = p.proxy_host || '';
    document.getElementById('pf-proxy-port').value = p.proxy_port || '';
    document.getElementById('pf-proxy-user').value = p.proxy_username || '';
    document.getElementById('pf-proxy-pass').value = p.proxy_password || '';
    document.getElementById('pf-proxy-rotation').checked = !!p.proxy_rotation;
    document.getElementById('pf-timezone').value = p.timezone || 'America/New_York';
    document.getElementById('pf-language').value = p.language || 'en-US';
    document.getElementById('pf-resolution').value = p.resolution || '1920x1080';
    document.getElementById('pf-cpu-cores').value = p.cpu_cores || 4;
    document.getElementById('pf-ram').value = p.ram_size || 8;
    document.getElementById('pf-canvas-noise').checked = !!p.canvas_noise;
    document.getElementById('pf-webgl').checked = p.webgl_enabled !== 0;
    document.getElementById('pf-audio-noise').checked = !!p.audio_noise;
    document.getElementById('pf-font-masking').checked = !!p.font_masking;
    document.getElementById('pf-touch').checked = !!p.touch_support;
    document.getElementById('pf-mobile-emulation').checked = !!p.mobile_emulation;
    document.getElementById('pf-webrtc').value = p.webrtc_policy || 'default';
    document.getElementById('pf-geolocation').value = p.geolocation || '';
    document.getElementById('pf-startup-url').value = p.startup_url || 'about:blank';
    document.getElementById('pf-notes').value = p.notes || '';
    document.getElementById('pf-tags').value = Array.isArray(safeJsonParse(p.tags, [])) ? safeJsonParse(p.tags, []).join(', ') : '';
    document.getElementById('pf-password').value = '';
    document.getElementById('pf-fingerprint-data').value = p.fingerprint || '{}';
    document.getElementById('pf-extensions-data').value = p.extensions || '[]';
    document.getElementById('pf-cookies-data').value = p.cookies || '[]';
  }
}

async function duplicateProfile(id) {
  try {
    const result = await tatsuyoAPI.duplicateProfile(id);
    if (result.success) {
      notify('Profile duplicated!', 'success');
      loadProfiles();
    } else {
      notify(`Duplicate failed: ${result.error}`, 'error');
    }
  } catch (e) {
    notify(`Error: ${e.message}`, 'error');
  }
}

async function deleteProfile(id) {
  if (!confirm('Are you sure you want to delete this profile?')) return;
  try {
    const result = await tatsuyoAPI.deleteProfile(id);
    if (result.success) {
      notify('Profile deleted', 'success');
      loadProfiles();
    } else {
      notify(`Delete failed: ${result.error}`, 'error');
    }
  } catch (e) {
    notify(`Error: ${e.message}`, 'error');
  }
}

async function exportSelectedProfiles() {
  const ids = selectedProfiles.size > 0 ? [...selectedProfiles] : allProfiles.map(p => p.id);
  if (ids.length === 0) { notify('No profiles to export', 'warning'); return; }
  try {
    const result = await tatsuyoAPI.exportProfiles(ids);
    if (result.success) notify(`Exported to ${result.data.path}`, 'success');
    else notify(`Export failed: ${result.error}`, 'error');
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function importProfiles() {
  try {
    const result = await tatsuyoAPI.importProfiles();
    if (result.success) { notify(`Imported ${result.data.imported} profiles`, 'success'); loadProfiles(); }
    else notify(`Import failed: ${result.error}`, 'error');
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ CREATE/EDIT PROFILE ============
function initCreateProfilePage() {
  if (!editingProfileId) {
    document.getElementById('profile-form').reset();
    document.getElementById('pf-edit-id').value = '';
    document.getElementById('create-profile-title').textContent = 'Create New Profile';
    document.getElementById('pf-startup-url').value = 'about:blank';
    document.getElementById('pf-webgl').checked = true;
    document.getElementById('pf-cpu-cores').value = '4';
    document.getElementById('pf-ram').value = '8';
    document.getElementById('pf-fingerprint-data').value = '{}';
    document.getElementById('pf-extensions-data').value = '[]';
    document.getElementById('pf-cookies-data').value = '[]';
  }
  editingProfileId = null;
  populateTimezones();
  populateLanguages();
  populateResolutions();
  onDeviceTypeChange();
  onProxyTypeChange();
}

function populateTimezones() {
  const select = document.getElementById('pf-timezone');
  if (select.options.length > 0) return;
  const timezones = [
    'America/New_York','America/Chicago','America/Denver','America/Los_Angeles',
    'Europe/London','Europe/Paris','Europe/Berlin','Europe/Madrid','Europe/Rome',
    'Asia/Tokyo','Asia/Seoul','Asia/Shanghai','Asia/Hong_Kong','Asia/Singapore',
    'Australia/Sydney','Pacific/Auckland','America/Sao_Paulo','Africa/Cairo'
  ];
  timezones.forEach(tz => {
    const opt = document.createElement('option');
    opt.value = tz; opt.textContent = tz.replace(/_/g, ' ');
    select.appendChild(opt);
  });
}

function populateLanguages() {
  const select = document.getElementById('pf-language');
  if (select.options.length > 0) return;
  const langs = [
    { code: 'en-US', name: 'English (US)' },{ code: 'en-GB', name: 'English (UK)' },
    { code: 'es-ES', name: 'Spanish' },{ code: 'fr-FR', name: 'French' },
    { code: 'de-DE', name: 'German' },{ code: 'it-IT', name: 'Italian' },
    { code: 'pt-BR', name: 'Portuguese (BR)' },{ code: 'ja-JP', name: 'Japanese' },
    { code: 'ko-KR', name: 'Korean' },{ code: 'zh-CN', name: 'Chinese (Simplified)' },
    { code: 'ru-RU', name: 'Russian' },{ code: 'ar-SA', name: 'Arabic' },
    { code: 'hi-IN', name: 'Hindi' },{ code: 'th-TH', name: 'Thai' },
    { code: 'vi-VN', name: 'Vietnamese' },{ code: 'nl-NL', name: 'Dutch' },
    { code: 'tr-TR', name: 'Turkish' }
  ];
  langs.forEach(l => {
    const opt = document.createElement('option');
    opt.value = l.code; opt.textContent = l.name;
    select.appendChild(opt);
  });
}

function populateResolutions() {
  const select = document.getElementById('pf-resolution');
  select.innerHTML = '';
  const deviceType = document.getElementById('pf-device-type').value;
  let resolutions;
  if (deviceType === 'mobile' || deviceType === 'mobile-ios') {
    resolutions = [
      { label: '360x800 (Galaxy S24)', value: '360x800' },
      { label: '390x844 (iPhone 14)', value: '390x844' },
      { label: '393x852 (iPhone 15 Pro)', value: '393x852' },
      { label: '412x915 (Pixel 8)', value: '412x915' },
      { label: '360x780 (Galaxy S23)', value: '360x780' },
      { label: '375x812 (iPhone X)', value: '375x812' }
    ];
  } else if (deviceType === 'tablet') {
    resolutions = [
      { label: '768x1024 (iPad)', value: '768x1024' },
      { label: '1024x1366 (iPad Pro)', value: '1024x1366' },
      { label: '800x1280 (Galaxy Tab)', value: '800x1280' }
    ];
  } else {
    resolutions = [
      { label: '1920x1080 (Full HD)', value: '1920x1080' },
      { label: '1366x768 (HD)', value: '1366x768' },
      { label: '1536x864', value: '1536x864' },
      { label: '2560x1440 (QHD)', value: '2560x1440' },
      { label: '1440x900', value: '1440x900' },
      { label: '3840x2160 (4K)', value: '3840x2160' },
      { label: '1280x720', value: '1280x720' },
      { label: '1600x900', value: '1600x900' }
    ];
  }
  resolutions.forEach(r => {
    const opt = document.createElement('option');
    opt.value = r.value; opt.textContent = r.label;
    select.appendChild(opt);
  });
}

function onDeviceTypeChange() {
  populateResolutions();
  const deviceType = document.getElementById('pf-device-type').value;
  const touchEl = document.getElementById('pf-touch');
  const mobileEl = document.getElementById('pf-mobile-emulation');

  if (deviceType === 'mobile' || deviceType === 'mobile-ios' || deviceType === 'tablet') {
    touchEl.checked = true;
    mobileEl.checked = true;
  } else {
    touchEl.checked = false;
    mobileEl.checked = false;
  }

  // Populate device names
  const deviceSelect = document.getElementById('pf-device-name');
  deviceSelect.innerHTML = '<option value="">Custom</option>';
  const devices = getDevicesForType(deviceType);
  devices.forEach(d => {
    const opt = document.createElement('option');
    opt.value = d.name; opt.textContent = d.name;
    deviceSelect.appendChild(opt);
  });
}

function getDevicesForType(type) {
  const deviceMap = {
    'desktop': [
      { name: 'Windows 10 - Chrome' }, { name: 'Windows 11 - Chrome' },
      { name: 'MacBook Pro 14"' }, { name: 'MacBook Pro 16"' },
      { name: 'iMac 24"' }, { name: 'Ubuntu Desktop' }
    ],
    'mobile': [
      { name: 'Samsung Galaxy S24' }, { name: 'Google Pixel 8' },
      { name: 'OnePlus 12' }, { name: 'Xiaomi 14' },
      { name: 'Samsung Galaxy S23' }
    ],
    'mobile-ios': [
      { name: 'iPhone 15 Pro' }, { name: 'iPhone 15' },
      { name: 'iPhone 14 Pro' }, { name: 'iPhone 14' },
      { name: 'iPhone 13' }
    ],
    'tablet': [
      { name: 'Samsung Galaxy Tab S9' }, { name: 'iPad Pro 12.9"' },
      { name: 'iPad Air' }
    ]
  };
  return deviceMap[type] || deviceMap.desktop;
}

function onProxyTypeChange() {
  const type = document.getElementById('pf-proxy-type').value;
  document.getElementById('proxy-fields').style.display = type === 'none' ? 'none' : 'block';
}

async function autoGenerateFingerprint() {
  try {
    const deviceType = document.getElementById('pf-device-type').value;
    const dt = (deviceType === 'mobile' || deviceType === 'mobile-ios') ? 'mobile' : deviceType;
    notify('Generating fingerprint...', 'info');
    const result = await tatsuyoAPI.generateFingerprint(dt);
    if (result.success) {
      const fp = result.data;
      document.getElementById('pf-useragent').value = fp.userAgent || '';
      document.getElementById('pf-fingerprint-data').value = JSON.stringify(fp);
      if (fp.timezone) document.getElementById('pf-timezone').value = fp.timezone;
      if (fp.language) document.getElementById('pf-language').value = fp.language;
      if (fp.screenResolution) document.getElementById('pf-resolution').value = fp.screenResolution;
      if (fp.hardwareConcurrency) document.getElementById('pf-cpu-cores').value = fp.hardwareConcurrency;
      if (fp.deviceMemory) document.getElementById('pf-ram').value = fp.deviceMemory;
      if (fp.geolocation) {
        document.getElementById('pf-geolocation').value = `${fp.geolocation.lat},${fp.geolocation.lng}`;
      }
      notify('Fingerprint generated!', 'success');
    }
  } catch (e) {
    notify(`FP generation error: ${e.message}`, 'error');
  }
}

async function checkProxyFromProfile() {
  const host = document.getElementById('pf-proxy-host').value;
  const port = document.getElementById('pf-proxy-port').value;
  if (!host || !port) { notify('Enter proxy host and port first', 'warning'); return; }

  const resultEl = document.getElementById('proxy-check-result');
  resultEl.innerHTML = '<span class="loading-spinner"><span class="spinner"></span> Checking...</span>';

  try {
    // Add proxy temporarily, check, then remove
    const addResult = await tatsuyoAPI.addProxy({
      type: document.getElementById('pf-proxy-type').value,
      host, port,
      username: document.getElementById('pf-proxy-user').value,
      password: document.getElementById('pf-proxy-pass').value
    });
    if (addResult.success) {
      const checkResult = await tatsuyoAPI.checkProxy(addResult.data.id);
      if (checkResult.success && checkResult.data.working) {
        resultEl.innerHTML = `<span style="color:var(--accent-success);">Working! IP: ${checkResult.data.realIp} | ${checkResult.data.country} | ${checkResult.data.latency}ms</span>`;
      } else {
        resultEl.innerHTML = `<span style="color:var(--accent-danger);">Failed: ${checkResult.data?.error || 'Cannot connect'}</span>`;
      }
      await tatsuyoAPI.deleteProxy(addResult.data.id);
    }
  } catch (e) {
    resultEl.innerHTML = `<span style="color:var(--accent-danger);">Error: ${e.message}</span>`;
  }
}

async function saveProfile(event) {
  event.preventDefault();
  const profileData = {
    name: document.getElementById('pf-name').value,
    browser_type: document.getElementById('pf-browser-type').value,
    device_type: document.getElementById('pf-device-type').value,
    device_name: document.getElementById('pf-device-name').value,
    user_agent: document.getElementById('pf-useragent').value,
    proxy_type: document.getElementById('pf-proxy-type').value,
    proxy_host: document.getElementById('pf-proxy-host').value,
    proxy_port: document.getElementById('pf-proxy-port').value,
    proxy_username: document.getElementById('pf-proxy-user').value,
    proxy_password: document.getElementById('pf-proxy-pass').value,
    proxy_rotation: document.getElementById('pf-proxy-rotation').checked ? 1 : 0,
    timezone: document.getElementById('pf-timezone').value,
    language: document.getElementById('pf-language').value,
    resolution: document.getElementById('pf-resolution').value,
    canvas_noise: document.getElementById('pf-canvas-noise').checked ? 1 : 0,
    webgl_enabled: document.getElementById('pf-webgl').checked ? 1 : 0,
    audio_noise: document.getElementById('pf-audio-noise').checked ? 1 : 0,
    font_masking: document.getElementById('pf-font-masking').checked ? 1 : 0,
    webrtc_policy: document.getElementById('pf-webrtc').value,
    geolocation: document.getElementById('pf-geolocation').value,
    cpu_cores: parseInt(document.getElementById('pf-cpu-cores').value),
    ram_size: parseInt(document.getElementById('pf-ram').value),
    touch_support: document.getElementById('pf-touch').checked ? 1 : 0,
    mobile_emulation: document.getElementById('pf-mobile-emulation').checked ? 1 : 0,
    startup_url: document.getElementById('pf-startup-url').value,
    notes: document.getElementById('pf-notes').value,
    tags: document.getElementById('pf-tags').value.split(',').map(t => t.trim()).filter(Boolean),
    fingerprint: document.getElementById('pf-fingerprint-data').value,
    extensions: document.getElementById('pf-extensions-data').value,
    cookies: document.getElementById('pf-cookies-data').value,
    profile_password: document.getElementById('pf-password').value
  };

  try {
    const editId = document.getElementById('pf-edit-id').value;
    let result;
    if (editId) {
      result = await tatsuyoAPI.updateProfile(editId, profileData);
      if (result.success) { notify('Profile updated!', 'success'); }
    } else {
      result = await tatsuyoAPI.createProfile(profileData);
      if (result.success) { notify('Profile created!', 'success'); }
    }
    if (result && !result.success) {
      notify(`Save failed: ${result.error}`, 'error');
    } else {
      navigateTo('profiles');
    }
  } catch (e) {
    notify(`Save error: ${e.message}`, 'error');
  }
}

async function testBrowser() {
  const name = document.getElementById('pf-name').value;
  if (!name) { notify('Enter a profile name first', 'warning'); return; }
  notify('Test browser: save profile first, then launch', 'info');
}

async function validateFingerprintUI() {
  try {
    const fpData = JSON.parse(document.getElementById('pf-fingerprint-data').value || '{}');
    if (Object.keys(fpData).length === 0) {
      notify('Generate a fingerprint first', 'warning');
      return;
    }
    const result = await tatsuyoAPI.validateFingerprint(fpData);
    if (result.success) {
      const v = result.data;
      notify(`FP Score: ${v.score}/100 - ${v.recommendation}`, v.score >= 70 ? 'success' : 'warning');
      if (v.issues.length > 0) {
        notify(`Issues: ${v.issues.join('; ')}`, 'error');
      }
    }
  } catch (e) {
    notify(`Validation error: ${e.message}`, 'error');
  }
}

async function loadExtensions() {
  notify('Extension loading: use the settings to add extension paths', 'info');
}

async function importCookies() {
  const cookies = prompt('Paste cookies JSON array:');
  if (cookies) {
    try {
      JSON.parse(cookies);
      document.getElementById('pf-cookies-data').value = cookies;
      notify('Cookies imported', 'success');
    } catch (e) {
      notify('Invalid JSON format', 'error');
    }
  }
}

function showBulkCreateModal() { openModal('modal-bulk-create'); }

async function bulkCreateFromModal() {
  const count = parseInt(document.getElementById('bc-count').value) || 1;
  const name = document.getElementById('bc-name').value || 'Profile';
  const device = document.getElementById('bc-device').value;
  try {
    const result = await tatsuyoAPI.bulkCreateProfiles(count, { name, deviceType: device });
    if (result.success) {
      notify(`Created ${result.data.count} profiles!`, 'success');
      closeModal('modal-bulk-create');
      loadProfiles();
    } else {
      notify(`Bulk create failed: ${result.error}`, 'error');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ PROXY MANAGER ============
async function loadProxies() {
  try {
    const result = await tatsuyoAPI.getAllProxies();
    if (result.success) {
      allProxies = result.data;
      renderProxies();
      updateProxyStats();
    }
  } catch (e) { console.error('Load proxies error:', e); }
}

function renderProxies() {
  const grid = document.getElementById('proxy-grid');
  if (allProxies.length === 0) {
    grid.innerHTML = `
      <div class="empty-state" style="grid-column:1/-1;">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/></svg>
        <h3>No Proxies Yet</h3>
        <p>Add proxies to manage and check them</p>
        <button class="btn btn-primary" onclick="showAddProxyModal()">Add Proxy</button>
      </div>
    `;
    return;
  }

  grid.innerHTML = allProxies.map(p => `
    <div class="proxy-card" data-id="${p.id}">
      <div class="proxy-card-header">
        <span class="proxy-address">${escapeHtml(p.host)}:${p.port}</span>
        <span class="badge-status badge-${p.status}">${p.status}</span>
      </div>
      <div class="proxy-card-details">
        <span>Type: ${p.type?.toUpperCase()}</span>
        <span>Latency: ${p.latency || '-'}ms</span>
        <span>Country: ${p.country || '-'}</span>
        <span>City: ${p.city || '-'}</span>
        <span>ISP: ${p.isp || '-'}</span>
        <span>Real IP: ${p.real_ip || '-'}</span>
      </div>
      <div style="display:flex;gap:6px;margin-top:10px;">
        <button class="btn btn-primary btn-sm" onclick="checkSingleProxy('${p.id}')">Check</button>
        <button class="btn btn-secondary btn-sm" onclick="createProxyBridge('${p.id}')">Bridge</button>
        <button class="btn btn-ghost btn-sm" onclick="copyProxy('${p.id}')">Copy</button>
        <button class="btn btn-ghost btn-sm" style="color:var(--accent-danger);" onclick="deleteProxyById('${p.id}')">Del</button>
      </div>
    </div>
  `).join('');
}

function updateProxyStats() {
  const total = allProxies.length;
  const working = allProxies.filter(p => p.status === 'working').length;
  const failed = allProxies.filter(p => p.status === 'failed').length;
  const unchecked = allProxies.filter(p => p.status === 'unchecked').length;
  document.getElementById('stat-total-proxies').textContent = total;
  document.getElementById('stat-proxy-working').textContent = working;
  document.getElementById('stat-proxy-failed').textContent = failed;
  document.getElementById('stat-proxy-unchecked').textContent = unchecked;
}

function showAddProxyModal() { openModal('modal-add-proxy'); }
function showAddMultipleProxiesModal() { openModal('modal-add-multiple-proxies'); }

async function addProxyFromModal() {
  const type = document.getElementById('mp-type').value;
  const line = document.getElementById('mp-proxy-line').value.trim();
  let host, port, username, password;

  if (line) {
    const parts = line.split(':');
    if (parts.length >= 2) {
      host = parts[0]; port = parts[1];
      username = parts[2] || ''; password = parts[3] || '';
    }
  } else {
    host = document.getElementById('mp-host').value;
    port = document.getElementById('mp-port').value;
    username = document.getElementById('mp-user').value;
    password = document.getElementById('mp-pass').value;
  }

  if (!host || !port) { notify('Host and port are required', 'warning'); return; }

  try {
    const result = await tatsuyoAPI.addProxy({ type, host, port, username, password });
    if (result.success) {
      notify('Proxy added!', 'success');
      closeModal('modal-add-proxy');
      loadProxies();
    } else {
      notify(`Add failed: ${result.error}`, 'error');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function addMultipleProxiesFromModal() {
  const type = document.getElementById('mmp-type').value;
  const text = document.getElementById('mmp-proxies').value.trim();
  if (!text) { notify('Enter proxy list', 'warning'); return; }

  const lines = text.split('\n').filter(l => l.trim());
  const proxies = [];
  for (const line of lines) {
    const parts = line.trim().split(':');
    if (parts.length >= 2) {
      proxies.push({
        type, host: parts[0], port: parts[1],
        username: parts[2] || '', password: parts[3] || ''
      });
    }
  }

  if (proxies.length === 0) { notify('No valid proxies found', 'warning'); return; }

  try {
    const result = await tatsuyoAPI.addMultipleProxies(proxies);
    if (result.success) {
      notify(`Added ${result.data.count} proxies!`, 'success');
      closeModal('modal-add-multiple-proxies');
      loadProxies();
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function checkSingleProxy(id) {
  notify('Checking proxy...', 'info');
  try {
    const result = await tatsuyoAPI.checkProxy(id);
    if (result.success && result.data.working) {
      notify(`Proxy working! IP: ${result.data.realIp} | ${result.data.country} | ${result.data.latency}ms`, 'success');
    } else {
      notify(`Proxy failed: ${result.data?.error || 'Cannot connect'}`, 'error');
    }
    loadProxies();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function checkAllProxies() {
  notify('Checking all proxies... This may take a while', 'info');
  try {
    const result = await tatsuyoAPI.checkAllProxies();
    if (result.success) {
      const working = result.data.filter(r => r.working).length;
      notify(`Check complete: ${working}/${result.data.length} working`, 'success');
      loadProxies();
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function createProxyBridge(id) {
  try {
    const result = await tatsuyoAPI.createProxyBridge(id);
    if (result.success) {
      notify(`Bridge created: 127.0.0.1:${result.data.port}`, 'success');
    } else {
      notify(`Bridge failed: ${result.error}`, 'error');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

function copyProxy(id) {
  const proxy = allProxies.find(p => p.id === id);
  if (proxy) {
    const text = proxy.username ? `${proxy.host}:${proxy.port}:${proxy.username}:${proxy.password}` : `${proxy.host}:${proxy.port}`;
    navigator.clipboard.writeText(text).then(() => notify('Copied to clipboard', 'success'));
  }
}

async function deleteProxyById(id) {
  if (!confirm('Delete this proxy?')) return;
  try {
    const result = await tatsuyoAPI.deleteProxy(id);
    if (result.success) { notify('Proxy deleted', 'success'); loadProxies(); }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function importProxiesTxt() {
  try {
    const result = await tatsuyoAPI.importProxiesTxt();
    if (result.success) { notify(`Imported ${result.data.imported} proxies`, 'success'); loadProxies(); }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function exportProxies() {
  try {
    const result = await tatsuyoAPI.exportProxies();
    if (result.success) notify(`Exported to ${result.data.path}`, 'success');
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

function refreshProxies() { loadProxies(); }

// ============ SESSIONS ============
async function refreshSessions() {
  try {
    // Active sessions
    const activeResult = await tatsuyoAPI.getBrowserSessions();
    const activeBody = document.getElementById('active-sessions-body');
    if (activeResult.success && activeResult.data.length > 0) {
      activeBody.innerHTML = activeResult.data.map(s => `
        <tr>
          <td style="font-family:monospace;font-size:11px;">${s.sessionId.substring(0, 8)}...</td>
          <td>${escapeHtml(s.profileName)}</td>
          <td>Direct</td>
          <td>${formatTime(s.startTime)}</td>
          <td>
            <button class="btn btn-secondary btn-sm" onclick="stopBrowser('${s.sessionId}')">Stop</button>
            <button class="btn btn-ghost btn-sm" onclick="screenshotBrowser('${s.sessionId}')">Screenshot</button>
            <button class="btn btn-ghost btn-sm" onclick="restartBrowser('${s.sessionId}')">Restart</button>
            <button class="btn btn-ghost btn-sm" onclick="healthCheckBrowser('${s.sessionId}')">Health</button>
          </td>
        </tr>
      `).join('');
    } else {
      activeBody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:var(--text-muted);padding:20px;">No active sessions</td></tr>';
    }

    // Session history
    const historyResult = await tatsuyoAPI.getSessionHistory(20);
    const historyBody = document.getElementById('session-history-body');
    if (historyResult.success && historyResult.data.length > 0) {
      historyBody.innerHTML = historyResult.data.map(s => `
        <tr>
          <td>${escapeHtml(s.profile_name || 'Unknown')}</td>
          <td style="font-family:monospace;font-size:12px;">${s.proxy_used || 'Direct'}</td>
          <td>${formatTime(s.started_at)}</td>
          <td>${s.ended_at ? formatTime(s.ended_at) : '-'}</td>
          <td>${s.duration ? Math.round(s.duration / 60) + 'min' : '-'}</td>
          <td><span class="badge-status badge-${s.status}">${s.status}</span></td>
        </tr>
      `).join('');
    }
  } catch (e) { console.error('Session refresh error:', e); }
}

async function stopBrowser(sessionId) {
  try {
    await tatsuyoAPI.stopBrowser(sessionId);
    notify('Browser stopped', 'success');
    refreshSessions();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function stopAllBrowsers() {
  if (!confirm('Stop all active browser sessions?')) return;
  try {
    await tatsuyoAPI.stopAllBrowsers();
    notify('All browsers stopped', 'success');
    refreshSessions();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function screenshotBrowser(sessionId) {
  try {
    const result = await tatsuyoAPI.takeScreenshot(sessionId);
    if (result.success) notify(`Screenshot saved: ${result.data.path}`, 'success');
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function restartBrowser(sessionId) {
  try {
    notify('Restarting browser...', 'info');
    const result = await tatsuyoAPI.restartBrowser(sessionId);
    if (result.success) notify('Browser restarted', 'success');
    refreshSessions();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function healthCheckBrowser(sessionId) {
  try {
    const result = await tatsuyoAPI.browserHealthCheck(sessionId);
    if (result.success) {
      notify(`Health: ${result.data.status} | ${result.data.currentTitle || 'No title'}`, 'info');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ IP CHECKER ============
async function checkIp() {
  notify('Checking IP...', 'info');
  try {
    const result = await tatsuyoAPI.checkIp(null);
    if (result.success) {
      const d = result.data;
      document.getElementById('ip-address').textContent = d.ip || '-';
      document.getElementById('ip-country').textContent = d.country || '-';
      document.getElementById('ip-city').textContent = d.city || '-';
      document.getElementById('ip-region').textContent = d.region || '-';
      document.getElementById('ip-isp').textContent = d.isp || '-';
      document.getElementById('ip-timezone').textContent = d.timezone || '-';
      document.getElementById('ip-lat').textContent = d.latitude || '-';
      document.getElementById('ip-lng').textContent = d.longitude || '-';
      notify('IP check complete', 'success');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ DNS LEAK TEST ============
async function runDnsLeakTest() {
  notify('Running DNS leak test...', 'info');
  try {
    const result = await tatsuyoAPI.dnsLeakTest(null);
    if (result.success) {
      const d = result.data;
      const el = document.getElementById('dns-leak-results');
      if (d.secure) {
        el.innerHTML = `
          <div style="color:var(--accent-success);font-size:48px;margin-bottom:16px;">&#10003;</div>
          <h3 style="color:var(--accent-success);margin-bottom:8px;">No DNS Leaks Detected</h3>
          <p style="color:var(--text-secondary);">${d.details}</p>
          <p style="color:var(--text-muted);margin-top:8px;font-size:12px;">DNS Servers: ${JSON.stringify(d.dnsServers)}</p>
        `;
      } else {
        el.innerHTML = `
          <div style="color:var(--accent-danger);font-size:48px;margin-bottom:16px;">&#10007;</div>
          <h3 style="color:var(--accent-danger);margin-bottom:8px;">DNS Leak Detected!</h3>
          <p style="color:var(--text-secondary);">${d.error || d.details || 'Your DNS queries may be leaking outside the proxy.'}</p>
        `;
      }
      notify(d.secure ? 'DNS test: Secure' : 'DNS test: Leak detected!', d.secure ? 'success' : 'error');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ FINGERPRINT TESTER ============
async function runFingerprintTest() {
  notify('Running fingerprint test...', 'info');
  try {
    const result = await tatsuyoAPI.testFingerprint();
    if (result.success) {
      const d = result.data;
      document.getElementById('fp-score').textContent = d.overallScore;
      document.getElementById('fp-leaks').textContent = d.leaksDetected?.length || 0;
      document.getElementById('fp-recommendation').textContent = d.validation?.recommendation || '-';

      // Display fingerprint
      const grid = document.getElementById('fp-display-grid');
      const fp = d.fingerprint;
      const items = [
        { label: 'User-Agent', value: fp.userAgent },
        { label: 'Platform', value: fp.platform },
        { label: 'OS', value: fp.os },
        { label: 'Device', value: fp.deviceName },
        { label: 'Resolution', value: fp.screenResolution },
        { label: 'CPU Cores', value: fp.hardwareConcurrency },
        { label: 'Memory', value: `${fp.deviceMemory} GB` },
        { label: 'WebGL Vendor', value: fp.webglVendor },
        { label: 'WebGL Renderer', value: fp.webglRenderer },
        { label: 'Timezone', value: fp.timezone },
        { label: 'Language', value: fp.language },
        { label: 'Touch', value: fp.touchSupport ? 'Yes' : 'No' },
        { label: 'Canvas Noise', value: fp.canvasNoise?.enabled ? 'Enabled' : 'Disabled' },
        { label: 'Audio Noise', value: fp.audioNoise?.enabled ? 'Enabled' : 'Disabled' },
        { label: 'Fonts', value: `${fp.fonts?.length || 0} fonts` },
        { label: 'WebRTC Policy', value: fp.webRTCIPHandlingPolicy }
      ];
      grid.innerHTML = items.map(i => `
        <div class="fp-item"><div class="fp-item-label">${i.label}</div><div class="fp-item-value">${escapeHtml(String(i.value || '-'))}</div></div>
      `).join('');

      notify(`FP Test: Score ${d.overallScore}/100`, d.overallScore >= 70 ? 'success' : 'warning');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ BOOKMARKS ============
async function refreshBookmarks() {
  try {
    const result = await tatsuyoAPI.getBookmarks();
    const tbody = document.getElementById('bookmarks-body');
    if (result.success && result.data.length > 0) {
      tbody.innerHTML = result.data.map(b => `
        <tr>
          <td>${escapeHtml(b.title)}</td>
          <td><a href="#" style="color:var(--accent-primary);" onclick="tatsuyoAPI.openExternal('${b.url}')">${escapeHtml(b.url)}</a></td>
          <td>${b.profile_id || '-'}</td>
          <td>${formatTime(b.created_at)}</td>
          <td><button class="btn btn-ghost btn-sm" style="color:var(--accent-danger);" onclick="deleteBookmarkById('${b.id}')">Delete</button></td>
        </tr>
      `).join('');
    } else {
      tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:var(--text-muted);padding:20px;">No bookmarks</td></tr>';
    }
  } catch (e) { console.error(e); }
}

function showAddBookmarkModal() { openModal('modal-add-bookmark'); }

async function addBookmarkFromModal() {
  const title = document.getElementById('mb-title').value;
  const url = document.getElementById('mb-url').value;
  if (!title || !url) { notify('Title and URL required', 'warning'); return; }
  try {
    await tatsuyoAPI.addBookmark({ title, url });
    notify('Bookmark added!', 'success');
    closeModal('modal-add-bookmark');
    refreshBookmarks();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function deleteBookmarkById(id) {
  try {
    await tatsuyoAPI.deleteBookmark(id);
    notify('Bookmark deleted', 'success');
    refreshBookmarks();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ NOTES ============
async function refreshNotes() {
  try {
    const result = await tatsuyoAPI.getAllNotes();
    const grid = document.getElementById('notes-grid');
    if (result.success && result.data.length > 0) {
      grid.innerHTML = result.data.map(n => `
        <div class="note-card" style="border-left-color:${n.color || '#64ffda'};">
          <div class="note-title">${escapeHtml(n.title)}</div>
          <div class="note-content">${escapeHtml(n.content || '')}</div>
          <div class="note-footer">
            <span>${formatTime(n.updated_at || n.created_at)}</span>
            <div>
              <button class="btn btn-ghost btn-sm" onclick="editNote('${n.id}')">Edit</button>
              <button class="btn btn-ghost btn-sm" style="color:var(--accent-danger);" onclick="deleteNoteById('${n.id}')">Del</button>
            </div>
          </div>
        </div>
      `).join('');
    } else {
      grid.innerHTML = '<div class="empty-state" style="grid-column:1/-1;"><h3>No Notes</h3><p>Create your first note</p></div>';
    }
  } catch (e) { console.error(e); }
}

function showCreateNoteModal() { openModal('modal-create-note'); }

async function createNoteFromModal() {
  const title = document.getElementById('mn-title').value;
  const content = document.getElementById('mn-content').value;
  const color = document.getElementById('mn-color').value;
  if (!title) { notify('Title required', 'warning'); return; }
  try {
    await tatsuyoAPI.createNote({ title, content, color });
    notify('Note created!', 'success');
    closeModal('modal-create-note');
    refreshNotes();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function editNote(id) {
  const newContent = prompt('Edit note content:');
  if (newContent !== null) {
    try {
      await tatsuyoAPI.updateNote(id, { content: newContent });
      notify('Note updated', 'success');
      refreshNotes();
    } catch (e) { notify(`Error: ${e.message}`, 'error'); }
  }
}

async function deleteNoteById(id) {
  try {
    await tatsuyoAPI.deleteNote(id);
    notify('Note deleted', 'success');
    refreshNotes();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ SCHEDULER ============
async function refreshScheduler() {
  try {
    const result = await tatsuyoAPI.getAllScheduledTasks();
    const tbody = document.getElementById('scheduler-body');
    if (result.success && result.data.length > 0) {
      tbody.innerHTML = result.data.map(t => `
        <tr>
          <td>${escapeHtml(t.name)}</td>
          <td>${t.profile_id || 'All'}</td>
          <td>${t.action}</td>
          <td>${t.schedule_type}: ${t.schedule_value}</td>
          <td><label class="toggle"><input type="checkbox" ${t.enabled ? 'checked' : ''} onchange="toggleSchedule('${t.id}', this.checked)"><span class="toggle-slider"></span></label></td>
          <td><button class="btn btn-ghost btn-sm" style="color:var(--accent-danger);" onclick="deleteScheduleById('${t.id}')">Delete</button></td>
        </tr>
      `).join('');
    } else {
      tbody.innerHTML = '<tr><td colspan="6" style="text-align:center;color:var(--text-muted);padding:20px;">No scheduled tasks</td></tr>';
    }
  } catch (e) { console.error(e); }
}

function showCreateScheduleModal() {
  // Populate profile select
  const select = document.getElementById('ms-profile');
  select.innerHTML = '<option value="">All Profiles</option>';
  allProfiles.forEach(p => {
    const opt = document.createElement('option');
    opt.value = p.id; opt.textContent = p.name;
    select.appendChild(opt);
  });
  openModal('modal-create-schedule');
}

async function createScheduleFromModal() {
  const data = {
    name: document.getElementById('ms-name').value,
    profile_id: document.getElementById('ms-profile').value,
    action: document.getElementById('ms-action').value,
    schedule_type: document.getElementById('ms-schedule-type').value,
    schedule_value: document.getElementById('ms-schedule-value').value
  };
  if (!data.name) { notify('Task name required', 'warning'); return; }
  try {
    await tatsuyoAPI.createScheduledTask(data);
    notify('Schedule created!', 'success');
    closeModal('modal-create-schedule');
    refreshScheduler();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function toggleSchedule(id, enabled) {
  try { await tatsuyoAPI.updateScheduledTask(id, { enabled: enabled ? 1 : 0 }); }
  catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function deleteScheduleById(id) {
  try {
    await tatsuyoAPI.deleteScheduledTask(id);
    notify('Schedule deleted', 'success');
    refreshScheduler();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ ANALYTICS ============
async function refreshAnalytics() {
  try {
    const result = await tatsuyoAPI.getUsageAnalytics();
    if (result.success) {
      document.getElementById('analytics-total-launches').textContent = result.data.totalLaunches;
      document.getElementById('analytics-today-launches').textContent = result.data.todayLaunches;
      document.getElementById('analytics-profiles-created').textContent = result.data.profileCreated;
      document.getElementById('analytics-proxies-checked').textContent = result.data.proxyChecked;

      const eventsBody = document.getElementById('analytics-events-body');
      if (result.data.recentEvents && result.data.recentEvents.length > 0) {
        eventsBody.innerHTML = result.data.recentEvents.slice(0, 30).map(e => `
          <tr>
            <td><span class="tag tag-blue">${e.event_type}</span></td>
            <td style="font-size:12px;">${escapeHtml(e.event_data?.substring(0, 60) || '-')}</td>
            <td>${formatTime(e.created_at)}</td>
          </tr>
        `).join('');
      }
    }
  } catch (e) { console.error(e); }
}

// ============ LOGS ============
async function refreshLogs() {
  try {
    const result = await tatsuyoAPI.getLogs(200);
    const viewer = document.getElementById('log-viewer');
    if (result.success && result.data.length > 0) {
      viewer.innerHTML = result.data.map(l => `
        <div class="log-line">
          <span class="log-time">${formatTime(l.created_at)}</span>
          <span class="log-level ${l.level}">[${l.level.toUpperCase()}]</span>
          <span class="log-msg">${escapeHtml(l.message)}</span>
        </div>
      `).join('');
      viewer.scrollTop = viewer.scrollHeight;
    } else {
      viewer.innerHTML = '<div style="text-align:center;color:var(--text-muted);padding:20px;">No logs</div>';
    }
  } catch (e) { console.error(e); }
}

async function clearLogs() {
  if (!confirm('Clear all logs?')) return;
  try {
    await tatsuyoAPI.clearLogs();
    notify('Logs cleared', 'success');
    refreshLogs();
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ SETTINGS ============
async function loadSettings() {
  try {
    const result = await tatsuyoAPI.getSettings();
    if (result.success) {
      const s = result.data;
      document.getElementById('set-chromedriver-path').value = s.chromedriver_path || '';
      document.getElementById('set-default-browser').value = s.default_browser || 'chrome';
      document.getElementById('set-max-sessions').value = s.max_concurrent_sessions || '10';
      document.getElementById('set-proxy-timeout').value = s.proxy_timeout || '10000';
      document.getElementById('set-close-to-tray').checked = s.close_to_tray === '1';
      document.getElementById('set-check-update').checked = s.check_update_on_start === '1';
      document.getElementById('set-brand-name').value = s.brand_name || 'Tatsuyo Anti';
      document.getElementById('set-auto-backup').checked = s.auto_backup === '1';
      document.getElementById('set-backup-interval').value = s.backup_interval || '24';
    }
  } catch (e) { console.error(e); }
}

async function saveSettings() {
  const settings = {
    chromedriver_path: document.getElementById('set-chromedriver-path').value,
    default_browser: document.getElementById('set-default-browser').value,
    max_concurrent_sessions: document.getElementById('set-max-sessions').value,
    proxy_timeout: document.getElementById('set-proxy-timeout').value,
    close_to_tray: document.getElementById('set-close-to-tray').checked ? '1' : '0',
    check_update_on_start: document.getElementById('set-check-update').checked ? '1' : '0',
    brand_name: document.getElementById('set-brand-name').value,
    auto_backup: document.getElementById('set-auto-backup').checked ? '1' : '0',
    backup_interval: document.getElementById('set-backup-interval').value
  };
  try {
    await tatsuyoAPI.updateSettings(settings);
    notify('Settings saved!', 'success');
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function createBackup() {
  try {
    const result = await tatsuyoAPI.createBackup();
    if (result.success) notify(`Backup saved: ${result.data.path}`, 'success');
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function restoreBackup() {
  if (!confirm('This will replace all current data. Continue?')) return;
  try {
    const result = await tatsuyoAPI.restoreBackup();
    if (result.success) { notify('Backup restored!', 'success'); refreshDashboard(); }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

async function checkForUpdate() {
  try {
    const result = await tatsuyoAPI.checkForUpdate();
    if (result.success) {
      notify(result.data.updateAvailable ? 'Update available!' : 'You are on the latest version', 'info');
    }
  } catch (e) { notify(`Error: ${e.message}`, 'error'); }
}

// ============ UTILITY FUNCTIONS ============
function formatTime(ts) {
  if (!ts) return '-';
  try {
    const d = new Date(ts);
    return d.toLocaleString();
  } catch (e) { return ts; }
}

function escapeHtml(text) {
  const div = document.createElement('div');
  div.textContent = text;
  return div.innerHTML;
}

function safeJsonParse(str, fallback) {
  try { return JSON.parse(str); } catch (e) { return fallback; }
}

function hashCode(str) {
  let hash = 0;
  for (let i = 0; i < str.length; i++) {
    const char = str.charCodeAt(i);
    hash = ((hash << 5) - hash) + char;
    hash |= 0;
  }
  return hash;
}

// ============ INIT ============
document.addEventListener('DOMContentLoaded', () => {
  refreshDashboard();
  // Auto-refresh every 30 seconds
  setInterval(() => {
    if (currentPage === 'dashboard') refreshDashboard();
    if (currentPage === 'sessions') refreshSessions();
  }, 30000);
});

// Close modals on overlay click
document.addEventListener('click', (e) => {
  if (e.target.classList.contains('modal-overlay')) {
    e.target.classList.remove('active');
  }
});

// Keyboard shortcuts
document.addEventListener('keydown', (e) => {
  if (e.ctrlKey && e.key === 'n') { e.preventDefault(); navigateTo('create-profile'); }
  if (e.ctrlKey && e.key === 'r') { e.preventDefault(); refreshDashboard(); }
});
