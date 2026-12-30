package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.random.Random

data class DeviceSpec(
    val name: String,
    val os: String,
    val platform: String,
    val resolution: String,
    val cpuCores: List<Int>,
    val ram: List<Int>,
    val touch: Boolean,
    val device: String = ""
)

data class WebglSpec(val vendor: String, val renderer: String)
data class LanguageSpec(val code: String, val name: String)
data class ResolutionSpec(val label: String, val value: String)
data class GeoSpec(val lat: Double, val lng: Double, val accuracy: Int = 100)

data class FingerprintData(
    val id: String = UUID.randomUUID().toString(),
    val userAgent: String,
    val platform: String,
    val os: String,
    val osType: String,
    val deviceType: String,
    val deviceName: String,
    val screenResolution: String,
    val hardwareConcurrency: Int,
    val deviceMemory: Int,
    val webglVendor: String,
    val webglRenderer: String,
    val canvasNoiseSeed: String,
    val canvasNoiseEnabled: Boolean = true,
    val audioNoiseLevel: Double,
    val audioNoiseEnabled: Boolean = true,
    val fonts: List<String>,
    val timezone: String,
    val language: String,
    val languages: List<String>,
    val touchSupport: Boolean,
    val maxTouchPoints: Int,
    val geolocation: GeoSpec,
    val plugins: List<Map<String, String>>,
    val webrtcPolicy: String = "default",
    val generatedAt: String
) {
    fun toJson(): String {
        return JSONObject().apply {
            put("id", id)
            put("userAgent", userAgent)
            put("platform", platform)
            put("os", os)
            put("osType", osType)
            put("deviceType", deviceType)
            put("deviceName", deviceName)
            put("screenResolution", screenResolution)
            put("availableScreenResolution", screenResolution)
            put("colorDepth", 24)
            put("hardwareConcurrency", hardwareConcurrency)
            put("deviceMemory", deviceMemory)
            put("webglVendor", webglVendor)
            put("webglRenderer", webglRenderer)
            put("canvasNoise", JSONObject().apply {
                put("seed", canvasNoiseSeed)
                put("enabled", canvasNoiseEnabled)
            })
            put("audioNoise", JSONObject().apply {
                put("noise", audioNoiseLevel)
                put("enabled", audioNoiseEnabled)
            })
            put("fonts", JSONArray(fonts))
            put("timezone", timezone)
            put("language", language)
            put("languages", JSONArray(languages))
            put("touchSupport", touchSupport)
            put("maxTouchPoints", maxTouchPoints)
            put("geolocation", JSONObject().apply {
                put("lat", geolocation.lat)
                put("lng", geolocation.lng)
                put("accuracy", geolocation.accuracy)
            })
            put("plugins", JSONArray().apply {
                plugins.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p["name"])
                        put("filename", p["filename"])
                        put("description", p["description"])
                    })
                }
            })
            put("webRTCIPHandlingPolicy", webrtcPolicy)
            put("generatedAt", generatedAt)
        }.toString()
    }

    companion object {
        fun fromJson(jsonStr: String): FingerprintData? {
            if (jsonStr.isBlank() || jsonStr.trim() == "{}") return null
            return try {
                val o = JSONObject(jsonStr)
                val fontsArr = o.optJSONArray("fonts")
                val fonts = buildList {
                    if (fontsArr != null) {
                        for (i in 0 until fontsArr.length()) add(fontsArr.optString(i))
                    }
                }
                val langArr = o.optJSONArray("languages")
                val language = o.optString("language", "en-US")
                val languages = buildList {
                    if (langArr != null && langArr.length() > 0) {
                        for (i in 0 until langArr.length()) add(langArr.optString(i))
                    } else {
                        add(language)
                        add(language.substringBefore("-"))
                    }
                }
                val geoObj = o.optJSONObject("geolocation")
                val canvasObj = o.optJSONObject("canvasNoise")
                val audioObj = o.optJSONObject("audioNoise")
                val pluginsArr = o.optJSONArray("plugins")
                val plugins = buildList {
                    if (pluginsArr != null) {
                        for (i in 0 until pluginsArr.length()) {
                            val po = pluginsArr.optJSONObject(i) ?: continue
                            add(
                                mapOf(
                                    "name" to po.optString("name"),
                                    "filename" to po.optString("filename"),
                                    "description" to po.optString("description")
                                )
                            )
                        }
                    }
                }
                FingerprintData(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    userAgent = o.optString("userAgent", ""),
                    platform = o.optString("platform", "Win32"),
                    os = o.optString("os", "Win32"),
                    osType = o.optString("osType", "windows"),
                    deviceType = o.optString("deviceType", "desktop"),
                    deviceName = o.optString("deviceName", ""),
                    screenResolution = o.optString("screenResolution", "1920x1080"),
                    hardwareConcurrency = o.optInt("hardwareConcurrency", 4),
                    deviceMemory = o.optInt("deviceMemory", 8),
                    webglVendor = o.optString("webglVendor", ""),
                    webglRenderer = o.optString("webglRenderer", ""),
                    canvasNoiseSeed = canvasObj?.optString("seed", "") ?: "",
                    canvasNoiseEnabled = canvasObj?.optBoolean("enabled", true) ?: true,
                    audioNoiseLevel = audioObj?.optDouble("noise", 0.0001) ?: 0.0001,
                    audioNoiseEnabled = audioObj?.optBoolean("enabled", true) ?: true,
                    fonts = fonts,
                    timezone = o.optString("timezone", "America/New_York"),
                    language = language,
                    languages = languages,
                    touchSupport = o.optBoolean("touchSupport", false),
                    maxTouchPoints = o.optInt("maxTouchPoints", 0),
                    geolocation = GeoSpec(
                        lat = geoObj?.optDouble("lat", 40.7128) ?: 40.7128,
                        lng = geoObj?.optDouble("lng", -74.0060) ?: -74.0060,
                        accuracy = geoObj?.optInt("accuracy", 100) ?: 100
                    ),
                    plugins = plugins,
                    webrtcPolicy = o.optString("webRTCIPHandlingPolicy", "default"),
                    generatedAt = o.optString("generatedAt", "")
                )
            } catch (_: Exception) {
                null
            }
        }
    }
}

