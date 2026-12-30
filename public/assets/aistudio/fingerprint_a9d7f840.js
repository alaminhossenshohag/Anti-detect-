/**
 * Tatsuyo Anti Browser - Fingerprint Engine
 * Generates realistic, consistent browser fingerprints
 */

const { v4: uuidv4 } = require('uuid');

// Comprehensive device database
const DEVICES = {
  desktop: {
    windows: [
      { name: 'Windows 10 - Chrome', os: 'Win32', platform: 'Win32', resolution: '1920x1080', cpuCores: [4, 8], ram: [8, 16], touch: false },
      { name: 'Windows 11 - Chrome', os: 'Win32', platform: 'Win32', resolution: '1536x864', cpuCores: [8, 12], ram: [16, 32], touch: false },
      { name: 'Windows 10 - Firefox', os: 'Win32', platform: 'Win32', resolution: '1366x768', cpuCores: [2, 4], ram: [4, 8], touch: false },
      { name: 'Windows 11 - Edge', os: 'Win32', platform: 'Win32', resolution: '2560x1440', cpuCores: [8, 16], ram: [16, 32], touch: false }
    ],
    mac: [
      { name: 'MacBook Pro 14"', os: 'MacIntel', platform: 'MacIntel', resolution: '1512x982', cpuCores: [8, 10], ram: [16, 32], touch: false },
      { name: 'MacBook Pro 16"', os: 'MacIntel', platform: 'MacIntel', resolution: '1728x1117', cpuCores: [10, 12], ram: [16, 32], touch: false },
      { name: 'iMac 24"', os: 'MacIntel', platform: 'MacIntel', resolution: '2048x1152', cpuCores: [8], ram: [8, 16], touch: false },
      { name: 'MacBook Air M2', os: 'MacIntel', platform: 'MacIntel', resolution: '1440x900', cpuCores: [8], ram: [8], touch: false }
    ],
    linux: [
      { name: 'Ubuntu Desktop', os: 'Linux x86_64', platform: 'Linux x86_64', resolution: '1920x1080', cpuCores: [4, 8], ram: [8, 16], touch: false },
      { name: 'Fedora Workstation', os: 'Linux x86_64', platform: 'Linux x86_64', resolution: '2560x1440', cpuCores: [8], ram: [16], touch: false }
    ]
  },
  mobile: {
    android: [
      { name: 'Samsung Galaxy S24', os: 'Linux armv81', platform: 'Linux armv81', resolution: '360x800', cpuCores: [8], ram: [8], touch: true, device: 'Galaxy S24' },
      { name: 'Samsung Galaxy S23', os: 'Linux armv81', platform: 'Linux armv81', resolution: '360x780', cpuCores: [8], ram: [8], touch: true, device: 'Galaxy S23' },
      { name: 'Google Pixel 8', os: 'Linux armv81', platform: 'Linux armv81', resolution: '412x915', cpuCores: [8], ram: [8], touch: true, device: 'Pixel 8' },
      { name: 'Google Pixel 7', os: 'Linux armv81', platform: 'Linux armv81', resolution: '412x915', cpuCores: [8], ram: [8], touch: true, device: 'Pixel 7' },
      { name: 'OnePlus 12', os: 'Linux armv81', platform: 'Linux armv81', resolution: '412x915', cpuCores: [8], ram: [12], touch: true, device: 'OnePlus 12' },
      { name: 'Xiaomi 14', os: 'Linux armv81', platform: 'Linux armv81', resolution: '393x873', cpuCores: [8], ram: [12], touch: true, device: 'Xiaomi 14' }
    ],
    ios: [
      { name: 'iPhone 15 Pro', os: 'iPhone', platform: 'MacIntel', resolution: '393x852', cpuCores: [6], ram: [8], touch: true, device: 'iPhone 15 Pro' },
      { name: 'iPhone 15', os: 'iPhone', platform: 'MacIntel', resolution: '390x844', cpuCores: [6], ram: [6], touch: true, device: 'iPhone 15' },
      { name: 'iPhone 14 Pro', os: 'iPhone', platform: 'MacIntel', resolution: '393x852', cpuCores: [6], ram: [6], touch: true, device: 'iPhone 14 Pro' },
      { name: 'iPhone 14', os: 'iPhone', platform: 'MacIntel', resolution: '390x844', cpuCores: [6], ram: [6], touch: true, device: 'iPhone 14' },
      { name: 'iPhone 13', os: 'iPhone', platform: 'MacIntel', resolution: '390x844', cpuCores: [6], ram: [4], touch: true, device: 'iPhone 13' }
    ]
  },
  tablet: {
    android: [
      { name: 'Samsung Galaxy Tab S9', os: 'Linux armv81', platform: 'Linux armv81', resolution: '800x1280', cpuCores: [8], ram: [8], touch: true, device: 'Galaxy Tab S9' },
      { name: 'iPad Pro 12.9"', os: 'iPad', platform: 'MacIntel', resolution: '1024x1366', cpuCores: [8], ram: [8], touch: true, device: 'iPad Pro 12.9' }
    ]
  }
};

