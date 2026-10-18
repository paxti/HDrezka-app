package com.paxti.hdrezkaapp.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A finished (or nearly finished) viewing with an optional 1–4 rating.
 * Acts as an outbox: rows with synced = false are pushed to the movie tracker backend later.
 * season/episode are empty strings for films so the (filmId, season, episode) lookup works with "=".
 */
@Entity
data class ViewingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "filmId") val filmId: Int,
    @ColumnInfo(name = "filmLink") val filmLink: String?,
    @ColumnInfo(name = "title") val title: String?,
    @ColumnInfo(name = "origTitle") val origTitle: String?,
    @ColumnInfo(name = "year") val year: String?,
    @ColumnInfo(name = "isSeries") val isSeries: Boolean,
    @ColumnInfo(name = "season") val season: String,
    @ColumnInfo(name = "episode") val episode: String,
    @ColumnInfo(name = "rating") val rating: Int?,
    @ColumnInfo(name = "watchedAt") val watchedAt: String,
    @ColumnInfo(name = "positionMs") val positionMs: Long,
    @ColumnInfo(name = "durationMs") val durationMs: Long,
    @ColumnInfo(name = "synced") val synced: Boolean = false
)
