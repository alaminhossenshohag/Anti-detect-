# Tatsuyo Anti Browser

Professional Anti-Detection Browser Profile Manager

## Features

- Multi-profile browser launcher with session isolation
- Proxy manager (HTTP/HTTPS/SOCKS5/SOCKS4) with checker & rotation
- Fingerprint generation engine with device-specific profiles
- ChromeDriver/Selenium integration with anti-detection
- Canvas/Audio/WebGL/Font noise injection
- WebRTC policy control
- DNS leak testing
- Proxy leak testing
- IP checker with geo-location
- Fingerprint consistency validator
- Localhost proxy bridge via proxy-chain
- Mobile device emulation (Android/iOS)
- Custom screen resolution per device type
- Browser bookmarks system
- Notes system with color coding
- Launch scheduler (once/daily/weekly/interval)
- Usage analytics dashboard
- System logs viewer
- Profile import/export (JSON)
- Proxy import/export (TXT)
- Bulk profile creator
- Bulk proxy importer
- Browser health checker
- Browser screenshot capture
- Browser restart functionality
- Profile password lock
- Auto backup & restore
- Session history tracking
- Cookie import/export
- Extension loader
- Theme settings
- System tray integration
- Auto update checker
- Modern dark UI with sidebar navigation

## Prerequisites

- **Node.js** 18+ LTS (tested with v22.22.3-x64)
- **Google Chrome** installed on your system
- **Windows** (for .exe build)

## Installation

```bash
# 1. Navigate to the inner project directory (the one containing package.json)
cd tatsuyo-anti-browser

# 2. Install all dependencies
npm install

# 3. If better-sqlite3 fails to build, run:
npx electron-rebuild

# 4. Start the application
npm start
```

> **Important**: If the ZIP extracts into a nested folder (e.g., `tatsuyo-anti-browser/tatsuyo-anti-browser/`), make sure to `cd` into the inner folder that contains `package.json` before running `npm install`.

## Run Commands

```bash
# Development mode
npm start

# Development with debug
npm run dev

# Build Windows EXE installer
npm run build

# Build portable EXE
npm run build:portable

# Build NSIS installer
npm run build:nsis
```

## ChromeDriver Setup

ChromeDriver is included as an npm dependency and auto-detected. If you need a specific version:

1. Download ChromeDriver from https://chromedriver.chromium.org/downloads
2. Match the version with your Chrome browser
3. Place `chromedriver.exe` in the project root folder

## Usage

### Creating a Profile
1. Click "Create Profile" in the sidebar
2. Enter profile name and select device type
3. Click "Auto Generate" to create a fingerprint
4. Configure proxy settings (optional)
5. Set anti-detection controls (Canvas noise, WebGL, etc.)
6. Click "Save Profile"

### Launching a Browser
1. Go to "Profiles" page
2. Click "Launch" on any profile card
3. The browser opens with all anti-detection features active

### Managing Proxies
1. Go to "Proxy Manager" page
2. Add proxies via the form or import from TXT
3. Click "Check All" to verify proxies
4. Click "Bridge" to create a localhost proxy bridge

### Checking for Leaks
1. Go to "IP Checker" to see your current IP
2. Go to "DNS Leak Test" to verify DNS routing
3. Go to "FP Tester" to validate your fingerprint

## Project Structure

```
tatsuyo-anti-browser/
├── main.js              # Electron main process
├── preload.js           # IPC bridge
├── browser.js           # Selenium/ChromeDriver launcher
├── proxy.js             # Proxy management & checking
├── fingerprint.js       # Fingerprint generation engine
├── database.js          # SQLite database (auto-creates)
├── renderer.js          # UI logic & IPC handlers
├── package.json         # Dependencies & build config
├── scripts/
│   └── postinstall.js   # Setup script
├── pages/
│   └── index.html       # Main UI (SPA)
├── styles/
│   └── main.css         # Dark theme styles
├── assets/              # Icons & images
├── profiles/            # Browser profile data
└── data/                # Database storage
```

## Proxy Format

Supported format: `ip:port:user:pass`

Examples:
```
43.153.70.82:4950:user:pass
103.152.35.78:8080
socks5://192.168.1.1:1080:user:pass
```

## Build Windows EXE

```bash
# Install dependencies
npm install

# Build EXE (installer)
npm run build

# Build portable EXE
npm run build:portable
```

The built files will be in the `dist/` folder.

## Tech Stack

- **Electron** - Desktop application framework
- **Node.js** - Backend runtime
- **Selenium WebDriver** - Browser automation
- **ChromeDriver** - Chrome browser control
- **better-sqlite3** - SQLite database
- **proxy-chain** - Proxy bridge creation
- **axios** - HTTP requests
- **socks-proxy-agent** - SOCKS proxy support
- **https-proxy-agent** - HTTPS proxy support

## Troubleshooting

### ChromeDriver version mismatch
```
Download the correct ChromeDriver version matching your Chrome browser
Place it in the project root as chromedriver.exe
```

### Native module errors
```
npm install --save-dev electron-rebuild
npx electron-rebuild
```

### Port already in use
```
Close any existing browser sessions and restart the app
```

## License

MIT License - Tatsuyo Anti
