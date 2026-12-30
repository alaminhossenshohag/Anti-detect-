package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ProxyEntity
import com.example.engine.DnsLeakResult
import com.example.engine.FingerprintTestResult
import com.example.engine.IpInfoResult
import com.example.ui.components.KeyValueTile
import com.example.ui.components.StatCard
import com.example.ui.components.TatsuyoCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TatsuyoCyan
import com.example.ui.theme.TatsuyoDanger
import com.example.ui.theme.TatsuyoPurple
import com.example.ui.theme.TatsuyoSuccess

@Composable
fun IpCheckerScreen(
    ipInfo: IpInfoResult?,
    loading: Boolean,
    proxies: List<ProxyEntity>,
    onCheckIp: (ProxyEntity?) -> Unit
) {
    var selectedProxyId by remember { mutableStateOf("") }
    val proxyOptions = remember(proxies) {
        listOf("" to "Direct Connection") + proxies.map { it.id to "${it.host}:${it.port} (${it.type.uppercase()})" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TatsuyoCard {
                Text("Route", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                SimpleDropdown("Check via", selectedProxyId, proxyOptions, { selectedProxyId = it })
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onCheckIp(proxies.find { it.id == selectedProxyId }) },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth().testTag("check_ip_btn")
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (loading) "Checking..." else "Check IP")
                }
            }
        }

        item {
            TatsuyoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = TatsuyoCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("IP Information", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(12.dp))
                if (ipInfo?.error != null) {
                    Text(ipInfo.error, color = TatsuyoDanger, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueTile("IP Address", ipInfo?.ip ?: "-", Modifier.weight(1f))
                        KeyValueTile("Country", ipInfo?.country ?: "-", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueTile("City", ipInfo?.city ?: "-", Modifier.weight(1f))
                        KeyValueTile("Region", ipInfo?.region ?: "-", Modifier.weight(1f))
                    }
                    KeyValueTile("ISP", ipInfo?.isp ?: "-", Modifier.fillMaxWidth())
                    KeyValueTile("Timezone", ipInfo?.timezone ?: "-", Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueTile("Latitude", ipInfo?.latitude ?: "-", Modifier.weight(1f))
                        KeyValueTile("Longitude", ipInfo?.longitude ?: "-", Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun DnsLeakScreen(
    dnsResult: DnsLeakResult?,
    loading: Boolean,
    proxies: List<ProxyEntity>,
    onRunTest: (ProxyEntity?) -> Unit
) {
    var selectedProxyId by remember { mutableStateOf("") }
    val proxyOptions = remember(proxies) {
        listOf("" to "Direct Connection") + proxies.map { it.id to "${it.host}:${it.port} (${it.type.uppercase()})" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TatsuyoCard {
                SimpleDropdown("Test via", selectedProxyId, proxyOptions, { selectedProxyId = it })
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onRunTest(proxies.find { it.id == selectedProxyId }) },
                    enabled = !loading,
                    modifier = Modifier.fillMaxWidth().testTag("run_dns_test_btn")
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (loading) "Testing..." else "Run DNS Leak Test")
                }
            }
        }

        item {
            TatsuyoCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when {
                        dnsResult == null -> {
                            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(10.dp))
                            Text("Click \"Run DNS Leak Test\" to check DNS routing.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        dnsResult.secure -> {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(54.dp), tint = TatsuyoSuccess)
                            Spacer(Modifier.height(10.dp))
                            Text("No DNS Leaks Detected", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TatsuyoSuccess)
                            Spacer(Modifier.height(6.dp))
                            Text(dnsResult.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            KeyValueTile("Observed IP", dnsResult.proxyIp, Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            KeyValueTile("DNS Resolvers", dnsResult.dnsServers.joinToString("\n"), Modifier.fillMaxWidth())
                        }
                        else -> {
                            Icon(Icons.Default.Error, contentDescription = null, modifier = Modifier.size(54.dp), tint = TatsuyoDanger)
                            Spacer(Modifier.height(10.dp))
                            Text("Issue / Potential Leak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TatsuyoDanger)
                            Spacer(Modifier.height(6.dp))
                            Text(dnsResult.error ?: dnsResult.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FingerprintTesterScreen(
    result: FingerprintTestResult?,
    onRunTest: (String) -> Unit
) {
    var deviceType by remember { mutableStateOf("desktop") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TatsuyoCard {
                SimpleDropdown(
                    label = "Device Type",
                    value = deviceType,
                    options = listOf("desktop" to "Desktop", "mobile" to "Mobile (Android)", "mobile-ios" to "Mobile (iOS)", "tablet" to "Tablet"),
                    onSelect = { deviceType = it }
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onRunTest(deviceType) },
                    modifier = Modifier.fillMaxWidth().testTag("fp_test_btn")
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Generate & Test")
                }
            }
        }

        if (result != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("FP Score", "${result.validation.score}", Icons.Default.VerifiedUser, TatsuyoCyan, Modifier.weight(1f))
                    StatCard("Leaks", result.leaksDetected.size.toString(), Icons.Default.Shield, TatsuyoSuccess, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                StatCard("Rating", result.validation.recommendation, Icons.Default.Fingerprint, TatsuyoPurple, Modifier.fillMaxWidth())
            }

            item {
                val fp = result.fingerprint
                TatsuyoCard {
                    Text("Generated Fingerprint", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KeyValueTile("User-Agent", fp.userAgent, Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyValueTile("Platform", fp.platform, Modifier.weight(1f))
                            KeyValueTile("OS", fp.os, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyValueTile("Device", fp.deviceName, Modifier.weight(1f))
                            KeyValueTile("Resolution", fp.screenResolution, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyValueTile("CPU Cores", fp.hardwareConcurrency.toString(), Modifier.weight(1f))
                            KeyValueTile("Memory", "${fp.deviceMemory} GB", Modifier.weight(1f))
                        }
                        KeyValueTile("WebGL Vendor", fp.webglVendor, Modifier.fillMaxWidth())
                        KeyValueTile("WebGL Renderer", fp.webglRenderer, Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyValueTile("Timezone", fp.timezone, Modifier.weight(1f))
                            KeyValueTile("Language", fp.language, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KeyValueTile("Touch", if (fp.touchSupport) "Yes" else "No", Modifier.weight(1f))
                            KeyValueTile("Fonts", "${fp.fonts.size} fonts", Modifier.weight(1f))
                        }
                    }
                    if (result.validation.issues.isNotEmpty() || result.validation.warnings.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        (result.validation.issues + result.validation.warnings).forEach { msg ->
                            Text(
                                text = "• $msg",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = TatsuyoDanger
                            )
                        }
                    }
                }
            }
        }
    }
}
