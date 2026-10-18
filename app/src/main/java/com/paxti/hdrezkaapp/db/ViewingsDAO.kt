package com.paxti.hdrezkaapp.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ViewingsDAO {
    @Query("SELECT * FROM viewingEntity WHERE filmId = :filmId AND season = :season AND episode = :episode LIMIT 1")
    fun find(filmId: Int, season: String, episode: String): ViewingEntity?

    @Query("SELECT * FROM viewingEntity WHERE synced = 0 ORDER BY id")
    fun getUnsynced(): List<ViewingEntity>

    @Insert
    fun insert(viewing: ViewingEntity): Long

    @Query("UPDATE viewingEntity SET synced = 1 WHERE id IN (:ids)")
    fun markSynced(ids: List<Long>)
}
