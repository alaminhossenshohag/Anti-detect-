package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProfileEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusBadge
import com.example.ui.components.TatsuyoCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.TatsuyoBgPrimary
import com.example.ui.theme.TatsuyoCyan
import com.example.ui.theme.TatsuyoDanger
import kotlinx.coroutines.launch
import org.json.JSONArray
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfilesScreen(
    profiles: List<ProfileEntity>,
    onCreateProfile: () -> Unit,
    onEditProfile: (ProfileEntity) -> Unit,
    onLaunchProfile: (ProfileEntity) -> Unit,
    onDuplicateProfile: (String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onBulkCreate: (Int, String, String) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onNotify: (String, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var isCompactList by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ProfileEntity?>(null) }

    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val filtered = remember(profiles, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) profiles
        else profiles.filter {
            it.name.lowercase().contains(q) ||
                it.tags.lowercase().contains(q) ||
                it.deviceType.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search profiles...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("profile_search_input")
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onCreateProfile,
                    modifier = Modifier.testTag("profiles_create_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
                OutlinedButton(
                    onClick = { showBulkDialog = true },
                    modifier = Modifier.testTag("profiles_bulk_btn")
                ) {
                    Text("Bulk")
                }
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.testTag("profiles_import_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Import", modifier = Modifier.size(16.dp))
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val json = onExportJson()
                            clipboard.setText(AnnotatedString(json))
                            onNotify("Profiles JSON copied to clipboard", "success")
                        }
                    },
                    modifier = Modifier.testTag("profiles_export_btn")
                ) {
                    Icon(Icons.Default.Upload, contentDescription = "Export", modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { isCompactList = !isCompactList }) {
                    Icon(
                        imageVector = if (isCompactList) Icons.Default.GridView else Icons.AutoMirrored.Filled.ViewList,
                        contentDescription = "Toggle view"
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Group,
                    title = "No Profiles Yet",
                    subtitle = "Create your first browser profile to get started",
                    action = {
                        Button(onClick = onCreateProfile) { Text("Create Profile") }
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { profile ->
                val avatarColor = AvatarPalette[abs(profile.id.hashCode()) % AvatarPalette.size]
                val hasProxy = profile.proxyType != "none" && profile.proxyHost.isNotBlank()
                val tags = remember(profile.tags) {
                    try {
                        val arr = JSONArray(profile.tags)
                        List(arr.length()) { arr.optString(it) }.filter { it.isNotBlank() }
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                TatsuyoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(if (isCompactList) 36.dp else 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.name.take(1).uppercase().ifBlank { "?" },
                                color = TatsuyoBgPrimary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.deviceType.replaceFirstChar { it.uppercase() }} • ${profile.resolution} • ${if (profile.lastUsed > 0) formatTimestamp(profile.lastUsed) else "Never"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        StatusBadge(if (hasProxy) "proxy" else "direct")
                    }

                    if (!isCompactList && tags.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tags.take(4).forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = TatsuyoCyan.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TatsuyoCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onLaunchProfile(profile) },
                            modifier = Modifier.testTag("launch_profile_${profile.id}")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Launch")
                        }
                        OutlinedButton(onClick = { onEditProfile(profile) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { onDuplicateProfile(profile.id) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Clone")
                        }
                        IconButton(onClick = { pendingDelete = profile }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = TatsuyoDanger)
                        }
                    }
                }
            }
        }
    }

    if (showBulkDialog) {
        var countText by remember { mutableStateOf("5") }
        var baseName by remember { mutableStateOf("Profile") }
        var deviceType by remember { mutableStateOf("desktop") }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showBulkDialog = false },
            title = { Text("Bulk Create Profiles") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = countText,
                        onValueChange = { countText = it.filter(Char::isDigit) },
                        label = { Text("Number of Profiles (1-50)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = baseName,
                        onValueChange = { baseName = it },
                        label = { Text("Base Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(
                            value = deviceType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Device Type") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            listOf("desktop", "mobile", "mobile-ios", "tablet").forEach { dt ->
                                DropdownMenuItem(
                                    text = { Text(dt) },
                                    onClick = { deviceType = dt; expanded = false }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val count = countText.toIntOrNull() ?: 5
                    onBulkCreate(count, baseName, deviceType)
                    showBulkDialog = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showBulkDialog = false }) { Text("Cancel") } }
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Profiles JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste exported JSON array") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onImportJson(jsonInput)
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { showImportDialog = false }) { Text("Cancel") } }
        )
    }

    pendingDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Profile") },
            text = { Text("Delete \"${p.name}\"? This cannot be undone.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteProfile(p.id)
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}