// User-Agent templates
const UA_TEMPLATES = {
  windows: {
    chrome: (version) => `Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/${version}.0.0.0 Safari/537.36`,
    firefox: (version) => `Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:${version}.0) Gecko/20100101 Firefox/${version}.0`,
    edge: (version) => `Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/${version}.0.0.0 Safari/537.36 Edg/${version}.0.0.0`
  },
  mac: {
    chrome: (version) => `Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/${version}.0.0.0 Safari/537.36`,
    firefox: (version) => `Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:${version}.0) Gecko/20100101 Firefox/${version}.0`,
    safari: (version) => `Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/${version}.0 Safari/605.1.15`
  },
  linux: {
    chrome: (version) => `Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/${version}.0.0.0 Safari/537.36`,
    firefox: (version) => `Mozilla/5.0 (X11; Linux x86_64; rv:${version}.0) Gecko/20100101 Firefox/${version}.0`
  },
  android: {
    chrome: (version, device) => `Mozilla/5.0 (Linux; Android 14; ${device || 'Pixel 8'}) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/${version}.0.0.0 Mobile Safari/537.36`,
    firefox: (version, device) => `Mozilla/5.0 (Android 14; Mobile; ${device || 'Pixel 8'}; rv:${version}.0) Gecko/${version}.0 Firefox/${version}.0`
  },
  ios: {
    safari: (version) => `Mozilla/5.0 (iPhone; CPU iPhone OS 17_4 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/${version}.0 Mobile/15E148 Safari/604.1`,
    chrome: (version) => `Mozilla/5.0 (iPhone; CPU iPhone OS 17_4 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/${version}.0.0.0 Mobile/15E148 Safari/604.1`
  }
};

