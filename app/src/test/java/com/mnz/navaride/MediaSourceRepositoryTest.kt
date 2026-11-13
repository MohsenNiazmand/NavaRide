package com.mnz.navaride

import com.mnz.navaride.core.result.AppResult
import com.mnz.navaride.domain.model.MediaSource
import com.mnz.navaride.domain.model.SourceState
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.media.source.FakeMediaSourceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSourceRepositoryTest {

    @Test
    fun `observeSources returns initial sources`() = runBlocking {
        val repo = FakeMediaSourceRepository()
        val sources = repo.observeSources().first()
        assertEquals(2, sources.size)
        assertEquals("internal_test", sources[0].id)
        assertEquals("usb_test", sources[1].id)
    }

    @Test
    fun `addSource appends source to flow`() = runBlocking {
        val repo = FakeMediaSourceRepository()
        val newSource = MediaSource(
            id = "saf_folder",
            type = SourceType.OTHER,
            displayName = "My Music Folder",
            rootUri = "content://tree/music",
            state = SourceState.AVAILABLE
        )
        val result = repo.addSource(newSource)
        assertTrue(result is AppResult.Success)

        val sources = repo.observeSources().first()
        assertEquals(3, sources.size)
        assertTrue(sources.any { it.id == "saf_folder" })
    }

    @Test
    fun `removeSource deletes source from flow`() = runBlocking {
        val repo = FakeMediaSourceRepository()
        repo.removeSource("usb_test")

        val sources = repo.observeSources().first()
        assertEquals(1, sources.size)
        assertEquals("internal_test", sources[0].id)
    }

    @Test
    fun `setSourceState updates disconnected state`() = runBlocking {
        val repo = FakeMediaSourceRepository()
        repo.setSourceState("usb_test", SourceState.DISCONNECTED)

        val source = repo.getSourceById("usb_test")
        assertTrue(source is AppResult.Success)
        assertEquals(SourceState.DISCONNECTED, (source as AppResult.Success).data.state)
    }
}
