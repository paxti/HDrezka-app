package com.paxti.hdrezkaapp.views.tv.ember

import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.leanback.widget.Presenter
import com.bumptech.glide.Glide
import com.paxti.hdrezkaapp.R
import com.paxti.hdrezkaapp.objects.Film

class EmberBackdropPresenter : Presenter() {

    override fun onCreateViewHolder(parent: ViewGroup): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.card_ember_backdrop, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, item: Any?) {
        val film = item as? Film ?: return
        val v = viewHolder.view
        val ctx = v.context

        val image = v.findViewById<ImageView>(R.id.ember_backdrop_image)
        val titleView = v.findViewById<TextView>(R.id.ember_backdrop_title)
        val subView = v.findViewById<TextView>(R.id.ember_backdrop_sub)

        titleView.text = film.title?.takeIf { it.isNotBlank() } ?: film.origTitle.orEmpty()

        val season = film.lastSeason
        val episode = film.lastEpisode
        val sub = if (!season.isNullOrBlank() && !episode.isNullOrBlank()) {
            "S$season · E$episode"
        } else {
            film.additionalInfo.orEmpty()
        }
        subView.text = sub
        subView.visibility = if (sub.isBlank()) View.GONE else View.VISIBLE

        val posterUrl = film.posterPath
        if (!posterUrl.isNullOrBlank()) {
            Glide.with(ctx)
                .load(posterUrl)
                .centerCrop()
                .placeholder(R.drawable.bg_ember_backdrop_gradient)
                .into(image)
        } else {
            image.setImageDrawable(null)
        }

        v.setOnFocusChangeListener { view, hasFocus ->
            val scale = if (hasFocus) 1.05f else 1f
            ObjectAnimator.ofFloat(view, "scaleX", scale).setDuration(140).start()
            ObjectAnimator.ofFloat(view, "scaleY", scale).setDuration(140).start()
        }
    }

    override fun onUnbindViewHolder(viewHolder: ViewHolder) {
        val image = viewHolder.view.findViewById<ImageView>(R.id.ember_backdrop_image)
        Glide.with(viewHolder.view.context).clear(image)
    }
}