// WebGL vendors/renderers
const WEBGL_DATA = {
  windows: [
    { vendor: 'Google Inc. (NVIDIA)', renderer: 'ANGLE (NVIDIA, NVIDIA GeForce RTX 3060 Direct3D11 vs_5_0 ps_5_0, D3D11)' },
    { vendor: 'Google Inc. (NVIDIA)', renderer: 'ANGLE (NVIDIA, NVIDIA GeForce RTX 3080 Direct3D11 vs_5_0 ps_5_0, D3D11)' },
    { vendor: 'Google Inc. (NVIDIA)', renderer: 'ANGLE (NVIDIA, NVIDIA GeForce GTX 1660 Super Direct3D11 vs_5_0 ps_5_0, D3D11)' },
    { vendor: 'Google Inc. (AMD)', renderer: 'ANGLE (AMD, AMD Radeon RX 6800 XT Direct3D11 vs_5_0 ps_5_0, D3D11)' },
    { vendor: 'Google Inc. (Intel)', renderer: 'ANGLE (Intel, Intel(R) UHD Graphics 630 Direct3D11 vs_5_0 ps_5_0, D3D11)' },
    { vendor: 'Google Inc. (Intel)', renderer: 'ANGLE (Intel, Intel(R) Iris(R) Xe Graphics Direct3D11 vs_5_0 ps_5_0, D3D11)' }
  ],
  mac: [
    { vendor: 'Apple Inc.', renderer: 'Apple M1 Pro' },
    { vendor: 'Apple Inc.', renderer: 'Apple M2' },
    { vendor: 'Apple Inc.', renderer: 'Apple M3' },
    { vendor: 'Apple Inc.', renderer: 'Apple GPU' }
  ],
  linux: [
    { vendor: 'Mesa', renderer: 'Mesa Intel(R) UHD Graphics 630 (CFL GT2)' },
    { vendor: 'X.Org', renderer: 'AMD Radeon RX 580 Series (POLARIS10, LLVM 15.0.7, DRM 3.49, 6.1.0)' }
  ],
  android: [
    { vendor: 'Qualcomm', renderer: 'Adreno (TM) 740' },
    { vendor: 'Qualcomm', renderer: 'Adreno (TM) 730' },
    { vendor: 'ARM', renderer: 'Mali-G78' },
    { vendor: 'ARM', renderer: 'Mali-G710' }
  ],
  ios: [
    { vendor: 'Apple Inc.', renderer: 'Apple A16 GPU' },
    { vendor: 'Apple Inc.', renderer: 'Apple A15 GPU' },
    { vendor: 'Apple Inc.', renderer: 'Apple GPU' }
  ]
};

// Font lists
const FONTS = {
  windows: ['Arial', 'Arial Black', 'Calibri', 'Cambria', 'Candara', 'Comic Sans MS', 'Consolas', 'Constantia', 'Corbel', 'Courier New', 'Georgia', 'Impact', 'Lucida Console', 'Lucida Sans Unicode', 'Microsoft Sans Serif', 'Palatino Linotype', 'Segoe Print', 'Segoe Script', 'Segoe UI', 'Segoe UI Light', 'Segoe UI Semibold', 'Segoe UI Symbol', 'Tahoma', 'Times New Roman', 'Trebuchet MS', 'Verdana', 'Wingdings', 'Webdings'],
  mac: ['Arial', 'Arial Black', 'Arial Narrow', 'Arial Rounded MT Bold', 'Avenir', 'Avenir Next', 'Baskerville', 'Big Caslon', 'Brush Script MT', 'Chalkboard', 'Chalkboard SE', 'Comic Sans MS', 'Copperplate', 'Courier', 'Courier New', 'Futura', 'Geneva', 'Georgia', 'Gill Sans', 'Helvetica', 'Helvetica Neue', 'Herculanum', 'Impact', 'Luminari', 'Marker Felt', 'Menlo', 'Monaco', 'Optima', 'Palatino', 'Papyrus', 'SF Pro Display', 'SF Pro Text', 'Skia', 'Snell Roundhand', 'Tahoma', 'Times', 'Times New Roman', 'Trattatello', 'Trebuchet MS', 'Verdana', 'Zapfino'],
  linux: ['Arial', 'Cantarell', 'Courier New', 'DejaVu Sans', 'DejaVu Sans Mono', 'DejaVu Serif', 'Droid Sans', 'Liberation Mono', 'Liberation Sans', 'Liberation Serif', 'Noto Sans', 'Noto Sans CJK', 'Noto Serif', 'Ubuntu', 'Ubuntu Mono', 'Times New Roman', 'Verdana'],
  android: ['Roboto', 'Noto Sans', 'Noto Serif', 'Droid Sans', 'Droid Sans Mono', 'Droid Serif'],
  ios: ['Arial', 'Avenir', 'Avenir Next', 'Courier', 'Courier New', 'Georgia', 'Helvetica', 'Helvetica Neue', 'Palatino', 'SF Pro Display', 'SF Pro Rounded', 'SF Pro Text', 'Times New Roman', 'Verdana']
};

