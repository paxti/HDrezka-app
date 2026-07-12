package com.paxti.hdrezkaapp.views.tv.ember

import android.content.Context
import android.content.DialogInterface
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import com.paxti.hdrezkaapp.R

/**
 * Translator/season selector for the Ember TV screen. Reuses the same AlertDialog +
 * setSingleChoiceItems pattern already proven on real TV hardware for the subtitle-track
 * picker ([com.paxti.hdrezkaapp.views.tv.player.PlaybackActionListener.showCaptionSelector])
 * rather than a bespoke DialogFragment — see docs/ember-tv-detail-screen-plan.md, "New reusable
 * overlay" section, for why a custom VerticalGridView-in-Dialog was rejected as untested D-pad-
 * focus risk in this codebase.
 */
object EmberSelectorDialog {
    fun show(
        context: Context,
        title: String,
        items: List<Pair<String, String>>, // (id, label)
        selectedId: String?,
        onSelected: (String) -> Unit
    ) {
        val labels = items.map { it.second }
        val selectedIndex = items.indexOfFirst { it.first == selectedId }.let { if (it == -1) 0 else it }

        var dialog: AlertDialog? = null
        val adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, labels)
        val builder = AlertDialog.Builder(context, R.style.Theme_AppCompat_Dialog_Alert)
            .setTitle(title)
            .setSingleChoiceItems(adapter, selectedIndex) { _: DialogInterface, which: Int ->
                if (which in items.indices) {
                    onSelected(items[which].first)
                }
                dialog?.dismiss()
            }
        dialog = builder.create()
        dialog.show()
    }
}
