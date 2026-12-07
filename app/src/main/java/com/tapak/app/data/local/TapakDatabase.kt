package com.tapak.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.tapak.app.data.local.converter.TapakTypeConverters
import com.tapak.app.data.local.dao.HabitDao
import com.tapak.app.data.local.dao.HabitPhotoDao
import com.tapak.app.data.local.dao.TodoDao
import com.tapak.app.data.local.entity.HabitEntity
import com.tapak.app.data.local.entity.HabitLogEntity
import com.tapak.app.data.local.entity.HabitPhotoEntity
import com.tapak.app.data.local.entity.TodoEntity
import java.io.File

@Database(
  entities =
    [
      HabitEntity::class,
      HabitLogEntity::class,
      HabitPhotoEntity::class,
      TodoEntity::class,
    ],
  version = 2,
  exportSchema = false,
)
@TypeConverters(TapakTypeConverters::class)
abstract class TapakDatabase : RoomDatabase() {

  abstract fun habitDao(): HabitDao

  abstract fun habitPhotoDao(): HabitPhotoDao

  abstract fun todoDao(): TodoDao

  fun checkpointWal() {
    openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { cursor ->
      cursor.moveToFirst()
    }
  }

  companion object {
    const val DATABASE_NAME = "tapak.db"
    const val LEGACY_DATABASE_NAME = "gritflow.db"

    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `todos_new` (
              `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
              `title` TEXT NOT NULL,
              `description` TEXT NOT NULL,
              `dueDateEpochDay` INTEGER NOT NULL,
              `status` TEXT NOT NULL,
              `isCompleted` INTEGER NOT NULL,
              `priority` TEXT NOT NULL,
              `recurrenceRule` TEXT,
              `repeatWeekdaysMask` INTEGER NOT NULL,
              `repeatStartEpochDay` INTEGER,
              `repeatEndEpochDay` INTEGER,
              `reminderType` TEXT NOT NULL,
              `reminderHour` INTEGER NOT NULL,
              `reminderMinute` INTEGER NOT NULL,
              `reminderOffsetMinutes` INTEGER NOT NULL,
              `seriesParentId` INTEGER
            )
            """
              .trimIndent()
          )
          db.execSQL(
            """
            INSERT INTO `todos_new` (
              `id`, `title`, `description`, `dueDateEpochDay`, `status`, `isCompleted`,
              `priority`, `recurrenceRule`, `repeatWeekdaysMask`, `repeatStartEpochDay`,
              `repeatEndEpochDay`, `reminderType`, `reminderHour`, `reminderMinute`,
              `reminderOffsetMinutes`, `seriesParentId`
            )
            SELECT
              `id`, `title`, `description`, `dueDateEpochDay`,
              CASE
                WHEN `status` IN ('ON_GOING', 'SUCCESS', 'FAILED', 'SKIPPED') THEN `status`
                ELSE 'TO_DO'
              END,
              CASE WHEN `status` = 'SUCCESS' THEN 1 ELSE 0 END,
              `priority`, `recurrenceRule`, 0, NULL, NULL, 'OFF', 9, 0, 0, `seriesParentId`
            FROM `todos`
            """
              .trimIndent()
          )
          db.execSQL("DROP TABLE `todos`")
          db.execSQL("ALTER TABLE `todos_new` RENAME TO `todos`")
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_todos_dueDateEpochDay` ON `todos` (`dueDateEpochDay`)"
          )
          db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_status` ON `todos` (`status`)")
        }
      }

    @Volatile private var INSTANCE: TapakDatabase? = null

    fun getInstance(context: Context): TapakDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: run {
              migrateLegacyDatabaseFileIfPresent(context.applicationContext)
              Room.databaseBuilder(
                  context.applicationContext,
                  TapakDatabase::class.java,
                  DATABASE_NAME,
                )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                .also { INSTANCE = it }
            }
        }
    }

    private fun migrateLegacyDatabaseFileIfPresent(context: Context) {
      val target = context.getDatabasePath(DATABASE_NAME)
      val legacy = context.getDatabasePath(LEGACY_DATABASE_NAME)
      if (!target.exists() && legacy.exists()) {
        target.parentFile?.mkdirs()
        legacy.copyTo(target, overwrite = true)
        listOf("-wal", "-shm").forEach { suffix ->
          val sidecar = File(legacy.absolutePath + suffix)
          if (sidecar.exists()) {
            sidecar.copyTo(File(target.absolutePath + suffix), overwrite = true)
          }
        }
      }
    }

    fun closeInstance() {
      synchronized(this) {
        INSTANCE?.close()
        INSTANCE = null
      }
    }
  }
}
