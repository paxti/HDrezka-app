package com.paxti.hdrezkaapp.views.viewsInterface

import com.paxti.hdrezkaapp.interfaces.IConnection
import com.paxti.hdrezkaapp.objects.Film

interface TvHomeView : IConnection {
    // Top items of the "Горячие новинки" feed, used by the hero carousel.
    fun setHeroItems(films: ArrayList<Film>)
}
