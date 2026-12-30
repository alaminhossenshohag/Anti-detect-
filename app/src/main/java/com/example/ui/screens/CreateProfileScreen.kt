package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ProfileEntity
import com.example.engine.FingerprintData
import com.example.engine.FingerprintEngine
import com.example.ui.components.TatsuyoCard
import com.example.ui.theme.TatsuyoCyan
import com.example.ui.theme.TatsuyoDanger
import com.example.ui.theme.TatsuyoSuccess
import org.json.JSONArray
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProfileScreen(
    existingProfile: ProfileEntity?,
    proxyCheckStatus: String?,
    onCheckProxy: (type: String, host: String, port: String, user: String, pass: String) -> Unit,
    onSave: (ProfileEntity, Boolean) -> Unit,
    onCancel: () -> Unit,
    onNotify: (String, String) -> Unit
) {
    val isEdit = existingProfile != null
    var name by remember(existingProfile) { mutableStateOf(existingProfile?.name.orEmpty()) }
    var browserType by remember(existingProfile) { mutableStateOf(existingProfile?.browserType ?: "chrome") }
    var deviceType by remember(existingProfile) { mutableStateOf(existingProfile?.deviceType ?: "desktop") }
    var deviceName by remember(existingProfile) { mutableStateOf(existingProfile?.deviceName.orEmpty()) }
    var tagsText by remember(existingProfile) {
        mutableStateOf(
            try {
                val arr = JSONArray(existingProfile?.tags ?: "[]")
                List(arr.length()) { arr.optString(it) }.joinToString(", ")
            } catch (_: Exception) { "" }
        )
    }

    var proxyType by remember(existingProfile) { mutableStateOf(existingProfile?.proxyType ?: "none") }
    var proxyHost by remember(existingProfile) { mutableStateOf(existingProfile?.proxyHost.orEmpty()) }
    var proxyPort by remember(existingProfile) { mutableStateOf(existingProfile?.proxyPort.orEmpty()) }
    var proxyUser by remember(existingProfile) { mutableStateOf(existingProfile?.proxyUsername.orEmpty()) }
    var proxyPass by remember(existingProfile) { mutableStateOf(existingProfile?.proxyPassword.orEmpty()) }
    var proxyRotation by remember(existingProfile) { mutableStateOf(existingProfile?.proxyRotation ?: false) }

    var userAgent by remember(existingProfile) { mutableStateOf(existingProfile?.userAgent.orEmpty()) }
    var timezone by remember(existingProfile) { mutableStateOf(existingProfile?.timezone ?: "America/New_York") }
    var language by remember(existingProfile) { mutableStateOf(existingProfile?.language ?: "en-US") }
    var resolution by remember(existingProfile) { mutableStateOf(existingProfile?.resolution ?: "1920x1080") }
    var cpuCores by remember(existingProfile) { mutableIntStateOf(existingProfile?.cpuCores ?: 4) }
    var ramSize by remember(existingProfile) { mutableIntStateOf(existingProfile?.ramSize ?: 8) }

    var canvasNoise by remember(existingProfile) { mutableStateOf(existingProfile?.canvasNoise ?: false) }
    var webglEnabled by remember(existingProfile) { mutableStateOf(existingProfile?.webglEnabled ?: true) }
    var audioNoise by remember(existingProfile) { mutableStateOf(existingProfile?.audioNoise ?: false) }
    var fontMasking by remember(existingProfile) { mutableStateOf(existingProfile?.fontMasking ?: false) }
    var touchSupport by remember(existingProfile) { mutableStateOf(existingProfile?.touchSupport ?: false) }
    var mobileEmulation by remember(existingProfile) { mutableStateOf(existingProfile?.mobileEmulation ?: false) }
    var webrtcPolicy by remember(existingProfile) { mutableStateOf(existingProfile?.webrtcPolicy ?: "default") }
    var geolocation by remember(existingProfile) { mutableStateOf(existingProfile?.geolocation.orEmpty()) }

    var startupUrl by remember(existingProfile) { mutableStateOf(existingProfile?.startupUrl ?: "https://httpbin.org/headers") }
    var notes by remember(existingProfile) { mutableStateOf(existingProfile?.notes.orEmpty()) }
    var profilePassword by remember(existingProfile) { mutableStateOf("") }
    var fingerprintJson by remember(existingProfile) { mutableStateOf(existingProfile?.fingerprint ?: "{}") }
    var cookiesJson by remember(existingProfile) { mutableStateOf(existingProfile?.cookies ?: "[]") }
    var showCookiesDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Basic Info
        item {
            TatsuyoCard {
                Text("Basic Info", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name *") },
                    placeholder = { Text("e.g. Shopping Account 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pf_name_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SimpleDropdown(
                        label = "Browser",
                        value = browserType,
                        options = listOf("chrome" to "Chrome", "firefox" to "Firefox", "edge" to "Edge"),
                        onSelect = { browserType = it },
                        modifier = Modifier.weight(1f)
                    )
                    SimpleDropdown(
                        label = "Device Type",
                        value = deviceType,
                        options = listOf(
                            "desktop" to "Desktop",
                            "mobile" to "Mobile (Android)",
                            "mobile-ios" to "Mobile (iOS)",
                            "tablet" to "Tablet"
                        ),
                        onSelect = {
                            deviceType = it
                            val isMob = it != "desktop"
                            touchSupport = isMob
                            mobileEmulation = isMob
                            resolution = FingerprintEngine.resolutionsFor(it).firstOrNull()?.value ?: "1920x1080"
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                SimpleDropdown(
                    label = "Device Preset",
                    value = deviceName,
                    options = listOf("" to "Custom") + FingerprintEngine.devicesFor(deviceType).map { it.name to it.name },
                    onSelect = { deviceName = it }
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = tagsText,
                    onValueChange = { tagsText = it },
                    label = { Text("Tags (comma separated)") },
                    placeholder = { Text("shopping, personal, work") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Proxy Settings
        item {
            TatsuyoCard {
                Text("Proxy Settings", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                SimpleDropdown(
                    label = "Proxy Type",
                    value = proxyType,
                    options = listOf(
                        "none" to "No Proxy",
                        "http" to "HTTP",
                        "https" to "HTTPS",
                        "socks5" to "SOCKS5",
                        "socks4" to "SOCKS4"
                    ),
                    onSelect = { proxyType = it }
                )
                if (proxyType != "none") {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = proxyHost,
                            onValueChange = { proxyHost = it },
                            label = { Text("Host") },
                            placeholder = { Text("43.153.70.82") },
                            singleLine = true,
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = proxyPort,
                            onValueChange = { proxyPort = it.filter(Char::isDigit) },
                            label = { Text("Port") },
                            placeholder = { Text("4950") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = proxyUser,
                            onValueChange = { proxyUser = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = proxyPass,
                            onValueChange = { proxyPass = it },
                            label = { Text("Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = { onCheckProxy(proxyType, proxyHost, proxyPort, proxyUser, proxyPass) }) {
                        Icon(Icons.Default.Shield, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Check Proxy")
                    }
                    if (!proxyCheckStatus.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = proxyCheckStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                proxyCheckStatus.startsWith("Working") -> TatsuyoSuccess
                                proxyCheckStatus.startsWith("Failed") -> TatsuyoDanger
                                else -> TatsuyoCyan
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow("Proxy Rotation", proxyRotation) { proxyRotation = it }
            }
        }

        // Fingerprint Generator
        item {
            TatsuyoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Fingerprint", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Button(
                        onClick = {
                            val fp = FingerprintEngine.generateFingerprint(
                                deviceType = deviceType,
                                browserType = browserType,
                                webrtcPolicy = webrtcPolicy,
                                preferredDeviceName = deviceName
                            )
                            userAgent = fp.userAgent
                            timezone = fp.timezone
                            language = fp.language
                            resolution = fp.screenResolution
                            cpuCores = fp.hardwareConcurrency
                            ramSize = fp.deviceMemory
                            touchSupport = fp.touchSupport
                            geolocation = "${fp.geolocation.lat},${fp.geolocation.lng}"
                            fingerprintJson = fp.toJson()
                            onNotify("Fingerprint generated!", "success")
                        },
                        modifier = Modifier.testTag("auto_generate_fp_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Auto Generate")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = userAgent,
                    onValueChange = { userAgent = it },
                    label = { Text("User-Agent") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SimpleDropdown(
                        label = "Timezone",
                        value = timezone,
                        options = FingerprintEngine.TIMEZONES.map { it to it.replace("_", " ") },
                        onSelect = { timezone = it },
                        modifier = Modifier.weight(1f)
                    )
                    SimpleDropdown(
                        label = "Language",
                        value = language,
                        options = FingerprintEngine.LANGUAGES.map { it.code to it.name },
                        onSelect = { language = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                SimpleDropdown(
                    label = "Screen Resolution",
                    value = resolution,
                    options = FingerprintEngine.resolutionsFor(deviceType).map { it.value to it.label },
                    onSelect = { resolution = it }
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SimpleDropdown(
                        label = "CPU Cores",
                        value = cpuCores.toString(),
                        options = listOf(2, 4, 6, 8, 10, 12, 16).map { it.toString() to "$it Cores" },
                        onSelect = { cpuCores = it.toIntOrNull() ?: 4 },
                        modifier = Modifier.weight(1f)
                    )
                    SimpleDropdown(
                        label = "RAM (GB)",
                        value = ramSize.toString(),
                        options = listOf(2, 4, 8, 12, 16, 32, 64).map { it.toString() to "$it GB" },
                        onSelect = { ramSize = it.toIntOrNull() ?: 8 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Anti-Detection Controls
        item {
            TatsuyoCard {
                Text("Anti-Detection Controls", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                ToggleRow("Canvas Noise", canvasNoise) { canvasNoise = it }
                ToggleRow("WebGL Enabled", webglEnabled) { webglEnabled = it }
                ToggleRow("Audio Noise", audioNoise) { audioNoise = it }
                ToggleRow("Font Masking", fontMasking) { fontMasking = it }
                ToggleRow("Touch Support", touchSupport) { touchSupport = it }
                ToggleRow("Mobile Emulation", mobileEmulation) { mobileEmulation = it }
                Spacer(Modifier.height(8.dp))
                SimpleDropdown(
                    label = "WebRTC Policy",
                    value = webrtcPolicy,
                    options = listOf(
                        "default" to "Default",
                        "default_public_interface_only" to "Default Public Interface Only",
                        "disable" to "Disable Non-Proxied UDP",
                        "proxy_only" to "Proxy Only"
                    ),
                    onSelect = { webrtcPolicy = it }
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = geolocation,
                    onValueChange = { geolocation = it },
                    label = { Text("Geolocation Override") },
                    placeholder = { Text("40.7128,-74.0060") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Startup, Notes, Cookies
        item {
            TatsuyoCard {
                Text("Startup & Notes", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = startupUrl,
                    onValueChange = { startupUrl = it },
                    label = { Text("Startup URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = profilePassword,
                    onValueChange = { profilePassword = it },
                    label = { Text("Profile Lock Password (optional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showCookiesDialog = true }) {
                        Text("Import Cookies")
                    }
                    OutlinedButton(onClick = {
                        val fp = FingerprintData.fromJson(fingerprintJson)
                        if (fp == null) {
                            onNotify("Generate a fingerprint first", "warning")
                        } else {
                            val v = FingerprintEngine.validateFingerprint(fp)
                            onNotify("FP Score: ${v.score}/100 - ${v.recommendation}", if (v.score >= 70) "success" else "warning")
                        }
                    }) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Validate FP")
                    }
                }
            }
        }

        // Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (name.isBlank()) {
                            onNotify("Profile name is required", "warning")
                            return@Button
                        }
                        val tagsArray = JSONArray(tagsText.split(",").map { it.trim() }.filter { it.isNotBlank() }).toString()
                        val entity = ProfileEntity(
                            id = existingProfile?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            browserType = browserType,
                            deviceType = deviceType,
                            deviceName = deviceName,
                            userAgent = userAgent.trim(),
                            proxyType = proxyType,
                            proxyHost = proxyHost.trim(),
                            proxyPort = proxyPort.trim(),
                            proxyUsername = proxyUser.trim(),
                            proxyPassword = proxyPass,
                            proxyRotation = proxyRotation,
                            timezone = timezone,
                            language = language,
                            resolution = resolution,
                            canvasNoise = canvasNoise,
                            webglEnabled = webglEnabled,
                            audioNoise = audioNoise,
                            fontMasking = fontMasking,
                            webrtcPolicy = webrtcPolicy,
                            geolocation = geolocation.trim(),
                            cpuCores = cpuCores,
                            ramSize = ramSize,
                            touchSupport = touchSupport,
                            mobileEmulation = mobileEmulation,
                            startupUrl = startupUrl.trim().ifBlank { "about:blank" },
                            notes = notes,
                            fingerprint = fingerprintJson,
                            tags = tagsArray,
                            extensions = existingProfile?.extensions ?: "[]",
                            cookies = cookiesJson,
                            profilePassword = profilePassword.ifBlank { existingProfile?.profilePassword.orEmpty() },
                            lastUsed = existingProfile?.lastUsed ?: 0L,
                            createdAt = existingProfile?.createdAt ?: System.currentTimeMillis()
                        )
                        onSave(entity, isEdit)
                    },
                    modifier = Modifier.weight(1f).testTag("save_profile_btn")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isEdit) "Update" else "Save Profile")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCookiesDialog) {
        var input by remember { mutableStateOf(cookiesJson) }
        AlertDialog(
            onDismissRequest = { showCookiesDialog = false },
            title = { Text("Import Cookies JSON") },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    minLines = 5,
                    maxLines = 10,
                    placeholder = { Text("[{\"name\":\"session\",\"value\":\"...\"}]") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    try {
                        JSONArray(input)
                        cookiesJson = input
                        showCookiesDialog = false
                        onNotify("Cookies imported", "success")
                    } catch (_: Exception) {
                        onNotify("Invalid JSON array", "error")
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCookiesDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDropdown(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.find { it.first == value }?.second ?: value

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label, maxLines = 1) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (key, title) ->
                DropdownMenuItem(
                    text = { Text(title) },
                    onClick = {
                        onSelect(key)
                        expanded = false
                    }
                )
            }
        }
    }
}
