package com.mnz.navaride.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.mnz.navaride.ui.components.ArtworkImage
import com.mnz.navaride.ui.theme.NavaSurface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.PermissionState
import com.mnz.navaride.R
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.media.scanner.ScanErrorCode
import com.mnz.navaride.media.scanner.ScanProgress
import com.mnz.navaride.ui.components.EmptyState
import com.mnz.navaride.ui.components.TrackListItem

enum class LibraryTab {
    SONGS, ARTISTS, ALBUMS, FAVORITES
}

@Composable
fun LibraryScreen(
    tracks: List<Track>,
    onTrackClick: (tracks: List<Track>, index: Int) -> Unit,
    selectedTabIndex: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    searchQuery: String = "",
    onSearchChange: (String) -> Unit = {},
    openedGroupKey: String? = null,
    onOpenedGroupChange: (String?) -> Unit = {},
    currentTrackUri: String? = null,
    isPlaying: Boolean = false,
    onFavoriteToggle: (Track) -> Unit,
    onDeleteTrack: ((Track) -> Unit)? = null,
    permissionState: PermissionState = PermissionState.GRANTED,
    onRequestPermission: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    scanProgress: ScanProgress = ScanProgress(),
    onRescan: () -> Unit = {},
    modifier: Modifier = Modifier
) {

    val tabs = listOf(
        stringResource(R.string.tab_songs),
        stringResource(R.string.tab_artists),
        stringResource(R.string.tab_albums),
        stringResource(R.string.nav_favorites)
    )

    val artistGroups = remember(tracks) { groupByArtist(tracks) }
    val albumGroups = remember(tracks) { groupByAlbum(tracks) }
    val query = searchQuery.trim().lowercase()

    fun List<Track>.matching(): List<Track> = if (query.isEmpty()) this else filter {
        it.title.lowercase().contains(query) ||
            it.artist.lowercase().contains(query) ||
            it.album.lowercase().contains(query) ||
            it.displayName.lowercase().contains(query)
    }

    val groupSource = when (selectedTabIndex) {
        1 -> artistGroups
        2 -> albumGroups
        else -> emptyList()
    }
    val openedGroup = groupSource.firstOrNull { it.key == openedGroupKey }

    // Tracks shown as rows (null while a group list is shown instead)
    val filteredTracks: List<Track>? = when {
        selectedTabIndex == 0 -> tracks.matching()
        selectedTabIndex == 3 -> tracks.filter { it.isFavorite }.matching()
        openedGroup != null -> openedGroup.tracks.matching()
        else -> null
    }
    val visibleGroups: List<LibraryGroup> = if (filteredTracks == null) {
        groupSource.filter { query.isEmpty() || (it.name ?: "").lowercase().contains(query) }
    } else emptyList()

    BackHandler(enabled = openedGroup != null) { onOpenedGroupChange(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Permission Banner if denied
        if (permissionState != PermissionState.GRANTED) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.permission_storage_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (permissionState == PermissionState.PERMANENTLY_DENIED) {
                            stringResource(R.string.permission_permanently_denied_message)
                        } else {
                            stringResource(R.string.permission_storage_message)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (permissionState == PermissionState.PERMANENTLY_DENIED) {
                            Button(onClick = onOpenSettings) {
                                Text(stringResource(R.string.permission_open_settings))
                            }
                        } else {
                            Button(onClick = onRequestPermission) {
                                Text(stringResource(R.string.permission_storage_grant))
                            }
                        }
                    }
                }
            }
        }

        // Scan progress indicator
        if (scanProgress.isScanning) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.scan_in_progress),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = pluralStringResource(
                                R.plurals.scan_tracks_found,
                                scanProgress.scannedFilesCount,
                                scanProgress.scannedFilesCount
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    if (scanProgress.currentFileName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = scanProgress.currentFileName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        } else if (scanProgress.errorCode != null) {
            val errorMessage = when (scanProgress.errorCode) {
                ScanErrorCode.PERMISSION_DENIED -> stringResource(R.string.scan_error_permission_denied)
                ScanErrorCode.QUERY_FAILED -> stringResource(R.string.scan_error_query_failed)
                ScanErrorCode.CANCELLED -> stringResource(R.string.scan_error_cancelled)
                ScanErrorCode.UNKNOWN_ERROR -> stringResource(R.string.scan_error_unknown)
            }
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        // Search bar & Rescan button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.label_playlist_name_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onRescan,
                enabled = !scanProgress.isScanning && permissionState == PermissionState.GRANTED
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.action_rescan)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Navigation Tabs
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = {
                        onTabSelected(index)
                        onOpenedGroupChange(null)
                    },
                    text = { Text(title, style = MaterialTheme.typography.titleMedium) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (openedGroup != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onOpenedGroupChange(null) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
                Text(
                    text = openedGroup.name ?: stringResource(
                        if (selectedTabIndex == 1) R.string.label_unknown_artist else R.string.label_unknown_album
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onTrackClick(openedGroup.tracks, 0) },
                    enabled = openedGroup.tracks.isNotEmpty()
                ) {
                    Text(stringResource(R.string.action_play_all))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        val listState = rememberLazyListState()
        val rows = filteredTracks
        // On entering the screen or switching tab/group, jump straight to the playing track
        // (or the list start). Afterwards, follow the track only when it changes and is off-screen.
        val lastContext = remember { arrayOfNulls<Any>(1) }
        LaunchedEffect(currentTrackUri, selectedTabIndex, openedGroupKey, rows != null && rows.isNotEmpty()) {
            val context = Triple(selectedTabIndex, openedGroupKey, rows != null && rows.isNotEmpty())
            val contextChanged = lastContext[0] != context
            lastContext[0] = context
            val idx = rows?.indexOfFirst { it.contentUri == currentTrackUri } ?: -1
            when {
                idx >= 0 && contextChanged -> listState.scrollToItem(idx)
                idx >= 0 -> {
                    if (listState.layoutInfo.visibleItemsInfo.none { it.index == idx }) {
                        listState.animateScrollToItem(idx)
                    }
                }
                contextChanged -> listState.scrollToItem(0)
            }
        }

        if (rows != null && rows.isEmpty() || rows == null && visibleGroups.isEmpty()) {
            EmptyState(
                message = if (selectedTabIndex == 3) {
                    stringResource(R.string.state_empty_favorites)
                } else {
                    stringResource(R.string.state_empty_library)
                }
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                if (rows != null) {
                    itemsIndexed(
                        items = rows,
                        key = { _, t -> t.id }
                    ) { index, track ->
                        TrackListItem(
                            track = track,
                            onClick = { onTrackClick(rows, index) },
                            isCurrent = track.contentUri == currentTrackUri,
                            isPlaying = isPlaying,
                            onFavoriteToggle = { onFavoriteToggle(track) },
                            onDeleteClick = onDeleteTrack?.let { { it(track) } }
                        )
                    }
                } else {
                    items(items = visibleGroups, key = { it.key }) { group ->
                        GroupRow(
                            group = group,
                            unknownLabel = stringResource(
                                if (selectedTabIndex == 1) R.string.label_unknown_artist else R.string.label_unknown_album
                            ),
                            onClick = { onOpenedGroupChange(group.key) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupRow(group: LibraryGroup, unknownLabel: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkImage(
            contentUri = group.tracks.firstOrNull()?.contentUri,
            sizePx = 128,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(NavaSurface)
        ) {
            Text(
                text = (group.name ?: unknownLabel).take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.name ?: unknownLabel,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    group.subtitle,
                    pluralStringResource(R.plurals.library_track_count, group.tracks.size, group.tracks.size)
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
