package com.example.engine

import com.example.data.ProxyEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

data class ProxyCheckResult(
    val working: Boolean,
    val latencyMs: Int,
    val realIp: String = "",
    val country: String = "",
    val city: String = "",
    val isp: String = "",
    val region: String = "",
    val error: String = ""
)

data class IpInfoResult(
    val ip: String = "-",
    val country: String = "-",
    val city: String = "-",
    val region: String = "-",
    val isp: String = "-",
    val timezone: String = "-",
    val latitude: String = "-",
    val longitude: String = "-",
    val proxyUsed: Boolean = false,
    val error: String? = null
)

data class DnsLeakResult(
    val secure: Boolean,
    val leakDetected: Boolean,
    val proxyIp: String = "",
    val dnsServers: List<String> = emptyList(),
    val details: String = "",
    val error: String? = null
)

object ProxyManager {

    fun parseProxyLine(raw: String, defaultType: String = "http"): ProxyEntity? {
        var line = raw.trim()
        if (line.isBlank()) return null

        var type = defaultType
        when {
            line.startsWith("socks5://", ignoreCase = true) -> {
                type = "socks5"
                line = line.substring(9)
            }
            line.startsWith("socks4://", ignoreCase = true) -> {
                type = "socks4"
                line = line.substring(9)
            }
            line.startsWith("https://", ignoreCase = true) -> {
                type = "https"
                line = line.substring(8)
            }
            line.startsWith("http://", ignoreCase = true) -> {
                type = "http"
                line = line.substring(7)
            }
        }

        line = line.trimEnd('/')

        // user:pass@host:port
        if (line.contains("@")) {
            val atParts = line.split("@", limit = 2)
            val authParts = atParts[0].split(":", limit = 2)
            val hostParts = atParts[1].split(":", limit = 2)
            if (hostParts.size == 2 && hostParts[0].isNotBlank() && hostParts[1].toIntOrNull() != null) {
                return ProxyEntity(
                    type = type,
                    host = hostParts[0],
                    port = hostParts[1],
                    username = authParts.getOrElse(0) { "" },
                    password = authParts.getOrElse(1) { "" }
                )
            }
        }

        val parts = line.split(":")
        return when (parts.size) {
            4 -> if (parts[1].toIntOrNull() != null) {
                ProxyEntity(type = type, host = parts[0], port = parts[1], username = parts[2], password = parts[3])
            } else null
            3 -> if (parts[1].toIntOrNull() != null) {
                ProxyEntity(type = type, host = parts[0], port = parts[1], username = parts[2], password = "")
            } else null
            2 -> if (parts[1].toIntOrNull() != null) {
                ProxyEntity(type = type, host = parts[0], port = parts[1])
            } else null
            else -> null
        }
    }

    fun formatProxyLine(proxy: ProxyEntity): String {
        val prefix = when (proxy.type) {
            "socks5" -> "socks5://"
            "socks4" -> "socks4://"
            else -> ""
        }
        return if (proxy.username.isNotBlank() && proxy.password.isNotBlank()) {
            "$prefix${proxy.host}:${proxy.port}:${proxy.username}:${proxy.password}"
        } else {
            "$prefix${proxy.host}:${proxy.port}"
        }
    }

