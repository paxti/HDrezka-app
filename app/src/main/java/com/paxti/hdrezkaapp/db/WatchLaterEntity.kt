package com.paxti.hdrezkaapp.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.paxti.hdrezkaapp.objects.WatchLater

@Entity
data class WatchLaterEntity (
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "filmLInk") val filmLInk: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "info") val info: String?,
    @ColumnInfo(name = "additionalInfo") val additionalInfo: String?,
    @ColumnInfo(name = "posterPath") val posterPath: String,
    @ColumnInfo(name = "lastSeason") val lastSeason: String? = null,
    @ColumnInfo(name = "lastEpisode") val lastEpisode: String? = null,
    @ColumnInfo(name = "lastVoiceId") val lastVoiceId: String? = null,
    // TMDB enrichment (Ember flow only; null for legacy/mobile-written rows). Powers the TV home
    // "История" row artwork: backdrop for series, poster for movies.
    @ColumnInfo(name = "tmdbId") val tmdbId: Int? = null,
    @ColumnInfo(name = "tmdbIsSeries") val tmdbIsSeries: Boolean? = null,
    @ColumnInfo(name = "tmdbPosterUrl") val tmdbPosterUrl: String? = null,
    @ColumnInfo(name = "tmdbBackdropUrl") val tmdbBackdropUrl: String? = null
)

fun WatchLaterEntity.toWatchLater() = WatchLater(
    id = id,
    date = date,
    filmLInk = filmLInk,
    name = name,
    info = info,
    additionalInfo = additionalInfo ?: "",
    lastSeason = lastSeason,
    lastEpisode = lastEpisode,
    lastVoiceId = lastVoiceId,
).apply { posterPath = this@toWatchLater.posterPath }