data class FingerprintValidation(
    val valid: Boolean,
    val score: Int,
    val issues: List<String>,
    val warnings: List<String>,
    val recommendation: String
)

data class FingerprintTestResult(
    val fingerprint: FingerprintData,
    val validation: FingerprintValidation,
    val leaksDetected: List<String>
)

object FingerprintEngine {

    val DESKTOP_WINDOWS = listOf(
        DeviceSpec("Windows 10 - Chrome", "Win32", "Win32", "1920x1080", listOf(4, 8), listOf(8, 16), false),
        DeviceSpec("Windows 11 - Chrome", "Win32", "Win32", "1536x864", listOf(8, 12), listOf(16, 32), false),
        DeviceSpec("Windows 10 - Firefox", "Win32", "Win32", "1366x768", listOf(2, 4), listOf(4, 8), false),
        DeviceSpec("Windows 11 - Edge", "Win32", "Win32", "2560x1440", listOf(8, 16), listOf(16, 32), false)
    )

    val DESKTOP_MAC = listOf(
        DeviceSpec("MacBook Pro 14\"", "MacIntel", "MacIntel", "1512x982", listOf(8, 10), listOf(16, 32), false),
        DeviceSpec("MacBook Pro 16\"", "MacIntel", "MacIntel", "1728x1117", listOf(10, 12), listOf(16, 32), false),
        DeviceSpec("iMac 24\"", "MacIntel", "MacIntel", "2048x1152", listOf(8), listOf(8, 16), false),
        DeviceSpec("MacBook Air M2", "MacIntel", "MacIntel", "1440x900", listOf(8), listOf(8), false)
    )

    val DESKTOP_LINUX = listOf(
        DeviceSpec("Ubuntu Desktop", "Linux x86_64", "Linux x86_64", "1920x1080", listOf(4, 8), listOf(8, 16), false),
        DeviceSpec("Fedora Workstation", "Linux x86_64", "Linux x86_64", "2560x1440", listOf(8), listOf(16), false)
    )

    val MOBILE_ANDROID = listOf(
        DeviceSpec("Samsung Galaxy S24", "Linux armv81", "Linux armv81", "360x800", listOf(8), listOf(8), true, "Galaxy S24"),
        DeviceSpec("Samsung Galaxy S23", "Linux armv81", "Linux armv81", "360x780", listOf(8), listOf(8), true, "Galaxy S23"),
        DeviceSpec("Google Pixel 8", "Linux armv81", "Linux armv81", "412x915", listOf(8), listOf(8), true, "Pixel 8"),
        DeviceSpec("Google Pixel 7", "Linux armv81", "Linux armv81", "412x915", listOf(8), listOf(8), true, "Pixel 7"),
        DeviceSpec("OnePlus 12", "Linux armv81", "Linux armv81", "412x915", listOf(8), listOf(12), true, "OnePlus 12"),
        DeviceSpec("Xiaomi 14", "Linux armv81", "Linux armv81", "393x873", listOf(8), listOf(12), true, "Xiaomi 14")
    )

