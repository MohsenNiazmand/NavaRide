package com.mnz.navaride

import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.feature.library.groupByAlbum
import com.mnz.navaride.feature.library.groupByArtist
import com.mnz.navaride.feature.library.groupByFolder
import com.mnz.navaride.media.scanner.folderPathFrom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryGroupingTest {
    private fun t(id: Long, title: String, artist: String, album: String, track: Int? = null) = Track(
        id = id, contentUri = "u$id", sourceId = "s", sourceType = SourceType.INTERNAL, displayName = title,
        title = title, artist = artist, album = album, albumArtist = "", genre = "", year = null,
        trackNumber = track, discNumber = null, durationMs = 0, mimeType = "audio/mpeg", sizeBytes = 0,
        modifiedAt = 0, albumArtCacheKey = null
    )

    @Test fun artistsAreGroupedIgnoringCaseAndUnknownIsLast() {
        val groups = groupByArtist(listOf(t(1, "a", "Zed", "x"), t(2, "b", "zed", "x"), t(3, "c", "", "x"), t(4, "d", "Abe", "y")))
        assertEquals(listOf("Abe", "Zed", null), groups.map { it.name })
        assertEquals(2, groups[1].tracks.size)
    }

    @Test fun albumTracksAreOrderedByTrackNumber() {
        val groups = groupByAlbum(listOf(t(1, "b", "A", "Alb", 2), t(2, "a", "A", "Alb", 1), t(3, "c", "A", "", null)))
        assertEquals(listOf("Alb", null), groups.map { it.name })
        assertEquals(listOf(2L, 1L), groups[0].tracks.map { it.id })
        assertNull(groups[1].name)
    }

    @Test fun persianNamesAreGrouped() {
        val groups = groupByArtist(listOf(t(1, "x", "محسن", "a"), t(2, "y", "محسن", "b")))
        assertEquals(1, groups.size)
    }

    private fun inFolder(id: Long, folder: String) = t(id, "t$id", "a", "b").copy(folderPath = folder)

    @Test fun foldersAreGroupedAndRootIsLast() {
        val groups = groupByFolder(listOf(inFolder(1, "Music/Pop"), inFolder(2, "Music/Pop"), inFolder(3, ""), inFolder(4, "Download")))
        assertEquals(listOf("Download", "Pop", null), groups.map { it.name })
        assertEquals("Music", groups[1].subtitle)
        assertEquals(2, groups[1].tracks.size)
    }

    @Test fun folderPathIsDerivedFromRelativeAndFullPaths() {
        assertEquals("Music/Pop", folderPathFrom("Music/Pop/", "/storage/emulated/0"))
        assertEquals("Music/Pop", folderPathFrom("/storage/emulated/0/Music/Pop/a.mp3", "/storage/emulated/0"))
        assertEquals("", folderPathFrom("/storage/emulated/0/a.mp3", "/storage/emulated/0"))
        assertEquals("", folderPathFrom(null, "/storage/emulated/0"))
    }
}
