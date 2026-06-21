package com.paxti.hdrezkaapp.views.tv.home

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.leanback.widget.Presenter
import com.bumptech.glide.Glide
import com.paxti.hdrezkaapp.R
import com.paxti.hdrezkaapp.objects.Film

/**
 * Leanback presenter for the hero carousel strip on the TV home screen.
 * Each card is a focusable poster thumbnail; selecting one updates the large
 * featured backdrop above, clicking one opens the film.
 */
class HeroCardPresenter(private val onClick: (Film) -> Unit) : Presenter() {

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.inflate_hero_card, parent, false)
        view.setOnFocusChangeListener { v, hasFocus ->
            val scale = if (hasFocus) 1.12f else 1.0f
            v.animate().scaleX(scale).scaleY(scale).setDuration(150).start()
        }
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any) {
        if (item !is Film) return
        val poster = viewHolder.view.findViewById<ImageView>(R.id.hero_card_poster)
        Glide.with(viewHolder.view)
            .load(item.posterPath)
            .centerCrop()
            .into(poster)
        viewHolder.view.setOnClickListener { onClick(item) }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val poster = viewHolder.view.findViewById<ImageView>(R.id.hero_card_poster)
        Glide.with(viewHolder.view).clear(poster)
    }
}
