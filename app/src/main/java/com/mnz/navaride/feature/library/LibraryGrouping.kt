package com.mnz.navaride.feature.library

import com.mnz.navaride.domain.model.Track

/**
 * A group of tracks shown in the Artists or Albums tab.
 * [name] is null when the tag is missing; the UI shows a localized "unknown" label.
 */
data class LibraryGroup(
    val key: String,
    val name: String?,
    val subtitle: String?,
    val tracks: List<Track>
)

private val nameOrder = Comparator<LibraryGroup> { a, b ->
    when {
        a.name == null && b.name == null -> 0
        a.name == null -> 1
        b.name == null -> -1
        else -> String.CASE_INSENSITIVE_ORDER.compare(a.name, b.name)
    }
}

fun groupByArtist(tracks: List<Track>): List<LibraryGroup> =
    tracks.groupBy { it.artist.trim().lowercase() }
        .map { (key, list) ->
            LibraryGroup(
                key = "artist:$key",
                name = list.first().artist.trim().ifBlank { null },
                subtitle = null,
                tracks = list.sortedBy { it.title.lowercase() }
            )
        }
        .sortedWith(nameOrder)

fun groupByAlbum(tracks: List<Track>): List<LibraryGroup> =
    tracks.groupBy { track ->
        track.album.trim().lowercase() + "\u0000" +
            track.albumArtist.ifBlank { track.artist }.trim().lowercase()
    }.map { (key, list) ->
        val first = list.first()
        LibraryGroup(
            key = "album:$key",
            name = first.album.trim().ifBlank { null },
            subtitle = first.albumArtist.ifBlank { first.artist }.trim().ifBlank { null },
            tracks = list.sortedWith(
                compareBy<Track>({ it.discNumber ?: 0 }, { it.trackNumber ?: Int.MAX_VALUE }, { it.title.lowercase() })
            )
        )
    }.sortedWith(nameOrder)

/** Groups tracks by the folder they are stored in. A null name means the storage root. */
fun groupByFolder(tracks: List<Track>): List<LibraryGroup> =
    tracks.groupBy { it.folderPath.replace('\\', '/').trim().trim('/').lowercase() }
        .map { (key, list) ->
            val displayPath = list.first().folderPath.replace('\\', '/').trim().trim('/')
            LibraryGroup(
                key = "folder:$key",
                name = displayPath.substringAfterLast('/').ifBlank { null },
                subtitle = displayPath.substringBeforeLast('/', "").ifBlank { null },
                tracks = list.sortedBy { it.displayName.lowercase() }
            )
        }
        .sortedWith(nameOrder)
