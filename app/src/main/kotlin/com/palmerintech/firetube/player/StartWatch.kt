package com.palmerintech.firetube.player

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.palmerintech.firetube.extractor.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import timber.log.Timber

/** A song that should have been playing but never made a sound. */
data class SongNotStarted(
    val track: Track,
    val state: String,
    val error: String?,
    val cause: String?,
    val live: Boolean,
    val casting: Boolean,
)

/**
 * Reports songs that should be playing but never made a sound, so they can be reproduced later.
 * The clock starts when an item becomes current with play on, when play is pressed, or when
 * something that held playback back (a phone call) lets go. It stops as soon as audio plays, on
 * pause, while held back, on a new item, or on an error from being offline. A song is reported
 * [TIMEOUT_MS] after the clock starts, or sooner if it failed and something moved on from it.
 * At most one report per start.
 */
class StartWatch(
    private val player: Player,
    private val scope: CoroutineScope,
    private val isCasting: () -> Boolean,
    private val report: (SongNotStarted) -> Unit,
) : Player.Listener {
    /** The item we are waiting to hear; null once it played, was reported, was paused or is excused. */
    private var watched: MediaItem? = null
    private var lastError: PlaybackException? = null
    private var job: Job? = null

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        // It failed and was moved on from (the service's skip, or the user). The same id is just a swap.
        val failed = watched
        if (failed != null && lastError != null && mediaItem?.mediaId != failed.mediaId) finish(stateName(Player.STATE_IDLE))
        start()
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = start()

    override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) = start()

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying) stop()
    }

    override fun onPlayerError(error: PlaybackException) {
        if (watched == null) return
        // Don't ask the player anything here: the service's listener may already have skipped ahead.
        if (error.isOffline()) stop() else lastError = error
    }

    private fun start() {
        stop()
        if (!player.playWhenReady || player.isPlaying) return
        if (player.playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) return
        watched = player.currentMediaItem ?: return
        job = scope.launch {
            delay(TIMEOUT_MS)
            finish(stateName(player.playbackState))
        }
    }

    private fun stop() {
        job?.cancel()
        watched = null
        lastError = null
    }

    private fun finish(state: String) {
        val item = watched ?: return
        val error = lastError
        stop()
        Timber.w("Song not started (%s): %s", state, item.mediaId)
        report(
            SongNotStarted(
                track = MediaItems.trackOf(item),
                state = state,
                // Names only: an error's message can hold a stream URL, and with it the user's IP address.
                error = error?.errorCodeName,
                cause = error?.let { e -> generateSequence<Throwable>(e) { it.cause }.take(10).last().javaClass.simpleName },
                live = MediaItems.isLive(item),
                casting = isCasting(),
            ),
        )
    }

    private fun stateName(state: Int) = when (state) {
        Player.STATE_IDLE -> "idle"
        Player.STATE_BUFFERING -> "buffering"
        Player.STATE_READY -> "ready"
        Player.STATE_ENDED -> "ended"
        else -> state.toString()
    }

    companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
