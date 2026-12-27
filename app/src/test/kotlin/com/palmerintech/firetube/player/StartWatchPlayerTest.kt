package com.palmerintech.firetube.player

import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

/** With a real player, because it matters in which order listeners hear of an error and the skip after it. */
@UnstableApi
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class StartWatchPlayerTest {

    private fun missing(id: String) = MediaItem.Builder().setMediaId(id).setUri("file:///nowhere/$id.mp3").build()

    @Test
    fun theSongThatFailedIsReportedThoughAnEarlierListenerAlreadySkippedIt() = runTest {
        val player = ExoPlayer.Builder(ApplicationProvider.getApplicationContext()).build()
        val reports = mutableListOf<SongNotStarted>()
        try {
            // As in PlaybackService: its own listener, which skips, is added before the watch.
            player.addListener(object : Player.Listener {
                private var skipped = false

                override fun onPlayerError(error: PlaybackException) {
                    if (skipped) return
                    skipped = true
                    player.seekToNextMediaItem()
                    player.prepare()
                }
            })
            player.addListener(StartWatch(player, backgroundScope, { false }, { reports.add(it) }))
            player.setMediaItems(listOf(missing("a"), missing("b")))
            player.prepare()
            player.play()
            val deadline = System.nanoTime() + 10_000_000_000
            while (reports.isEmpty() && System.nanoTime() < deadline) {
                // Moves Robolectric's clock on too: the player waits for it before giving up on a file.
                shadowOf(Looper.getMainLooper()).idleFor(10, TimeUnit.MILLISECONDS)
                Thread.sleep(10)
            }
            assertEquals(listOf("a"), reports.map { it.track.id })
        } finally {
            player.release()
        }
    }
}
