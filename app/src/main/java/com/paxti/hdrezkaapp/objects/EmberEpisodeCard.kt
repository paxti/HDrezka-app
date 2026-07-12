package com.paxti.hdrezkaapp.objects

/**
 * A single episode card for the Ember TV episode grid: TMDB-sourced metadata (title/overview/
 * still/air date) merged with HDrezka availability for the currently selected translator.
 * Not [java.io.Serializable] — lives only inside the fragment/presenter for the screen's lifetime.
 */
data class EmberEpisodeCard(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val meta: EpisodeMeta?,
    val availability: Availability
) {
    enum class Availability { AVAILABLE, UNAVAILABLE }
}
