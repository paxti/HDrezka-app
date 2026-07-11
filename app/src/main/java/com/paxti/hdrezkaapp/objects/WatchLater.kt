package com.paxti.hdrezkaapp.objects

data class WatchLater(
    var id: String,
    val date: String,
    val filmLInk: String,
    val name: String,
    val info: String?,
    val additionalInfo: String,
    val lastSeason: String? = null,
    val lastEpisode: String? = null,
    val lastVoiceId: String? = null
) {
    var posterPath: String? = null
}
