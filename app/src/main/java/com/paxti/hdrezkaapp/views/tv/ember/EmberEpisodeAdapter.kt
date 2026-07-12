package com.paxti.hdrezkaapp.views.tv.ember

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.paxti.hdrezkaapp.R
import com.paxti.hdrezkaapp.objects.EmberEpisodeCard
import com.paxti.hdrezkaapp.utils.EmberFormat

/**
 * Episode grid adapter for the Ember TV detail screen. Backs a [RecyclerView] +
 * [androidx.recyclerview.widget.GridLayoutManager] (auto-fit span, see [EmberFilmFragment]),
 * matching the confirmed design source's "Episodes grid" — a wrapping N-column grid of cards,
 * each a 16:9 still over "N. Title" / 2-line overview / meta row.
 *
 * Unavailable episodes stay focusable (constraint #9 in docs/ember-tv-detail-screen-plan.md):
 * the card is declarative, the presenter decides whether a tap plays or shows the blocking
 * message. Replaces the earlier Leanback `Presenter` version.
 */
class EmberEpisodeAdapter(
    private val runtimeMinutes: Int?,
    private val onEpisodeClicked: (EmberEpisodeCard) -> Unit
) : RecyclerView.Adapter<EmberEpisodeAdapter.EpisodeViewHolder>() {

    private val items = ArrayList<EmberEpisodeCard>()

    fun setItems(cards: List<EmberEpisodeCard>) {
        items.clear()
        items.addAll(cards)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EpisodeViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.card_ember_episode, parent, false)
        return EpisodeViewHolder(view)
    }

    override fun onBindViewHolder(holder: EpisodeViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    override fun onViewRecycled(holder: EpisodeViewHolder) {
        Glide.with(holder.image.context).clear(holder.image)
    }

    inner class EpisodeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val image: ImageView = itemView.findViewById(R.id.ember_episode_image)
        private val title: TextView = itemView.findViewById(R.id.ember_episode_title)
        private val overview: TextView = itemView.findViewById(R.id.ember_episode_overview)
        private val meta: TextView = itemView.findViewById(R.id.ember_episode_meta)
        private val unavailableBadge: TextView = itemView.findViewById(R.id.ember_episode_unavailable_badge)

        fun bind(card: EmberEpisodeCard) {
            val ctx = itemView.context

            val episodeName = card.meta?.name?.takeIf { it.isNotBlank() }
                ?: ctx.getString(R.string.ember_episode_number_fallback, card.episodeNumber)
            title.text = ctx.getString(R.string.ember_episode_title_format, card.episodeNumber, episodeName)

            overview.text = card.meta?.overview?.takeIf { it.isNotBlank() }
                ?: ctx.getString(R.string.ember_episode_no_synopsis)

            meta.text = EmberFormat.joinMeta(EmberFormat.runtime(runtimeMinutes), EmberFormat.date(card.meta?.airDate))

            val stillUrl = card.meta?.stillUrl
            if (!stillUrl.isNullOrBlank()) {
                Glide.with(ctx)
                    .load(stillUrl)
                    .centerCrop()
                    .placeholder(R.drawable.bg_ember_episode_still)
                    .into(image)
            } else {
                image.setImageDrawable(null)
            }

            val isUnavailable = card.availability == EmberEpisodeCard.Availability.UNAVAILABLE
            itemView.alpha = if (isUnavailable) 0.45f else 1f
            unavailableBadge.visibility = if (isUnavailable) View.VISIBLE else View.GONE

            itemView.setOnClickListener { onEpisodeClicked(card) }
            itemView.setOnFocusChangeListener { v, hasFocus ->
                val scale = if (hasFocus) 1.02f else 1f
                v.animate().scaleX(scale).scaleY(scale).setDuration(140).start()
            }
        }
    }
}