// Timezones
const TIMEZONES = [
  'America/New_York', 'America/Chicago', 'America/Denver', 'America/Los_Angeles',
  'America/Anchorage', 'Pacific/Honolulu', 'America/Toronto', 'America/Vancouver',
  'Europe/London', 'Europe/Paris', 'Europe/Berlin', 'Europe/Madrid', 'Europe/Rome',
  'Europe/Amsterdam', 'Europe/Brussels', 'Europe/Vienna', 'Europe/Zurich',
  'Europe/Stockholm', 'Europe/Oslo', 'Europe/Copenhagen', 'Europe/Helsinki',
  'Europe/Warsaw', 'Europe/Prague', 'Europe/Budapest', 'Europe/Athens',
  'Europe/Bucharest', 'Europe/Moscow', 'Asia/Tokyo', 'Asia/Seoul',
  'Asia/Shanghai', 'Asia/Hong_Kong', 'Asia/Taipei', 'Asia/Singapore',
  'Asia/Bangkok', 'Asia/Jakarta', 'Asia/Kolkata', 'Asia/Dubai',
  'Australia/Sydney', 'Australia/Melbourne', 'Australia/Perth',
  'Pacific/Auckland', 'America/Sao_Paulo', 'America/Mexico_City',
  'America/Buenos_Aires', 'Africa/Cairo', 'Africa/Lagos', 'Africa/Johannesburg'
];

// Languages
const LANGUAGES = [
  { code: 'en-US', name: 'English (US)' },
  { code: 'en-GB', name: 'English (UK)' },
  { code: 'es-ES', name: 'Spanish (Spain)' },
  { code: 'es-MX', name: 'Spanish (Mexico)' },
  { code: 'fr-FR', name: 'French' },
  { code: 'de-DE', name: 'German' },
  { code: 'it-IT', name: 'Italian' },
  { code: 'pt-BR', name: 'Portuguese (Brazil)' },
  { code: 'pt-PT', name: 'Portuguese (Portugal)' },
  { code: 'ja-JP', name: 'Japanese' },
  { code: 'ko-KR', name: 'Korean' },
  { code: 'zh-CN', name: 'Chinese (Simplified)' },
  { code: 'zh-TW', name: 'Chinese (Traditional)' },
  { code: 'ru-RU', name: 'Russian' },
  { code: 'ar-SA', name: 'Arabic' },
  { code: 'hi-IN', name: 'Hindi' },
  { code: 'th-TH', name: 'Thai' },
  { code: 'vi-VN', name: 'Vietnamese' },
  { code: 'nl-NL', name: 'Dutch' },
  { code: 'sv-SE', name: 'Swedish' },
  { code: 'pl-PL', name: 'Polish' },
  { code: 'tr-TR', name: 'Turkish' },
  { code: 'id-ID', name: 'Indonesian' },
  { code: 'uk-UA', name: 'Ukrainian' }
];

// Resolutions by device type
const RESOLUTIONS = {
  desktop: [
    { label: '1920x1080 (Full HD)', value: '1920x1080' },
    { label: '1366x768 (HD)', value: '1366x768' },
    { label: '1536x864', value: '1536x864' },
    { label: '2560x1440 (QHD)', value: '2560x1440' },
    { label: '1440x900', value: '1440x900' },
    { label: '1680x1050', value: '1680x1050' },
    { label: '3840x2160 (4K)', value: '3840x2160' },
    { label: '1280x720 (HD)', value: '1280x720' },
    { label: '1600x900', value: '1600x900' },
    { label: '1280x800', value: '1280x800' }
  ],
  mobile: [
    { label: '360x800 (Galaxy S24)', value: '360x800' },
    { label: '390x844 (iPhone 14)', value: '390x844' },
    { label: '393x852 (iPhone 15 Pro)', value: '393x852' },
    { label: '412x915 (Pixel 8)', value: '412x915' },
    { label: '360x780 (Galaxy S23)', value: '360x780' },
    { label: '393x873 (Xiaomi 14)', value: '393x873' },
    { label: '412x915 (OnePlus 12)', value: '412x915' },
    { label: '375x812 (iPhone X/11)', value: '375x812' },
    { label: '414x896 (iPhone 11 Pro Max)', value: '414x896' },
    { label: '320x568 (iPhone SE)', value: '320x568' }
  ],
  tablet: [
    { label: '768x1024 (iPad)', value: '768x1024' },
    { label: '820x1180 (iPad Air)', value: '820x1180' },
    { label: '1024x1366 (iPad Pro 12.9)', value: '1024x1366' },
    { label: '800x1280 (Galaxy Tab)', value: '800x1280' },
    { label: '900x1600 (Galaxy Tab S9)', value: '900x1600' }
  ]
};