    val MOBILE_IOS = listOf(
        DeviceSpec("iPhone 15 Pro", "iPhone", "MacIntel", "393x852", listOf(6), listOf(8), true, "iPhone 15 Pro"),
        DeviceSpec("iPhone 15", "iPhone", "MacIntel", "390x844", listOf(6), listOf(6), true, "iPhone 15"),
        DeviceSpec("iPhone 14 Pro", "iPhone", "MacIntel", "393x852", listOf(6), listOf(6), true, "iPhone 14 Pro"),
        DeviceSpec("iPhone 14", "iPhone", "MacIntel", "390x844", listOf(6), listOf(6), true, "iPhone 14"),
        DeviceSpec("iPhone 13", "iPhone", "MacIntel", "390x844", listOf(6), listOf(4), true, "iPhone 13")
    )

    val TABLETS = listOf(
        DeviceSpec("Samsung Galaxy Tab S9", "Linux armv81", "Linux armv81", "800x1280", listOf(8), listOf(8), true, "Galaxy Tab S9"),
        DeviceSpec("iPad Pro 12.9\"", "iPad", "MacIntel", "1024x1366", listOf(8), listOf(8), true, "iPad Pro 12.9")
    )

    private val WEBGL_DATA = mapOf(
        "windows" to listOf(
            WebglSpec("Google Inc. (NVIDIA)", "ANGLE (NVIDIA, NVIDIA GeForce RTX 3060 Direct3D11 vs_5_0 ps_5_0, D3D11)"),
            WebglSpec("Google Inc. (NVIDIA)", "ANGLE (NVIDIA, NVIDIA GeForce RTX 3080 Direct3D11 vs_5_0 ps_5_0, D3D11)"),
            WebglSpec("Google Inc. (NVIDIA)", "ANGLE (NVIDIA, NVIDIA GeForce GTX 1660 Super Direct3D11 vs_5_0 ps_5_0, D3D11)"),
            WebglSpec("Google Inc. (AMD)", "ANGLE (AMD, AMD Radeon RX 6800 XT Direct3D11 vs_5_0 ps_5_0, D3D11)"),
            WebglSpec("Google Inc. (Intel)", "ANGLE (Intel, Intel(R) UHD Graphics 630 Direct3D11 vs_5_0 ps_5_0, D3D11)"),
            WebglSpec("Google Inc. (Intel)", "ANGLE (Intel, Intel(R) Iris(R) Xe Graphics Direct3D11 vs_5_0 ps_5_0, D3D11)")
        ),
        "mac" to listOf(
            WebglSpec("Apple Inc.", "Apple M1 Pro"),
            WebglSpec("Apple Inc.", "Apple M2"),
            WebglSpec("Apple Inc.", "Apple M3"),
            WebglSpec("Apple Inc.", "Apple GPU")
        ),
        "linux" to listOf(
            WebglSpec("Mesa", "Mesa Intel(R) UHD Graphics 630 (CFL GT2)"),
            WebglSpec("X.Org", "AMD Radeon RX 580 Series (POLARIS10, LLVM 15.0.7, DRM 3.49, 6.1.0)")
        ),
        "android" to listOf(
            WebglSpec("Qualcomm", "Adreno (TM) 740"),
            WebglSpec("Qualcomm", "Adreno (TM) 730"),
            WebglSpec("ARM", "Mali-G78"),
            WebglSpec("ARM", "Mali-G710")
        ),
        "ios" to listOf(
            WebglSpec("Apple Inc.", "Apple A16 GPU"),
            WebglSpec("Apple Inc.", "Apple A15 GPU"),
            WebglSpec("Apple Inc.", "Apple GPU")
        )
    )

