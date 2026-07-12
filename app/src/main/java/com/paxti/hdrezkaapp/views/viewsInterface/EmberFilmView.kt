package com.paxti.hdrezkaapp.views.viewsInterface

import com.paxti.hdrezkaapp.interfaces.IConnection
import com.paxti.hdrezkaapp.objects.EmberEpisodeCard
import com.paxti.hdrezkaapp.objects.Film
import com.paxti.hdrezkaapp.objects.Stream
import com.paxti.hdrezkaapp.objects.Subtitle
import com.paxti.hdrezkaapp.objects.TmdbHero
import com.paxti.hdrezkaapp.objects.Voice

/**
 * View contract for the Ember TV detail screen (Phase 1: hero + translator/episode picker).
 * Deliberately separate from [FilmView] — see docs/ember-tv-detail-screen-plan.md decision #13.
 */
interface EmberFilmView : IConnection {
    /** No TMDB match (or the match's own detail fetch failed) — caller falls back to the legacy TV screen. */
    fun onNoTmdbMatch()

    fun setHero(hero: TmdbHero, film: Film)

    /** Reflects whether this title is currently in the local bookmarks ("My List") DB. */
    fun setBookmarkState(isBookmarked: Boolean)

    fun setTranslations(translations: ArrayList<Voice>?, active: Voice)

    fun setEpisodesLoading(loading: Boolean)

    /** Series only. */
    fun setSeasons(seasonNumbers: List<Int>, activeSeason: Int)

    /** Series only: watch history exists — show the "Continue S<season> E<episode>" affordance. */
    fun setResumeState(season: Int, episode: Int)

    fun setEpisodes(cards: List<EmberEpisodeCard>)

    fun showUnavailableEpisodeMessage()

    fun showQualityPicker(streams: ArrayList<Stream>, translation: Voice, card: EmberEpisodeCard?)

    fun openStream(stream: Stream, translation: Voice, subtitle: Subtitle?, isDownload: Boolean, card: EmberEpisodeCard?)
}
