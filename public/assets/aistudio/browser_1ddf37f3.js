/**
 * Tatsuyo Anti Browser - Browser Launcher
 * Selenium/ChromeDriver integration with anti-detection features
 */

const { Builder } = require('selenium-webdriver');
const chrome = require('selenium-webdriver/chrome');
const path = require('path');
const fs = require('fs');
const os = require('os');
const { v4: uuidv4 } = require('uuid');

class BrowserLauncher {
  constructor(db, proxyMgr, fingerprintEngine) {
    this.db = db;
    this.proxyMgr = proxyMgr;
    this.fingerprintEngine = fingerprintEngine;
    this.activeSessions = new Map(); // sessionId -> { driver, profile, startTime }
  }

  /**
   * Launch a browser with the given profile
   */
  async launch(profile) {
    const sessionId = uuidv4();
    const profileDir = path.join(os.homedir(), '.tatsuyo-anti', 'profiles', profile.id);

    // Ensure profile directory exists
    if (!fs.existsSync(profileDir)) {
      fs.mkdirSync(profileDir, { recursive: true });
    }

    // Parse fingerprint
    let fingerprint;
    try {
      fingerprint = typeof profile.fingerprint === 'string' ? JSON.parse(profile.fingerprint) : profile.fingerprint;
    } catch (e) {
      fingerprint = {};
    }

    // Setup ChromeDriver path
    const chromedriverPath = this._getChromeDriverPath();

    // Setup Chrome service
    const service = new chrome.ServiceBuilder(chromedriverPath)
      .loggingTo(path.join(profileDir, 'chromedriver.log'))
      .enableVerboseLogging()
      .build();

    // Setup Chrome options
    const options = new chrome.Options();
    options.setChromeBinaryPath(this._getChromePath());

    // User data directory for session isolation
    options.addArguments(`--user-data-dir=${profileDir}`);

    // Disable automation flags (critical for anti-detection)
    options.excludeSwitches(['enable-automation', 'enable-logging', 'enable-blink-features=AutomationControlled']);
    options.addArguments('--disable-blink-features=AutomationControlled');

    // Basic anti-detection flags
    options.addArguments('--disable-infobars');
    options.addArguments('--no-first-run');
    options.addArguments('--no-default-browser-check');
    options.addArguments('--disable-background-timer-throttling');
    options.addArguments('--disable-backgrounding-occluded-windows');
    options.addArguments('--disable-renderer-backgrounding');
    options.addArguments('--disable-component-update');
    options.addArguments('--disable-default-apps');
    options.addArguments('--disable-extensions-file-access-check');
    options.addArguments('--disable-hang-monitor');
    options.addArguments('--disable-prompt-on-repost');
    options.addArguments('--disable-sync');
    options.addArguments('--metrics-recording-only');
    options.addArguments('--no-service-autorun');

    // Proxy setup
    if (profile.proxy_type && profile.proxy_type !== 'none' && profile.proxy_host) {
      try {
        const bridge = await this.proxyMgr.createLocalhostBridge({
          id: profile.id,
          type: profile.proxy_type,
          host: profile.proxy_host,
          port: profile.proxy_port,
          username: profile.proxy_username,
          password: profile.proxy_password
        });
        options.addArguments(`--proxy-server=http://127.0.0.1:${bridge.port}`);
      } catch (err) {
        // Direct proxy as fallback
        const proxyUrl = `${profile.proxy_host}:${profile.proxy_port}`;
        options.addArguments(`--proxy-server=${profile.proxy_type}://${proxyUrl}`);
      }
    }

    // User-Agent
    if (profile.user_agent || fingerprint.userAgent) {
      options.addArguments(`--user-agent=${profile.user_agent || fingerprint.userAgent}`);
    }

    // Resolution / Window size
    const resolution = profile.resolution || fingerprint.screenResolution || '1920x1080';
    const [width, height] = resolution.split('x').map(Number);
    options.addArguments(`--window-size=${width},${height}`);

    // Mobile emulation
    if (profile.mobile_emulation || profile.device_type === 'mobile') {
      const deviceName = fingerprint.deviceName || 'Pixel 8';
      const mobileOpts = {
        deviceName: deviceName,
        userAgent: profile.user_agent || fingerprint.userAgent || ''
      };
      options.setMobileEmulation(mobileOpts);
    }

    // Timezone
    if (profile.timezone || fingerprint.timezone) {
      options.addArguments(`--timezone=${profile.timezone || fingerprint.timezone}`);
    }

    // Language
    if (profile.language || fingerprint.language) {
      options.addArguments(`--lang=${profile.language || fingerprint.language}`);
      options.addArguments(`--accept-lang=${profile.language || fingerprint.language}`);
    }

    // WebRTC control
    if (profile.webrtc_policy === 'disable') {
      options.addArguments('--enforce-webrtc-ip-permission-check');
      options.addArguments('--webrtc-ip-handling-policy=disable_non_proxied_udp');
    } else if (profile.webrtc_policy === 'proxy_only') {
      options.addArguments('--webrtc-ip-handling-policy=proxy_only');
    } else if (profile.webrtc_policy === 'default_public_interface_only') {
      options.addArguments('--webrtc-ip-handling-policy=default_public_interface_only');
    }

    // Canvas noise
    if (profile.canvas_noise) {
      // Canvas noise is injected via CDP
    }

    // WebGL
    if (!profile.webgl_enabled) {
      options.addArguments('--disable-webgl');
      options.addArguments('--disable-webgl-image-chromium');
      options.addArguments('--disable-webgl2-compute-context');
    }

    // Touch support for desktop
    if (profile.touch_support && profile.device_type !== 'mobile') {
      options.addArguments('--touch-events=enabled');
    }

    // Geolocation
    if (profile.geolocation || fingerprint.geolocation) {
      const geo = fingerprint.geolocation || {};
      if (geo.lat && geo.lng) {
        // Geolocation override via CDP
      }
    }

    // Extensions
    let extensions = [];
    try {
      extensions = JSON.parse(profile.extensions || '[]');
    } catch (e) { /* ignore */ }
    for (const extPath of extensions) {
      if (fs.existsSync(extPath)) {
        options.addArguments(`--load-extension=${extPath}`);
      }
    }

    // Startup URL
    if (profile.startup_url && profile.startup_url !== 'about:blank') {
      // Will navigate after launch
    }

    // Build and launch
    let driver;
    try {
      driver = await new Builder()
        .forBrowser('chrome')
        .setChromeOptions(options)
        .setChromeService(service)
        .build();

      // Inject anti-detection scripts
      await this._injectAntiDetection(driver, profile, fingerprint);

      // Navigate to startup URL
      const startupUrl = profile.startup_url || 'about:blank';
      if (startupUrl !== 'about:blank') {
        await driver.get(startupUrl);
      }

      // Store session
      const sessionInfo = {
        sessionId,
        driver,
        profile,
        profileDir,
        startTime: new Date(),
        status: 'running'
      };
      this.activeSessions.set(sessionId, sessionInfo);

      // Log session
      await this.db.createSession({
        profile_id: profile.id,
        profile_name: profile.name,
        session_id: sessionId,
        proxy_used: profile.proxy_host ? `${profile.proxy_type}://${profile.proxy_host}:${profile.proxy_port}` : ''
      });

      return {
        sessionId,
        profileId: profile.id,
        profileName: profile.name,
        status: 'running',
        startTime: sessionInfo.startTime.toISOString()
      };
    } catch (err) {
      if (driver) {
        try { await driver.quit(); } catch (e) { /* ignore */ }
      }
      throw new Error(`Browser launch failed: ${err.message}`);
    }
  }

