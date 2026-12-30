package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AnalyticsEntity
import com.example.data.BookmarkEntity
import com.example.data.LogEntity
import com.example.data.NoteEntity
import com.example.data.ProfileEntity
import com.example.data.ScheduledTaskEntity
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatCard
import com.example.ui.components.TatsuyoCard
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TatsuyoCyan
import com.example.ui.theme.TatsuyoDanger
import com.example.ui.theme.TatsuyoInfo
import com.example.ui.theme.TatsuyoPurple
import com.example.ui.theme.TatsuyoSuccess
import com.example.ui.theme.TatsuyoWarning
import kotlinx.coroutines.launch

@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    onAdd: (String, String) -> Unit,
    onOpen: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Bookmark")
            }
        }
        if (bookmarks.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Default.Bookmark, "No Bookmarks Yet", "Save frequently visited sites for quick launch.")
            }
        } else {
            items(bookmarks, key = { it.id }) { b ->
                TatsuyoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(b.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(b.url, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = TatsuyoCyan, maxLines = 1)
                        }
                        IconButton(onClick = { onOpen(b.url, b.title) }) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = "Open bookmark", tint = TatsuyoCyan)
                        }
                        IconButton(onClick = { onDelete(b.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete bookmark", tint = TatsuyoDanger)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("https://") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Bookmark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(url, { url = it }, label = { Text("URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onAdd(title, url); showAdd = false }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    onCreate: (String, String, String) -> Unit,
    onUpdate: (NoteEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<NoteEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(onClick = { showCreate = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Note")
            }
        }
        if (notes.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Default.Description, "No Notes Yet", "Keep color-coded notes for your profiles and proxies.")
            }
        } else {
            items(notes, key = { it.id }) { n ->
                val accent = parseHexColor(n.color)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(n.title, style = MaterialTheme.typography.titleMedium, color = accent, modifier = Modifier.weight(1f))
                            IconButton(onClick = { editing = n }) { Icon(Icons.Default.Edit, contentDescription = "Edit note") }
                            IconButton(onClick = { onDelete(n.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = TatsuyoDanger) }
                        }
                        if (n.content.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(n.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(formatTimestamp(n.updatedAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var color by remember { mutableStateOf("#64ffda") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(content, { content = it }, label = { Text("Content") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    SimpleDropdown(
                        "Color", color,
                        listOf("#64ffda" to "Cyan", "#7c3aed" to "Purple", "#f59e0b" to "Yellow", "#ef4444" to "Red", "#10b981" to "Green", "#3b82f6" to "Blue"),
                        { color = it }
                    )
                }
            },
            confirmButton = { Button(onClick = { onCreate(title, content, color); showCreate = false }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    editing?.let { note ->
        var content by remember(note) { mutableStateOf(note.content) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Edit: ${note.title}") },
            text = {
                OutlinedTextField(content, { content = it }, label = { Text("Content") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = { onUpdate(note.copy(content = content)); editing = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SchedulerScreen(
    tasks: List<ScheduledTaskEntity>,
    profiles: List<ProfileEntity>,
    onCreate: (name: String, profileId: String, action: String, type: String, value: String) -> Unit,
    onToggle: (ScheduledTaskEntity, Boolean) -> Unit,
    onDelete: (String) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(onClick = { showCreate = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Schedule")
            }
        }
        if (tasks.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Default.Schedule, "No Scheduled Tasks", "Plan launch/stop routines for your browser profiles.")
            }
        } else {
            items(tasks, key = { it.id }) { t ->
                val profileName = profiles.find { it.id == t.profileId }?.name ?: "All Profiles"
                TatsuyoCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("$profileName • ${t.action.uppercase()} • ${t.scheduleType}: ${t.scheduleValue.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = t.enabled, onCheckedChange = { onToggle(t, it) })
                        IconButton(onClick = { onDelete(t.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = TatsuyoDanger)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var profileId by remember { mutableStateOf("") }
        var action by remember { mutableStateOf("launch") }
        var type by remember { mutableStateOf("once") }
        var value by remember { mutableStateOf("09:00") }
        val profileOptions = listOf("" to "All Profiles") + profiles.map { it.id to it.name }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Scheduled Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Task Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SimpleDropdown("Profile", profileId, profileOptions, { profileId = it })
                    SimpleDropdown("Action", action, listOf("launch" to "Launch Browser", "stop" to "Stop Browser"), { action = it })
                    SimpleDropdown("Schedule Type", type, listOf("once" to "Once", "daily" to "Daily", "weekly" to "Weekly", "interval" to "Interval"), { type = it })
                    OutlinedTextField(value, { value = it }, label = { Text("Schedule Value") }, placeholder = { Text("09:00 or every 30min") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onCreate(name, profileId, action, type, value); showCreate = false }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AnalyticsScreen(
    totalLaunches: Int,
    todayLaunches: Int,
    profilesCreated: Int,
    proxiesChecked: Int,
    recentEvents: List<AnalyticsEntity>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Total Launches", totalLaunches.toString(), Icons.Default.BarChart, TatsuyoCyan, Modifier.weight(1f))
                    StatCard("Today", todayLaunches.toString(), Icons.Default.Today, TatsuyoSuccess, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Profiles Created", profilesCreated.toString(), Icons.Default.Group, TatsuyoPurple, Modifier.weight(1f))
                    StatCard("Proxies Checked", proxiesChecked.toString(), Icons.Default.Shield, TatsuyoInfo, Modifier.weight(1f))
                }
            }
        }
        item {
            Text("Recent Activity", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        if (recentEvents.isEmpty()) {
            item {
                TatsuyoCard { Text("No activity yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        } else {
            items(recentEvents.take(30), key = { it.id }) { e ->
                TatsuyoCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(e.eventType, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelLarge, color = TatsuyoCyan)
                        Text(formatTimestamp(e.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (e.eventData != "{}") {
                        Spacer(Modifier.height(4.dp))
                        Text(e.eventData, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun LogsScreen(
    logs: List<LogEntity>,
    onClearLogs: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            OutlinedButton(onClick = onClearLogs) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = TatsuyoDanger, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear Logs", color = TatsuyoDanger)
            }
        }
        if (logs.isEmpty()) {
            item {
                EmptyStatePanel(Icons.Default.Description, "No Logs", "System events and browser launches will appear here.")
            }
        } else {
            items(logs, key = { it.id }) { l ->
                val color = when (l.level.lowercase()) {
                    "error" -> TatsuyoDanger
                    "warn", "warning" -> TatsuyoWarning
                    else -> TatsuyoInfo
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("[${l.level.uppercase()}]", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, color = color)
                            Text(formatTimestamp(l.createdAt), fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(l.message, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: Map<String, String>,
    onSave: (Map<String, String>) -> Unit,
    onCreateBackup: suspend () -> String,
    onRestoreBackup: (String) -> Unit,
    onNotify: (String, String) -> Unit
) {
    var brandName by remember(settings) { mutableStateOf(settings["brand_name"] ?: "Tatsuyo Anti") }
    var theme by remember(settings) { mutableStateOf(settings["theme"] ?: "dark") }
    var defaultBrowser by remember(settings) { mutableStateOf(settings["default_browser"] ?: "chrome") }
    var maxSessions by remember(settings) { mutableStateOf(settings["max_concurrent_sessions"] ?: "10") }
    var proxyTimeout by remember(settings) { mutableStateOf(settings["proxy_timeout"] ?: "10000") }
    var autoBackup by remember(settings) { mutableStateOf((settings["auto_backup"] ?: "1") == "1") }
    var showRestore by remember { mutableStateOf(false) }

    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TatsuyoCard {
                Text("General", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(brandName, { brandName = it }, label = { Text("Brand Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                SimpleDropdown("Theme", theme, listOf("dark" to "Dark", "darker" to "Darker", "midnight" to "Midnight Blue"), { theme = it })
                Spacer(Modifier.height(10.dp))
                SimpleDropdown("Default Browser", defaultBrowser, listOf("chrome" to "Google Chrome", "firefox" to "Firefox", "edge" to "Microsoft Edge"), { defaultBrowser = it })
                Spacer(Modifier.height(10.dp))
                SimpleDropdown("Max Concurrent Sessions", maxSessions, listOf("1" to "1", "3" to "3", "5" to "5", "10" to "10", "20" to "20"), { maxSessions = it })
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(proxyTimeout, { proxyTimeout = it.filter(Char::isDigit) }, label = { Text("Proxy Timeout (ms)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Auto Backup", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    Switch(checked = autoBackup, onCheckedChange = { autoBackup = it })
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onSave(
                            mapOf(
                                "brand_name" to brandName.ifBlank { "Tatsuyo Anti" },
                                "theme" to theme,
                                "default_browser" to defaultBrowser,
                                "max_concurrent_sessions" to maxSessions,
                                "proxy_timeout" to proxyTimeout.ifBlank { "10000" },
                                "auto_backup" to if (autoBackup) "1" else "0"
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save Settings")
                }
            }
        }

        item {
            TatsuyoCard {
                Text("Backup & Restore", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val json = onCreateBackup()
                                clipboard.setText(AnnotatedString(json))
                                onNotify("Full backup JSON copied to clipboard", "success")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Create Backup") }
                    OutlinedButton(onClick = { showRestore = true }, modifier = Modifier.weight(1f)) {
                        Text("Restore")
                    }
                }
            }
        }

        item {
            TatsuyoCard {
                Text("About", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text("Tatsuyo Anti Browser v2.0.0", style = MaterialTheme.typography.bodyMedium, color = TatsuyoCyan)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Native Android port of the Tatsuyo Anti Browser profile manager, powered by Room SQLite, OkHttp proxy checks, FingerprintEngine, and isolated anti-detection WebView sessions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showRestore) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRestore = false },
            title = { Text("Restore Backup JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Paste backup JSON (replaces existing data)") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { onRestoreBackup(jsonInput); showRestore = false }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { showRestore = false }) { Text("Cancel") } }
        )
    }
}