    private val FONTS = mapOf(
        "windows" to listOf("Arial", "Arial Black", "Calibri", "Cambria", "Candara", "Consolas", "Courier New", "Georgia", "Impact", "Lucida Console", "Segoe UI", "Tahoma", "Times New Roman", "Trebuchet MS", "Verdana"),
        "mac" to listOf("Arial", "Avenir", "Avenir Next", "Baskerville", "Courier New", "Futura", "Georgia", "Gill Sans", "Helvetica", "Helvetica Neue", "Menlo", "Monaco", "Optima", "Palatino", "SF Pro Display", "SF Pro Text", "Times New Roman", "Verdana"),
        "linux" to listOf("Arial", "Cantarell", "Courier New", "DejaVu Sans", "DejaVu Sans Mono", "Droid Sans", "Liberation Sans", "Noto Sans", "Noto Serif", "Ubuntu", "Ubuntu Mono", "Times New Roman", "Verdana"),
        "android" to listOf("Roboto", "Noto Sans", "Noto Serif", "Droid Sans", "Droid Sans Mono", "Droid Serif"),
        "ios" to listOf("Arial", "Avenir", "Avenir Next", "Courier New", "Georgia", "Helvetica", "Helvetica Neue", "Palatino", "SF Pro Display", "SF Pro Text", "Times New Roman", "Verdana")
    )

    val TIMEZONES = listOf(
        "America/New_York", "America/Chicago", "America/Denver", "America/Los_Angeles",
        "America/Toronto", "America/Vancouver", "Europe/London", "Europe/Paris",
        "Europe/Berlin", "Europe/Madrid", "Europe/Rome", "Europe/Amsterdam",
        "Europe/Zurich", "Europe/Stockholm", "Europe/Warsaw", "Asia/Tokyo",
        "Asia/Seoul", "Asia/Shanghai", "Asia/Hong_Kong", "Asia/Singapore",
        "Asia/Bangkok", "Asia/Jakarta", "Asia/Kolkata", "Asia/Dhaka", "Asia/Dubai",
        "Australia/Sydney", "Pacific/Auckland", "America/Sao_Paulo", "Africa/Cairo"
    )

    val LANGUAGES = listOf(
        LanguageSpec("en-US", "English (US)"),
        LanguageSpec("en-GB", "English (UK)"),
        LanguageSpec("bn-BD", "Bengali (Bangladesh)"),
        LanguageSpec("hi-IN", "Hindi (India)"),
        LanguageSpec("es-ES", "Spanish (Spain)"),
        LanguageSpec("fr-FR", "French"),
        LanguageSpec("de-DE", "German"),
        LanguageSpec("it-IT", "Italian"),
        LanguageSpec("pt-BR", "Portuguese (Brazil)"),
        LanguageSpec("ja-JP", "Japanese"),
        LanguageSpec("ko-KR", "Korean"),
        LanguageSpec("zh-CN", "Chinese (Simplified)"),
        LanguageSpec("ru-RU", "Russian"),
        LanguageSpec("ar-SA", "Arabic"),
        LanguageSpec("th-TH", "Thai"),
        LanguageSpec("vi-VN", "Vietnamese"),
        LanguageSpec("nl-NL", "Dutch"),
        LanguageSpec("tr-TR", "Turkish"),
        LanguageSpec("id-ID", "Indonesian")
    )

    val CHROME_VERSIONS = listOf("120", "121", "122", "123", "124", "125", "126", "127", "128", "129", "130", "131")

    fun resolutionsFor(deviceType: String): List<ResolutionSpec> = when (deviceType) {
        "mobile", "mobile-ios" -> listOf(
            ResolutionSpec("360x800 (Galaxy S24)", "360x800"),
            ResolutionSpec("390x844 (iPhone 14)", "390x844"),
            ResolutionSpec("393x852 (iPhone 15 Pro)", "393x852"),
            ResolutionSpec("412x915 (Pixel 8)", "412x915"),
            ResolutionSpec("360x780 (Galaxy S23)", "360x780"),
            ResolutionSpec("393x873 (Xiaomi 14)", "393x873"),
            ResolutionSpec("375x812 (iPhone X)", "375x812")
        )
        "tablet" -> listOf(
            ResolutionSpec("768x1024 (iPad)", "768x1024"),
            ResolutionSpec("820x1180 (iPad Air)", "820x1180"),
            ResolutionSpec("1024x1366 (iPad Pro 12.9)", "1024x1366"),
            ResolutionSpec("800x1280 (Galaxy Tab)", "800x1280")
        )
        else -> listOf(
            ResolutionSpec("1920x1080 (Full HD)", "1920x1080"),
            ResolutionSpec("1366x768 (HD)", "1366x768"),
            ResolutionSpec("1536x864", "1536x864"),
            ResolutionSpec("2560x1440 (QHD)", "2560x1440"),
            ResolutionSpec("1440x900", "1440x900"),
            ResolutionSpec("3840x2160 (4K)", "3840x2160"),
            ResolutionSpec("1280x720 (HD)", "1280x720"),
            ResolutionSpec("1600x900", "1600x900")
        )
    }

