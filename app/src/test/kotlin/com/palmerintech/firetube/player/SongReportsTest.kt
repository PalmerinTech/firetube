package com.palmerintech.firetube.player

import com.palmerintech.firetube.extractor.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class SongReportsTest {

    private val song = SongNotStarted(
        track = Track("abc", "Title", "Artist", 200, null),
        state = "idle",
        error = "ERROR_CODE_IO_UNSPECIFIED",
        cause = "IOException",
        live = true,
        casting = false,
    )

    @Test
    fun keysAreTheDocumentedOnes() {
        assertEquals(
            mapOf(
                "video_id" to "abc",
                "title" to "Title",
                "artist" to "Artist",
                "player_state" to "idle",
                "error" to "ERROR_CODE_IO_UNSPECIFIED",
                "cause" to "IOException",
                "live" to "true",
                "casting" to "false",
            ),
            keysOf(song),
        )
    }

    @Test
    fun noErrorIsNone() {
        val keys = keysOf(song.copy(error = null, cause = null))
        assertEquals("none", keys["error"])
        assertEquals("none", keys["cause"])
    }
}
