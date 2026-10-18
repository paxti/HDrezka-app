package com.paxti.hdrezkaapp.views.tv.player

import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.paxti.hdrezkaapp.R
import com.paxti.hdrezkaapp.utils.UnitsConverter
import java.util.concurrent.TimeUnit

/**
 * Prime Video style corner card asking for a 1–4 rating while the video keeps playing.
 * It never takes focus: the card is driven from PlayerFragment.onDispatchKeyEvent, so until the
 * viewer presses Up it doesn't interfere with the player controls. Number keys 1–4 rate directly.
 */
class RatingPromptOverlay(private val root: View) {
    private val handler = Handler(Looper.getMainLooper())
    private val titleView: TextView = root.findViewById(R.id.rating_prompt_title)
    private val hintView: TextView = root.findViewById(R.id.rating_prompt_hint)
    private val optionsView: LinearLayout = root.findViewById(R.id.rating_prompt_options)
    private val labels: Array<String> = root.resources.getStringArray(R.array.rate_viewing_options)
    private val options = ArrayList<TextView>()
    private var onResult: ((Int?) -> Unit)? = null
    private var engaged = false
    private var selected = DEFAULT_SELECTION

    val isShowing: Boolean
        get() = onResult != null

    init {
        val size = UnitsConverter.getPX(root.context, OPTION_SIZE_DP)
        val gap = UnitsConverter.getPX(root.context, OPTION_GAP_DP)
        for (i in labels.indices) {
            val option = TextView(root.context)
            option.text = "${i + 1}"
            option.gravity = Gravity.CENTER
            option.textSize = 18f
            option.setTextColor(root.context.getColor(R.color.white))
            option.setBackgroundResource(R.drawable.bg_rating_option)
            option.isFocusable = false
            val params = LinearLayout.LayoutParams(size, size)
            if (i > 0) params.marginStart = gap
            optionsView.addView(option, params)
            options.add(option)
        }
    }

    // onResult gets 1–4, or null when the card times out or is dismissed unrated
    fun show(title: String, onResult: (Int?) -> Unit) {
        this.onResult = onResult
        engaged = false
        selected = DEFAULT_SELECTION
        titleView.text = title
        optionsView.visibility = View.VISIBLE
        render()
        root.alpha = 0f
        root.visibility = View.VISIBLE
        root.animate().alpha(1f).setDuration(FADE_DURATION).start()
        restartTimeout()
    }

    fun dismiss() {
        finish(null)
    }

    /** Returns true when the key was meant for the card and must not reach the player. */
    fun handleKey(event: KeyEvent, controlsVisible: Boolean): Boolean {
        if (!isShowing) return false

        val digit = digitOf(event.keyCode)
        if (digit in 1..labels.size) {
            if (event.action == KeyEvent.ACTION_UP) finish(digit)
            return true
        }

        if (!engaged) {
            // Up opens the card only while the transport controls are hidden, so it never steals their navigation
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP && !controlsVisible) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    engaged = true
                    render()
                    restartTimeout()
                }
                return true
            }
            return false
        }

        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    val step = if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                    selected = (selected + step).coerceIn(0, labels.size - 1)
                    render()
                    restartTimeout()
                }
                return true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (event.action == KeyEvent.ACTION_UP) finish(selected + 1)
                return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_DPAD_UP -> {
                // Down/Back hide the card unrated; Up is swallowed so it doesn't pop the controls meanwhile
                if (event.keyCode != KeyEvent.KEYCODE_DPAD_UP && event.action == KeyEvent.ACTION_UP) finish(null)
                return true
            }
        }
        return false
    }

    private fun render() {
        for ((i, option) in options.withIndex()) {
            option.isSelected = engaged && i == selected
        }
        hintView.text = if (engaged) {
            "${labels[selected]}\n${root.context.getString(R.string.rate_viewing_hint_active)}"
        } else {
            root.context.getString(R.string.rate_viewing_hint)
        }
    }

    private fun finish(rating: Int?) {
        val callback = onResult ?: return
        onResult = null
        engaged = false
        handler.removeCallbacksAndMessages(null)
        callback(rating)

        if (rating != null) {
            // Brief thank-you in place of the options, then fade out
            titleView.text = root.context.getString(R.string.rate_viewing_thanks)
            optionsView.visibility = View.GONE
            hintView.text = labels[rating - 1]
            handler.postDelayed({ hide() }, THANKS_DURATION)
        } else {
            hide()
        }
    }

    private fun hide() {
        root.animate().alpha(0f).setDuration(FADE_DURATION).withEndAction {
            if (!isShowing) root.visibility = View.GONE
        }.start()
    }

    private fun restartTimeout() {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ finish(null) }, if (engaged) ENGAGED_TIMEOUT else IDLE_TIMEOUT)
    }

    private fun digitOf(keyCode: Int): Int = when (keyCode) {
        in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_9 -> keyCode - KeyEvent.KEYCODE_0
        in KeyEvent.KEYCODE_NUMPAD_1..KeyEvent.KEYCODE_NUMPAD_9 -> keyCode - KeyEvent.KEYCODE_NUMPAD_0
        else -> -1
    }

    companion object {
        private const val DEFAULT_SELECTION = 2 // "3 — Понравилось"
        private const val OPTION_SIZE_DP = 48
        private const val OPTION_GAP_DP = 10
        private const val FADE_DURATION = 300L
        private val IDLE_TIMEOUT = TimeUnit.SECONDS.toMillis(30)
        private val ENGAGED_TIMEOUT = TimeUnit.SECONDS.toMillis(15)
        private val THANKS_DURATION = TimeUnit.SECONDS.toMillis(2)
    }
}
