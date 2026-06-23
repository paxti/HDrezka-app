package com.paxti.hdrezkaapp.views.tv.ember

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.leanback.widget.HeaderItem
import androidx.leanback.widget.Presenter
import androidx.leanback.widget.Row
import androidx.leanback.widget.RowHeaderPresenter
import androidx.leanback.widget.RowHeaderView
import com.paxti.hdrezkaapp.R

class EmberHeaderPresenter : RowHeaderPresenter() {

    override fun onCreateViewHolder(parent: ViewGroup): Presenter.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.lb_row_header_ember, parent, false) as RowHeaderView
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: Presenter.ViewHolder, item: Any?) {
        val header: HeaderItem? = (item as? Row)?.headerItem
        (viewHolder.view as RowHeaderView).text = header?.name.orEmpty()
    }

    override fun onUnbindViewHolder(viewHolder: Presenter.ViewHolder) {
        (viewHolder.view as RowHeaderView).text = null
    }

    override fun onSelectLevelChanged(holder: ViewHolder) {
        holder.view.alpha = 1f
    }
}
