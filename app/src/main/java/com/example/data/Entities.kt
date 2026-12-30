package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled",
    @ColumnInfo(name = "browser_type") val browserType: String = "chrome",
    @ColumnInfo(name = "device_type") val deviceType: String = "desktop",
    @ColumnInfo(name = "device_name") val deviceName: String = "",
    @ColumnInfo(name = "user_agent") val userAgent: String = "",
    @ColumnInfo(name = "proxy_type") val proxyType: String = "none",
    @ColumnInfo(name = "proxy_host") val proxyHost: String = "",
    @ColumnInfo(name = "proxy_port") val proxyPort: String = "",
    @ColumnInfo(name = "proxy_username") val proxyUsername: String = "",
    @ColumnInfo(name = "proxy_password") val proxyPassword: String = "",
    @ColumnInfo(name = "proxy_rotation") val proxyRotation: Boolean = false,
    val timezone: String = "America/New_York",
    val language: String = "en-US",
    val resolution: String = "1920x1080",
    @ColumnInfo(name = "canvas_noise") val canvasNoise: Boolean = false,
    @ColumnInfo(name = "webgl_enabled") val webglEnabled: Boolean = true,
    @ColumnInfo(name = "audio_noise") val audioNoise: Boolean = false,
    @ColumnInfo(name = "font_masking") val fontMasking: Boolean = false,
    @ColumnInfo(name = "webrtc_policy") val webrtcPolicy: String = "default",
    val geolocation: String = "",
    @ColumnInfo(name = "cpu_cores") val cpuCores: Int = 4,
    @ColumnInfo(name = "ram_size") val ramSize: Int = 8,
    @ColumnInfo(name = "touch_support") val touchSupport: Boolean = false,
    @ColumnInfo(name = "mobile_emulation") val mobileEmulation: Boolean = false,
    @ColumnInfo(name = "startup_url") val startupUrl: String = "about:blank",
    val notes: String = "",
    val fingerprint: String = "{}",
    val tags: String = "[]",
    val extensions: String = "[]",
    val cookies: String = "[]",
    @ColumnInfo(name = "profile_password") val profilePassword: String = "",
    @ColumnInfo(name = "last_used") val lastUsed: Long = 0L,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "proxies")
data class ProxyEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val type: String = "http",
    val host: String = "",
    val port: String = "",
    val username: String = "",
    val password: String = "",
    val status: String = "unchecked",
    val latency: Int = 0,
    val country: String = "",
    val city: String = "",
    val isp: String = "",
    @ColumnInfo(name = "real_ip") val realIp: String = "",
    @ColumnInfo(name = "group_id") val groupId: String = "",
    @ColumnInfo(name = "last_checked") val lastChecked: Long = 0L,
    @ColumnInfo(name = "success_count") val successCount: Int = 0,
    @ColumnInfo(name = "fail_count") val failCount: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "proxy_groups")
data class ProxyGroupEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    @ColumnInfo(name = "rotation_interval") val rotationInterval: Int = 300,
    @ColumnInfo(name = "rotation_active") val rotationActive: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "profile_id") val profileId: String,
    @ColumnInfo(name = "profile_name") val profileName: String,
    @ColumnInfo(name = "session_id") val sessionId: String,
    @ColumnInfo(name = "proxy_used") val proxyUsed: String = "",
    @ColumnInfo(name = "started_at") val startedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "ended_at") val endedAt: Long = 0L,
    val duration: Long = 0L,
    val status: String = "active",
    val notes: String = ""
)

@Entity(tableName = "logs")
data class LogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: String = "info",
    val message: String,
    @ColumnInfo(name = "profile_id") val profileId: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(name = "profile_id") val profileId: String = "",
    val title: String,
    val url: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String = "",
    val color: String = "#64ffda",
    val pinned: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_tasks")
data class ScheduledTaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    @ColumnInfo(name = "profile_id") val profileId: String = "",
    val action: String = "launch",
    @ColumnInfo(name = "schedule_type") val scheduleType: String = "once",
    @ColumnInfo(name = "schedule_value") val scheduleValue: String = "",
    val enabled: Boolean = true,
    @ColumnInfo(name = "last_run") val lastRun: Long = 0L,
    @ColumnInfo(name = "next_run") val nextRun: Long = 0L,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String = ""
)

@Entity(tableName = "analytics")
data class AnalyticsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "event_type") val eventType: String,
    @ColumnInfo(name = "event_data") val eventData: String = "{}",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)
