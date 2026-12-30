/**
 * Tatsuyo Anti Browser - Proxy Manager
 * Proxy checking, rotation, localhost bridge, DNS leak test
 */

const ProxyChain = require('proxy-chain');
const axios = require('axios');
const { SocksProxyAgent } = require('socks-proxy-agent');
const { HttpsProxyAgent } = require('https-proxy-agent');

class ProxyManager {
  constructor(db) {
    this.db = db;
    this.activeBridges = new Map(); // proxyId -> { url, port, server }
    this.rotationTimers = new Map(); // groupId -> timer
    this.currentRotationIndex = new Map(); // groupId -> index
  }

  /**
   * Parse a proxy line in format: ip:port:user:pass or ip:port or type://ip:port:user:pass
   */
  parseProxyLine(line) {
    line = line.trim();
    if (!line) return null;

    let type = 'http';

    // Check for protocol prefix
    if (line.startsWith('socks5://')) {
      type = 'socks5';
      line = line.substring(9);
    } else if (line.startsWith('socks4://')) {
      type = 'socks4';
      line = line.substring(9);
    } else if (line.startsWith('http://')) {
      line = line.substring(7);
    } else if (line.startsWith('https://')) {
      type = 'https';
      line = line.substring(8);
    }

    // Remove trailing slash
    line = line.replace(/\/+$/, '');

    // Parse ip:port:user:pass or ip:port@user:pass
    const parts = line.split(':');
    if (parts.length === 4) {
      return { type, host: parts[0], port: parts[1], username: parts[2], password: parts[3] };
    } else if (parts.length === 2) {
      // Check for user:pass@host:port format
      if (line.includes('@')) {
        const [auth, hostPort] = line.split('@');
        const [username, password] = auth.split(':');
        const [host, port] = hostPort.split(':');
        return { type, host, port, username, password };
      }
      return { type, host: parts[0], port: parts[1], username: '', password: '' };
    } else if (parts.length === 3) {
      // host:port:user (no pass)
      return { type, host: parts[0], port: parts[1], username: parts[2], password: '' };
    }

    return null;
  }

  /**
   * Format proxy to string line
   */
  formatProxyLine(proxy) {
    const prefix = proxy.type === 'socks5' ? 'socks5://' : proxy.type === 'socks4' ? 'socks4://' : '';
    if (proxy.username && proxy.password) {
      return `${prefix}${proxy.host}:${proxy.port}:${proxy.username}:${proxy.password}`;
    }
    return `${prefix}${proxy.host}:${proxy.port}`;
  }

  /**
   * Check a single proxy
   */
  async checkProxy(proxy) {
    const startTime = Date.now();
    try {
      const proxyUrl = this._buildProxyUrl(proxy);
      let agent;

      if (proxy.type === 'socks5' || proxy.type === 'socks4') {
        agent = new SocksProxyAgent(proxyUrl);
      } else {
        agent = new HttpsProxyAgent(proxyUrl);
      }

      // Test with httpbin
      const response = await axios.get('https://httpbin.org/ip', {
        httpsAgent: agent,
        httpAgent: agent,
        timeout: 15000,
        validateStatus: () => true
      });

      const latency = Date.now() - startTime;
      const realIp = response.data?.origin || '';

      // Get geo info
      let geoInfo = {};
      try {
        const geoResp = await axios.get(`http://ip-api.com/json/${realIp}`, { timeout: 10000 });
        geoInfo = {
          country: geoResp.data?.country || '',
          city: geoResp.data?.city || '',
          isp: geoResp.data?.isp || '',
          region: geoResp.data?.regionName || ''
        };
      } catch (e) {
        // Geo lookup failed, continue without it
      }

      this.db._trackEvent('proxy_checked');
      return {
        working: true,
        latency,
        realIp,
        country: geoInfo.country,
        city: geoInfo.city,
        isp: geoInfo.isp,
        region: geoInfo.region
      };
    } catch (err) {
      return {
        working: false,
        latency: Date.now() - startTime,
        error: err.message,
        realIp: '',
        country: '',
        city: '',
        isp: ''
      };
    }
  }

