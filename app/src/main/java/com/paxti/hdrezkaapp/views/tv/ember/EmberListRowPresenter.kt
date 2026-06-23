package com.paxti.hdrezkaapp.views.tv.ember

import android.view.KeyEvent
import androidx.leanback.widget.BaseGridView
import androidx.leanback.widget.HorizontalGridView
import androidx.leanback.widget.ListRowPresenter
import androidx.leanback.widget.RowPresenter
import com.paxti.hdrezkaapp.R

class EmberListRowPresenter(
    private val itemSpacingDp: Int = 20,
    private val verticalPaddingDp: Int = 16
) : ListRowPresenter() {

    init {
        shadowEnabled = false
        selectEffectEnabled = false
    }

    override fun onBindRowViewHolder(holder: RowPresenter.ViewHolder, item: Any?) {
        super.onBindRowViewHolder(holder, item)
        val grid: HorizontalGridView = (holder as ViewHolder).gridView
        val density = grid.resources.displayMetrics.density
        val verticalPx = (verticalPaddingDp * density).toInt()
        val spacingPx = (itemSpacingDp * density).toInt()

        grid.clipChildren = false
        grid.clipToPadding = false
        grid.setPadding(grid.paddingLeft, verticalPx, grid.paddingRight, verticalPx)
        grid.setItemSpacing(spacingPx)

        // Leanback consumes LEFT at position 0 instead of bubbling. Intercept and
        // route focus to the left nav drawer's home button.
        grid.setOnKeyInterceptListener(BaseGridView.OnKeyInterceptListener { event ->
            if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                val focused = grid.focusedChild
                if (focused != null && grid.getChildAdapterPosition(focused) == 0) {
                    val navTarget = grid.rootView.findViewById<android.view.View>(R.id.home_IB)
                    if (navTarget != null && navTarget.requestFocus()) {
                        return@OnKeyInterceptListener true
                    }
                }
            }
            false
        })
    }
}
