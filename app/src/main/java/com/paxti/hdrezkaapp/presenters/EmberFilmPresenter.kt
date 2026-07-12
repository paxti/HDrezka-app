package com.paxti.hdrezkaapp.presenters

import com.paxti.hdrezkaapp.db.BookmarkEntity
import com.paxti.hdrezkaapp.interfaces.IConnection
import com.paxti.hdrezkaapp.models.AppDatabase
import com.paxti.hdrezkaapp.models.FilmModel
import com.paxti.hdrezkaapp.models.TmdbModel
import com.paxti.hdrezkaapp.objects.EmberEpisodeCard
import com.paxti.hdrezkaapp.objects.EpisodeMeta
import com.paxti.hdrezkaapp.objects.Film
import com.paxti.hdrezkaapp.objects.SettingsData
import com.paxti.hdrezkaapp.objects.TmdbHero
import com.paxti.hdrezkaapp.objects.Voice
import com.paxti.hdrezkaapp.utils.ExceptionHelper.catchException
import com.paxti.hdrezkaapp.utils.StreamPick
import com.paxti.hdrezkaapp.utils.StreamSelector
import com.paxti.hdrezkaapp.utils.UrlUtils
import com.paxti.hdrezkaapp.views.viewsInterface.EmberFilmView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Orchestration for the Ember TV detail screen. Calls [FilmModel]/[TmdbModel] directly rather
 * than wrapping [FilmPresenter] — see docs/ember-tv-detail-screen-plan.md decision #13.
 */
class EmberFilmPresenter(private val emberView: EmberFilmView, val film: Film) {
    private var tmdbId: Int? = null
    private var hero: TmdbHero? = null
    private var activeTranslation: Voice? = null
    private var currentSeason: Int = 1
    private val episodeMetaCache = mutableMapOf<Int, Map<Int, EpisodeMeta>>()
    private var database: AppDatabase? = null

    // Last-watched episode from local watch history (series only) — drives the hero's
    // "Continue S<season> E<episode>" chip, same feature the legacy TV FilmFragment had via
    // initContinueWatching().
    private var resumeSeason: Int? = null
    private var resumeEpisode: Int? = null
    private var resumeVoiceId: String? = null

    fun resolve(database: AppDatabase) {
        this.database = database
        GlobalScope.launch {
            try {
                if (!film.hasMainData) {
                    FilmModel.getMainData(film)
                }
                if (!film.hasAdditionalData) {
                    FilmModel.getAdditionalData(film)
                }

                val translations = film.translations
                if (translations.isNullOrEmpty()) {
                    withContext(Dispatchers.Main) { emberView.onNoTmdbMatch() }
                    return@launch
                }

                val isMovie = film.isMovieTranslation == true
                val imdbId = film.imdbId
                val resolvedId = if (imdbId != null) {
                    if (isMovie) TmdbModel.findMovieIdByImdb(imdbId) else TmdbModel.findTvIdByImdb(imdbId)
                } else {
                    null
                } ?: run {
                    val searchTitle = film.origTitle ?: film.title
                    if (searchTitle == null) {
                        null
                    } else if (isMovie) {
                        TmdbModel.searchMovieId(searchTitle, film.year)
                    } else {
                        TmdbModel.searchTvId(searchTitle, film.year)
                    }
                }

                if (resolvedId == null) {
                    withContext(Dispatchers.Main) { emberView.onNoTmdbMatch() }
                    return@launch
                }
                tmdbId = resolvedId

                val resolvedHero = if (isMovie) TmdbModel.getMovieHero(resolvedId) else TmdbModel.getSeriesHero(resolvedId)
                if (resolvedHero == null) {
                    withContext(Dispatchers.Main) { emberView.onNoTmdbMatch() }
                    return@launch
                }
                hero = resolvedHero

                withContext(Dispatchers.Main) { emberView.setHero(resolvedHero, film) }

                val bookmarked = film.filmId?.let { database.bookmarkDAO()?.isInList(it.toString()) } ?: false
                withContext(Dispatchers.Main) { emberView.setBookmarkState(bookmarked) }

                val history = film.filmId?.let { database.watchLaterDAO()?.getById(it.toString()) }

                if (resolvedHero.isSeries) {
                    val lastSeason = history?.lastSeason?.toIntOrNull()
                    val lastEpisode = history?.lastEpisode?.toIntOrNull()
                    if (lastSeason != null && lastEpisode != null) {
                        resumeSeason = lastSeason
                        resumeEpisode = lastEpisode
                        resumeVoiceId = history.lastVoiceId
                        // Open the episode grid on the season the user actually left off in.
                        currentSeason = lastSeason
                        withContext(Dispatchers.Main) { emberView.setResumeState(lastSeason, lastEpisode) }
                    }
                }

                if (resolvedHero.isSeries && (resolvedHero.numberOfSeasons ?: 0) > 0) {
                    val seasonNumbers = (1..resolvedHero.numberOfSeasons!!).toList()
                    withContext(Dispatchers.Main) { emberView.setSeasons(seasonNumbers, currentSeason) }
                }

                resolveDefaultTranslation(translations, history?.lastVoiceId)
            } catch (e: Exception) {
                catchException(e, emberView)
            }
        }
    }

