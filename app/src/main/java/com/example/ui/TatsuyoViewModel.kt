package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnalyticsEntity
import com.example.data.BookmarkEntity
import com.example.data.LogEntity
import com.example.data.NoteEntity
import com.example.data.ProfileEntity
import com.example.data.ProxyEntity
import com.example.data.ProxyGroupEntity
import com.example.data.ScheduledTaskEntity
import com.example.data.SessionEntity
import com.example.data.TatsuyoDatabase
import com.example.data.TatsuyoRepository
import com.example.engine.DnsLeakResult
import com.example.engine.FingerprintEngine
import com.example.engine.FingerprintTestResult
import com.example.engine.IpInfoResult
import com.example.engine.ProxyManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppPage(val title: String, val section: String) {
    DASHBOARD("Dashboard", "Main"),
    PROFILES("Profiles", "Main"),
    CREATE_PROFILE("Create Profile", "Main"),
    SESSIONS("Sessions", "Main"),
    PROXY_MANAGER("Proxy Manager", "Proxy"),
    IP_CHECKER("IP Checker", "Proxy"),
    DNS_LEAK("DNS Leak Test", "Proxy"),
    FINGERPRINT_TESTER("FP Tester", "Fingerprint"),
    BOOKMARKS("Bookmarks", "Tools"),
    NOTES("Notes", "Tools"),
    SCHEDULER("Scheduler", "Tools"),
    ANALYTICS("Analytics", "Tools"),
    LOGS("Logs", "Tools"),
    SETTINGS("Settings", "System"),
    BROWSER("Browser Session", "Active")
}

data class ActiveBrowserSession(
    val sessionId: String,
    val profile: ProfileEntity,
    val startTimeMs: Long = System.currentTimeMillis(),
    val currentUrl: String = profile.startupUrl.ifBlank { "https://httpbin.org/headers" },
    val currentTitle: String = profile.name,
    val reloadNonce: Int = 0
)

data class ToastEvent(val message: String, val type: String = "info")

class TatsuyoViewModel(application: Application) : AndroidViewModel(application) {

    private val db = TatsuyoDatabase.getInstance(application)
    val repo = TatsuyoRepository(db.dao())

    private val appStartMs = System.currentTimeMillis()

