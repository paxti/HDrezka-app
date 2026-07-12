package com.paxti.hdrezkaapp.utils

import com.paxti.hdrezkaapp.objects.SettingsData
import com.paxti.hdrezkaapp.objects.Stream

sealed class StreamPick {
    data class Auto(val stream: Stream) : StreamPick()
    data class Manual(val streams: ArrayList<Stream>) : StreamPick()
}

/**
 * Decides which stream(s) should be auto-selected vs handed back for manual
 * choice, given the user's quality preferences. Pure, view-agnostic logic
 * extracted from FilmPresenter.initStreams.
 */
object StreamSelector {
    fun pick(streams: ArrayList<Stream>): StreamPick {
        return if (SettingsData.isMaxQuality == true) {
            StreamPick.Auto(streams[streams.size - 1])
        } else if (SettingsData.defaultQuality != null) {
            var found: Stream? = null

            for (stream in streams) {
                if (stream.quality == SettingsData.defaultQuality) {
                    found = stream
                }
            }

            if (found != null) {
                StreamPick.Auto(found)
            } else {
                StreamPick.Auto(streams[streams.size - 1])
            }
        } else {
            StreamPick.Manual(streams)
        }
    }
}