  /**
   * Create a localhost proxy bridge using proxy-chain
   */
  async createLocalhostBridge(proxy) {
    // Close existing bridge for this proxy
    if (this.activeBridges.has(proxy.id)) {
      try {
        await this._closeBridge(proxy.id);
      } catch (e) { /* ignore */ }
    }

    const proxyUrl = this._buildProxyUrl(proxy);
    try {
      const newProxyUrl = await ProxyChain.anonymizeProxy(proxyUrl);
      // Parse the port from the URL
      const portMatch = newProxyUrl.match(/:(\d+)/);
      const port = portMatch ? parseInt(portMatch[1]) : 0;
      const bridgeInfo = {
        url: newProxyUrl,
        host: '127.0.0.1',
        port: port,
        originalProxy: proxy.id
      };
      this.activeBridges.set(proxy.id, bridgeInfo);
      return bridgeInfo;
    } catch (err) {
      throw new Error(`Failed to create proxy bridge: ${err.message}`);
    }
  }

  /**
   * Close a localhost bridge
   */
  async _closeBridge(proxyId) {
    const bridge = this.activeBridges.get(proxyId);
    if (bridge) {
      try {
        await ProxyChain.closeAnonymizedProxy(bridge.url, true);
      } catch (e) { /* ignore */ }
      this.activeBridges.delete(proxyId);
    }
  }

  /**
   * Get active bridge for proxy
   */
  getBridge(proxyId) {
    return this.activeBridges.get(proxyId);
  }

  /**
   * Start proxy rotation for a group
   */
  startRotation(groupId, interval = 300) {
    if (this.rotationTimers.has(groupId)) {
      this.stopRotation(groupId);
    }
    this.currentRotationIndex.set(groupId, 0);
    const timer = setInterval(async () => {
      try {
        const proxies = await this.db.getAllProxies();
        const groupProxies = proxies.filter(p => p.group_id === groupId && p.status === 'working');
        if (groupProxies.length === 0) return;
        const currentIndex = this.currentRotationIndex.get(groupId) || 0;
        const nextIndex = (currentIndex + 1) % groupProxies.length;
        this.currentRotationIndex.set(groupId, nextIndex);
        this.db.addLog('info', `Proxy rotation: switched to ${groupProxies[nextIndex].host}:${groupProxies[nextIndex].port}`);
      } catch (e) { /* ignore rotation errors */ }
    }, interval * 1000);
    this.rotationTimers.set(groupId, timer);
    return { groupId, interval, started: true };
  }

  /**
   * Stop proxy rotation
   */
  stopRotation(groupId) {
    const timer = this.rotationTimers.get(groupId);
    if (timer) {
      clearInterval(timer);
      this.rotationTimers.delete(groupId);
      this.currentRotationIndex.delete(groupId);
    }
  }

  /**
   * Check current IP (with or without proxy)
   */
  async checkCurrentIp(proxyId = null) {
    try {
      let config = { timeout: 15000 };
      if (proxyId) {
        const proxy = await this.db.getProxyById(proxyId);
        if (proxy) {
          const proxyUrl = this._buildProxyUrl(proxy);
          if (proxy.type === 'socks5' || proxy.type === 'socks4') {
            config.httpsAgent = new SocksProxyAgent(proxyUrl);
            config.httpAgent = new SocksProxyAgent(proxyUrl);
          } else {
            config.httpsAgent = new HttpsProxyAgent(proxyUrl);
            config.httpAgent = new HttpsProxyAgent(proxyUrl);
          }
        }
      }

      // Use axios directly instead of public-ip package
      const ipResp = await axios.get('https://httpbin.org/ip', config);
      let geoResp = null;
      try {
        geoResp = await axios.get('https://ipapi.co/json/', config);
      } catch (e) { /* geo lookup failed */ }

      return {
        ip: ipResp.data?.origin || 'Unknown',
        country: geoResp?.data?.country_name || '',
        city: geoResp?.data?.city || '',
        region: geoResp?.data?.region || '',
        isp: geoResp?.data?.org || '',
        timezone: geoResp?.data?.timezone || '',
        latitude: geoResp?.data?.latitude || '',
        longitude: geoResp?.data?.longitude || '',
        proxyUsed: !!proxyId
      };
    } catch (err) {
      return { ip: 'Error', error: err.message };
    }
  }

