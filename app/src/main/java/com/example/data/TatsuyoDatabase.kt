package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        ProxyEntity::class,
        ProxyGroupEntity::class,
        SessionEntity::class,
        LogEntity::class,
        BookmarkEntity::class,
        NoteEntity::class,
        ScheduledTaskEntity::class,
        SettingEntity::class,
        AnalyticsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TatsuyoDatabase : RoomDatabase() {
    abstract fun dao(): TatsuyoDao

    companion object {
        @Volatile
        private var INSTANCE: TatsuyoDatabase? = null

        val DEFAULT_SETTINGS = mapOf(
            "theme" to "dark",
            "auto_backup" to "1",
            "backup_interval" to "24",
            "proxy_timeout" to "10000",
            "check_update_on_start" to "1",
            "default_browser" to "chrome",
            "default_device" to "desktop",
            "default_proxy_type" to "none",
            "default_resolution" to "1920x1080",
            "default_timezone" to "America/New_York",
            "default_language" to "en-US",
            "brand_name" to "Tatsuyo Anti",
            "brand_color" to "#64ffda",
            "max_concurrent_sessions" to "10"
        )

        fun getInstance(context: Context): TatsuyoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TatsuyoDatabase::class.java,
                    "tatsuyo.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
