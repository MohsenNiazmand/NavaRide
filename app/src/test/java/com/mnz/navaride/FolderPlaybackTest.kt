package com.mnz.navaride

import com.mnz.navaride.domain.model.AvailabilityState
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.feature.library.groupByFolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FolderPlaybackTest {

    private fun track(id: Long, title: String, folder: String) = Track(
        id = id,
        contentUri = "content://media/audio/$id",
        sourceId = "s",
        sourceType = SourceType.INTERNAL,
        displayName = "$title.mp3",
        title = title,
        artist = "Artist",
        album = "Album",
        albumArtist = "",
        genre = "",
        year = null,
        trackNumber = null,
        discNumber = null,
        durationMs = 180000,
        mimeType = "audio/mpeg",
        sizeBytes = 1024,
        modifiedAt = 0,
        albumArtCacheKey = null,
        availabilityState = AvailabilityState.AVAILABLE,
        folderPath = folder
    )

    @Test
    fun folderGroupsMaintainSeparateTrackLists() {
        val tracks = listOf(
            track(1, "Pop 1", "Music/Pop"),
            track(2, "Pop 2", "Music/Pop"),
            track(3, "Rock 1", "Music/Rock"),
            track(4, "Jazz 1", "Music/Jazz"),
            track(5, "Jazz 2", "Music/Jazz")
        )

        val groups = groupByFolder(tracks)
        assertEquals(3, groups.size)

        // Ordered by name: Jazz, Pop, Rock
        assertEquals("Jazz", groups[0].name)
        assertEquals(2, groups[0].tracks.size)

        assertEquals("Pop", groups[1].name)
        assertEquals(2, groups[1].tracks.size)

        assertEquals("Rock", groups[2].name)
        assertEquals(1, groups[2].tracks.size)
    }

    @Test
    fun advanceToNextFolderCalculatesCorrectIndices() {
        val folderSizes = listOf(2, 2, 1) // 3 folders
        var currentFolder = 0

        // Advance from folder 0 -> 1
        currentFolder = (currentFolder + 1) % folderSizes.size
        assertEquals(1, currentFolder)

        // Advance from folder 1 -> 2
        currentFolder = (currentFolder + 1) % folderSizes.size
        assertEquals(2, currentFolder)

        // Advance from folder 2 (last) -> loops back to 0
        currentFolder = (currentFolder + 1) % folderSizes.size
        assertEquals(0, currentFolder)
    }

    @Test
    fun advanceToPreviousFolderCalculatesCorrectIndices() {
        val folderCount = 3
        var currentFolder = 0

        // Previous from folder 0 -> loops back to 2 (last folder)
        currentFolder = if (currentFolder > 0) currentFolder - 1 else folderCount - 1
        assertEquals(2, currentFolder)

        // Previous from folder 2 -> 1
        currentFolder = if (currentFolder > 0) currentFolder - 1 else folderCount - 1
        assertEquals(1, currentFolder)

        // Previous from folder 1 -> 0
        currentFolder = if (currentFolder > 0) currentFolder - 1 else folderCount - 1
        assertEquals(0, currentFolder)
    }

    @Test
    fun skipsEmptyFoldersWhenAdvancing() {
        val folderGroups = listOf(
            listOf(track(1, "A1", "A")),
            emptyList(),
            listOf(track(2, "C1", "C"))
        )

        val currentIdx = 0
        var nextIdx = (currentIdx + 1) % folderGroups.size
        var attempts = 0
        while (folderGroups[nextIdx].isEmpty() && attempts < folderGroups.size) {
            nextIdx = (nextIdx + 1) % folderGroups.size
            attempts++
        }

        // Folder 1 was empty, should have skipped directly to Folder 2
        assertEquals(2, nextIdx)
        assertEquals("C1", folderGroups[nextIdx].first().title)
    }
}

