package com.paxti.hdrezkaapp.presenters

import com.paxti.hdrezkaapp.models.NewestFilmsModel
import com.paxti.hdrezkaapp.objects.Film
import com.paxti.hdrezkaapp.utils.ExceptionHelper
import com.paxti.hdrezkaapp.views.viewsInterface.FilmsListView
import com.paxti.hdrezkaapp.views.viewsInterface.TvHomeView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Drives the redesigned TV home screen. Loads the "Горячие новинки" feed
 * (newest slider content) once: the full list feeds the Leanback grid below,
 * the top [HERO_COUNT] items feed the hero carousel on top.
 *
 * Reuses the shared [FilmsListPresenter] machinery so the grid keeps its
 * focus/entrance behaviour; the slider feed is a single finite page so any
 * further [getMoreFilms] calls return empty.
 */
class TvHomePresenter(
    private val tvHomeView: TvHomeView,
    private val filmsListView: FilmsListView
) : FilmsListPresenter.IFilmsList {
    var filmsListPresenter: FilmsListPresenter = FilmsListPresenter(filmsListView, tvHomeView, this)
    private var loaded = false

    fun initFilms() {
        filmsListView.setFilms(filmsListPresenter.activeFilms)
        filmsListPresenter.getNextFilms()
    }

    override fun getMoreFilms(): ArrayList<Film> {
        return try {
            if (loaded) {
                return ArrayList()
            }

            val films = NewestFilmsModel.getNewFilms(NewestFilmsModel.TYPES[0]) // all types
            loaded = true

            val hero = ArrayList(films.take(HERO_COUNT))
            GlobalScope.launch {
                withContext(Dispatchers.Main) {
                    tvHomeView.setHeroItems(hero)
                }
            }

            films
        } catch (e: Exception) {
            ExceptionHelper.catchException(e, tvHomeView)
            ArrayList()
        }
    }

    companion object {
        const val HERO_COUNT = 8
    }
}