    fun devicesFor(deviceType: String): List<DeviceSpec> = when (deviceType) {
        "mobile" -> MOBILE_ANDROID
        "mobile-ios" -> MOBILE_IOS
        "tablet" -> TABLETS
        else -> DESKTOP_WINDOWS + DESKTOP_MAC + DESKTOP_LINUX
    }

    fun generateFingerprint(
        deviceType: String = "desktop",
        browserType: String = "chrome",
        webrtcPolicy: String = "default",
        preferredDeviceName: String = ""
    ): FingerprintData {
        val osType = when (deviceType) {
            "mobile" -> "android"
            "mobile-ios" -> "ios"
            "tablet" -> listOf("android", "ios").random()
            else -> listOf("windows", "mac", "linux").random()
        }

        val pool = when (deviceType) {
            "mobile" -> MOBILE_ANDROID
            "mobile-ios" -> MOBILE_IOS
            "tablet" -> TABLETS
            else -> when (osType) {
                "mac" -> DESKTOP_MAC
                "linux" -> DESKTOP_LINUX
                else -> DESKTOP_WINDOWS
            }
        }
        val device = pool.find { it.name == preferredDeviceName } ?: pool.random()
        val version = CHROME_VERSIONS.random()

        val userAgent = when {
            deviceType == "mobile" || (deviceType == "tablet" && osType == "android") ->
                "Mozilla/5.0 (Linux; Android 14; ${device.device.ifBlank { "Pixel 8" }}) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$version.0.0.0 Mobile Safari/537.36"
            deviceType == "mobile-ios" || (deviceType == "tablet" && osType == "ios") ->
                "Mozilla/5.0 (iPhone; CPU iPhone OS 17_4 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) CriOS/$version.0.0.0 Mobile/15E148 Safari/604.1"
            osType == "mac" -> when (browserType) {
                "firefox" -> "Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:$version.0) Gecko/20100101 Firefox/$version.0"
                else -> "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$version.0.0.0 Safari/537.36"
            }
            osType == "linux" -> when (browserType) {
                "firefox" -> "Mozilla/5.0 (X11; Linux x86_64; rv:$version.0) Gecko/20100101 Firefox/$version.0"
                else -> "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$version.0.0.0 Safari/537.36"
            }
            else -> when (browserType) {
                "firefox" -> "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:$version.0) Gecko/20100101 Firefox/$version.0"
                "edge" -> "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$version.0.0.0 Safari/537.36 Edg/$version.0.0.0"
                else -> "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$version.0.0.0 Safari/537.36"
            }
        }

        val webgl = (WEBGL_DATA[osType] ?: WEBGL_DATA["windows"]!!).random()
        val fontPool = FONTS[osType] ?: FONTS["windows"]!!
        val selectedFonts = fontPool.shuffled().take((fontPool.size * 0.7).toInt().coerceAtLeast(4))
        val timezone = TIMEZONES.random()
        val language = LANGUAGES.random().code
        val geo = geoForTimezone(timezone)
        val plugins = if (deviceType == "mobile" || deviceType == "mobile-ios" || osType == "mac") {
            emptyList()
        } else {
            listOf(
                mapOf("name" to "PDF Viewer", "filename" to "internal-pdf-viewer", "description" to "Portable Document Format"),
                mapOf("name" to "Chrome PDF Viewer", "filename" to "internal-pdf-viewer", "description" to "Portable Document Format"),
                mapOf("name" to "Chromium PDF Viewer", "filename" to "internal-pdf-viewer", "description" to "Portable Document Format")
            )
        }
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        return FingerprintData(
            userAgent = userAgent,
            platform = device.platform,
            os = device.os,
            osType = osType,
            deviceType = if (deviceType == "mobile-ios") "mobile" else deviceType,
            deviceName = device.name,
            screenResolution = device.resolution,
            hardwareConcurrency = device.cpuCores.random(),
            deviceMemory = device.ram.random(),
            webglVendor = webgl.vendor,
            webglRenderer = webgl.renderer,
            canvasNoiseSeed = UUID.randomUUID().toString().replace("-", "").take(12),
            audioNoiseLevel = Random.nextDouble(0.00001, 0.0001),
            fonts = selectedFonts,
            timezone = timezone,
            language = language,
            languages = listOf(language, language.substringBefore("-")),
            touchSupport = device.touch,
            maxTouchPoints = if (device.touch) 5 else 0,
            geolocation = geo,
            plugins = plugins,
            webrtcPolicy = webrtcPolicy,
            generatedAt = isoFormatter.format(Date())
        )
    }

