package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

class TatsuyoRepository(private val dao: TatsuyoDao) {

    val profilesFlow: Flow<List<ProfileEntity>> = dao.getAllProfilesFlow()
    val proxiesFlow: Flow<List<ProxyEntity>> = dao.getAllProxiesFlow()
    val proxyGroupsFlow: Flow<List<ProxyGroupEntity>> = dao.getProxyGroupsFlow()
    val sessionsFlow: Flow<List<SessionEntity>> = dao.getSessionHistoryFlow(50)
    val logsFlow: Flow<List<LogEntity>> = dao.getLogsFlow(200)
    val bookmarksFlow: Flow<List<BookmarkEntity>> = dao.getBookmarksFlow()
    val notesFlow: Flow<List<NoteEntity>> = dao.getNotesFlow()
    val scheduledTasksFlow: Flow<List<ScheduledTaskEntity>> = dao.getScheduledTasksFlow()
    val settingsFlow: Flow<Map<String, String>> = dao.getSettingsFlow().map { list ->
        val merged = TatsuyoDatabase.DEFAULT_SETTINGS.toMutableMap()
        list.forEach { merged[it.key] = it.value }
        merged
    }

    val recentAnalyticsFlow: Flow<List<AnalyticsEntity>> = dao.getRecentAnalyticsFlow()
    val totalLaunchesFlow: Flow<Int> = dao.countAnalyticsByTypeFlow("session_started")
    val profilesCreatedFlow: Flow<Int> = dao.countAnalyticsByTypeFlow("profile_created")
    val proxiesCheckedFlow: Flow<Int> = dao.countAnalyticsByTypeFlow("proxy_checked")
    val todayLaunchesFlow: Flow<Int>
        get() = dao.countTodayLaunchesFlow(startOfTodayMillis())

    suspend fun initializeDefaults() {
        TatsuyoDatabase.DEFAULT_SETTINGS.forEach { (key, value) ->
            dao.insertDefaultSetting(SettingEntity(key, value))
        }
        // Clean up stale active sessions from previous process deaths
        dao.endAllActiveSessions()
    }

    // --- Profiles ---
    suspend fun getProfileById(id: String): ProfileEntity? = dao.getProfileById(id)

    suspend fun createProfile(profile: ProfileEntity): String {
        val id = profile.id.ifBlank { UUID.randomUUID().toString() }
        val now = System.currentTimeMillis()
        dao.insertProfile(profile.copy(id = id, createdAt = now, updatedAt = now))
        trackEvent("profile_created")
        addLog("info", "Profile created: ${profile.name}", id)
        return id
    }

    suspend fun updateProfile(profile: ProfileEntity) {
        dao.updateProfile(profile.copy(updatedAt = System.currentTimeMillis()))
        addLog("info", "Profile updated: ${profile.name}", profile.id)
    }

    suspend fun deleteProfile(id: String) {
        dao.deleteProfile(id)
        addLog("info", "Profile deleted: $id")
    }

    suspend fun duplicateProfile(id: String): String? {
        val source = dao.getProfileById(id) ?: return null
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            name = "${source.name} (Copy)",
            lastUsed = 0L,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        dao.insertProfile(copy)
        trackEvent("profile_created")
        addLog("info", "Profile duplicated: ${copy.name}", copy.id)
        return copy.id
    }

    suspend fun markProfileLaunched(id: String) {
        dao.updateProfileLastUsed(id)
    }

    suspend fun exportProfilesJson(ids: Set<String> = emptySet()): String {
        val all = dao.getAllProfiles()
        val selected = if (ids.isEmpty()) all else all.filter { it.id in ids }
        val arr = JSONArray()
        selected.forEach { arr.put(profileToJson(it)) }
        return arr.toString(2)
    }

