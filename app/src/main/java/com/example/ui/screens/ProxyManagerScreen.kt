package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ProxyEntity
import com.example.engine.ProxyManager
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.TatsuyoCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TatsuyoDanger
import com.example.ui.theme.TatsuyoInfo
import com.example.ui.theme.TatsuyoSuccess
import com.example.ui.theme.TatsuyoWarning

@Composable
fun ProxyManagerScreen(
    proxies: List<ProxyEntity>,
    checkingIds: Set<String>,
    checkingAll: Boolean,
    onAddProxy: (type: String, line: String, host: String, port: String, user: String, pass: String) -> Unit,
    onAddMultiple: (type: String, raw: String) -> Unit,
    onCheckProxy: (ProxyEntity) -> Unit,
    onCheckAll: () -> Unit,
    onDeleteProxy: (String) -> Unit,
    onExportText: () -> String,
    onNotify: (String, String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    val workingCount = remember(proxies) { proxies.count { it.status == "working" } }
    val failedCount = remember(proxies) { proxies.count { it.status == "failed" } }
    val uncheckedCount = remember(proxies) { proxies.count { it.status == "unchecked" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Total", proxies.size.toString(), Icons.Default.Shield, TatsuyoInfo, Modifier.weight(1f))
                    StatCard("Working", workingCount.toString(), Icons.Default.CheckCircle, TatsuyoSuccess, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Failed", failedCount.toString(), Icons.Default.Error, TatsuyoDanger, Modifier.weight(1f))
                    StatCard("Unchecked", uncheckedCount.toString(), Icons.Default.HelpOutline, TatsuyoWarning, Modifier.weight(1f))
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_proxy_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
                OutlinedButton(onClick = { showBulkDialog = true }) {
                    Text("Bulk")
                }
                Button(
                    onClick = onCheckAll,
                    enabled = !checkingAll,
                    modifier = Modifier.weight(1f).testTag("check_all_proxies_btn")
                ) {
                    if (checkingAll) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Check All", maxLines = 1)
                }
                OutlinedButton(onClick = {
                    val txt = onExportText()
                    if (txt.isBlank()) onNotify("No proxies to export", "warning")
                    else {
                        clipboard.setText(AnnotatedString(txt))
                        onNotify("Proxies TXT copied to clipboard", "success")
                    }
                }) {
                    Icon(Icons.Default.Upload, contentDescription = "Export TXT", modifier = Modifier.size(16.dp))
                }
            }
        }

        if (proxies.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Shield,
                    title = "No Proxies Yet",
                    subtitle = "Add HTTP, HTTPS, SOCKS5, or SOCKS4 proxies to check latency, real IP, and geo-location.",
                    action = { Button(onClick = { showAddDialog = true }) { Text("Add Proxy") } }
                )
            }
        } else {
            items(proxies, key = { it.id }) { proxy ->
                val isChecking = proxy.id in checkingIds
                TatsuyoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${proxy.host}:${proxy.port}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(if (isChecking) "pending" else proxy.status)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Type: ${proxy.type.uppercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Country: ${proxy.country.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("ISP: ${proxy.isp.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Latency: ${if (proxy.latency > 0) "${proxy.latency}ms" else "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("City: ${proxy.city.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("IP: ${proxy.realIp.ifBlank { "-" }}", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { onCheckProxy(proxy) },
                            enabled = !isChecking
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Text("Check")
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(ProxyManager.formatProxyLine(proxy)))
                            onNotify("Copied proxy to clipboard", "success")
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy proxy")
                        }
                        IconButton(onClick = { onDeleteProxy(proxy.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete proxy", tint = TatsuyoDanger)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var type by remember { mutableStateOf("http") }
        var line by remember { mutableStateOf("") }
        var host by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Proxy") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdown(
                        label = "Type",
                        value = type,
                        options = listOf("http" to "HTTP", "https" to "HTTPS", "socks5" to "SOCKS5", "socks4" to "SOCKS4"),
                        onSelect = { type = it }
                    )
                    OutlinedTextField(
                        value = line,
                        onValueChange = { line = it },
                        label = { Text("Proxy (ip:port:user:pass)") },
                        placeholder = { Text("43.153.70.82:4950:user:pass") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Or enter separately:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Host") }, singleLine = true, modifier = Modifier.weight(2f))
                        OutlinedTextField(value = port, onValueChange = { port = it.filter(Char::isDigit) }, label = { Text("Port") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("User") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Pass") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddProxy(type, line, host, port, user, pass)
                    showAddDialog = false
                }) { Text("Add Proxy") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBulkDialog) {
        var type by remember { mutableStateOf("http") }
        var text by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showBulkDialog = false },
            title = { Text("Add Multiple Proxies") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleDropdown(
                        label = "Default Type",
                        value = type,
                        options = listOf("http" to "HTTP", "https" to "HTTPS", "socks5" to "SOCKS5", "socks4" to "SOCKS4"),
                        onSelect = { type = it }
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("One per line (ip:port:user:pass)") },
                        minLines = 6,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddMultiple(type, text)
                    showBulkDialog = false
                }) { Text("Add All") }
            },
            dismissButton = { TextButton(onClick = { showBulkDialog = false }) { Text("Cancel") } }
        )
    }
}
