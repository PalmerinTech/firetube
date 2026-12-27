package com.palmerintech.firetube.player

import com.google.firebase.crashlytics.CustomKeysAndValues
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Sends [SongNotStarted] to Crashlytics as a non-fatal report. The playback error is deliberately
 * not attached as the cause: its message can hold a stream URL, and those contain the user's IP
 * address. The song goes in this report's own keys, so it never shows up in a later crash.
 */
class SongReports(private val crashlytics: FirebaseCrashlytics) {
    fun send(song: SongNotStarted) {
        // With reports off, Crashlytics would keep this and send it if they were turned on later.
        if (!crashlytics.isCrashlyticsCollectionEnabled) return
        val keys = CustomKeysAndValues.Builder()
        keysOf(song).forEach { (key, value) -> keys.putString(key, value) }
        // Created only here, so Crashlytics groups the reports as one issue.
        val report = SongNotStartedException("Song not started: ${song.error ?: "no error"} (${song.state})")
        crashlytics.recordException(report, keys.build())
    }
}

private class SongNotStartedException(message: String) : Exception(message)

internal fun keysOf(song: SongNotStarted): Map<String, String> = mapOf(
    "video_id" to song.track.id,
    "title" to song.track.title,
    "artist" to song.track.artist,
    "player_state" to song.state,
    "error" to (song.error ?: "none"),
    "cause" to (song.cause ?: "none"),
    "live" to song.live.toString(),
    "casting" to song.casting.toString(),
)