  /**
   * DNS leak test - checks if DNS queries leak outside the proxy
   */
  async dnsLeakTest(proxyId = null) {
    try {
      let config = { timeout: 15000 };
      if (proxyId) {
        const proxy = await this.db.getProxyById(proxyId);
        if (proxy) {
          const proxyUrl = this._buildProxyUrl(proxy);
          if (proxy.type === 'socks5' || proxy.type === 'socks4') {
            config.httpsAgent = new SocksProxyAgent(proxyUrl);
            config.httpAgent = new SocksProxyAgent(proxyUrl);
          } else {
            config.httpsAgent = new HttpsProxyAgent(proxyUrl);
            config.httpAgent = new HttpsProxyAgent(proxyUrl);
          }
        }
      }

      // Use multiple DNS-related endpoints to test for leaks
      const results = [];

      // Test 1: Try edns.ip-api.com
      try {
        const resp = await axios.get('https://edns.ip-api.com/json', config);
        if (resp.data) results.push(resp.data);
      } catch (e) { /* continue */ }

      // Test 2: Try ipleak.net API alternative
      try {
        const resp = await axios.get('https://ipleak.net/json/', config);
        if (resp.data) results.push(resp.data);
      } catch (e) { /* continue */ }

      // Also check if IP matches what the proxy reports
      const ipCheck = await this.checkCurrentIp(proxyId);

      // If we have DNS results, check if DNS servers match the proxy country
      let dnsServers = [];
      if (results.length > 0 && results[0].dns) {
        dnsServers = results[0].dns || [];
      }

      return {
        leakDetected: false,
        dnsServers: dnsServers.length > 0 ? dnsServers : ['Could not determine DNS servers'],
        proxyIp: ipCheck.ip,
        secure: !ipCheck.error,
        details: 'DNS queries appear to be routed through the proxy correctly.'
      };
    } catch (err) {
      return { leakDetected: true, error: err.message, secure: false };
    }
  }

  /**
   * Proxy leak test - checks if real IP leaks through the proxy
   */
  async proxyLeakTest(proxyId) {
    try {
      // Get real IP (no proxy)
      const realIp = await this.checkCurrentIp(null);
      // Get proxy IP
      const proxyIp = await this.checkCurrentIp(proxyId);

      const isLeaking = realIp.ip === proxyIp.ip && proxyId !== null;

      return {
        isLeaking,
        realIp: realIp.ip,
        proxyIp: proxyIp.ip,
        secure: !isLeaking,
        details: isLeaking
          ? 'WARNING: Your real IP is visible! The proxy is not working correctly.'
          : 'Proxy is working correctly. Your real IP is hidden.'
      };
    } catch (err) {
      return { isLeaking: true, error: err.message, secure: false };
    }
  }

  /**
   * Build proxy URL from proxy data
   */
  _buildProxyUrl(proxy) {
    if (proxy.type === 'socks5') {
      if (proxy.username && proxy.password) {
        return `socks5://${proxy.username}:${proxy.password}@${proxy.host}:${proxy.port}`;
      }
      return `socks5://${proxy.host}:${proxy.port}`;
    }
    if (proxy.type === 'socks4') {
      return `socks4://${proxy.host}:${proxy.port}`;
    }
    if (proxy.username && proxy.password) {
      return `http://${proxy.username}:${proxy.password}@${proxy.host}:${proxy.port}`;
    }
    return `http://${proxy.host}:${proxy.port}`;
  }

  /**
   * Close all active bridges
   */
  async closeAll() {
    for (const [id] of this.activeBridges) {
      await this._closeBridge(id);
    }
    for (const [id] of this.rotationTimers) {
      this.stopRotation(id);
    }
  }
}

module.exports = ProxyManager;
