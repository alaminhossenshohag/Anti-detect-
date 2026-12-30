/**
 * Postinstall script - sets up project structure
 * Safe to run - won't crash if something fails
 */

const fs = require('fs');
const path = require('path');

console.log('==========================================');
console.log('  Tatsuyo Anti Browser - Post Install');
console.log('==========================================');

// Ensure data directories exist
const dataDirs = ['data', 'profiles', 'assets'];
dataDirs.forEach(dir => {
  const dirPath = path.join(__dirname, '..', dir);
  if (!fs.existsSync(dirPath)) {
    try {
      fs.mkdirSync(dirPath, { recursive: true });
      console.log(`[Setup] Created directory: ${dir}`);
    } catch (e) {
      console.warn(`[Setup] Could not create ${dir}: ${e.message}`);
    }
  }
});

// Note about ChromeDriver
console.log('[Setup] ChromeDriver is included via npm "chromedriver" package');
console.log('[Setup] You can also manually place chromedriver.exe in the project root');

// Rebuild native modules - non-blocking
try {
  console.log('[Setup] Rebuilding native modules for Electron...');
  const { execSync } = require('child_process');
  execSync('npx electron-rebuild', { stdio: 'inherit', timeout: 120000 });
  console.log('[Setup] Native modules rebuilt successfully');
} catch (e) {
  console.warn('');
  console.warn('[Setup] ============================================');
  console.warn('[Setup] electron-rebuild failed. This is OK if:');
  console.warn('[Setup]   - You have not installed electron yet');
  console.warn('[Setup]   - You can run manually: npx electron-rebuild');
  console.warn('[Setup] ============================================');
  console.warn('');
}

console.log('');
console.log('==========================================');
console.log('  Setup Complete!');
console.log('  Run: npm start');
console.log('==========================================');
