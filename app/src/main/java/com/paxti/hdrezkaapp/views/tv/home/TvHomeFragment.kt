package com.paxti.hdrezkaapp.views.tv.home

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.leanback.widget.ArrayObjectAdapter
import androidx.leanback.widget.HorizontalGridView
import androidx.leanback.widget.ItemBridgeAdapter
import androidx.leanback.widget.OnChildViewHolderSelectedListener
import com.bumptech.glide.Glide
import com.bumptech.glide.load.MultiTransformation
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.request.RequestOptions
import com.paxti.hdrezkaapp.R
import com.paxti.hdrezkaapp.interfaces.IConnection
import com.paxti.hdrezkaapp.interfaces.OnFragmentInteractionListener
import com.paxti.hdrezkaapp.objects.Film
import com.paxti.hdrezkaapp.presenters.TvHomePresenter
import com.paxti.hdrezkaapp.utils.ExceptionHelper
import com.paxti.hdrezkaapp.utils.FragmentOpener
import com.paxti.hdrezkaapp.views.tv.grid.FilmsListGridFragment
import com.paxti.hdrezkaapp.views.viewsInterface.FilmListCallView
import com.paxti.hdrezkaapp.views.viewsInterface.TvHomeView
import jp.wasabeef.glide.transformations.BlurTransformation

/**
 * Lumera-style TV home: a cinematic hero carousel on top (top items of the
 * "Горячие новинки" feed) and the existing Leanback poster grid below (full feed).
 */
class TvHomeFragment : Fragment(), TvHomeView, FilmListCallView {
    private lateinit var currentView: View
    private lateinit var fragmentListener: OnFragmentInteractionListener
    private lateinit var presenter: TvHomePresenter
    private lateinit var gridFragment: FilmsListGridFragment

    private lateinit var heroBackdrop: ImageView
    private lateinit var heroScrim: View
    private lateinit var heroTitle: TextView
    private lateinit var heroMeta: TextView
    private lateinit var heroRow: HorizontalGridView
    private val heroAdapter = ArrayObjectAdapter(HeroCardPresenter { film -> openFilm(film) })

    private val handler = Handler(Looper.getMainLooper())
    private var currentHeroPos = 0
    private var heroBound = false

    private val autoAdvance = object : Runnable {
        override fun run() {
            val size = heroAdapter.size()
            // Don't fight the user: only auto-rotate while the strip isn't focused.
            if (size > 1 && !heroRow.hasFocus()) {
                val next = (currentHeroPos + 1) % size
                heroRow.setSelectedPositionSmooth(next)
            }
            handler.postDelayed(this, AUTO_ADVANCE_MS)
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        fragmentListener = context as OnFragmentInteractionListener
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        currentView = inflater.inflate(R.layout.fragment_tv_home, container, false)

        heroBackdrop = currentView.findViewById(R.id.tv_home_hero_backdrop)
        heroScrim = currentView.findViewById(R.id.tv_home_hero_scrim)
        heroTitle = currentView.findViewById(R.id.tv_home_hero_title)
        heroMeta = currentView.findViewById(R.id.tv_home_hero_meta)
        heroRow = currentView.findViewById(R.id.tv_home_hero_row)

        initHeroRow()
        initGrid()

        return currentView
    }

    private fun initHeroRow() {
        heroRow.setNumRows(1)
        heroRow.adapter = ItemBridgeAdapter(heroAdapter)
        heroRow.setOnChildViewHolderSelectedListener(object : OnChildViewHolderSelectedListener() {
            override fun onChildViewHolderSelected(parent: androidx.recyclerview.widget.RecyclerView?, child: androidx.recyclerview.widget.RecyclerView.ViewHolder?, position: Int, subposition: Int) {
                updateFeatured(position)
            }
        })
    }

    private fun initGrid() {
        gridFragment = FilmsListGridFragment()
        gridFragment.setCallView(this)
        childFragmentManager.beginTransaction().replace(R.id.tv_home_grid_container, gridFragment).commit()
    }

    /* FilmListCallView — driven by the embedded grid fragment */

    override fun onFilmsListCreated() {
        presenter = TvHomePresenter(this, gridFragment)
        presenter.initFilms()
    }

    override fun onFilmsListDataInit() {
    }

    override fun triggerEnd() {
        presenter.filmsListPresenter.getNextFilms()
    }

    /* TvHomeView */

    override fun setHeroItems(films: ArrayList<Film>) {
        if (heroBound || films.isEmpty()) {
            return
        }
        heroBound = true
        heroAdapter.addAll(0, films)
        updateFeatured(0)
        handler.postDelayed(autoAdvance, AUTO_ADVANCE_MS)
    }

    private fun updateFeatured(position: Int) {
        currentHeroPos = position
        if (position < 0 || position >= heroAdapter.size()) {
            return
        }
        val film = heroAdapter.get(position) as? Film ?: return

        heroTitle.text = film.title
        heroMeta.text = buildMeta(film)

        if (context != null) {
            Glide.with(this)
                .load(film.fullSizePosterPath ?: film.posterPath)
                .apply(RequestOptions.bitmapTransform(MultiTransformation(CenterCrop(), BlurTransformation(25, 4))))
                .into(heroBackdrop)
        }
    }

    private fun buildMeta(film: Film): String {
        val parts = ArrayList<String>()
        film.year?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        film.countries?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        film.genres?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
        return parts.joinToString("  •  ")
    }

    private fun openFilm(film: Film) {
        FragmentOpener.openWithData(this, fragmentListener, film, "film")
    }

    override fun showConnectionError(type: IConnection.ErrorType, errorText: String) {
        try {
            if (context != null) {
                ExceptionHelper.showToastError(requireContext(), type, errorText)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        handler.removeCallbacks(autoAdvance)
    }

    companion object {
        private const val AUTO_ADVANCE_MS = 6000L
    }
}
