package com.palmerintech.firetube.player

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.palmerintech.firetube.extractor.Track
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.FileNotFoundException
import java.lang.reflect.Proxy

@UnstableApi
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class StartWatchTest {

    /** Only what [StartWatch] asks of a player; anything else fails the test. */
    private class FakePlayer {
        var playWhenReady = true
        var isPlaying = false
        var suppression = Player.PLAYBACK_SUPPRESSION_REASON_NONE
        var state = Player.STATE_BUFFERING
        var item: MediaItem? = null

        val player = Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, _ ->
            when (method.name) {
                "getPlayWhenReady" -> playWhenReady
                "isPlaying" -> isPlaying
                "getPlaybackSuppressionReason" -> suppression
                "getPlaybackState" -> state
                "getCurrentMediaItem" -> item
                else -> error("Unexpected call: ${method.name}")
            }
        } as Player
    }

    private val fake = FakePlayer()
    private val reports = mutableListOf<SongNotStarted>()

    private fun item(id: String) = MediaItems.of(Track(id, "Title $id", "Artist", 200, null))

    private fun TestScope.watch() = StartWatch(fake.player, backgroundScope, { false }, { reports.add(it) })

    private fun StartWatch.moveTo(id: String) {
        fake.item = item(id)
        onMediaItemTransition(fake.item, Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
    }

    private fun StartWatch.playing() {
        fake.isPlaying = true
        onIsPlayingChanged(true)
        fake.isPlaying = false
    }

    private fun StartWatch.fail(code: Int = PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND) =
        onPlayerError(PlaybackException("https://example.test/?ip=1.2.3.4", FileNotFoundException("gone"), code))

    private fun TestScope.pass(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun silentSongIsReportedAfterTenSeconds() = runTest {
        val watch = watch()
        watch.moveTo("a")
        pass(9_900)
        assertEquals(emptyList<SongNotStarted>(), reports)
        pass(100)
        val expected = SongNotStarted(MediaItems.trackOf(item("a")), "buffering", null, null, live = false, casting = false)
        assertEquals(listOf(expected), reports)
        pass(60_000)
        assertEquals(1, reports.size)
    }

    @Test
    fun failedThenSkippedSongIsReported() = runTest {
        val watch = watch()
        watch.moveTo("a")
        pass(3_000)
        watch.fail()
        watch.moveTo("b")
        assertEquals(listOf("a"), reports.map { it.track.id })
        assertEquals("idle", reports[0].state)
        assertEquals("ERROR_CODE_IO_FILE_NOT_FOUND", reports[0].error)
        assertEquals("FileNotFoundException", reports[0].cause)
        watch.playing()
        pass(20_000)
        assertEquals(1, reports.size)
    }

    @Test
    fun failedLastSongIsReportedAtTheTimeout() = runTest {
        val watch = watch()
        watch.moveTo("a")
        watch.fail()
        fake.state = Player.STATE_IDLE
        pass(10_000)
        assertEquals(listOf("ERROR_CODE_IO_FILE_NOT_FOUND"), reports.map { it.error })
        assertEquals("idle", reports[0].state)
    }

    @Test
    fun errorThenSuccessfulRetryIsNotReported() = runTest {
        val watch = watch()
        watch.moveTo("a")
        watch.fail()
        watch.playing()
        watch.moveTo("b")
        assertEquals(emptyList<SongNotStarted>(), reports)
    }

    @Test
    fun errorAfterTheSongPlayedIsNotReported() = runTest {
        val watch = watch()
        watch.moveTo("a")
        watch.playing()
        watch.fail()
        pass(20_000)
        watch.moveTo("b")
        assertEquals(emptyList<SongNotStarted>(), reports)
    }

    @Test
    fun sameSongSwappedAfterAnErrorIsNotReported() = runTest {
        val watch = watch()
        watch.moveTo("a")
        watch.fail()
        watch.moveTo("a")
        assertEquals(emptyList<SongNotStarted>(), reports)
    }

    @Test
    fun skippingWithoutAnErrorIsNotReported() = runTest {
        val watch = watch()
        watch.moveTo("a")
        pass(3_000)
        watch.moveTo("b")
        assertEquals(emptyList<SongNotStarted>(), reports)
    }

    @Test
    fun offlineIsNotReported() = runTest {
        val watch = watch()
        watch.moveTo("a")
        watch.fail(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)
        pass(20_000)
        watch.moveTo("b")
        assertEquals(emptyList<SongNotStarted>(), reports)
    }

    @Test
    fun heldUpByACallIsNotReported() = runTest {
        val watch = watch()
        watch.moveTo("a")
        pass(3_000)
        fake.suppression = Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS
        watch.onPlaybackSuppressionReasonChanged(fake.suppression)
        pass(60_000)
        assertEquals(emptyList<SongNotStarted>(), reports)
        fake.suppression = Player.PLAYBACK_SUPPRESSION_REASON_NONE
        watch.onPlaybackSuppressionReasonChanged(fake.suppression)
        pass(9_900)
        assertEquals(emptyList<SongNotStarted>(), reports)
        pass(100)
        assertEquals(listOf("a"), reports.map { it.track.id })
    }

    @Test
    fun pausingStopsTheClock() = runTest {
        val watch = watch()
        watch.moveTo("a")
        pass(3_000)
        fake.playWhenReady = false
        watch.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        pass(60_000)
        assertEquals(emptyList<SongNotStarted>(), reports)
    }
}
