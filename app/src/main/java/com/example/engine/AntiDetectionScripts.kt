package com.example.engine

import com.example.data.ProfileEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * Generates the anti-detection JavaScript injected into isolated WebView sessions.
 * Ported directly from browser.js _injectAntiDetection().
 */
object AntiDetectionScripts {

    private fun jsString(value: String): String = JSONObject.quote(value)

    fun buildInjectionScript(profile: ProfileEntity): String {
        val fp = FingerprintData.fromJson(profile.fingerprint)
        val sb = StringBuilder()
        sb.append("(function(){ try {\n")

        val ua = profile.userAgent.ifBlank { fp?.userAgent.orEmpty() }
        if (ua.isNotBlank()) {
            sb.append("Object.defineProperty(navigator, 'userAgent', { get: () => ${jsString(ua)} });\n")
        }
        fp?.platform?.takeIf { it.isNotBlank() }?.let {
            sb.append("Object.defineProperty(navigator, 'platform', { get: () => ${jsString(it)} });\n")
        }
        val cores = if (profile.cpuCores > 0) profile.cpuCores else (fp?.hardwareConcurrency ?: 4)
        sb.append("Object.defineProperty(navigator, 'hardwareConcurrency', { get: () => $cores });\n")
        val ram = if (profile.ramSize > 0) profile.ramSize else (fp?.deviceMemory ?: 8)
        sb.append("Object.defineProperty(navigator, 'deviceMemory', { get: () => $ram });\n")
        val maxTouch = if (profile.touchSupport || fp?.touchSupport == true) 5 else 0
        sb.append("Object.defineProperty(navigator, 'maxTouchPoints', { get: () => $maxTouch });\n")

        val langs = fp?.languages?.ifEmpty { null } ?: listOf(profile.language, profile.language.substringBefore("-"))
        sb.append("Object.defineProperty(navigator, 'languages', { get: () => ${JSONArray(langs)} });\n")

        // Remove webdriver indicator
        sb.append("Object.defineProperty(navigator, 'webdriver', { get: () => undefined });\n")

        // Screen consistency
        val dims = profile.resolution.ifBlank { fp?.screenResolution ?: "1920x1080" }.split("x")
        val sw = dims.getOrNull(0)?.toIntOrNull() ?: 1920
        val sh = dims.getOrNull(1)?.toIntOrNull() ?: 1080
        sb.append(
            """
            Object.defineProperty(screen, 'width', { get: () => $sw });
            Object.defineProperty(screen, 'height', { get: () => $sh });
            Object.defineProperty(screen, 'availWidth', { get: () => $sw });
            Object.defineProperty(screen, 'availHeight', { get: () => ${sh - 40} });
            Object.defineProperty(screen, 'colorDepth', { get: () => 24 });
            Object.defineProperty(screen, 'pixelDepth', { get: () => 24 });
            """.trimIndent()
        )
        sb.append("\n")

        // Chrome runtime mock
        sb.append(
            """
            if (!window.chrome) { window.chrome = {}; }
            if (!window.chrome.runtime) { window.chrome.runtime = { connect: function(){}, sendMessage: function(){} }; }
            """.trimIndent()
        )
        sb.append("\n")

        // Connection info
        sb.append(
            """
            if (navigator.connection) {
              Object.defineProperty(navigator.connection, 'rtt', { get: () => 50 });
              Object.defineProperty(navigator.connection, 'downlink', { get: () => 10 });
              Object.defineProperty(navigator.connection, 'effectiveType', { get: () => '4g' });
              Object.defineProperty(navigator.connection, 'saveData', { get: () => false });
            }
            """.trimIndent()
        )
        sb.append("\n")

        // Canvas noise
        if (profile.canvasNoise) {
            sb.append(
                """
                const __origToDataURL = HTMLCanvasElement.prototype.toDataURL;
                HTMLCanvasElement.prototype.toDataURL = function(type) {
                  try {
                    const ctx = this.getContext('2d');
                    if (ctx && this.width > 0 && this.height > 0) {
                      const img = ctx.getImageData(0, 0, Math.min(this.width, 64), Math.min(this.height, 64));
                      for (let i = 0; i < img.data.length; i += 16) {
                        img.data[i] = Math.max(0, Math.min(255, img.data[i] + ((Math.random() - 0.5) * 2)));
                      }
                      ctx.putImageData(img, 0, 0);
                    }
                  } catch(e) {}
                  return __origToDataURL.apply(this, arguments);
                };
                """.trimIndent()
            )
            sb.append("\n")
        }

        // WebGL vendor/renderer override
        if (profile.webglEnabled && (fp?.webglVendor?.isNotBlank() == true || fp?.webglRenderer?.isNotBlank() == true)) {
            val v = jsString(fp.webglVendor)
            val r = jsString(fp.webglRenderer)
            sb.append(
                """
                const __origGetParam = WebGLRenderingContext.prototype.getParameter;
                WebGLRenderingContext.prototype.getParameter = function(param) {
                  if (param === 37445) return $v;
                  if (param === 37446) return $r;
                  return __origGetParam.call(this, param);
                };
                if (typeof WebGL2RenderingContext !== 'undefined') {
                  const __origGetParam2 = WebGL2RenderingContext.prototype.getParameter;
                  WebGL2RenderingContext.prototype.getParameter = function(param) {
                    if (param === 37445) return $v;
                    if (param === 37446) return $r;
                    return __origGetParam2.call(this, param);
                  };
                }
                """.trimIndent()
            )
            sb.append("\n")
        }

        // AudioBuffer noise
        if (profile.audioNoise) {
            sb.append(
                """
                if (typeof AudioBuffer !== 'undefined') {
                  const __origGetChannel = AudioBuffer.prototype.getChannelData;
                  AudioBuffer.prototype.getChannelData = function(ch) {
                    const data = __origGetChannel.call(this, ch);
                    for (let i = 0; i < data.length; i += 100) {
                      data[i] += (Math.random() - 0.5) * 0.0001;
                    }
                    return data;
                  };
                }
                """.trimIndent()
            )
            sb.append("\n")
        }

        // Font masking
        if (profile.fontMasking) {
            sb.append(
                """
                const __origMeasure = CanvasRenderingContext2D.prototype.measureText;
                CanvasRenderingContext2D.prototype.measureText = function(text) {
                  const res = __origMeasure.call(this, text);
                  return { width: res.width + (Math.random() - 0.5) * 0.01 };
                };
                """.trimIndent()
            )
            sb.append("\n")
        }

        // Geolocation override
        val geoPair = profile.geolocation.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        val lat = geoPair.getOrNull(0) ?: fp?.geolocation?.lat
        val lng = geoPair.getOrNull(1) ?: fp?.geolocation?.lng
        if (lat != null && lng != null) {
            sb.append(
                """
                if (navigator.geolocation) {
                  const __coords = { latitude: $lat, longitude: $lng, accuracy: 100, altitude: null, altitudeAccuracy: null, heading: null, speed: null };
                  navigator.geolocation.getCurrentPosition = function(ok) { ok({ coords: __coords, timestamp: Date.now() }); };
                  navigator.geolocation.watchPosition = function(ok) { ok({ coords: __coords, timestamp: Date.now() }); return 1; };
                }
                """.trimIndent()
            )
            sb.append("\n")
        }

        sb.append("} catch(err) {} })();")
        return sb.toString()
    }
}