    // Reactive database state
    val profiles: StateFlow<List<ProfileEntity>> = repo.profilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val proxies: StateFlow<List<ProxyEntity>> = repo.proxiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val proxyGroups: StateFlow<List<ProxyGroupEntity>> = repo.proxyGroupsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessionHistory: StateFlow<List<SessionEntity>> = repo.sessionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<LogEntity>> = repo.logsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = repo.bookmarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repo.notesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduledTasks: StateFlow<List<ScheduledTaskEntity>> = repo.scheduledTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<Map<String, String>> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TatsuyoDatabase.DEFAULT_SETTINGS)

    val recentAnalytics: StateFlow<List<AnalyticsEntity>> = repo.recentAnalyticsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalLaunches: StateFlow<Int> = repo.totalLaunchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val todayLaunches: StateFlow<Int> = repo.todayLaunchesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val profilesCreated: StateFlow<Int> = repo.profilesCreatedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val proxiesChecked: StateFlow<Int> = repo.proxiesCheckedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Navigation & active session
    private val _currentPage = MutableStateFlow(AppPage.DASHBOARD)
    val currentPage: StateFlow<AppPage> = _currentPage.asStateFlow()

    private val _editingProfile = MutableStateFlow<ProfileEntity?>(null)
    val editingProfile: StateFlow<ProfileEntity?> = _editingProfile.asStateFlow()

    private val _activeSessions = MutableStateFlow<List<ActiveBrowserSession>>(emptyList())
    val activeSessions: StateFlow<List<ActiveBrowserSession>> = _activeSessions.asStateFlow()

    private val _focusedSessionId = MutableStateFlow<String?>(null)
    val focusedSessionId: StateFlow<String?> = _focusedSessionId.asStateFlow()

    // Tool results
    private val _ipInfo = MutableStateFlow<IpInfoResult?>(null)
    val ipInfo: StateFlow<IpInfoResult?> = _ipInfo.asStateFlow()
    private val _ipLoading = MutableStateFlow(false)
    val ipLoading: StateFlow<Boolean> = _ipLoading.asStateFlow()

    private val _dnsResult = MutableStateFlow<DnsLeakResult?>(null)
    val dnsResult: StateFlow<DnsLeakResult?> = _dnsResult.asStateFlow()
    private val _dnsLoading = MutableStateFlow(false)
    val dnsLoading: StateFlow<Boolean> = _dnsLoading.asStateFlow()

    private val _fpTestResult = MutableStateFlow<FingerprintTestResult?>(null)
    val fpTestResult: StateFlow<FingerprintTestResult?> = _fpTestResult.asStateFlow()

    private val _checkingProxyIds = MutableStateFlow<Set<String>>(emptySet())
    val checkingProxyIds: StateFlow<Set<String>> = _checkingProxyIds.asStateFlow()

    private val _checkingAllProxies = MutableStateFlow(false)
    val checkingAllProxies: StateFlow<Boolean> = _checkingAllProxies.asStateFlow()

    private val _profileProxyCheckStatus = MutableStateFlow<String?>(null)
    val profileProxyCheckStatus: StateFlow<String?> = _profileProxyCheckStatus.asStateFlow()

    private val _toasts = MutableSharedFlow<ToastEvent>()
    val toasts: SharedFlow<ToastEvent> = _toasts.asSharedFlow()

    init {
        viewModelScope.launch {
            repo.initializeDefaults()
        }
    }

    fun getAppUptimeMinutes(): Long = ((System.currentTimeMillis() - appStartMs) / 60_000L).coerceAtLeast(0L)

    fun notify(message: String, type: String = "info") {
        viewModelScope.launch {
            _toasts.emit(ToastEvent(message, type))
        }
    }

    fun navigateTo(page: AppPage) {
        if (page != AppPage.CREATE_PROFILE) {
            _editingProfile.value = null
            _profileProxyCheckStatus.value = null
        }
        _currentPage.value = page
    }

    fun openCreateProfile(profileToEdit: ProfileEntity? = null) {
        _editingProfile.value = profileToEdit
        _profileProxyCheckStatus.value = null
        _currentPage.value = AppPage.CREATE_PROFILE
    }

    // ============ PROFILES ============
    fun saveProfile(profile: ProfileEntity, isEdit: Boolean) {
        viewModelScope.launch {
            try {
                if (isEdit) {
                    repo.updateProfile(profile)
                    notify("Profile updated!", "success")
                } else {
                    repo.createProfile(profile)
                    notify("Profile created!", "success")
                }
                _editingProfile.value = null
                _currentPage.value = AppPage.PROFILES
            } catch (e: Exception) {
                notify("Save failed: ${e.message}", "error")
            }
        }
    }

    fun duplicateProfile(id: String) {
        viewModelScope.launch {
            val newId = repo.duplicateProfile(id)
            if (newId != null) notify("Profile duplicated!", "success")
            else notify("Profile not found", "error")
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            repo.deleteProfile(id)
            notify("Profile deleted", "success")
        }
    }

    fun bulkCreateProfiles(count: Int, baseName: String, deviceType: String) {
        viewModelScope.launch {
            val safeCount = count.coerceIn(1, 50)
            repeat(safeCount) { idx ->
                val fp = FingerprintEngine.generateFingerprint(deviceType)
                repo.createProfile(
                    ProfileEntity(
                        name = "${baseName.ifBlank { "Profile" }} #${idx + 1}",
                        deviceType = deviceType,
                        deviceName = fp.deviceName,
                        userAgent = fp.userAgent,
                        timezone = fp.timezone,
                        language = fp.language,
                        resolution = fp.screenResolution,
                        cpuCores = fp.hardwareConcurrency,
                        ramSize = fp.deviceMemory,
                        touchSupport = fp.touchSupport,
                        mobileEmulation = deviceType == "mobile" || deviceType == "mobile-ios" || deviceType == "tablet",
                        canvasNoise = true,
                        audioNoise = true,
                        webglEnabled = true,
                        geolocation = "${fp.geolocation.lat},${fp.geolocation.lng}",
                        fingerprint = fp.toJson(),
                        startupUrl = "https://httpbin.org/headers"
                    )
                )
            }
            notify("Created $safeCount profiles!", "success")
        }
    }

    suspend fun exportProfilesJson(ids: Set<String> = emptySet()): String = repo.exportProfilesJson(ids)

    fun importProfilesJson(rawJson: String) {
        viewModelScope.launch {
            try {
                val count = repo.importProfilesJson(rawJson)
                notify("Imported $count profile(s)", "success")
            } catch (e: Exception) {
                notify("Import failed: ${e.message}", "error")
            }
        }
    }

    fun checkProxyInline(type: String, host: String, port: String, user: String, pass: String) {
        if (host.isBlank() || port.isBlank()) {
            _profileProxyCheckStatus.value = "Enter host and port first"
            return
        }
        viewModelScope.launch {
            _profileProxyCheckStatus.value = "Checking..."
            val timeout = settings.value["proxy_timeout"]?.toLongOrNull() ?: 12000L
            val result = ProxyManager.checkProxy(
                ProxyEntity(type = type, host = host.trim(), port = port.trim(), username = user.trim(), password = pass),
                timeout
            )
            _profileProxyCheckStatus.value = if (result.working) {
                "Working! IP: ${result.realIp} | ${result.country.ifBlank { "OK" }} | ${result.latencyMs}ms"
            } else {
                "Failed: ${result.error}"
            }
        }
    }

    // ============ BROWSER SESSIONS ============
    fun launchProfile(profile: ProfileEntity, overrideUrl: String? = null) {
        viewModelScope.launch {
            val maxSessions = settings.value["max_concurrent_sessions"]?.toIntOrNull() ?: 10
            if (_activeSessions.value.size >= maxSessions) {
                notify("Max concurrent sessions ($maxSessions) reached", "warning")
                return@launch
            }
            val sessionId = UUID.randomUUID().toString()
            val targetUrl = overrideUrl?.takeIf { it.isNotBlank() }
                ?: profile.startupUrl.takeIf { it.isNotBlank() && it != "about:blank" }
                ?: "https://httpbin.org/headers"
            val session = ActiveBrowserSession(
                sessionId = sessionId,
                profile = profile,
                currentUrl = targetUrl,
                currentTitle = profile.name
            )
            _activeSessions.value = listOf(session) + _activeSessions.value
            _focusedSessionId.value = sessionId
            repo.startSession(profile, sessionId)
            _currentPage.value = AppPage.BROWSER
            notify("Launched: ${profile.name}", "success")
        }
    }

    fun openActiveSession(sessionId: String) {
        if (_activeSessions.value.any { it.sessionId == sessionId }) {
            _focusedSessionId.value = sessionId
            _currentPage.value = AppPage.BROWSER
        }
    }

    fun updateSessionPageInfo(sessionId: String, url: String, title: String) {
        _activeSessions.value = _activeSessions.value.map {
            if (it.sessionId == sessionId) it.copy(currentUrl = url, currentTitle = title.ifBlank { it.profile.name })
            else it
        }
    }

    fun restartSession(sessionId: String) {
        _activeSessions.value = _activeSessions.value.map {
            if (it.sessionId == sessionId) it.copy(reloadNonce = it.reloadNonce + 1)
            else it
        }
        notify("Session reloaded", "info")
    }

    fun stopSession(sessionId: String) {
        viewModelScope.launch {
            _activeSessions.value = _activeSessions.value.filterNot { it.sessionId == sessionId }
            repo.endSession(sessionId)
            if (_focusedSessionId.value == sessionId) {
                _focusedSessionId.value = _activeSessions.value.firstOrNull()?.sessionId
                if (_currentPage.value == AppPage.BROWSER) {
                    _currentPage.value = AppPage.SESSIONS
                }
            }
            notify("Browser session stopped", "success")
        }
    }

    fun stopAllSessions() {
        viewModelScope.launch {
            _activeSessions.value = emptyList()
            _focusedSessionId.value = null
            repo.endAllSessions()
            if (_currentPage.value == AppPage.BROWSER) {
                _currentPage.value = AppPage.SESSIONS
            }
            notify("All browser sessions stopped", "success")
        }
    }

    fun openUrlInBrowser(url: String, title: String) {
        val current = _activeSessions.value.firstOrNull()
        if (current != null) {
            _activeSessions.value = _activeSessions.value.map {
                if (it.sessionId == current.sessionId) it.copy(currentUrl = url, currentTitle = title, reloadNonce = it.reloadNonce + 1)
                else it
            }
            _focusedSessionId.value = current.sessionId
            _currentPage.value = AppPage.BROWSER
        } else {
            val defaultProfile = profiles.value.firstOrNull() ?: ProfileEntity(
                name = "Quick Browse",
                startupUrl = url,
                fingerprint = FingerprintEngine.generateFingerprint("mobile").toJson(),
                deviceType = "mobile"
            )
            launchProfile(defaultProfile, overrideUrl = url)
        }
    }

    // ============ PROXY MANAGER ============
    fun addProxyFromLine(type: String, line: String, host: String, port: String, user: String, pass: String) {
        viewModelScope.launch {
            val entity = if (line.isNotBlank()) {
                ProxyManager.parseProxyLine(line, type)
            } else if (host.isNotBlank() && port.isNotBlank()) {
                ProxyEntity(type = type, host = host.trim(), port = port.trim(), username = user.trim(), password = pass)
            } else null

            if (entity == null) {
                notify("Invalid proxy format. Use ip:port or ip:port:user:pass", "warning")
                return@launch
            }
            repo.addProxy(entity)
            notify("Proxy added!", "success")
        }
    }

    fun addMultipleProxies(type: String, rawText: String) {
        viewModelScope.launch {
            val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
            var added = 0
            lines.forEach { line ->
                val parsed = ProxyManager.parseProxyLine(line, type)
                if (parsed != null) {
                    repo.addProxy(parsed)
                    added++
                }
            }
            if (added > 0) notify("Added $added proxy(ies)!", "success")
            else notify("No valid proxies found", "warning")
        }
    }

    fun checkSingleProxy(proxy: ProxyEntity) {
        viewModelScope.launch {
            _checkingProxyIds.value = _checkingProxyIds.value + proxy.id
            val timeout = settings.value["proxy_timeout"]?.toLongOrNull() ?: 12000L
            val result = ProxyManager.checkProxy(proxy, timeout)
            repo.updateProxy(
                proxy.copy(
                    status = if (result.working) "working" else "failed",
                    latency = result.latencyMs,
                    country = result.country,
                    city = result.city,
                    isp = result.isp,
                    realIp = result.realIp,
                    lastChecked = System.currentTimeMillis(),
                    successCount = if (result.working) proxy.successCount + 1 else proxy.successCount,
                    failCount = if (!result.working) proxy.failCount + 1 else proxy.failCount
                )
            )
            repo.trackEvent("proxy_checked")
            _checkingProxyIds.value = _checkingProxyIds.value - proxy.id
            if (result.working) {
                notify("Working: ${result.realIp} (${result.latencyMs}ms)", "success")
            } else {
                notify("Failed: ${result.error}", "error")
            }
        }
    }

    fun checkAllProxies() {
        if (_checkingAllProxies.value) return
        viewModelScope.launch {
            val list = repo.getAllProxies()
            if (list.isEmpty()) {
                notify("No proxies to check", "warning")
                return@launch
            }
            _checkingAllProxies.value = true
            notify("Checking ${list.size} proxies...", "info")
            val timeout = settings.value["proxy_timeout"]?.toLongOrNull() ?: 12000L
            var working = 0
            for (proxy in list) {
                _checkingProxyIds.value = _checkingProxyIds.value + proxy.id
                val res = ProxyManager.checkProxy(proxy, timeout)
                if (res.working) working++
                repo.updateProxy(
                    proxy.copy(
                        status = if (res.working) "working" else "failed",
                        latency = res.latencyMs,
                        country = res.country,
                        city = res.city,
                        isp = res.isp,
                        realIp = res.realIp,
                        lastChecked = System.currentTimeMillis(),
                        successCount = if (res.working) proxy.successCount + 1 else proxy.successCount,
                        failCount = if (!res.working) proxy.failCount + 1 else proxy.failCount
                    )
                )
                repo.trackEvent("proxy_checked")
                _checkingProxyIds.value = _checkingProxyIds.value - proxy.id
            }
            _checkingAllProxies.value = false
            notify("Check complete: $working/${list.size} working", "success")
        }
    }

    fun deleteProxy(id: String) {
        viewModelScope.launch {
            repo.deleteProxy(id)
            notify("Proxy deleted", "success")
        }
    }

    fun exportProxiesText(): String = proxies.value.joinToString("\n") { ProxyManager.formatProxyLine(it) }

    // ============ NETWORK TOOLS ============
    fun checkCurrentIp(proxy: ProxyEntity? = null) {
        viewModelScope.launch {
            _ipLoading.value = true
            val timeout = settings.value["proxy_timeout"]?.toLongOrNull() ?: 12000L
            val result = ProxyManager.checkCurrentIp(proxy, timeout)
            _ipInfo.value = result
            _ipLoading.value = false
            if (result.error == null) notify("IP check complete", "success")
            else notify("IP check error: ${result.error}", "error")
        }
    }

    fun runDnsLeakTest(proxy: ProxyEntity? = null) {
        viewModelScope.launch {
            _dnsLoading.value = true
            val timeout = settings.value["proxy_timeout"]?.toLongOrNull() ?: 12000L
            val result = ProxyManager.dnsLeakTest(proxy, timeout)
            _dnsResult.value = result
            _dnsLoading.value = false
            notify(
                if (result.secure) "DNS test: No leaks detected" else "DNS test: Issue detected",
                if (result.secure) "success" else "error"
            )
        }
    }

    fun runFingerprintTest(deviceType: String = "desktop") {
        val result = FingerprintEngine.runFingerprintTest(deviceType)
        _fpTestResult.value = result
        notify("FP Test: Score ${result.validation.score}/100", if (result.validation.score >= 70) "success" else "warning")
    }

    // ============ BOOKMARKS / NOTES / SCHEDULER / LOGS ============
    fun addBookmark(title: String, url: String) {
        if (title.isBlank() || url.isBlank()) return
        val normalizedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        viewModelScope.launch {
            repo.addBookmark(title.trim(), normalizedUrl.trim())
            notify("Bookmark added!", "success")
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch {
            repo.deleteBookmark(id)
            notify("Bookmark deleted", "success")
        }
    }

    fun createNote(title: String, content: String, color: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repo.createNote(title.trim(), content, color)
            notify("Note created!", "success")
        }
    }

    fun updateNote(note: NoteEntity) {
        viewModelScope.launch {
            repo.updateNote(note)
            notify("Note updated", "success")
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            repo.deleteNote(id)
            notify("Note deleted", "success")
        }
    }

    fun createScheduledTask(name: String, profileId: String, action: String, scheduleType: String, scheduleValue: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createScheduledTask(
                ScheduledTaskEntity(
                    name = name.trim(),
                    profileId = profileId,
                    action = action,
                    scheduleType = scheduleType,
                    scheduleValue = scheduleValue.trim()
                )
            )
            notify("Schedule created!", "success")
        }
    }

    fun toggleScheduledTask(task: ScheduledTaskEntity, enabled: Boolean) {
        viewModelScope.launch {
            repo.updateScheduledTask(task.copy(enabled = enabled))
        }
    }

    fun deleteScheduledTask(id: String) {
        viewModelScope.launch {
            repo.deleteScheduledTask(id)
            notify("Schedule deleted", "success")
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repo.clearLogs()
            notify("Logs cleared", "success")
        }
    }

    fun addLog(level: String, message: String) {
        viewModelScope.launch { repo.addLog(level, message) }
    }

    // ============ SETTINGS & BACKUP ============
    fun saveSettings(values: Map<String, String>) {
        viewModelScope.launch {
            repo.updateSettings(values)
            notify("Settings saved!", "success")
        }
    }

    suspend fun createBackupJson(): String = repo.createBackupJson()

    fun restoreBackupJson(rawJson: String) {
        viewModelScope.launch {
            try {
                repo.restoreBackupJson(rawJson)
                notify("Backup restored!", "success")
            } catch (e: Exception) {
                notify("Restore failed: ${e.message}", "error")
            }
        }
    }
}
