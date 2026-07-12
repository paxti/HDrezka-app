package com.paxti.hdrezkaapp.models

import android.util.Log
import com.paxti.hdrezkaapp.BuildConfig
import com.paxti.hdrezkaapp.objects.EpisodeMeta
import com.paxti.hdrezkaapp.objects.TmdbHero
import org.json.JSONObject
import org.jsoup.Jsoup
import java.net.URLEncoder

/**
 * Thin client for the TMDB v3 API (https://developer.themoviedb.org/docs/getting-started),
 * used to enrich HDrezka's episode listing (season/episode ids only, no imagery) with
 * per-episode stills/titles for the TV episode card row (see docs/episode-card-row-plan.md).
 *
 * Deliberately bypasses [BaseModel.getJsoup]: that helper is wired for the HDrezka mirror
 * (provider redirects, cookies, Anubis clearance) which has nothing to do with TMDB.
 * All calls are best-effort — any failure (network, missing API key, no match) returns
 * null/empty so episode listing never blocks on TMDB.
 */
object TmdbModel {
    private const val TAG = "TmdbModel"
    private const val BASE_URL = "https://api.themoviedb.org/3"
    private const val STILL_BASE_URL = "https://image.tmdb.org/t/p/w300"
    private const val BACKDROP_BASE_URL = "https://image.tmdb.org/t/p/w1280"
    private const val POSTER_BASE_URL = "https://image.tmdb.org/t/p/w342"
    private const val PROFILE_BASE_URL = "https://image.tmdb.org/t/p/w185"

    private fun get(path: String, query: String): JSONObject? {
        if (BuildConfig.TMDB_READ_ACCESS_TOKEN.isEmpty()) return null
        return try {
            val body = Jsoup.connect("$BASE_URL$path?$query")
                .header("Authorization", "Bearer ${BuildConfig.TMDB_READ_ACCESS_TOKEN}")
                .ignoreContentType(true)
                .timeout(15000)
                .execute()
                .body()
            JSONObject(body)
        } catch (e: Exception) {
            Log.w(TAG, "TMDB request failed: $path", e)
            null
        }
    }

    /** Looks up a TMDB tv id from an IMDB id (e.g. "tt0944947"). */
    fun findTvIdByImdb(imdbId: String): Int? {
        val json = get("/find/$imdbId", "external_source=imdb_id&language=en-US") ?: return null
        val results = json.optJSONArray("tv_results") ?: return null
        if (results.length() == 0) return null
        val id = results.getJSONObject(0).optInt("id", 0)
        return id.takeIf { it != 0 }
    }

    /** Fallback for pages with no IMDB link: best-effort title(+year) search. */
    fun searchTvId(title: String, year: String? = null): Int? {
        val encodedTitle = URLEncoder.encode(title, "UTF-8")
        var query = "query=$encodedTitle&language=en-US"
        if (!year.isNullOrEmpty()) query += "&first_air_date_year=$year"
        val json = get("/search/tv", query) ?: return null
        val results = json.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val id = results.getJSONObject(0).optInt("id", 0)
        return id.takeIf { it != 0 }
    }

    /** Per-episode metadata for a season, keyed by TMDB's (1-based) episode_number. */
    fun getSeasonEpisodes(tvId: Int, seasonNumber: Int): Map<Int, EpisodeMeta> {
        val json = get("/tv/$tvId/season/$seasonNumber", "language=en-US") ?: return emptyMap()
        val episodes = json.optJSONArray("episodes") ?: return emptyMap()

        val result = HashMap<Int, EpisodeMeta>()
        for (i in 0 until episodes.length()) {
            val episode = episodes.getJSONObject(i)
            val number = episode.optInt("episode_number", -1)
            if (number == -1) continue

            val stillPath = episode.optString("still_path").takeIf { it.isNotBlank() }
            result[number] = EpisodeMeta(
                name = episode.optString("name").takeIf { it.isNotBlank() },
                overview = episode.optString("overview").takeIf { it.isNotBlank() },
                airDate = episode.optString("air_date").takeIf { it.isNotBlank() },
                stillUrl = stillPath?.let { STILL_BASE_URL + it }
            )
        }
        return result
    }

    /** Looks up a TMDB movie id from an IMDB id (e.g. "tt0108778"). */
    fun findMovieIdByImdb(imdbId: String): Int? {
        val json = get("/find/$imdbId", "external_source=imdb_id&language=en-US") ?: return null
        val results = json.optJSONArray("movie_results") ?: return null
        if (results.length() == 0) return null
        val id = results.getJSONObject(0).optInt("id", 0)
        return id.takeIf { it != 0 }
    }

    /** Fallback for pages with no IMDB link: best-effort title(+year) search. */
    fun searchMovieId(title: String, year: String? = null): Int? {
        val encodedTitle = URLEncoder.encode(title, "UTF-8")
        var query = "query=$encodedTitle&language=en-US"
        if (!year.isNullOrEmpty()) query += "&year=$year"
        val json = get("/search/movie", query) ?: return null
        val results = json.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val id = results.getJSONObject(0).optInt("id", 0)
        return id.takeIf { it != 0 }
    }

