package com.mnz.navaride.feature.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.mnz.navaride.ui.components.ArtworkImage
import com.mnz.navaride.ui.components.ArtworkPlaceholder
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
import com.mnz.navaride.ui.theme.NavaSurface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
    onFolderTrackClick: ((allFolderGroups: List<List<Track>>, currentFolderIndex: Int, trackIndexInFolder: Int) -> Unit)? = null,
    onShuffleAll: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {

    val tabs = listOf(
        stringResource(R.string.tab_songs),
        stringResource(R.string.tab_artists),
        stringResource(R.string.tab_albums),
        stringResource(R.string.tab_folders),
        stringResource(R.string.nav_favorites)
    )

    // Compute only the active tab's grouping, off the main thread for libraries > 40 tracks,
    // so opening Library on weak head units does not freeze the UI computing unused tabs.
    val groupSource by produceState<List<LibraryGroup>>(
        initialValue = emptyList(),
        key1 = tracks,
        key2 = selectedTabIndex
    ) {
        val startMs = if (com.mnz.navaride.core.perf.PerfMonitor.enabled.value) {
            android.os.SystemClock.elapsedRealtime()
        } else 0L
        value = when (selectedTabIndex) {
            1 -> if (tracks.size <= 40) groupByArtist(tracks) else withContext(Dispatchers.Default) { groupByArtist(tracks) }
            2 -> if (tracks.size <= 40) groupByAlbum(tracks) else withContext(Dispatchers.Default) { groupByAlbum(tracks) }
            3 -> if (tracks.size <= 40) groupByFolder(tracks) else withContext(Dispatchers.Default) { groupByFolder(tracks) }
            else -> emptyList()
        }
        if (startMs > 0L && selectedTabIndex in 1..3) {
            com.mnz.navaride.core.perf.PerfMonitor.recordTiming(
                "library_group_tab_$selectedTabIndex",
                android.os.SystemClock.elapsedRealtime() - startMs,
                "tracks=${tracks.size} groups=${value.size}"
            )
        }
    }
    val folderGroups = if (selectedTabIndex == 3) groupSource else emptyList()

    // Debounce search query by 200ms so rapid typing never stalls the main thread on weak CPUs
    var debouncedQuery by remember { mutableStateOf(searchQuery.trim().lowercase()) }
    LaunchedEffect(searchQuery) {
        val normalized = searchQuery.trim().lowercase()
        if (normalized.isEmpty()) {
            debouncedQuery = ""
        } else {
            kotlinx.coroutines.delay(200L)
            debouncedQuery = normalized
        }
    }

    val openedGroup = remember(groupSource, openedGroupKey) {
        groupSource.firstOrNull { it.key == openedGroupKey }
    }

    // Tracks shown as rows (null while a group list is shown instead), filtered off the main thread
    val filteredTracks by produceState<List<Track>?>(
        initialValue = when {
            selectedTabIndex == 0 && debouncedQuery.isEmpty() -> tracks
            openedGroup != null && debouncedQuery.isEmpty() -> openedGroup.tracks
            selectedTabIndex == 0 || selectedTabIndex == 4 || openedGroup != null -> emptyList()
            else -> null
        },
        tracks, selectedTabIndex, openedGroup, debouncedQuery
    ) {
        value = when {
            selectedTabIndex == 0 -> {
                if (debouncedQuery.isEmpty()) tracks
                else if (tracks.size <= 40) tracks.filter { it.searchKey.contains(debouncedQuery) }
                else withContext(Dispatchers.Default) { tracks.filter { it.searchKey.contains(debouncedQuery) } }
            }
            selectedTabIndex == 4 -> {
                if (tracks.size <= 40) {
                    tracks.filter { it.isFavorite && (debouncedQuery.isEmpty() || it.searchKey.contains(debouncedQuery)) }
                } else {
                    withContext(Dispatchers.Default) {
                        tracks.filter { it.isFavorite && (debouncedQuery.isEmpty() || it.searchKey.contains(debouncedQuery)) }
                    }
                }
            }
            openedGroup != null -> {
                val src = openedGroup.tracks
                if (debouncedQuery.isEmpty()) src
                else if (src.size <= 40) src.filter { it.searchKey.contains(debouncedQuery) }
                else withContext(Dispatchers.Default) { src.filter { it.searchKey.contains(debouncedQuery) } }
            }
            else -> null
        }
    }
    val visibleGroups: List<LibraryGroup> = remember(filteredTracks, groupSource, debouncedQuery) {
        if (filteredTracks == null) {
            if (debouncedQuery.isEmpty()) groupSource
            else groupSource.filter { (it.name ?: "").lowercase().contains(debouncedQuery) }
        } else emptyList()
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isSearchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    fun deactivateSearch() {
        isSearchActive = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    BackHandler(enabled = openedGroup != null) { onOpenedGroupChange(null) }
    BackHandler(enabled = isSearchActive) { deactivateSearch() }

    // Ensure keyboard is hidden on enter and whenever tab or group changes without focusing any TextField
    LaunchedEffect(Unit) {
        keyboardController?.hide()
    }

    LaunchedEffect(selectedTabIndex, openedGroupKey) {
        if (isSearchActive) {
            deactivateSearch()
        } else {
            keyboardController?.hide()
        }
    }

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
            if (isSearchActive) {
                var textFieldValue by remember {
                    mutableStateOf(
                        TextFieldValue(
                            text = searchQuery,
                            selection = TextRange(searchQuery.length)
                        )
                    )
                }
                LaunchedEffect(searchQuery) {
                    if (textFieldValue.text != searchQuery) {
                        textFieldValue = TextFieldValue(
                            text = searchQuery,
                            selection = TextRange(searchQuery.length)
                        )
                    }
                }
                LaunchedEffect(Unit) {
                    searchFocusRequester.requestFocus()
                    keyboardController?.show()
                }
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { updated ->
                        textFieldValue = updated
                        if (updated.text != searchQuery) {
                            onSearchChange(updated.text)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .focusRequester(searchFocusRequester),
                    placeholder = { Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = {
                                onSearchChange("")
                                deactivateSearch()
                            }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_clear_search))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = { deactivateSearch() }
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    singleLine = true,
                    shape = RoundedCornerShape(30.dp)
                )
            } else {
                // Non-focusable placeholder bar until explicitly tapped, preventing Android/Compose
                // from auto-focusing a TextField and opening the soft keyboard on screen/tab/folder changes.
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(30.dp)
                        )
                        .clickable { isSearchActive = true }
                        .padding(start = 16.dp, end = if (searchQuery.isNotEmpty()) 4.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = searchQuery.ifEmpty { stringResource(R.string.search_hint) },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (searchQuery.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_clear_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (onShuffleAll != null) {
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = onShuffleAll,
                    modifier = Modifier.size(56.dp),
                    enabled = tracks.isNotEmpty()
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = stringResource(R.string.action_shuffle_all),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onRescan,
                modifier = Modifier.size(56.dp),
                enabled = !scanProgress.isScanning && permissionState == PermissionState.GRANTED
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.action_rescan),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Navigation Tabs
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            tabs.forEachIndexed { index, title ->
                val selected = selectedTabIndex == index
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.20f)
                            else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.06f)
                        )
                        .clickable {
                            if (isSearchActive) deactivateSearch()
                            onTabSelected(index)
                            onOpenedGroupChange(null)
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                        unknownLabelRes(selectedTabIndex)
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (selectedTabIndex == 3 && onFolderTrackClick != null) {
                            val folderIdx = folderGroups.indexOfFirst { it.key == openedGroup.key }
                            if (folderIdx >= 0) {
                                onFolderTrackClick(folderGroups.map { it.tracks }, folderIdx, 0)
                            } else {
                                onTrackClick(openedGroup.tracks, 0)
                            }
                        } else {
                            onTrackClick(openedGroup.tracks, 0)
                        }
                    },
                    enabled = openedGroup.tracks.isNotEmpty()
                ) {
                    Text(stringResource(R.string.action_play_all))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        val listState = rememberLazyListState()
        val gridState = rememberLazyGridState()
        LaunchedEffect(listState.isScrollInProgress, gridState.isScrollInProgress) {
            if ((listState.isScrollInProgress || gridState.isScrollInProgress) && isSearchActive) {
                deactivateSearch()
            }
        }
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
                message = if (selectedTabIndex == 4) {
                    stringResource(R.string.state_empty_favorites)
                } else {
                    stringResource(R.string.state_empty_library)
                }
            )
        } else {
            if (rows != null) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsIndexed(
                        items = rows,
                        key = { _, t -> t.id },
                        contentType = { _, _ -> "track" }
                    ) { index, track ->
                        TrackListItem(
                            track = track,
                            onClick = {
                                if (isSearchActive) deactivateSearch()
                                if (selectedTabIndex == 3 && openedGroup != null && onFolderTrackClick != null) {
                                    val folderIdx = folderGroups.indexOfFirst { it.key == openedGroup.key }
                                    if (folderIdx >= 0) {
                                        onFolderTrackClick(folderGroups.map { it.tracks }, folderIdx, index)
                                    } else {
                                        onTrackClick(rows, index)
                                    }
                                } else {
                                    onTrackClick(rows, index)
                                }
                            },
                            isCurrent = track.contentUri == currentTrackUri,
                            isPlaying = isPlaying,
                            loadArtwork = !listState.isScrollInProgress,
                            onFavoriteToggle = { onFavoriteToggle(track) },
                            onDeleteClick = onDeleteTrack?.let { { it(track) } }
                        )
                    }
                }
            } else {
                val unknownLabel = stringResource(
                    unknownLabelRes(selectedTabIndex)
                )
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(190.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    gridItems(items = visibleGroups, key = { it.key }) { group ->
                        GroupCard(
                            group = group,
                            unknownLabel = unknownLabel,
                            round = selectedTabIndex == 1,
                            folder = selectedTabIndex == 3,
                            loadArtwork = !gridState.isScrollInProgress,
                            onClick = {
                                if (isSearchActive) deactivateSearch()
                                onOpenedGroupChange(group.key)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun unknownLabelRes(tab: Int): Int = when (tab) {
    1 -> R.string.label_unknown_artist
    3 -> R.string.label_root_folder
    else -> R.string.label_unknown_album
}

@Composable
private fun GroupCard(
    group: LibraryGroup,
    unknownLabel: String,
    round: Boolean,
    folder: Boolean,
    loadArtwork: Boolean = true,
    onClick: () -> Unit
) {
    val isLite = com.mnz.navaride.core.perf.LocalPerformanceProfile.current.isLite
    val shape = if (round) CircleShape else RoundedCornerShape(18.dp)
    val firstTrack = group.tracks.firstOrNull()
    val artKey = firstTrack?.let {
        it.albumArtCacheKey ?: com.mnz.navaride.media.artwork.ArtworkLoader.buildAlbumCacheKey(
            artist = it.artist,
            albumArtist = it.albumArtist,
            album = it.album,
            fallbackUri = it.contentUri
        )
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = if (round) Alignment.CenterHorizontally else Alignment.Start
    ) {
        ArtworkImage(
            contentUri = firstTrack?.contentUri,
            cacheKey = artKey,
            sizePx = if (isLite) 256 else 384,
            loadEnabled = loadArtwork,
            deferMs = if (isLite) 60L else 0L,
            preferRgb565 = isLite,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
        ) {
            val placeholderIcon = when {
                folder -> Icons.Default.Folder
                round -> Icons.Default.Person
                else -> Icons.Default.Album
            }
            ArtworkPlaceholder(
                shape = shape,
                icon = placeholderIcon,
                monogram = if (!round && !folder) (group.name ?: unknownLabel).take(1) else null
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = group.name ?: unknownLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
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