  /**
   * Inject anti-detection JavaScript into the browser
   */
  async _injectAntiDetection(driver, profile, fingerprint) {
    const scripts = [];

    // Override navigator properties
    if (fingerprint.userAgent) {
      scripts.push(`Object.defineProperty(navigator, 'userAgent', { get: () => '${fingerprint.userAgent.replace(/'/g, "\\'")}' });`);
    }
    if (fingerprint.platform) {
      scripts.push(`Object.defineProperty(navigator, 'platform', { get: () => '${fingerprint.platform}' });`);
    }
    if (fingerprint.hardwareConcurrency) {
      scripts.push(`Object.defineProperty(navigator, 'hardwareConcurrency', { get: () => ${fingerprint.hardwareConcurrency} });`);
    }
    if (fingerprint.deviceMemory) {
      scripts.push(`Object.defineProperty(navigator, 'deviceMemory', { get: () => ${fingerprint.deviceMemory} });`);
    }
    if (fingerprint.maxTouchPoints !== undefined) {
      scripts.push(`Object.defineProperty(navigator, 'maxTouchPoints', { get: () => ${fingerprint.maxTouchPoints} });`);
    }
    if (fingerprint.languages) {
      scripts.push(`Object.defineProperty(navigator, 'languages', { get: () => ${JSON.stringify(fingerprint.languages)} });`);
    }

    // Override webdriver detection
    scripts.push(`Object.defineProperty(navigator, 'webdriver', { get: () => undefined });`);
    scripts.push(`delete navigator.__proto__.webdriver;`);

    // Override screen properties for resolution consistency
    if (fingerprint.screenResolution) {
      const [sw, sh] = fingerprint.screenResolution.split('x').map(Number);
      scripts.push(`
        Object.defineProperty(screen, 'width', { get: () => ${sw} });
        Object.defineProperty(screen, 'height', { get: () => ${sh} });
        Object.defineProperty(screen, 'availWidth', { get: () => ${sw} });
        Object.defineProperty(screen, 'availHeight', { get: () => ${sh} - 40 });
        Object.defineProperty(screen, 'colorDepth', { get: () => 24 });
        Object.defineProperty(screen, 'pixelDepth', { get: () => 24 });
      `);
    }

    // Override connection info
    scripts.push(`
      if (navigator.connection) {
        Object.defineProperty(navigator.connection, 'rtt', { get: () => 50 });
        Object.defineProperty(navigator.connection, 'downlink', { get: () => 10 });
        Object.defineProperty(navigator.connection, 'effectiveType', { get: () => '4g' });
        Object.defineProperty(navigator.connection, 'saveData', { get: () => false });
      }
    `);

    // Override Chrome object
    scripts.push(`
      if (!window.chrome) {
        window.chrome = {};
      }
      if (!window.chrome.runtime) {
        window.chrome.runtime = { connect: function(){}, sendMessage: function(){} };
      }
    `);

    // Override permissions
    scripts.push(`
      const originalQuery = window.navigator.permissions.query;
      window.navigator.permissions.query = (parameters) => (
        parameters.name === 'notifications' ?
          Promise.resolve({ state: Notification.permission }) :
          originalQuery(parameters)
      );
    `);

    // Override plugins
    if (fingerprint.plugins) {
      scripts.push(`
        Object.defineProperty(navigator, 'plugins', {
          get: () => {
            const plugins = ${JSON.stringify(fingerprint.plugins)};
            const pluginArray = [];
            plugins.forEach(p => {
              const plugin = {
                name: p.name,
                filename: p.filename,
                description: p.description,
                length: 1,
                0: { type: 'application/pdf', suffixes: 'pdf', description: 'Portable Document Format' }
              };
              pluginArray.push(plugin);
            });
            pluginArray.item = (i) => pluginArray[i];
            pluginArray.namedItem = (name) => pluginArray.find(p => p.name === name);
            pluginArray.refresh = () => {};
            return pluginArray;
          }
        });
      `);
    }

    // Canvas noise injection
    if (profile.canvas_noise || fingerprint.canvasNoise?.enabled) {
      scripts.push(`
        const originalToDataURL = HTMLCanvasElement.prototype.toDataURL;
        HTMLCanvasElement.prototype.toDataURL = function(type) {
          const context = this.getContext('2d');
          if (context) {
            const imageData = context.getImageData(0, 0, this.width, this.height);
            for (let i = 0; i < imageData.data.length; i += 4) {
              imageData.data[i] = Math.max(0, Math.min(255, imageData.data[i] + (Math.random() - 0.5) * 2));
            }
            context.putImageData(imageData, 0, 0);
          }
          return originalToDataURL.apply(this, arguments);
        };
      `);
    }

    // WebGL override
    if (fingerprint.webglVendor || fingerprint.webglRenderer) {
      scripts.push(`
        const getParameterOrig = WebGLRenderingContext.prototype.getParameter;
        WebGLRenderingContext.prototype.getParameter = function(param) {
          if (param === 37445) return '${fingerprint.webglVendor || ''}';
          if (param === 37446) return '${fingerprint.webglRenderer || ''}';
          return getParameterOrig.call(this, param);
        };
        if (typeof WebGL2RenderingContext !== 'undefined') {
          const getParameterOrig2 = WebGL2RenderingContext.prototype.getParameter;
          WebGL2RenderingContext.prototype.getParameter = function(param) {
            if (param === 37445) return '${fingerprint.webglVendor || ''}';
            if (param === 37446) return '${fingerprint.webglRenderer || ''}';
            return getParameterOrig2.call(this, param);
          };
        }
      `);
    }

    // Audio context noise
    if (profile.audio_noise || fingerprint.audioNoise?.enabled) {
      scripts.push(`
        const origGetChannelData = AudioBuffer.prototype.getChannelData;
        AudioBuffer.prototype.getChannelData = function(channel) {
          const data = origGetChannelData.call(this, channel);
          for (let i = 0; i < data.length; i += 100) {
            data[i] += (Math.random() - 0.5) * 0.0001;
          }
          return data;
        };
      `);
    }

    // Font masking
    if (profile.font_masking) {
      scripts.push(`
        const origMeasureText = CanvasRenderingContext2D.prototype.measureText;
        CanvasRenderingContext2D.prototype.measureText = function(text) {
          const result = origMeasureText.call(this, text);
          result.width += (Math.random() - 0.5) * 0.01;
          return result;
        };
      `);
    }

    // Geolocation override
    if (fingerprint.geolocation && fingerprint.geolocation.lat) {
      scripts.push(`
        const origGetCurrentPosition = navigator.geolocation.getCurrentPosition;
        navigator.geolocation.getCurrentPosition = function(success, error, options) {
          success({
            coords: {
              latitude: ${fingerprint.geolocation.lat},
              longitude: ${fingerprint.geolocation.lng},
              accuracy: ${fingerprint.geolocation.accuracy || 100},
              altitude: null,
              altitudeAccuracy: null,
              heading: null,
              speed: null
            },
            timestamp: Date.now()
          });
        };
        const origWatchPosition = navigator.geolocation.watchPosition;
        navigator.geolocation.watchPosition = function(success, error, options) {
          success({
            coords: {
              latitude: ${fingerprint.geolocation.lat},
              longitude: ${fingerprint.geolocation.lng},
              accuracy: ${fingerprint.geolocation.accuracy || 100},
              altitude: null,
              altitudeAccuracy: null,
              heading: null,
              speed: null
            },
            timestamp: Date.now()
          });
          return 1;
        };
      `);
    }

    // Combine all scripts for CDP injection
    const combinedScript = scripts.join('\n');

    // Execute all scripts on current page
    try {
      for (const script of scripts) {
        try {
          await driver.executeScript(script);
        } catch (e) {
          // Some scripts may fail in certain contexts, continue
        }
      }
    } catch (err) {
      console.error('[Browser] Anti-detection executeScript error:', err.message);
    }

    // Persist scripts across navigations using CDP
    // This is critical for anti-detection - without it, scripts are lost on page navigation
    try {
      const { Session } = require('selenium-webdriver/lib/webdriver');
      // Try using the driver's CDP session
      const cdp = await driver.sendDevToolsCommand(
        'Page.addScriptToEvaluateOnNewDocument',
        { source: combinedScript }
      );
      console.log('[Browser] CDP persistent injection successful');
    } catch (e1) {
      // Fallback: try alternate CDP API
      try {
        await driver.executeCdpCommand('Page.addScriptToEvaluateOnNewDocument', {
          source: combinedScript
        });
        console.log('[Browser] CDP (executeCdpCommand) persistent injection successful');
      } catch (e2) {
        // Last resort: try sendGetDevToolsCommand
        try {
          await driver.sendGetDevToolsCommand('Page.addScriptToEvaluateOnNewDocument', {
            source: combinedScript
          });
          console.log('[Browser] CDP (sendGetDevToolsCommand) persistent injection successful');
        } catch (e3) {
          console.warn('[Browser] CDP injection failed - anti-detection only active on initial page. Navigations will lose injection.');
          console.warn('[Browser] CDP errors:', e1.message, e2.message, e3.message);
        }
      }
    }
  }

