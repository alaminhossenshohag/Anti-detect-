package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppPage
import com.example.ui.TatsuyoViewModel
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.BrowserSessionScreen
import com.example.ui.screens.CreateProfileScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DnsLeakScreen
import com.example.ui.screens.FingerprintTesterScreen
import com.example.ui.screens.IpCheckerScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.ProxyManagerScreen
import com.example.ui.screens.SchedulerScreen
import com.example.ui.screens.SessionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TatsuyoAntiTheme
import com.example.ui.theme.TatsuyoBgPrimary
import com.example.ui.theme.TatsuyoCyan
import com.example.ui.theme.TatsuyoPurple
import com.example.ui.theme.TatsuyoSuccess
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: TatsuyoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            TatsuyoAntiTheme(themeMode = settings["theme"] ?: "dark") {
                TatsuyoAntiApp(viewModel)
            }
        }
    }
}

private data class DrawerNavItem(val page: AppPage, val icon: ImageVector, val badgeCount: Int = 0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TatsuyoAntiApp(vm: TatsuyoViewModel) {
    val currentPage by vm.currentPage.collectAsStateWithLifecycle()
    val profiles by vm.profiles.collectAsStateWithLifecycle()
    val proxies by vm.proxies.collectAsStateWithLifecycle()
    val activeSessions by vm.activeSessions.collectAsStateWithLifecycle()
    val focusedSessionId by vm.focusedSessionId.collectAsStateWithLifecycle()
    val sessionHistory by vm.sessionHistory.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val tasks by vm.scheduledTasks.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val recentAnalytics by vm.recentAnalytics.collectAsStateWithLifecycle()
    val totalLaunches by vm.totalLaunches.collectAsStateWithLifecycle()
    val todayLaunches by vm.todayLaunches.collectAsStateWithLifecycle()
    val profilesCreated by vm.profilesCreated.collectAsStateWithLifecycle()
    val proxiesChecked by vm.proxiesChecked.collectAsStateWithLifecycle()
    val editingProfile by vm.editingProfile.collectAsStateWithLifecycle()
    val ipInfo by vm.ipInfo.collectAsStateWithLifecycle()
    val ipLoading by vm.ipLoading.collectAsStateWithLifecycle()
    val dnsResult by vm.dnsResult.collectAsStateWithLifecycle()
    val dnsLoading by vm.dnsLoading.collectAsStateWithLifecycle()
    val fpTestResult by vm.fpTestResult.collectAsStateWithLifecycle()
    val checkingProxyIds by vm.checkingProxyIds.collectAsStateWithLifecycle()
    val checkingAllProxies by vm.checkingAllProxies.collectAsStateWithLifecycle()
    val profileProxyStatus by vm.profileProxyCheckStatus.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.toasts.collect { event ->
            snackbarHostState.showSnackbar(event.message)
        }
    }

    if (currentPage != AppPage.DASHBOARD) {
        BackHandler {
            if (drawerState.isOpen) {
                scope.launch { drawerState.close() }
            } else {
                vm.navigateTo(AppPage.DASHBOARD)
            }
        }
    }

    val brandName = settings["brand_name"]?.ifBlank { "Tatsuyo Anti" } ?: "Tatsuyo Anti"

    val navSections = remember(profiles.size, activeSessions.size) {
        listOf(
            "Main" to listOf(
                DrawerNavItem(AppPage.DASHBOARD, Icons.Default.Dashboard),
                DrawerNavItem(AppPage.PROFILES, Icons.Default.Group, profiles.size),
                DrawerNavItem(AppPage.CREATE_PROFILE, Icons.Default.AddCircle),
                DrawerNavItem(AppPage.SESSIONS, Icons.Default.Computer, activeSessions.size)
            ),
            "Proxy" to listOf(
                DrawerNavItem(AppPage.PROXY_MANAGER, Icons.Default.Shield),
                DrawerNavItem(AppPage.IP_CHECKER, Icons.Default.Language),
                DrawerNavItem(AppPage.DNS_LEAK, Icons.Default.Warning)
            ),
            "Fingerprint" to listOf(
                DrawerNavItem(AppPage.FINGERPRINT_TESTER, Icons.Default.Fingerprint)
            ),
            "Tools" to listOf(
                DrawerNavItem(AppPage.BOOKMARKS, Icons.Default.Bookmark),
                DrawerNavItem(AppPage.NOTES, Icons.Default.Description),
                DrawerNavItem(AppPage.SCHEDULER, Icons.Default.Schedule),
                DrawerNavItem(AppPage.ANALYTICS, Icons.Default.BarChart),
                DrawerNavItem(AppPage.LOGS, Icons.Default.Terminal)
            ),
            "System" to listOf(
                DrawerNavItem(AppPage.SETTINGS, Icons.Default.Settings)
            )
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.width(280.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 18.dp)
                ) {
                    // Sidebar Brand Header matching original
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(listOf(TatsuyoCyan, TatsuyoPurple))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = brandName.take(1).uppercase(),
                                color = TatsuyoBgPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = brandName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "BROWSER MANAGER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(8.dp))

                    navSections.forEach { (sectionTitle, items) ->
                        Text(
                            text = sectionTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 4.dp)
                        )
                        items.forEach { item ->
                            val selected = currentPage == item.page
                            NavigationDrawerItem(
                                label = { Text(item.page.title, maxLines = 1) },
                                icon = { Icon(item.icon, contentDescription = item.page.title) },
                                badge = if (item.badgeCount > 0) {
                                    {
                                        Badge(containerColor = TatsuyoCyan, contentColor = TatsuyoBgPrimary) {
                                            Text(item.badgeCount.toString())
                                        }
                                    }
                                } else null,
                                selected = selected,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    if (item.page == AppPage.CREATE_PROFILE) vm.openCreateProfile(null)
                                    else vm.navigateTo(item.page)
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = TatsuyoCyan.copy(alpha = 0.12f),
                                    selectedIconColor = TatsuyoCyan,
                                    selectedTextColor = TatsuyoCyan,
                                    unselectedContainerColor = Color.Transparent
                                ),
                                modifier = Modifier.padding(vertical = 1.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("v2.0.0 • Native Android", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        Text("●", color = TatsuyoSuccess)
                    }
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = when (currentPage) {
                                    AppPage.CREATE_PROFILE -> if (editingProfile != null) "Edit Profile" else "Create Profile"
                                    else -> currentPage.title
                                },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                        }
                    },
                    actions = {
                        if (activeSessions.isNotEmpty() && currentPage != AppPage.BROWSER) {
                            IconButton(onClick = { vm.navigateTo(AppPage.BROWSER) }) {
                                BadgedBox(badge = {
                                    Badge(containerColor = TatsuyoCyan, contentColor = TatsuyoBgPrimary) {
                                        Text(activeSessions.size.toString())
                                    }
                                }) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = "Active browser")
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                if (currentPage != AppPage.BROWSER) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        val navColors = NavigationBarItemDefaults.colors(
                            selectedIconColor = TatsuyoCyan,
                            selectedTextColor = TatsuyoCyan,
                            indicatorColor = TatsuyoCyan.copy(alpha = 0.14f)
                        )
                        NavigationBarItem(
                            selected = currentPage == AppPage.DASHBOARD,
                            onClick = { vm.navigateTo(AppPage.DASHBOARD) },
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                            label = { Text("Home", maxLines = 1) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = currentPage == AppPage.PROFILES || currentPage == AppPage.CREATE_PROFILE,
                            onClick = { vm.navigateTo(AppPage.PROFILES) },
                            icon = { Icon(Icons.Default.Group, contentDescription = "Profiles") },
                            label = { Text("Profiles", maxLines = 1) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = currentPage == AppPage.PROXY_MANAGER,
                            onClick = { vm.navigateTo(AppPage.PROXY_MANAGER) },
                            icon = { Icon(Icons.Default.Shield, contentDescription = "Proxies") },
                            label = { Text("Proxies", maxLines = 1) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = currentPage == AppPage.SESSIONS,
                            onClick = { vm.navigateTo(AppPage.SESSIONS) },
                            icon = { Icon(Icons.Default.Computer, contentDescription = "Sessions") },
                            label = { Text("Sessions", maxLines = 1) },
                            colors = navColors
                        )
                        NavigationBarItem(
                            selected = currentPage !in listOf(AppPage.DASHBOARD, AppPage.PROFILES, AppPage.CREATE_PROFILE, AppPage.PROXY_MANAGER, AppPage.SESSIONS),
                            onClick = { scope.launch { drawerState.open() } },
                            icon = { Icon(Icons.Default.Menu, contentDescription = "All tools") },
                            label = { Text("Tools", maxLines = 1) },
                            colors = navColors
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentPage) {
                    AppPage.DASHBOARD -> DashboardScreen(
                        profiles = profiles,
                        proxies = proxies,
                        activeSessions = activeSessions,
                        sessionHistory = sessionHistory,
                        uptimeMinutes = vm.getAppUptimeMinutes(),
                        onCreateProfile = { vm.openCreateProfile(null) },
                        onNavigate = vm::navigateTo
                    )
                    AppPage.PROFILES -> ProfilesScreen(
                        profiles = profiles,
                        onCreateProfile = { vm.openCreateProfile(null) },
                        onEditProfile = { vm.openCreateProfile(it) },
                        onLaunchProfile = { vm.launchProfile(it) },
                        onDuplicateProfile = vm::duplicateProfile,
                        onDeleteProfile = vm::deleteProfile,
                        onBulkCreate = vm::bulkCreateProfiles,
                        onExportJson = { vm.exportProfilesJson() },
                        onImportJson = vm::importProfilesJson,
                        onNotify = vm::notify
                    )
                    AppPage.CREATE_PROFILE -> CreateProfileScreen(
                        existingProfile = editingProfile,
                        proxyCheckStatus = profileProxyStatus,
                        onCheckProxy = vm::checkProxyInline,
                        onSave = vm::saveProfile,
                        onCancel = { vm.navigateTo(AppPage.PROFILES) },
                        onNotify = vm::notify
                    )
                    AppPage.PROXY_MANAGER -> ProxyManagerScreen(
                        proxies = proxies,
                        checkingIds = checkingProxyIds,
                        checkingAll = checkingAllProxies,
                        onAddProxy = vm::addProxyFromLine,
                        onAddMultiple = vm::addMultipleProxies,
                        onCheckProxy = vm::checkSingleProxy,
                        onCheckAll = vm::checkAllProxies,
                        onDeleteProxy = vm::deleteProxy,
                        onExportText = vm::exportProxiesText,
                        onNotify = vm::notify
                    )
                    AppPage.SESSIONS -> SessionsScreen(
                        activeSessions = activeSessions,
                        history = sessionHistory,
                        onOpenSession = vm::openActiveSession,
                        onRestartSession = vm::restartSession,
                        onStopSession = vm::stopSession,
                        onStopAll = vm::stopAllSessions
                    )
                    AppPage.BROWSER -> {
                        val focused = activeSessions.find { it.sessionId == focusedSessionId } ?: activeSessions.firstOrNull()
                        BrowserSessionScreen(
                            session = focused,
                            onUpdatePageInfo = vm::updateSessionPageInfo,
                            onStopSession = vm::stopSession,
                            onNotify = vm::notify
                        )
                    }
                    AppPage.IP_CHECKER -> IpCheckerScreen(
                        ipInfo = ipInfo,
                        loading = ipLoading,
                        proxies = proxies,
                        onCheckIp = vm::checkCurrentIp
                    )
                    AppPage.DNS_LEAK -> DnsLeakScreen(
                        dnsResult = dnsResult,
                        loading = dnsLoading,
                        proxies = proxies,
                        onRunTest = vm::runDnsLeakTest
                    )
                    AppPage.FINGERPRINT_TESTER -> FingerprintTesterScreen(
                        result = fpTestResult,
                        onRunTest = vm::runFingerprintTest
                    )
                    AppPage.BOOKMARKS -> BookmarksScreen(
                        bookmarks = bookmarks,
                        onAdd = vm::addBookmark,
                        onOpen = vm::openUrlInBrowser,
                        onDelete = vm::deleteBookmark
                    )
                    AppPage.NOTES -> NotesScreen(
                        notes = notes,
                        onCreate = vm::createNote,
                        onUpdate = vm::updateNote,
                        onDelete = vm::deleteNote
                    )
                    AppPage.SCHEDULER -> SchedulerScreen(
                        tasks = tasks,
                        profiles = profiles,
                        onCreate = vm::createScheduledTask,
                        onToggle = vm::toggleScheduledTask,
                        onDelete = vm::deleteScheduledTask
                    )
                    AppPage.ANALYTICS -> AnalyticsScreen(
                        totalLaunches = totalLaunches,
                        todayLaunches = todayLaunches,
                        profilesCreated = profilesCreated,
                        proxiesChecked = proxiesChecked,
                        recentEvents = recentAnalytics
                    )
                    AppPage.LOGS -> LogsScreen(
                        logs = logs,
                        onClearLogs = vm::clearLogs
                    )
                    AppPage.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onSave = vm::saveSettings,
                        onCreateBackup = vm::createBackupJson,
                        onRestoreBackup = vm::restoreBackupJson,
                        onNotify = vm::notify
                    )
                }
            }
        }
    }
}
