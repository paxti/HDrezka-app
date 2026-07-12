package com.paxti.hdrezkaapp.models

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.paxti.hdrezkaapp.db.BookmarkEntity
import com.paxti.hdrezkaapp.db.BookmarksDAO
import com.paxti.hdrezkaapp.db.WatchLaterDAO
import com.paxti.hdrezkaapp.db.WatchLaterEntity

@Database(entities = [WatchLaterEntity::class, BookmarkEntity::class], version = 4)
abstract class AppDatabase : RoomDatabase() {
    abstract fun watchLaterDAO(): WatchLaterDAO?
    abstract fun bookmarkDAO(): BookmarksDAO?

    companion object {
        private var INSTANCE: AppDatabase? = null

        // Adds the persisted last-watched translator so "continue watching" resumes with the
        // voice the user was actually watching (not the site's default active translator).
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE WatchLaterEntity ADD COLUMN lastVoiceId TEXT")
            }
        }

        // Adds TMDB enrichment columns so the TV home "История" row can render TMDB artwork
        // (backdrop for series, poster for movies) for entries watched via the Ember screen.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE WatchLaterEntity ADD COLUMN tmdbId INTEGER")
                database.execSQL("ALTER TABLE WatchLaterEntity ADD COLUMN tmdbIsSeries INTEGER")
                database.execSQL("ALTER TABLE WatchLaterEntity ADD COLUMN tmdbPosterUrl TEXT")
                database.execSQL("ALTER TABLE WatchLaterEntity ADD COLUMN tmdbBackdropUrl TEXT")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            if (INSTANCE === null) {
                INSTANCE = Room.databaseBuilder(context.getApplicationContext(), AppDatabase::class.java, "local_db_1")
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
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