  /**
   * Stop a browser session
   */
  async stopSession(sessionId) {
    const session = this.activeSessions.get(sessionId);
    if (!session) throw new Error('Session not found');

    try {
      await session.driver.quit();
    } catch (e) { /* driver may already be closed */ }

    await this.db.endSession(sessionId);
    this.activeSessions.delete(sessionId);
  }

  /**
   * Kill all active sessions
   */
  async killAllSessions() {
    const sessions = [...this.activeSessions.keys()];
    for (const sessionId of sessions) {
      try {
        await this.stopSession(sessionId);
      } catch (e) { /* ignore */ }
    }
  }

  /**
   * Restart a session
   */
  async restartSession(sessionId) {
    const session = this.activeSessions.get(sessionId);
    if (!session) throw new Error('Session not found');
    await this.stopSession(sessionId);
    return await this.launch(session.profile);
  }

  /**
   * Take a screenshot
   */
  async takeScreenshot(sessionId) {
    const session = this.activeSessions.get(sessionId);
    if (!session) throw new Error('Session not found');

    const screenshotDir = path.join(os.homedir(), '.tatsuyo-anti', 'screenshots');
    if (!fs.existsSync(screenshotDir)) fs.mkdirSync(screenshotDir, { recursive: true });

    const screenshotPath = path.join(screenshotDir, `${sessionId}-${Date.now()}.png`);
    const image = await session.driver.takeScreenshot();
    fs.writeFileSync(screenshotPath, Buffer.from(image, 'base64'));

    return screenshotPath;
  }

