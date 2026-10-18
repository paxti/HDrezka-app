package com.paxti.hdrezkaapp.models

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.paxti.hdrezkaapp.db.BookmarkEntity
import com.paxti.hdrezkaapp.db.BookmarksDAO
import com.paxti.hdrezkaapp.db.ViewingEntity
import com.paxti.hdrezkaapp.db.ViewingsDAO
import com.paxti.hdrezkaapp.db.WatchLaterDAO
import com.paxti.hdrezkaapp.db.WatchLaterEntity

@Database(entities = [WatchLaterEntity::class, BookmarkEntity::class, ViewingEntity::class], version = 3)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchLaterDAO(): WatchLaterDAO?
    abstract fun bookmarkDAO(): BookmarksDAO?
    abstract fun viewingsDAO(): ViewingsDAO?

    companion object {
        private var INSTANCE: AppDatabase? = null

        // Explicit migration so adding viewings doesn't hit fallbackToDestructiveMigration and wipe bookmarks/history
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ViewingEntity` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`filmId` INTEGER NOT NULL, `filmLink` TEXT, `title` TEXT, `origTitle` TEXT, `year` TEXT, " +
                            "`isSeries` INTEGER NOT NULL, `season` TEXT NOT NULL, `episode` TEXT NOT NULL, `rating` INTEGER, " +
                            "`watchedAt` TEXT NOT NULL, `positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, " +
                            "`synced` INTEGER NOT NULL)"
                )
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            if (INSTANCE === null) {
                INSTANCE = Room.databaseBuilder(context.getApplicationContext(), AppDatabase::class.java, "local_db_1")
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
            }
            return INSTANCE!!
        }

        fun clearDatabase(context: Context) {
            val db = getDatabase(context)
            try {
                db.bookmarkDAO()?.clearAll()
                db.watchLaterDAO()?.clearAll()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}