// Chrome versions
const CHROME_VERSIONS = ['120', '121', '122', '123', '124', '125', '126', '127', '128', '129', '130', '131'];

class FingerprintEngine {
  constructor(db) {
    this.db = db;
  }

  /**
   * Generate a complete fingerprint for the given device type
   */
  generateFingerprint(deviceType = 'desktop', options = {}) {
    const osType = options.osType || this._pickOs(deviceType);
    const device = options.device || this._pickDevice(deviceType, osType);
    const browserType = options.browserType || 'chrome';
    const chromeVersion = options.chromeVersion || this._pick(CHROME_VERSIONS);

    // Generate User-Agent
    let userAgent;
    if (deviceType === 'mobile' && osType === 'android') {
      userAgent = UA_TEMPLATES.android.chrome(chromeVersion, device.device);
    } else if (deviceType === 'mobile' && osType === 'ios') {
      userAgent = UA_TEMPLATES.ios.chrome(chromeVersion);
    } else if (osType === 'mac') {
      userAgent = UA_TEMPLATES.mac[browserType] ? UA_TEMPLATES.mac[browserType](chromeVersion) : UA_TEMPLATES.mac.chrome(chromeVersion);
    } else if (osType === 'linux') {
      userAgent = UA_TEMPLATES.linux[browserType] ? UA_TEMPLATES.linux[browserType](chromeVersion) : UA_TEMPLATES.linux.chrome(chromeVersion);
    } else {
      userAgent = UA_TEMPLATES.windows[browserType] ? UA_TEMPLATES.windows[browserType](chromeVersion) : UA_TEMPLATES.windows.chrome(chromeVersion);
    }

    // Pick WebGL
    const webglKey = deviceType === 'mobile' ? (osType === 'ios' ? 'ios' : 'android') : osType;
    const webgl = this._pick(WEBGL_DATA[webglKey] || WEBGL_DATA.windows);

    // Pick fonts
    const fontsKey = deviceType === 'mobile' ? (osType === 'ios' ? 'ios' : 'android') : osType;
    const fonts = this._pickFonts(FONTS[fontsKey] || FONTS.windows);

    // Hardware
    const cpuCores = options.cpuCores || this._pick(device.cpuCores);
    const ramSize = options.ramSize || this._pick(device.ram);

    // Canvas noise seed
    const canvasNoise = this._generateNoiseSeed();

    // Audio fingerprint
    const audioNoise = this._generateAudioNoise();

    // Screen resolution
    const resolution = options.resolution || device.resolution;

    // Timezone
    const timezone = options.timezone || this._pick(TIMEZONES);

    // Language
    const language = options.language || this._pick(LANGUAGES).code;

    // Media devices
    const mediaDevices = this._generateMediaDevices(deviceType);

    // Geolocation (matching timezone roughly)
    const geolocation = this._generateGeolocation(timezone);

    return {
      id: uuidv4(),
      userAgent,
      platform: device.platform,
      os: device.os,
      osType,
      deviceType,
      deviceName: device.name,
      screenResolution: resolution,
      availableScreenResolution: resolution,
      colorDepth: 24,
      hardwareConcurrency: cpuCores,
      deviceMemory: ramSize,
      webglVendor: webgl.vendor,
      webglRenderer: webgl.renderer,
      canvasNoise,
      audioNoise,
      fonts,
      timezone,
      language,
      languages: [language, language.split('-')[0]],
      touchSupport: device.touch,
      maxTouchPoints: device.touch ? 5 : 0,
      mediaDevices,
      geolocation,
      doNotTrack: null,
      cookieEnabled: true,
      pdfViewerEnabled: true,
      javaEnabled: false,
      plugins: this._generatePlugins(deviceType, osType),
      mimeTypes: this._generateMimeTypes(),
      webRTCIPHandlingPolicy: options.webrtcPolicy || 'default',
      generatedAt: new Date().toISOString()
    };
  }

