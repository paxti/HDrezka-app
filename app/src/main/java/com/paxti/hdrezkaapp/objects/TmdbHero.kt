package com.paxti.hdrezkaapp.objects

/**
 * TMDB-sourced hero + details metadata for the Ember TV detail screen (movie or series).
 * Lives only inside the fragment/presenter for the screen's lifetime — never crosses a
 * [android.os.Bundle], so it is deliberately not [java.io.Serializable].
 */
data class TmdbHero(
    val tmdbId: Int,
    val isSeries: Boolean,
    val title: String?,
    val overview: String?,
    val backdropUrl: String?,
    val posterUrl: String?,
    val voteAverage: Double?,
    val voteCount: Int?,
    val dateIso: String?,
    val genres: List<String>,
    val numberOfSeasons: Int?,
    val runtimeMinutes: Int?,
    // Details-tab fields (from append_to_response=credits + content_ratings/release_dates).
    val contentRating: String? = null,      // e.g. "R" (movie) / "TV-PG" (series)
    val status: String? = null,             // e.g. "Released", "Returning Series"
    val studios: List<String> = emptyList(), // production companies (movie) / networks (series)
    val originalLanguage: String? = null,   // ISO code, e.g. "en"
    val numberOfEpisodes: Int? = null,      // series only
    val director: String? = null,           // movie only (credits.crew job == "Director")
    val creators: List<String> = emptyList(), // series only (created_by)
    val cast: List<TmdbCastMember> = emptyList()
)

/** A single cast entry for the Details tab's cast row. */
data class TmdbCastMember(
    val name: String,
    val character: String?,
    val profileUrl: String?
)