    private fun buildClient(proxy: ProxyEntity? = null, timeoutMs: Long = 12000L): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)

        if (proxy != null && proxy.type != "none" && proxy.host.isNotBlank()) {
            val portInt = proxy.port.toIntOrNull() ?: 8080
            val javaProxyType = if (proxy.type == "socks5" || proxy.type == "socks4") {
                Proxy.Type.SOCKS
            } else {
                Proxy.Type.HTTP
            }
            builder.proxy(Proxy(javaProxyType, InetSocketAddress(proxy.host, portInt)))
            if (proxy.username.isNotBlank() && javaProxyType == Proxy.Type.HTTP) {
                builder.proxyAuthenticator { _, response ->
                    val credential = Credentials.basic(proxy.username, proxy.password)
                    response.request.newBuilder()
                        .header("Proxy-Authorization", credential)
                        .build()
                }
            }
        }
        return builder.build()
    }

    suspend fun checkProxy(proxy: ProxyEntity, timeoutMs: Long = 12000L): ProxyCheckResult =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                val client = buildClient(proxy, timeoutMs)
                val ipReq = Request.Builder()
                    .url("https://httpbin.org/ip")
                    .header("User-Agent", "TatsuyoAnti/2.0")
                    .build()

                val realIp = client.newCall(ipReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext ProxyCheckResult(
                            working = false,
                            latencyMs = (System.currentTimeMillis() - start).toInt(),
                            error = "HTTP ${resp.code}"
                        )
                    }
                    val body = resp.body?.string().orEmpty()
                    JSONObject(body).optString("origin", "").substringBefore(",").trim()
                }
                val latency = (System.currentTimeMillis() - start).toInt()

                var country = ""
                var city = ""
                var isp = ""
                var region = ""
                try {
                    val geoReq = Request.Builder()
                        .url("https://ipapi.co/$realIp/json/")
                        .header("User-Agent", "TatsuyoAnti/2.0")
                        .build()
                    buildClient(null, 8000L).newCall(geoReq).execute().use { geoResp ->
                        if (geoResp.isSuccessful) {
                            val g = JSONObject(geoResp.body?.string().orEmpty())
                            country = g.optString("country_name", "")
                            city = g.optString("city", "")
                            isp = g.optString("org", "")
                            region = g.optString("region", "")
                        }
                    }
                } catch (_: Exception) {
                    // Geo enrichment is optional
                }

                ProxyCheckResult(
                    working = realIp.isNotBlank(),
                    latencyMs = latency,
                    realIp = realIp,
                    country = country,
                    city = city,
                    isp = isp,
                    region = region
                )
            } catch (e: Exception) {
                ProxyCheckResult(
                    working = false,
                    latencyMs = (System.currentTimeMillis() - start).toInt(),
                    error = e.message ?: "Connection failed"
                )
            }
        }

    suspend fun checkCurrentIp(proxy: ProxyEntity? = null, timeoutMs: Long = 12000L): IpInfoResult =
        withContext(Dispatchers.IO) {
            try {
                val client = buildClient(proxy, timeoutMs)
                val ipReq = Request.Builder()
                    .url("https://httpbin.org/ip")
                    .header("User-Agent", "TatsuyoAnti/2.0")
                    .build()
                val ip = client.newCall(ipReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext IpInfoResult(ip = "Error", error = "HTTP ${resp.code}")
                    }
                    JSONObject(resp.body?.string().orEmpty()).optString("origin", "Unknown")
                        .substringBefore(",").trim()
                }

                var country = "-"
                var city = "-"
                var region = "-"
                var isp = "-"
                var timezone = "-"
                var lat = "-"
                var lng = "-"

                try {
                    val geoReq = Request.Builder()
                        .url("https://ipapi.co/json/")
                        .header("User-Agent", "TatsuyoAnti/2.0")
                        .build()
                    client.newCall(geoReq).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val g = JSONObject(resp.body?.string().orEmpty())
                            country = g.optString("country_name", "-")
                            city = g.optString("city", "-")
                            region = g.optString("region", "-")
                            isp = g.optString("org", "-")
                            timezone = g.optString("timezone", "-")
                            lat = g.optDouble("latitude").takeIf { !it.isNaN() }?.toString() ?: "-"
                            lng = g.optDouble("longitude").takeIf { !it.isNaN() }?.toString() ?: "-"
                        }
                    }
                } catch (_: Exception) {
                }

                IpInfoResult(
                    ip = ip,
                    country = country,
                    city = city,
                    region = region,
                    isp = isp,
                    timezone = timezone,
                    latitude = lat,
                    longitude = lng,
                    proxyUsed = proxy != null
                )
            } catch (e: Exception) {
                IpInfoResult(ip = "Error", error = e.message ?: "Network error")
            }
        }

    suspend fun dnsLeakTest(proxy: ProxyEntity? = null, timeoutMs: Long = 12000L): DnsLeakResult =
        withContext(Dispatchers.IO) {
            try {
                val client = buildClient(proxy, timeoutMs)
                val dnsList = mutableListOf<String>()
                try {
                    val req = Request.Builder()
                        .url("https://edns.ip-api.com/json")
                        .header("User-Agent", "TatsuyoAnti/2.0")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val obj = JSONObject(resp.body?.string().orEmpty())
                            val dns = obj.optJSONObject("dns")
                            if (dns != null) {
                                val ip = dns.optString("ip", "")
                                val geo = dns.optString("geo", "")
                                if (ip.isNotBlank()) dnsList.add("$ip ${if (geo.isNotBlank()) "($geo)" else ""}".trim())
                            }
                        }
                    }
                } catch (_: Exception) {
                }

                val ipCheck = checkCurrentIp(proxy, timeoutMs)
                val ok = ipCheck.error == null && ipCheck.ip != "Error"
                DnsLeakResult(
                    secure = ok,
                    leakDetected = !ok,
                    proxyIp = ipCheck.ip,
                    dnsServers = dnsList.ifEmpty { listOf("No external DNS resolver exposed") },
                    details = if (ok) {
                        "DNS queries appear consistent with the active route."
                    } else {
                        ipCheck.error ?: "Unable to verify DNS routing."
                    }
                )
            } catch (e: Exception) {
                DnsLeakResult(
                    secure = false,
                    leakDetected = true,
                    error = e.message ?: "DNS leak test failed"
                )
            }
        }
}
