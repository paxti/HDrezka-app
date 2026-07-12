package com.paxti.hdrezkaapp.utils

/**
 * Pure formatting helpers for the Ember TV detail screen's hero/meta row.
 *
 * Unlike the rest of this app's UI (entirely Russian, see CLAUDE.md), the new Ember screen's
 * own chrome uses English text, matching docs/tmbd-mapping.md's design spec verbatim. TMDB
 * *content* (titles/overviews/genre names) is likewise requested with `language=en-US` in
 * [com.paxti.hdrezkaapp.models.TmdbModel] — that's independent of this formatter, which only
 * handles the numeric/date glue text TMDB returns locale-agnostically.
 */
object EmberFormat {
    private val MONTHS_SHORT = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    /** "8.4/10", or "—" if there's no (or zero) rating yet. */
    fun rating(voteAverage: Double?): String {
        if (voteAverage == null || voteAverage <= 0.0) return "—"
        return "%.1f/10".format(voteAverage)
    }

    /** "2,431 ratings" (or "1 rating"), or "" if there are no votes. */
    fun voteCount(count: Int?): String {
        if (count == null || count <= 0) return ""
        val noun = if (count == 1) "rating" else "ratings"
        return "${groupThousands(count)} $noun"
    }

    /** Bare 4-digit year parsed out of an ISO "YYYY-MM-DD" string, or "—". */
    fun year(dateIso: String?): String {
        val parsed = parseIsoDate(dateIso) ?: return "—"
        return parsed.first.toString()
    }

    /** en-US short date form, e.g. "Mar 3, 2023", or "—". */
    fun date(dateIso: String?): String {
        val (year, month, day) = parseIsoDate(dateIso) ?: return "—"
        val monthName = MONTHS_SHORT.getOrNull(month - 1) ?: return "—"
        return "$monthName $day, $year"
    }

    /** "46 min" if under an hour, "1 h 52 min" (or "2 h" with no remainder) otherwise, or "—". */
    fun runtime(minutes: Int?): String {
        if (minutes == null || minutes <= 0) return "—"
        if (minutes < 60) return "$minutes min"
        val hours = minutes / 60
        val remainder = minutes % 60
        return if (remainder == 0) "$hours h" else "$hours h $remainder min"
    }

    /** Kinopoisk rating as "8.2/10" from HDrezka's raw scraped value (e.g. "8.200"), or null. */
    fun kpRating(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val value = trimmed.toDoubleOrNull() ?: return "$trimmed/10"
        if (value <= 0.0) return null
        return "%.1f/10".format(value)
    }

    /** "1 season" / "3 seasons", or "—". */
    fun seasonsCount(n: Int?): String {
        if (n == null || n <= 0) return "—"
        val noun = if (n == 1) "season" else "seasons"
        return "$n $noun"
    }

    /** Resolves a TMDB image path (e.g. "/abc.jpg") + size (e.g. "w1280") into a full URL, or null. */
    fun imageUrl(path: String?, size: String): String? {
        if (path.isNullOrBlank()) return null
        return "https://image.tmdb.org/t/p/$size$path"
    }

    /** Joins non-blank parts with " · ", filtering out null/blank entries. */
    fun joinMeta(vararg parts: String?): String {
        return parts.filter { !it.isNullOrBlank() }.joinToString(" · ")
    }

    /** Groups an integer's digits with a comma thousands separator, e.g. 2431 -> "2,431". */
    private fun groupThousands(n: Int): String {
        val digits = kotlin.math.abs(n).toString()
        val grouped = StringBuilder()
        for ((index, char) in digits.withIndex()) {
            if (index > 0 && (digits.length - index) % 3 == 0) grouped.append(',')
            grouped.append(char)
        }
        return if (n < 0) "-$grouped" else grouped.toString()
    }

    private fun parseIsoDate(dateIso: String?): Triple<Int, Int, Int>? {
        if (dateIso.isNullOrBlank()) return null
        val parts = dateIso.split("-")
        if (parts.size < 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        return Triple(year, month, day)
    }
}
