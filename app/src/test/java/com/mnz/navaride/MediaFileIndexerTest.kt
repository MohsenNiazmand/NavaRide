package com.mnz.navaride

import com.mnz.navaride.media.scanner.MediaFileIndexer
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaFileIndexerTest {
    @Test fun onlyUnknownPathsAreReturned() {
        val result = MediaFileIndexer.findUnindexed(
            listOf("/sdcard/Music/a.mp3", "/sdcard/Music/b.mp3"),
            setOf("/sdcard/Music/a.mp3")
        )
        assertEquals(listOf("/sdcard/Music/b.mp3"), result)
    }

    @Test fun allKnownMeansNothingToScan() =
        assertEquals(emptyList<String>(), MediaFileIndexer.findUnindexed(listOf("/a.mp3"), setOf("/a.mp3")))
}
