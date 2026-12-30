package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TatsuyoDao {
    // Profiles
    @Query("SELECT * FROM profiles ORDER BY updated_at DESC")
    fun getAllProfilesFlow(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY updated_at DESC")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ProfileEntity)

    @Update
    suspend fun updateProfile(profile: ProfileEntity)

    @Query("UPDATE profiles SET last_used = :timestamp, updated_at = :timestamp WHERE id = :id")
    suspend fun updateProfileLastUsed(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteProfile(id: String)

    @Query("DELETE FROM profiles")
    suspend fun clearProfiles()

    // Proxies
    @Query("SELECT * FROM proxies ORDER BY updated_at DESC")
    fun getAllProxiesFlow(): Flow<List<ProxyEntity>>

    @Query("SELECT * FROM proxies ORDER BY updated_at DESC")
    suspend fun getAllProxies(): List<ProxyEntity>

    @Query("SELECT * FROM proxies WHERE id = :id LIMIT 1")
    suspend fun getProxyById(id: String): ProxyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProxy(proxy: ProxyEntity)

    @Update
    suspend fun updateProxy(proxy: ProxyEntity)

    @Query("DELETE FROM proxies WHERE id = :id")
    suspend fun deleteProxy(id: String)

    @Query("DELETE FROM proxies")
    suspend fun clearProxies()

    // Proxy groups
    @Query("SELECT * FROM proxy_groups ORDER BY created_at DESC")
    fun getProxyGroupsFlow(): Flow<List<ProxyGroupEntity>>

    @Query("SELECT * FROM proxy_groups ORDER BY created_at DESC")
    suspend fun getProxyGroups(): List<ProxyGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProxyGroup(group: ProxyGroupEntity)

    @Query("DELETE FROM proxy_groups")
    suspend fun clearProxyGroups()

    // Sessions
    @Query("SELECT * FROM sessions ORDER BY started_at DESC LIMIT :limit")
    fun getSessionHistoryFlow(limit: Int = 50): Flow<List<SessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Query("UPDATE sessions SET ended_at = :endedAt, status = 'ended', duration = (:endedAt - started_at) / 1000 WHERE session_id = :sessionId")
    suspend fun endSession(sessionId: String, endedAt: Long = System.currentTimeMillis())

    @Query("UPDATE sessions SET ended_at = :endedAt, status = 'ended', duration = (:endedAt - started_at) / 1000 WHERE status = 'active'")
    suspend fun endAllActiveSessions(endedAt: Long = System.currentTimeMillis())

    // Logs
    @Query("SELECT * FROM logs ORDER BY created_at DESC LIMIT :limit")
    fun getLogsFlow(limit: Int = 200): Flow<List<LogEntity>>

    @Insert
    suspend fun insertLog(log: LogEntity)

    @Query("DELETE FROM logs")
    suspend fun clearLogs()

    // Bookmarks
    @Query("SELECT * FROM bookmarks ORDER BY created_at DESC")
    fun getBookmarksFlow(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY created_at DESC")
    suspend fun getBookmarks(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    // Notes
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updated_at DESC")
    fun getNotesFlow(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY pinned DESC, updated_at DESC")
    suspend fun getNotes(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity)

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    @Query("DELETE FROM notes")
    suspend fun clearNotes()

    // Scheduled tasks
    @Query("SELECT * FROM scheduled_tasks ORDER BY created_at DESC")
    fun getScheduledTasksFlow(): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks ORDER BY created_at DESC")
    suspend fun getScheduledTasks(): List<ScheduledTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduledTask(task: ScheduledTaskEntity)

    @Update
    suspend fun updateScheduledTask(task: ScheduledTaskEntity)

    @Query("DELETE FROM scheduled_tasks WHERE id = :id")
    suspend fun deleteScheduledTask(id: String)

    @Query("DELETE FROM scheduled_tasks")
    suspend fun clearScheduledTasks()

    // Settings
    @Query("SELECT * FROM settings")
    fun getSettingsFlow(): Flow<List<SettingEntity>>

    @Query("SELECT * FROM settings")
    suspend fun getSettings(): List<SettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetting(setting: SettingEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaultSetting(setting: SettingEntity)

    // Analytics
    @Insert
    suspend fun insertAnalyticsEvent(event: AnalyticsEntity)

    @Query("SELECT * FROM analytics ORDER BY created_at DESC LIMIT 50")
    fun getRecentAnalyticsFlow(): Flow<List<AnalyticsEntity>>

    @Query("SELECT COUNT(*) FROM analytics WHERE event_type = :type")
    fun countAnalyticsByTypeFlow(type: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM analytics WHERE event_type = 'session_started' AND created_at >= :startOfDay")
    fun countTodayLaunchesFlow(startOfDay: Long): Flow<Int>
}