  /**
   * Browser health check
   */
  async healthCheck(sessionId) {
    const session = this.activeSessions.get(sessionId);
    if (!session) return { status: 'not_found' };

    try {
      const title = await session.driver.getTitle();
      const url = await session.driver.getCurrentUrl();
      const windows = await session.driver.getAllWindowHandles();
      return {
        status: 'running',
        currentTitle: title,
        currentUrl: url,
        windowCount: windows.length,
        uptime: Date.now() - session.startTime.getTime()
      };
    } catch (err) {
      return { status: 'error', error: err.message };
    }
  }

  /**
   * Get active sessions
   */
  getActiveSessions() {
    const sessions = [];
    for (const [id, session] of this.activeSessions) {
      sessions.push({
        sessionId: id,
        profileId: session.profile.id,
        profileName: session.profile.name,
        startTime: session.startTime.toISOString(),
        status: session.status
      });
    }
    return sessions;
  }

  getActiveSessionCount() {
    return this.activeSessions.size;
  }

  /**
   * Get ChromeDriver path
   */
  _getChromeDriverPath() {
    // Check custom path from settings
    const possiblePaths = [
      path.join(process.resourcesPath || '', 'chromedriver.exe'),
      path.join(__dirname, 'chromedriver.exe'),
      path.join(__dirname, 'node_modules', 'chromedriver', 'bin', 'chromedriver'),
      path.join(__dirname, 'node_modules', 'chromedriver', 'lib', 'chromedriver', 'chromedriver.exe'),
      'chromedriver' // Fallback to PATH
    ];

    for (const p of possiblePaths) {
      if (fs.existsSync(p)) return p;
    }
    return 'chromedriver'; // Fallback
  }

  /**
   * Get Chrome binary path
   */
  _getChromePath() {
    const platform = os.platform();
    const possiblePaths = {
      win32: [
        'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
        'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
        process.env.LOCALAPPDATA + '\\Google\\Chrome\\Application\\chrome.exe'
      ],
      darwin: [
        '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
        '/Applications/Chromium.app/Contents/MacOS/Chromium'
      ],
      linux: [
        '/usr/bin/google-chrome',
        '/usr/bin/chromium-browser',
        '/usr/bin/chromium',
        '/snap/bin/chromium'
      ]
    };

    const paths = possiblePaths[platform] || possiblePaths.linux;
    for (const p of paths) {
      if (p && fs.existsSync(p)) return p;
    }
    return undefined; // Let Selenium find it
  }
}

module.exports = BrowserLauncher;