    fun validateFingerprint(fp: FingerprintData): FingerprintValidation {
        val issues = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        var score = 100

        val dims = fp.screenResolution.split("x")
        val width = dims.getOrNull(0)?.toIntOrNull() ?: 0

        if (fp.deviceType == "mobile") {
            if (!fp.userAgent.contains("Mobile") && !fp.userAgent.contains("Android") && !fp.userAgent.contains("iPhone")) {
                issues.add("Mobile device but User-Agent is desktop")
                score -= 20
            }
            if (fp.maxTouchPoints == 0) {
                issues.add("Mobile device but no touch support")
                score -= 15
            }
            if (fp.hardwareConcurrency > 12) {
                warnings.add("Mobile device with unusually high CPU cores")
                score -= 5
            }
            if (width > 500) {
                issues.add("Mobile device with desktop-width resolution")
                score -= 15
            }
        } else if (fp.deviceType == "desktop") {
            if (fp.userAgent.contains("Mobile")) {
                issues.add("Desktop device but User-Agent is mobile")
                score -= 20
            }
            if (fp.maxTouchPoints > 0 && fp.touchSupport) {
                warnings.add("Desktop with touch support")
                score -= 3
            }
            if (width in 1..799) {
                issues.add("Desktop with mobile-width resolution")
                score -= 15
            }
        }

        if (fp.osType == "mac" && fp.platform != "MacIntel") {
            issues.add("Mac device but platform is not MacIntel")
            score -= 15
        }
        if (fp.osType == "windows" && fp.platform != "Win32") {
            issues.add("Windows device but platform is not Win32")
            score -= 15
        }
        if (fp.osType == "linux" && !fp.platform.contains("Linux")) {
            warnings.add("Linux device but platform does not match")
            score -= 5
        }
        if (fp.osType == "mac" && !fp.webglVendor.contains("Apple")) {
            warnings.add("Mac device but WebGL vendor is not Apple")
            score -= 5
        }
        if (fp.deviceMemory < 2 || fp.deviceMemory > 64) {
            issues.add("Unrealistic device memory value")
            score -= 10
        }
        if (fp.hardwareConcurrency < 1 || fp.hardwareConcurrency > 64) {
            issues.add("Unrealistic CPU core count")
            score -= 10
        }

        val finalScore = score.coerceAtLeast(0)
        val rec = when {
            finalScore >= 90 -> "Excellent"
            finalScore >= 70 -> "Good"
            finalScore >= 50 -> "Fair"
            else -> "Poor"
        }
        return FingerprintValidation(
            valid = issues.isEmpty(),
            score = finalScore,
            issues = issues,
            warnings = warnings,
            recommendation = rec
        )
    }

    fun runFingerprintTest(deviceType: String = "desktop"): FingerprintTestResult {
        val fp = generateFingerprint(deviceType)
        val validation = validateFingerprint(fp)
        return FingerprintTestResult(fp, validation, emptyList())
    }

    private fun geoForTimezone(timezone: String): GeoSpec = when (timezone) {
        "America/New_York" -> GeoSpec(40.7128, -74.0060)
        "America/Chicago" -> GeoSpec(41.8781, -87.6298)
        "America/Los_Angeles" -> GeoSpec(34.0522, -118.2437)
        "Europe/London" -> GeoSpec(51.5074, -0.1278)
        "Europe/Paris" -> GeoSpec(48.8566, 2.3522)
        "Europe/Berlin" -> GeoSpec(52.5200, 13.4050)
        "Asia/Tokyo" -> GeoSpec(35.6762, 139.6503)
        "Asia/Shanghai" -> GeoSpec(31.2304, 121.4737)
        "Asia/Seoul" -> GeoSpec(37.5665, 126.9780)
        "Asia/Dhaka" -> GeoSpec(23.8103, 90.4125)
        "Asia/Kolkata" -> GeoSpec(22.5726, 88.3639)
        "Australia/Sydney" -> GeoSpec(-33.8688, 151.2093)
        else -> GeoSpec(40.7128, -74.0060)
    }
}
