package id.laporin.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter fun fromStatus(s: TaskStatus): String = s.name
    @TypeConverter fun toStatus(s: String): TaskStatus = TaskStatus.valueOf(s)
}

@Database(entities = [Task::class, Meeting::class], version = 2, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun meetingDao(): MeetingDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `meetings` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`client` TEXT NOT NULL, `project` TEXT NOT NULL, `participants` TEXT NOT NULL, " +
                        "`startedAt` INTEGER NOT NULL, `transcript` TEXT NOT NULL, `notes` TEXT NOT NULL, " +
                        "`mom` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        @Volatile private var instance: AppDatabase? = null
        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "laporin.db")
                .addMigrations(MIGRATION_1_2)
                .build().also { instance = it }
        }
    }
}