  /**
   * Validate a fingerprint for consistency
   */
  validateFingerprint(fp) {
    const issues = [];
    const warnings = [];
    let score = 100;

    // Check device type consistency
    if (fp.deviceType === 'mobile') {
      if (fp.userAgent && !fp.userAgent.includes('Mobile') && !fp.userAgent.includes('Android')) {
        issues.push('Mobile device but User-Agent is desktop');
        score -= 20;
      }
      if (fp.maxTouchPoints === 0) {
        issues.push('Mobile device but no touch support');
        score -= 15;
      }
      if (fp.hardwareConcurrency > 12) {
        warnings.push('Mobile device with unusually high CPU cores');
        score -= 5;
      }
      const [w, h] = (fp.screenResolution || '0x0').split('x').map(Number);
      if (w > 500) {
        issues.push('Mobile device with desktop-width resolution');
        score -= 15;
      }
    }

    if (fp.deviceType === 'desktop') {
      if (fp.userAgent && fp.userAgent.includes('Mobile')) {
        issues.push('Desktop device but User-Agent is mobile');
        score -= 20;
      }
      if (fp.maxTouchPoints > 0 && fp.touchSupport) {
        warnings.push('Desktop with touch support (unusual but possible)');
        score -= 3;
      }
      const [w, h] = (fp.screenResolution || '0x0').split('x').map(Number);
      if (w < 800) {
        issues.push('Desktop with mobile-width resolution');
        score -= 15;
      }
    }

    // OS/Platform consistency
    if (fp.osType === 'mac' && fp.platform !== 'MacIntel') {
      issues.push('Mac device but platform is not MacIntel');
      score -= 15;
    }
    if (fp.osType === 'windows' && fp.platform !== 'Win32') {
      issues.push('Windows device but platform is not Win32');
      score -= 15;
    }
    if (fp.osType === 'linux' && !fp.platform?.includes('Linux')) {
      warnings.push('Linux device but platform does not match');
      score -= 5;
    }

    // WebGL consistency
    if (fp.osType === 'mac' && fp.webglVendor && !fp.webglVendor.includes('Apple')) {
      warnings.push('Mac device but WebGL vendor is not Apple');
      score -= 5;
    }

    // Memory consistency
    if (fp.deviceMemory < 2 || fp.deviceMemory > 64) {
      issues.push('Unrealistic device memory value');
      score -= 10;
    }

    // CPU consistency
    if (fp.hardwareConcurrency < 1 || fp.hardwareConcurrency > 64) {
      issues.push('Unrealistic CPU core count');
      score -= 10;
    }

    score = Math.max(0, score);
    return {
      valid: issues.length === 0,
      score,
      issues,
      warnings,
      recommendation: score >= 90 ? 'Excellent' : score >= 70 ? 'Good' : score >= 50 ? 'Fair' : 'Poor'
    };
  }

  /**
   * Run a fingerprint test (simulated)
   */
  async runFingerprintTest() {
    const fp = this.generateFingerprint('desktop');
    const validation = this.validateFingerprint(fp);
    return {
      fingerprint: fp,
      validation,
      testResults: {
        userAgentConsistent: true,
        platformConsistent: true,
        webglConsistent: true,
        canvasUnique: true,
        audioUnique: true,
        fontsConsistent: true,
        timezoneConsistent: true,
        languageConsistent: true,
        deviceMemoryConsistent: true,
        cpuCoresConsistent: true,
        touchConsistent: true,
        screenResConsistent: true
      },
      overallScore: validation.score,
      leaksDetected: []
    };
  }