    private suspend fun resolveDefaultTranslation(translations: ArrayList<Voice>, watchHistoryVoiceId: String?) {
        val translation = translations.firstOrNull { it.id == watchHistoryVoiceId }
            ?: (if (watchHistoryVoiceId == null && SettingsData.preferOriginalWithSubtitles == true) {
                translations.firstOrNull { it.id == "238" }
            } else {
                null
            })
            ?: translations.firstOrNull { it.id == film.lastVoiceId }
            ?: translations.firstOrNull()

        if (translation == null) {
            withContext(Dispatchers.Main) { emberView.onNoTmdbMatch() }
            return
        }

        withContext(Dispatchers.Main) { emberView.setTranslations(film.translations, translation) }
        selectTranslationInternal(translation)
    }

    /** User (or the initial default resolution) picked a translator. */
    fun selectTranslation(translation: Voice) {
        GlobalScope.launch {
            try {
                selectTranslationInternal(translation)
            } catch (e: Exception) {
                catchException(e, emberView)
            }
        }
    }

    private suspend fun selectTranslationInternal(translation: Voice) {
        activeTranslation = translation

        if (hero?.isSeries != true) {
            // Movies have no episode grid; nothing further to load for this translator.
            return
        }

        withContext(Dispatchers.Main) { emberView.setEpisodesLoading(true) }

        val filmId = film.filmId
        if (filmId != null && translation.seasons == null) {
            FilmModel.getSeasons(filmId, translation)
        }

        recomputeAndPushEpisodes(currentSeason)
    }

    /** Series only. */
    fun selectSeason(seasonNumber: Int) {
        currentSeason = seasonNumber
        GlobalScope.launch {
            try {
                withContext(Dispatchers.Main) { emberView.setEpisodesLoading(true) }
                recomputeAndPushEpisodes(seasonNumber)
            } catch (e: Exception) {
                catchException(e, emberView)
            }
        }
    }

    private suspend fun recomputeAndPushEpisodes(seasonNumber: Int) {
        val id = tmdbId ?: return
        val translation = activeTranslation ?: return

        val tmdbEpisodes = episodeMetaCache.getOrPut(seasonNumber) {
            TmdbModel.getSeasonEpisodes(id, seasonNumber)
        }

        val maxEpisodeNumber = tmdbEpisodes.keys.maxOrNull() ?: 0
        val availableEpisodeIds = translation.seasons?.get(seasonNumber.toString())

        val cards = (1..maxEpisodeNumber).map { episodeNumber ->
            val isAvailable = availableEpisodeIds?.contains(episodeNumber.toString()) == true
            EmberEpisodeCard(
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                meta = tmdbEpisodes[episodeNumber],
                availability = if (isAvailable) EmberEpisodeCard.Availability.AVAILABLE else EmberEpisodeCard.Availability.UNAVAILABLE
            )
        }

        withContext(Dispatchers.Main) {
            emberView.setEpisodes(cards)
            emberView.setEpisodesLoading(false)
        }
    }

    fun playEpisode(card: EmberEpisodeCard, isDownload: Boolean = false) {
        if (card.availability == EmberEpisodeCard.Availability.UNAVAILABLE) {
            GlobalScope.launch(Dispatchers.Main) { emberView.showUnavailableEpisodeMessage() }
            return
        }

        val translation = activeTranslation ?: return
        val filmId = film.filmId ?: return

        GlobalScope.launch {
            try {
                translation.selectedEpisode = Pair(card.seasonNumber.toString(), card.episodeNumber.toString())
                FilmModel.getStreamsByEpisodeId(translation, filmId, card.seasonNumber.toString(), card.episodeNumber.toString())
                pickStreamAndDeliver(translation, isDownload, card)
            } catch (e: Exception) {
                catchException(e, emberView)
            }
        }
    }

    /**
     * Plays the last-watched episode from local watch history. Resumes with the translator the
     * user actually watched (persisted in history) — falling back to the currently selected
     * translation can pick a voice that doesn't serve this episode, which HDrezka answers with a
     * misleading "session expired" error (same reasoning as the legacy FilmFragment.continueWatching).
     * No availability check: the episode demonstrably played before in that voice.
     */
    fun resumeWatching(isDownload: Boolean = false) {
        val season = resumeSeason ?: return
        val episode = resumeEpisode ?: return
        val filmId = film.filmId ?: return
        val translation = film.translations?.firstOrNull { it.id == resumeVoiceId }
            ?: activeTranslation
            ?: return

        GlobalScope.launch {
            try {
                translation.selectedEpisode = Pair(season.toString(), episode.toString())
                FilmModel.getStreamsByEpisodeId(translation, filmId, season.toString(), episode.toString())
                pickStreamAndDeliver(translation, isDownload, null)
            } catch (e: Exception) {
                catchException(e, emberView)
            }
        }
    }