    /** Hero + details metadata for a TMDB tv id. */
    fun getSeriesHero(tvId: Int): TmdbHero? {
        val json = get("/tv/$tvId", "language=en-US&append_to_response=credits,content_ratings") ?: return null
        return TmdbHero(
            tmdbId = tvId,
            isSeries = true,
            title = json.optString("name").takeIf { it.isNotBlank() },
            overview = json.optString("overview").takeIf { it.isNotBlank() },
            backdropUrl = json.optString("backdrop_path").takeIf { it.isNotBlank() }?.let { BACKDROP_BASE_URL + it },
            posterUrl = json.optString("poster_path").takeIf { it.isNotBlank() }?.let { POSTER_BASE_URL + it },
            voteAverage = json.optDouble("vote_average").takeIf { !it.isNaN() },
            voteCount = json.optInt("vote_count", 0).takeIf { json.has("vote_count") },
            dateIso = json.optString("first_air_date").takeIf { it.isNotBlank() },
            genres = parseNames(json.optJSONArray("genres"), "name"),
            numberOfSeasons = json.optInt("number_of_seasons", 0).takeIf { json.has("number_of_seasons") },
            runtimeMinutes = null,
            contentRating = parseTvCertification(json),
            status = json.optString("status").takeIf { it.isNotBlank() },
            studios = parseNames(json.optJSONArray("networks"), "name").take(2),
            originalLanguage = json.optString("original_language").takeIf { it.isNotBlank() },
            numberOfEpisodes = json.optInt("number_of_episodes", 0).takeIf { json.has("number_of_episodes") },
            director = null,
            creators = parseNames(json.optJSONArray("created_by"), "name"),
            cast = parseCast(json)
        )
    }

    /** Hero + details metadata for a TMDB movie id. */
    fun getMovieHero(movieId: Int): TmdbHero? {
        val json = get("/movie/$movieId", "language=en-US&append_to_response=credits,release_dates") ?: return null
        return TmdbHero(
            tmdbId = movieId,
            isSeries = false,
            title = json.optString("title").takeIf { it.isNotBlank() },
            overview = json.optString("overview").takeIf { it.isNotBlank() },
            backdropUrl = json.optString("backdrop_path").takeIf { it.isNotBlank() }?.let { BACKDROP_BASE_URL + it },
            posterUrl = json.optString("poster_path").takeIf { it.isNotBlank() }?.let { POSTER_BASE_URL + it },
            voteAverage = json.optDouble("vote_average").takeIf { !it.isNaN() },
            voteCount = json.optInt("vote_count", 0).takeIf { json.has("vote_count") },
            dateIso = json.optString("release_date").takeIf { it.isNotBlank() },
            genres = parseNames(json.optJSONArray("genres"), "name"),
            numberOfSeasons = null,
            runtimeMinutes = json.optInt("runtime", 0).takeIf { json.has("runtime") },
            contentRating = parseMovieCertification(json),
            status = json.optString("status").takeIf { it.isNotBlank() },
            studios = parseNames(json.optJSONArray("production_companies"), "name").take(2),
            originalLanguage = json.optString("original_language").takeIf { it.isNotBlank() },
            numberOfEpisodes = null,
            director = parseDirector(json),
            creators = emptyList(),
            cast = parseCast(json)
        )
    }

    /** Collects a "name" (or given key) from every object in a JSON array, dropping blanks. */
    private fun parseNames(array: org.json.JSONArray?, key: String): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            array.optJSONObject(i)?.optString(key)?.takeIf { it.isNotBlank() }
        }
    }

    /** US content rating from a tv response's content_ratings, or any available as a fallback. */
    private fun parseTvCertification(json: JSONObject): String? {
        val results = json.optJSONObject("content_ratings")?.optJSONArray("results") ?: return null
        var fallback: String? = null
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val rating = obj.optString("rating").takeIf { it.isNotBlank() } ?: continue
            if (obj.optString("iso_3166_1") == "US") return rating
            if (fallback == null) fallback = rating
        }
        return fallback
    }

    /** US certification from a movie response's release_dates, or any available as a fallback. */
    private fun parseMovieCertification(json: JSONObject): String? {
        val results = json.optJSONObject("release_dates")?.optJSONArray("results") ?: return null
        var fallback: String? = null
        for (i in 0 until results.length()) {
            val country = results.optJSONObject(i) ?: continue
            val dates = country.optJSONArray("release_dates") ?: continue
            for (j in 0 until dates.length()) {
                val cert = dates.optJSONObject(j)?.optString("certification")?.takeIf { it.isNotBlank() } ?: continue
                if (country.optString("iso_3166_1") == "US") return cert
                if (fallback == null) fallback = cert
            }
        }
        return fallback
    }

    private fun parseDirector(json: JSONObject): String? {
        val crew = json.optJSONObject("credits")?.optJSONArray("crew") ?: return null
        for (i in 0 until crew.length()) {
            val member = crew.optJSONObject(i) ?: continue
            if (member.optString("job") == "Director") {
                return member.optString("name").takeIf { it.isNotBlank() }
            }
        }
        return null
    }

    private fun parseCast(json: JSONObject): List<com.paxti.hdrezkaapp.objects.TmdbCastMember> {
        val cast = json.optJSONObject("credits")?.optJSONArray("cast") ?: return emptyList()
        val result = ArrayList<com.paxti.hdrezkaapp.objects.TmdbCastMember>()
        for (i in 0 until cast.length()) {
            if (result.size >= 12) break
            val member = cast.optJSONObject(i) ?: continue
            val name = member.optString("name").takeIf { it.isNotBlank() } ?: continue
            result.add(
                com.paxti.hdrezkaapp.objects.TmdbCastMember(
                    name = name,
                    character = member.optString("character").takeIf { it.isNotBlank() },
                    profileUrl = member.optString("profile_path").takeIf { it.isNotBlank() }?.let { PROFILE_BASE_URL + it }
                )
            )
        }
        return result
    }
}