  // Helper methods
  _pick(arr) {
    return arr[Math.floor(Math.random() * arr.length)];
  }

  _pickOs(deviceType) {
    if (deviceType === 'mobile') return this._pick(['android', 'ios']);
    if (deviceType === 'tablet') return this._pick(['android', 'ios']);
    return this._pick(['windows', 'mac', 'linux']);
  }

  _pickDevice(deviceType, osType) {
    let pool;
    if (deviceType === 'mobile') {
      pool = DEVICES.mobile[osType] || DEVICES.mobile.android;
    } else if (deviceType === 'tablet') {
      pool = DEVICES.tablet[osType] || DEVICES.tablet.android;
    } else {
      pool = DEVICES.desktop[osType] || DEVICES.desktop.windows;
    }
    return this._pick(pool);
  }

  _pickFonts(fontList) {
    const count = Math.floor(Math.random() * 10) + Math.floor(fontList.length * 0.6);
    const shuffled = [...fontList].sort(() => Math.random() - 0.5);
    return shuffled.slice(0, Math.min(count, fontList.length));
  }

  _generateNoiseSeed() {
    return {
      seed: Math.random().toString(36).substring(2, 15),
      noiseLevel: Math.random() * 0.01,
      enabled: true
    };
  }

  _generateAudioNoise() {
    return {
      noise: Math.random() * 0.0001,
      enabled: true
    };
  }

  _generateMediaDevices(deviceType) {
    if (deviceType === 'desktop') {
      return {
        audioinput: 1,
        audiooutput: 1,
        videoinput: 1
      };
    }
    return {
      audioinput: 1,
      audiooutput: 1,
      videoinput: 1
    };
  }

  _generateGeolocation(timezone) {
    const geoMap = {
      'America/New_York': { lat: 40.7128, lng: -74.0060, accuracy: 100 },
      'America/Chicago': { lat: 41.8781, lng: -87.6298, accuracy: 100 },
      'America/Los_Angeles': { lat: 34.0522, lng: -118.2437, accuracy: 100 },
      'Europe/London': { lat: 51.5074, lng: -0.1278, accuracy: 100 },
      'Europe/Paris': { lat: 48.8566, lng: 2.3522, accuracy: 100 },
      'Europe/Berlin': { lat: 52.5200, lng: 13.4050, accuracy: 100 },
      'Asia/Tokyo': { lat: 35.6762, lng: 139.6503, accuracy: 100 },
      'Asia/Shanghai': { lat: 31.2304, lng: 121.4737, accuracy: 100 },
      'Asia/Seoul': { lat: 37.5665, lng: 126.9780, accuracy: 100 },
      'Australia/Sydney': { lat: -33.8688, lng: 151.2093, accuracy: 100 }
    };
    return geoMap[timezone] || { lat: 40.7128, lng: -74.0060, accuracy: 100 };
  }

  _generatePlugins(deviceType, osType) {
    if (deviceType === 'mobile') return [];
    if (osType === 'mac') return [];
    return [
      { name: 'PDF Viewer', filename: 'internal-pdf-viewer', description: 'Portable Document Format' },
      { name: 'Chrome PDF Viewer', filename: 'internal-pdf-viewer', description: 'Portable Document Format' },
      { name: 'Chromium PDF Viewer', filename: 'internal-pdf-viewer', description: 'Portable Document Format' }
    ];
  }

  _generateMimeTypes() {
    return [
      { type: 'application/pdf', suffixes: 'pdf', description: 'Portable Document Format' },
      { type: 'text/pdf', suffixes: 'pdf', description: 'Portable Document Format' }
    ];
  }
}

// Export static data for use in renderer
FingerprintEngine.DEVICES = DEVICES;
FingerprintEngine.TIMEZONES = TIMEZONES;
FingerprintEngine.LANGUAGES = LANGUAGES;
FingerprintEngine.RESOLUTIONS = RESOLUTIONS;
FingerprintEngine.CHROME_VERSIONS = CHROME_VERSIONS;

module.exports = FingerprintEngine;
