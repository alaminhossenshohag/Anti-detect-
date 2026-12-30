package com.example.ui.screens

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ProfileEntity
import com.example.data.ProxyEntity
import com.example.data.SessionEntity
import com.example.ui.ActiveBrowserSession
import com.example.ui.AppPage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.TatsuyoCard
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TatsuyoCyan
import com.example.ui.theme.TatsuyoDanger
import com.example.ui.theme.TatsuyoInfo
import com.example.ui.theme.TatsuyoPurple
import com.example.ui.theme.TatsuyoSuccess
import com.example.ui.theme.TatsuyoWarning

@Composable
fun DashboardScreen(
    profiles: List<ProfileEntity>,
    proxies: List<ProxyEntity>,
    activeSessions: List<ActiveBrowserSession>,
    sessionHistory: List<SessionEntity>,
    uptimeMinutes: Long,
    onCreateProfile: () -> Unit,
    onNavigate: (AppPage) -> Unit
) {
    val context = LocalContext.current
    val workingProxies = remember(proxies) { proxies.count { it.status == "working" } }
    val cpuCores = remember { Runtime.getRuntime().availableProcessors() }
    val memoryPercent = remember {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        if (am != null) {
            am.getMemoryInfo(info)
            if (info.totalMem > 0) (((info.totalMem - info.availMem) * 100) / info.totalMem).toInt() else 0
        } else 0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCreateProfile,
                    modifier = Modifier.weight(1f).testTag("dashboard_create_profile_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Create Profile", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onNavigate(AppPage.PROXY_MANAGER) },
                    modifier = Modifier.weight(1f).testTag("dashboard_proxies_btn")
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Proxies", maxLines = 1)
                }
            }
        }

        // 2x3 Stats Grid mirroring dashboard stats
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Total Profiles", profiles.size.toString(), Icons.Default.Group, TatsuyoCyan, Modifier.weight(1f))
                    StatCard("Active Sessions", activeSessions.size.toString(), Icons.Default.Computer, TatsuyoSuccess, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("Working Proxies", workingProxies.toString(), Icons.Default.Shield, TatsuyoInfo, Modifier.weight(1f))
                    StatCard("Uptime", "${uptimeMinutes}m", Icons.Default.Schedule, TatsuyoPurple, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("CPU Cores", cpuCores.toString(), Icons.Default.Memory, TatsuyoWarning, Modifier.weight(1f))
                    StatCard("Memory Used", "$memoryPercent%", Icons.Default.BarChart, TatsuyoDanger, Modifier.weight(1f))
                }
            }
        }

        // Recent Launches card
        item {
            TatsuyoCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recent Launches",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = { onNavigate(AppPage.SESSIONS) }) {
                        Text("View All", color = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (sessionHistory.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Default.PlayArrow,
                        title = "No Recent Launches",
                        subtitle = "Create a profile and tap Launch to start an isolated session."
                    )
                } else {
                    sessionHistory.take(8).forEachIndexed { index, session ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.profileName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${session.proxyUsed.ifBlank { "Direct" }} • ${formatTimestamp(session.startedAt)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(session.status)
                        }
                    }
                }
            }
        }

        if (activeSessions.isNotEmpty()) {
            item {
                Text(
                    text = "Active Browser Sessions",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(activeSessions, key = { it.sessionId }) { session ->
                TatsuyoCard(borderColor = TatsuyoCyan.copy(alpha = 0.4f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                session.profile.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                session.currentUrl,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        StatusBadge("running")
                    }
                }
            }
        }
    }
}