    /**
     * Re-reads watch history and refreshes the resume chip — called when the fragment resumes,
     * so returning from PlayerActivity shows the episode that was just watched.
     */
    fun refreshResumeState() {
        if (hero?.isSeries != true) return
        val db = database ?: return
        val filmId = film.filmId ?: return
        GlobalScope.launch {
            try {
                val history = db.watchLaterDAO()?.getById(filmId.toString())
                val lastSeason = history?.lastSeason?.toIntOrNull()
                val lastEpisode = history?.lastEpisode?.toIntOrNull()
                if (lastSeason != null && lastEpisode != null) {
                    resumeSeason = lastSeason
                    resumeEpisode = lastEpisode
                    resumeVoiceId = history.lastVoiceId
                    withContext(Dispatchers.Main) { emberView.setResumeState(lastSeason, lastEpisode) }
                }
            } catch (e: Exception) {
                // Best-effort refresh; the chip just keeps its previous state.
            }
        }
    }

    fun playMovie(isDownload: Boolean = false) {
        val translation = activeTranslation ?: return
        val filmId = film.filmId ?: return

        GlobalScope.launch {
            try {
                if (translation.streams == null) {
                    FilmModel.getStreamsByTranslationId(filmId, translation)
                }
                pickStreamAndDeliver(translation, isDownload, null)
            } catch (e: Exception) {
                catchException(e, emberView)
            }
        }
    }

    /** User picked a specific quality from [EmberFilmView.showQualityPicker]; the stream is already resolved, just deliver it. */
    fun openSelectedStream(stream: com.paxti.hdrezkaapp.objects.Stream, translation: Voice, isDownload: Boolean, card: EmberEpisodeCard?) {
        GlobalScope.launch(Dispatchers.Main) {
            emberView.openStream(stream, translation, subtitleFor(translation), isDownload, card)
        }
    }

    // Same auto-pick-vs-manual-picker branch as FilmPresenter.initStreams, routed through the
    // shared StreamSelector helper (see docs/ember-tv-detail-screen-plan.md, "Shared stream-
    // selection helper") so the two presenters can't drift on quality-selection logic.
    private suspend fun pickStreamAndDeliver(translation: Voice, isDownload: Boolean, card: EmberEpisodeCard?) {
        val streams = translation.streams
        if (streams.isNullOrEmpty()) {
            withContext(Dispatchers.Main) { emberView.showConnectionError(IConnection.ErrorType.EMPTY, "") }
            return
        }

        withContext(Dispatchers.Main) {
            when (val pick = StreamSelector.pick(streams)) {
                is StreamPick.Auto -> emberView.openStream(pick.stream, translation, subtitleFor(translation), isDownload, card)
                is StreamPick.Manual -> emberView.showQualityPicker(pick.streams, translation, card)
            }
        }
    }

    // Translator 238 ("Оригинал (+субтитры)") is the only translator HDrezka populates
    // subtitles for today; PlayerFragment already defaults to subtitle index 0 whenever the
    // SUBTITLE extra is null and the translation has subtitles, so this is mostly for clarity/
    // robustness rather than strictly required — see docs/ember-tv-detail-screen-plan.md #10.
    private fun subtitleFor(translation: Voice) =
        if (translation.id == "238") translation.subtitles?.firstOrNull() else null

    fun updateWatchLater() {
        val translation = activeTranslation ?: return
        val filmId = film.filmId ?: return
        GlobalScope.launch {
            try {
                FilmModel.saveWatch(filmId, translation)
            } catch (e: Exception) {
                // Matches FilmPresenter.updateWatchLater: best-effort, not user-facing.
            }
        }
    }

    /**
     * Toggles this title in the local bookmarks ("My List") DB — same local-DB mechanism as the
     * mobile [com.paxti.hdrezkaapp.views.fragments.FilmFragment] "Add to bookmarks" button.
     * Reports the resulting state back through [EmberFilmView.setBookmarkState].
     */
    fun toggleBookmark() {
        val db = database ?: return
        val filmId = film.filmId ?: return
        GlobalScope.launch {
            try {
                val dao = db.bookmarkDAO()
                val isBookmarked = dao?.isInList(filmId.toString()) ?: false
                val nowBookmarked: Boolean
                if (isBookmarked) {
                    dao?.remove(filmId.toString())
                    nowBookmarked = false
                } else {
                    val date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                    dao?.insert(
                        BookmarkEntity(
                            id = filmId.toString(),
                            catId = "test",
                            amount = 1,
                            date = date,
                            filmLInk = film.filmLink?.let { UrlUtils.getRelativePathFromUrl(it) } ?: "",
                            name = film.origTitle ?: film.title ?: "",
                            info = film.subInfo ?: "",
                            additionalInfo = film.additionalInfo,
                            posterPath = film.posterPath?.let { UrlUtils.getRelativePosterPath(it) } ?: "",
                            isChecked = false
                        )
                    )
                    nowBookmarked = true
                }
                withContext(Dispatchers.Main) { emberView.setBookmarkState(nowBookmarked) }
            } catch (e: Exception) {
                catchException(e, emberView)
            }
        }
    }
}
