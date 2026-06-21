package com.paxti.hdrezkaapp.views.tv.grid

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.leanback.widget.ImageCardView
import com.bumptech.glide.Glide
import com.paxti.hdrezkaapp.R
import com.paxti.hdrezkaapp.objects.Film

/**
 * A very basic [ImageCardView] [androidx.leanback.widget.Presenter].You can
 * pass a custom style for the ImageCardView in the constructor. Use the default constructor to
 * create a Presenter with a default ImageCardView style.
 */
open class ImageCardViewPresenter @JvmOverloads constructor(context: Context?, cardThemeResId: Int = R.style.DefaultCardTheme) :
    AbstractCardPresenter<ImageCardView?>(ContextThemeWrapper(context, cardThemeResId)) {

    override fun onCreateView(): ImageCardView {
        //        imageCardView.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View v) {
//                Toast.makeText(getContext(), "Clicked on ImageCardView", Toast.LENGTH_SHORT).show();
//            }
//        });
        return ImageCardView(context)
    }

    override fun onBindViewHolder(film: Film?, cardView: ImageCardView?) {
        //cardView.setTag(Film)
        if (film != null) {
            cardView?.titleText = film.title
        }
        if (film != null) {
            cardView?.contentText = film.description
        }

        cardView?.setMainImageDimensions(CARD_WIDTH, CARD_HEIGHT)
    }

    override fun onUnbindViewHolder(cardView: ImageCardView?) {
        // Cancel any in-flight image load and release the bitmap so recycled cards
        // don't keep stale posters or leak memory while scrolling on TV.
        cardView?.let {
            Glide.with(context).clear(it.mainImageView)
            it.mainImage = null
            it.badgeImage = null
        }
    }

    companion object {
        const val CARD_WIDTH = 400
        const val CARD_HEIGHT = 500
    }
}