    suspend fun importProfilesJson(jsonString: String): Int {
        val trimmed = jsonString.trim()
        val arr = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONArray().put(JSONObject(trimmed))
        var count = 0
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val entity = jsonToProfile(obj).copy(
                id = UUID.randomUUID().toString(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            dao.insertProfile(entity)
            count++
        }
        if (count > 0) {
            trackEvent("profile_created", """{"imported":$count}""")
            addLog("info", "Imported $count profile(s) from JSON")
        }
        return count
    }

    // --- Proxies ---
    suspend fun getAllProxies(): List<ProxyEntity> = dao.getAllProxies()
    suspend fun getProxyById(id: String): ProxyEntity? = dao.getProxyById(id)

    suspend fun addProxy(proxy: ProxyEntity): String {
        val id = proxy.id.ifBlank { UUID.randomUUID().toString() }
        val now = System.currentTimeMillis()
        dao.insertProxy(proxy.copy(id = id, createdAt = now, updatedAt = now))
        trackEvent("proxy_added")
        return id
    }

    suspend fun updateProxy(proxy: ProxyEntity) {
        dao.updateProxy(proxy.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProxy(id: String) {
        dao.deleteProxy(id)
    }

    suspend fun createProxyGroup(name: String, rotationInterval: Int = 300) {
        dao.insertProxyGroup(ProxyGroupEntity(name = name, rotationInterval = rotationInterval))
    }

    // --- Sessions ---
    suspend fun startSession(profile: ProfileEntity, sessionId: String) {
        val proxyStr = if (profile.proxyType != "none" && profile.proxyHost.isNotBlank()) {
            "${profile.proxyType}://${profile.proxyHost}:${profile.proxyPort}"
        } else ""
        dao.insertSession(
            SessionEntity(
                profileId = profile.id,
                profileName = profile.name,
                sessionId = sessionId,
                proxyUsed = proxyStr,
                status = "active"
            )
        )
        dao.updateProfileLastUsed(profile.id)
        trackEvent("session_started", """{"profile":"${profile.name.replace("\"", "")}"}""")
        addLog("info", "Browser launched: ${profile.name}", profile.id)
    }

    suspend fun endSession(sessionId: String) {
        dao.endSession(sessionId)
        addLog("info", "Browser session stopped: ${sessionId.take(8)}")
    }

    suspend fun endAllSessions() {
        dao.endAllActiveSessions()
        addLog("info", "All browser sessions stopped")
    }

    // --- Logs ---
    suspend fun addLog(level: String, message: String, profileId: String = "") {
        dao.insertLog(LogEntity(level = level, message = message, profileId = profileId))
    }

    suspend fun clearLogs() {
        dao.clearLogs()
    }

    // --- Bookmarks ---
    suspend fun addBookmark(title: String, url: String, profileId: String = "") {
        dao.insertBookmark(BookmarkEntity(title = title, url = url, profileId = profileId))
        addLog("info", "Bookmark added: $title")
    }

    suspend fun deleteBookmark(id: String) {
        dao.deleteBookmark(id)
    }

    // --- Notes ---
    suspend fun createNote(title: String, content: String, color: String) {
        dao.insertNote(NoteEntity(title = title, content = content, color = color))
    }

    suspend fun updateNote(note: NoteEntity) {
        dao.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNote(id: String) {
        dao.deleteNote(id)
    }

    // --- Scheduler ---
    suspend fun createScheduledTask(task: ScheduledTaskEntity) {
        dao.insertScheduledTask(task)
        addLog("info", "Scheduled task created: ${task.name}")
    }

    suspend fun updateScheduledTask(task: ScheduledTaskEntity) {
        dao.updateScheduledTask(task)
    }

    suspend fun deleteScheduledTask(id: String) {
        dao.deleteScheduledTask(id)
    }

    // --- Settings ---
    suspend fun updateSettings(values: Map<String, String>) {
        values.forEach { (k, v) -> dao.upsertSetting(SettingEntity(k, v)) }
        addLog("info", "Settings updated")
    }

    // --- Analytics ---
    suspend fun trackEvent(eventType: String, eventData: String = "{}") {
        dao.insertAnalyticsEvent(AnalyticsEntity(eventType = eventType, eventData = eventData))
    }

    // --- Backup & Restore ---
    suspend fun createBackupJson(): String {
        val root = JSONObject()
        root.put("version", "2.0.0")
        root.put("timestamp", System.currentTimeMillis())

        val data = JSONObject()
        data.put("profiles", JSONArray().apply { dao.getAllProfiles().forEach { put(profileToJson(it)) } })
        data.put("proxies", JSONArray().apply { dao.getAllProxies().forEach { put(proxyToJson(it)) } })
        data.put("bookmarks", JSONArray().apply { dao.getBookmarks().forEach { put(bookmarkToJson(it)) } })
        data.put("notes", JSONArray().apply { dao.getNotes().forEach { put(noteToJson(it)) } })
        data.put("scheduledTasks", JSONArray().apply { dao.getScheduledTasks().forEach { put(taskToJson(it)) } })
        data.put("settings", JSONObject().apply { dao.getSettings().forEach { put(it.key, it.value) } })
        root.put("data", data)
        return root.toString(2)
    }

    suspend fun restoreBackupJson(jsonString: String) {
        val root = JSONObject(jsonString)
        val data = root.optJSONObject("data") ?: throw IllegalArgumentException("Invalid backup format")

        dao.clearProfiles()
        dao.clearProxies()
        dao.clearProxyGroups()
        dao.clearBookmarks()
        dao.clearNotes()
        dao.clearScheduledTasks()

        data.optJSONArray("profiles")?.let { arr ->
            for (i in 0 until arr.length()) dao.insertProfile(jsonToProfile(arr.getJSONObject(i)))
        }
        data.optJSONArray("proxies")?.let { arr ->
            for (i in 0 until arr.length()) dao.insertProxy(jsonToProxy(arr.getJSONObject(i)))
        }
        data.optJSONArray("bookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.insertBookmark(
                    BookmarkEntity(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        profileId = o.optString("profile_id", ""),
                        title = o.optString("title", "Untitled"),
                        url = o.optString("url", "")
                    )
                )
            }
        }
        data.optJSONArray("notes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.insertNote(
                    NoteEntity(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        title = o.optString("title", "Untitled"),
                        content = o.optString("content", ""),
                        color = o.optString("color", "#64ffda"),
                        pinned = o.optInt("pinned", 0) == 1
                    )
                )
            }
        }
        data.optJSONArray("scheduledTasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                dao.insertScheduledTask(
                    ScheduledTaskEntity(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        name = o.optString("name", "Task"),
                        profileId = o.optString("profile_id", ""),
                        action = o.optString("action", "launch"),
                        scheduleType = o.optString("schedule_type", "once"),
                        scheduleValue = o.optString("schedule_value", ""),
                        enabled = o.optInt("enabled", 1) == 1
                    )
                )
            }
        }
        data.optJSONObject("settings")?.let { s ->
            val keys = s.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                dao.upsertSetting(SettingEntity(k, s.optString(k, "")))
            }
        }
        addLog("info", "Backup restored successfully")
    }

    private fun startOfTodayMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun profileToJson(p: ProfileEntity) = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("browser_type", p.browserType)
        put("device_type", p.deviceType)
        put("device_name", p.deviceName)
        put("user_agent", p.userAgent)
        put("proxy_type", p.proxyType)
        put("proxy_host", p.proxyHost)
        put("proxy_port", p.proxyPort)
        put("proxy_username", p.proxyUsername)
        put("proxy_password", p.proxyPassword)
        put("proxy_rotation", if (p.proxyRotation) 1 else 0)
        put("timezone", p.timezone)
        put("language", p.language)
        put("resolution", p.resolution)
        put("canvas_noise", if (p.canvasNoise) 1 else 0)
        put("webgl_enabled", if (p.webglEnabled) 1 else 0)
        put("audio_noise", if (p.audioNoise) 1 else 0)
        put("font_masking", if (p.fontMasking) 1 else 0)
        put("webrtc_policy", p.webrtcPolicy)
        put("geolocation", p.geolocation)
        put("cpu_cores", p.cpuCores)
        put("ram_size", p.ramSize)
        put("touch_support", if (p.touchSupport) 1 else 0)
        put("mobile_emulation", if (p.mobileEmulation) 1 else 0)
        put("startup_url", p.startupUrl)
        put("notes", p.notes)
        put("fingerprint", p.fingerprint)
        put("tags", p.tags)
        put("extensions", p.extensions)
        put("cookies", p.cookies)
        put("profile_password", p.profilePassword)
    }

    private fun jsonToProfile(o: JSONObject) = ProfileEntity(
        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
        name = o.optString("name", "Imported Profile"),
        browserType = o.optString("browser_type", "chrome"),
        deviceType = o.optString("device_type", "desktop"),
        deviceName = o.optString("device_name", ""),
        userAgent = o.optString("user_agent", o.optString("userAgent", "")),
        proxyType = o.optString("proxy_type", "none"),
        proxyHost = o.optString("proxy_host", ""),
        proxyPort = o.optString("proxy_port", ""),
        proxyUsername = o.optString("proxy_username", ""),
        proxyPassword = o.optString("proxy_password", ""),
        proxyRotation = o.optInt("proxy_rotation", 0) == 1,
        timezone = o.optString("timezone", "America/New_York"),
        language = o.optString("language", "en-US"),
        resolution = o.optString("resolution", "1920x1080"),
        canvasNoise = o.optInt("canvas_noise", 0) == 1,
        webglEnabled = o.optInt("webgl_enabled", 1) == 1,
        audioNoise = o.optInt("audio_noise", 0) == 1,
        fontMasking = o.optInt("font_masking", 0) == 1,
        webrtcPolicy = o.optString("webrtc_policy", "default"),
        geolocation = o.optString("geolocation", ""),
        cpuCores = o.optInt("cpu_cores", 4),
        ramSize = o.optInt("ram_size", 8),
        touchSupport = o.optInt("touch_support", 0) == 1,
        mobileEmulation = o.optInt("mobile_emulation", 0) == 1,
        startupUrl = o.optString("startup_url", "about:blank"),
        notes = o.optString("notes", ""),
        fingerprint = o.optString("fingerprint", "{}"),
        tags = o.optString("tags", "[]"),
        extensions = o.optString("extensions", "[]"),
        cookies = o.optString("cookies", "[]"),
        profilePassword = o.optString("profile_password", "")
    )

    private fun proxyToJson(p: ProxyEntity) = JSONObject().apply {
        put("id", p.id)
        put("type", p.type)
        put("host", p.host)
        put("port", p.port)
        put("username", p.username)
        put("password", p.password)
        put("status", p.status)
        put("latency", p.latency)
        put("country", p.country)
        put("city", p.city)
        put("isp", p.isp)
        put("real_ip", p.realIp)
        put("group_id", p.groupId)
    }

    private fun jsonToProxy(o: JSONObject) = ProxyEntity(
        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
        type = o.optString("type", "http"),
        host = o.optString("host", ""),
        port = o.optString("port", ""),
        username = o.optString("username", ""),
        password = o.optString("password", ""),
        status = o.optString("status", "unchecked"),
        latency = o.optInt("latency", 0),
        country = o.optString("country", ""),
        city = o.optString("city", ""),
        isp = o.optString("isp", ""),
        realIp = o.optString("real_ip", ""),
        groupId = o.optString("group_id", "")
    )

    private fun bookmarkToJson(b: BookmarkEntity) = JSONObject().apply {
        put("id", b.id)
        put("profile_id", b.profileId)
        put("title", b.title)
        put("url", b.url)
    }

    private fun noteToJson(n: NoteEntity) = JSONObject().apply {
        put("id", n.id)
        put("title", n.title)
        put("content", n.content)
        put("color", n.color)
        put("pinned", if (n.pinned) 1 else 0)
    }

    private fun taskToJson(t: ScheduledTaskEntity) = JSONObject().apply {
        put("id", t.id)
        put("name", t.name)
        put("profile_id", t.profileId)
        put("action", t.action)
        put("schedule_type", t.scheduleType)
        put("schedule_value", t.scheduleValue)
        put("enabled", if (t.enabled) 1 else 0)
    }
}
