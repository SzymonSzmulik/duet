package app.duet.music.ui.library

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import app.duet.music.domain.Track
import app.duet.music.extension.SourceRegistry
import app.duet.music.library.Playlists
import app.duet.music.ui.components.Artwork
import app.duet.music.ui.components.EmptyState
import app.duet.music.ui.components.PageScaffold
import app.duet.music.ui.components.PrimaryButton
import app.duet.music.ui.components.diagonal
import app.duet.music.ui.components.trackClick
import app.duet.music.ui.player.formatTime
import app.duet.music.ui.search.SearchField
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.DuetIcons
import app.duet.music.ui.theme.DuetType
import app.duet.music.ui.theme.duetShape
import kotlinx.coroutines.delay

/**
 * One of your playlists: Play and Add songs on top; Edit to rename it, move songs up or down and take
 * songs out. Songs from Spotify and YouTube Music sit side by side.
 */
@Composable
fun PlaylistScreen(
    id: String, playlists: Playlists, sources: SourceRegistry, playingKey: String?,
    onPlay: (List<Track>, Int) -> Unit, onBack: () -> Unit,
    downloads: app.duet.music.downloads.Downloads? = null,
    /** Puts a song at the end of the queue; a swipe to the right on a row uses this. */
    onAddToQueue: (Track) -> Unit = {},
    /** True while the loaded song is actually playing, for the moving bars on its row. */
    playing: Boolean = false,
) {
    val p = playlists.list.collectAsState().value.firstOrNull { it.id == id }
    if (p == null) { LaunchedEffect(Unit) { onBack() }; return }
    var editing by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    if (deleting) DeletePlaylistDialog(p.name, onConfirm = { playlists.delete(id) }, onDismiss = { deleting = false })
    if (adding) AddSongsSheet(sources, have = p.tracks.mapTo(HashSet()) { it.key }, onAdd = { playlists.add(id, it) }, onDismiss = { adding = false })
    if (renaming) NameDialog("Rename playlist", p.name, onDone = { playlists.rename(id, it); renaming = false }, onDismiss = { renaming = false })

    val savedKeys = downloads?.saved?.collectAsState()?.value.orEmpty().mapTo(HashSet()) { it.key }
    // Songs like the last one in the list, asked of the service it came from; empty when it has nothing to offer.
    var recommended by remember { mutableStateOf<List<Track>>(emptyList()) }
    val seed = p.tracks.lastOrNull()
    LaunchedEffect(seed?.key, p.tracks.size) {
        val from = seed
        recommended = if (from == null) emptyList() else {
            val have = p.tracks.mapTo(HashSet()) { it.key }
            runCatching { sources[from.sourceId]?.similar(from).orEmpty() }.getOrDefault(emptyList())
                .filter { it.key !in have }.distinctBy { it.key }.take(5)
        }
    }

    var sort by remember { mutableStateOf(PlaylistSort.Custom) }
    // "Custom order" is the order you put the songs in, so it is the list as stored; the rest sort a copy.
    val shown = remember(p.tracks, sort) {
        when (sort) {
            PlaylistSort.Custom -> p.tracks
            PlaylistSort.Title -> p.tracks.sortedBy { it.title.lowercase() }
            PlaylistSort.Artist -> p.tracks.sortedBy { it.artist.lowercase() }
            PlaylistSort.RecentlyAdded -> p.tracks.asReversed()
        }
    }

    val totalMin = (p.tracks.sumOf { it.durationMs ?: 0L } / 60_000L).toInt()
    val meta = "Duet · " + (if (p.tracks.size == 1) "1 song" else "${p.tracks.size} songs") + if (totalMin > 0) " · ${totalMin} min" else ""
    PageScaffold(p.name, onBack, subtitle = meta, scroll = false) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
            item {
                Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Cover: 2x2 mosaic of the first four tracks (or a placeholder when empty).
                    Box(Modifier.size(96.dp).clip(duetShape(12)).background(DuetColors.Surface)) {
                        val cover = p.tracks.take(4)
                        if (cover.isEmpty()) Artwork(null, diagonal(0xFF3A3A3A, 0xFF111111), size = 96, radius = 12)
                        else Column(Modifier.fillMaxSize()) {
                            cover.chunked(2).forEachIndexed { rowIdx, row ->
                                Row(Modifier.weight(1f)) {
                                    row.forEach { t -> Artwork(t.artworkUrl, diagonal(0xFF2A2622, 0xFF141210), size = 48, radius = 0) }
                                    if (row.size == 1) Spacer(Modifier.size(48.dp))
                                }
                            }
                            if (cover.size <= 2) Spacer(Modifier.weight(1f))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (p.tracks.isNotEmpty()) PrimaryButton("Play", onClick = { onPlay(shown, 0) })
                            if (p.tracks.isNotEmpty()) Chip("Shuffle") { onPlay(shown.shuffled(), 0) }
                            PlaylistDownloadButton(p.tracks, downloads)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip("+ Add songs") { adding = true }
                            Chip(if (editing) "Done" else "Edit") { editing = !editing }
                        }
                    }
                }
                // Sort is a plain word, not a control: it names the order in use and cycles through the rest.
                if (p.tracks.size > 1) Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        "Sort: " + sort.label, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1,
                        modifier = Modifier.heightIn(min = 44.dp).clip(duetShape(8))
                            .clickable(role = Role.Button, onClickLabel = "Change the order, now " + sort.label) {
                                sort = PlaylistSort.entries[(sort.ordinal + 1) % PlaylistSort.entries.size]
                            }
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                    )
                }
                if (editing) Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Rename") { renaming = true }
                    Chip("Delete playlist") { deleting = true }
                }
            }
            if (p.tracks.isEmpty()) item {
                EmptyState(icon = DuetIcons.Add, title = "No songs yet", body = "Tap Add songs, or hold any song and choose Add to playlist.")
            }
            itemsIndexed(shown, key = { _, t -> t.key }) { i, t ->
                val loaded = t.key == playingKey
                val offline = t.key in savedKeys
                Row(
                    Modifier.fillMaxWidth().animateItem().heightIn(min = 56.dp).clip(duetShape(8))
                        // A swipe to the right puts the song next in the queue, the gesture the song menu also offers.
                        .then(if (editing) Modifier else Modifier.swipeToQueue { onAddToQueue(t) })
                        .then(if (editing) Modifier else Modifier.trackClick(t) { onPlay(shown, i) }).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Artwork(t.artworkUrl, app.duet.music.ui.components.placeholderArt(t.key), size = 44, radius = 6)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(t.title, style = DuetType.RowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (loaded) DuetColors.Accent else DuetColors.Text, modifier = Modifier.weight(1f, fill = false))
                            // The loaded song carries moving bars, so it is clear which row the player is on.
                            if (loaded) app.duet.music.ui.components.PlayingBars(playing = playing, height = 12)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(t.artist, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false))
                            app.duet.music.ui.components.SourceDot(listOf(t.sourceId), size = 7)
                            if (offline) Icon(DuetIcons.Check, contentDescription = "Saved on this phone", tint = DuetColors.TextDim, modifier = Modifier.size(13.dp))
                        }
                    }
                    if (editing) {
                        IconButton(onClick = { playlists.move(id, i, i - 1) }, enabled = i > 0) {
                            Icon(DuetIcons.ChevronDown, "Move ${t.title} up", tint = DuetColors.Text, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 180f })
                        }
                        IconButton(onClick = { playlists.move(id, i, i + 1) }, enabled = i < p.tracks.size - 1) {
                            Icon(DuetIcons.ChevronDown, "Move ${t.title} down", tint = DuetColors.Text, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { playlists.remove(id, t) }) { Icon(DuetIcons.Clear, "Remove ${t.title} from playlist", tint = DuetColors.TextDim, modifier = Modifier.size(18.dp)) }
                    } else {
                        t.durationMs?.let { Text(formatTime(it), style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1) }
                        val menu = app.duet.music.ui.components.LocalTrackMenu.current
                        IconButton(onClick = { menu(t) }, modifier = Modifier.size(44.dp)) {
                            Icon(DuetIcons.More, contentDescription = "More options for ${t.title}", tint = DuetColors.TextDim, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            // The count and length again at the end, so a long list says what it held without scrolling back.
            if (p.tracks.isNotEmpty()) item {
                Text(
                    (if (p.tracks.size == 1) "1 song" else "${p.tracks.size} songs") + if (totalMin > 0) " · $totalMin min" else "",
                    style = DuetType.RowSub, color = DuetColors.TextDim,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                )
            }
            // Songs like the ones already in the list; "+" puts one in without leaving the page.
            if (recommended.isNotEmpty()) {
                item {
                    Text(DuetType.titled("Recommended songs"), style = DuetType.SectionTitle, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                }
                itemsIndexed(recommended, key = { _, t -> "rec-" + t.key }) { i, t ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(duetShape(8))
                            .trackClick(t) { onPlay(recommended, i) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Artwork(t.artworkUrl, app.duet.music.ui.components.placeholderArt(t.key), size = 44, radius = 6)
                        Column(Modifier.weight(1f)) {
                            Text(t.title, style = DuetType.RowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(t.artist, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false))
                                app.duet.music.ui.components.SourceDot(listOf(t.sourceId), size = 7)
                            }
                        }
                        IconButton(onClick = { playlists.add(id, t) }, modifier = Modifier.size(44.dp)) {
                            Icon(DuetIcons.Add, contentDescription = "Add ${t.title} to ${p.name}", tint = DuetColors.Text, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/** The order the songs are listed in. "Custom order" is the order they were put in. */
enum class PlaylistSort(val label: String) {
    Custom("Custom order"), Title("Title"), Artist("Artist"), RecentlyAdded("Recently added")
}

/**
 * A drag to the right, far enough to mean it, queues the song. The row does not move with the finger: it is a
 * shortcut for the menu item, not a reveal, so nothing can be left half open.
 */
private fun Modifier.swipeToQueue(onQueue: () -> Unit): Modifier = composed {
    pointerInput(onQueue) {
        var travel = 0f
        detectHorizontalDragGestures(
            onDragStart = { travel = 0f },
            onDragEnd = { if (travel > 64f) onQueue() },
        ) { _, delta -> travel += delta }
    }
}

/**
 * Download the whole list: a ring that fills while songs come down, a tick once every one is on the phone.
 */
@Composable
private fun PlaylistDownloadButton(tracks: List<Track>, downloads: app.duet.music.downloads.Downloads?) {
    if (downloads == null || tracks.isEmpty()) return
    val saved = downloads.saved.collectAsState().value.mapTo(HashSet()) { it.key }
    val busy = downloads.inProgress.collectAsState().value
    val done = tracks.count { it.key in saved }
    val running = tracks.count { it.key in busy }
    val all = done == tracks.size
    Box(
        Modifier.size(44.dp).clip(duetShape(22))
            .clickable(enabled = !all, role = Role.Button, onClickLabel = if (all) "Saved on this phone" else "Download ${tracks.size} songs") {
                tracks.filter { it.key !in saved }.forEach { downloads.download(it) }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (running > 0) CircularProgressIndicator(
            progress = { (done.toFloat() / tracks.size).coerceIn(0f, 1f) },
            color = DuetColors.Accent, trackColor = DuetColors.Line, strokeWidth = 2.dp, modifier = Modifier.size(26.dp),
        )
        Icon(
            if (all) DuetIcons.Check else DuetIcons.Download,
            contentDescription = if (all) "All songs saved on this phone" else "Download all songs",
            tint = if (all) DuetColors.Accent else DuetColors.Text, modifier = Modifier.size(if (running > 0) 14.dp else 20.dp),
        )
    }
}

@Composable
private fun Chip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Text(label, style = DuetType.Chip, color = DuetColors.Text, modifier = modifier.heightIn(min = 40.dp).clip(duetShape(8)).border(1.dp, DuetColors.Line, duetShape(8))
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp))

/** Search every service you can play from and add songs with one tap each; the sheet stays open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSongsSheet(sources: SourceRegistry, have: Set<String>, onAdd: (Track) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Track>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val added = remember { mutableStateOf(setOf<String>()) }
    LaunchedEffect(query) {
        if (query.isBlank()) { results = emptyList(); return@LaunchedEffect }
        delay(350) // wait for typing to pause
        loading = true
        results = sources.music.filter { it.playableNow }
            .flatMap { s -> runCatching { s.search(query).take(10) }.getOrDefault(emptyList()) }
        loading = false
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = DuetColors.Surface, contentColor = DuetColors.Text, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().heightIn(min = 400.dp).padding(horizontal = 16.dp)) {
            Text(DuetType.titled("Add songs"), style = DuetType.SectionTitle, modifier = Modifier.padding(bottom = 10.dp))
            SearchField(query, { query = it }, onSubmit = {}, placeholder = "Find songs to add")
            Spacer(Modifier.height(8.dp))
            if (loading && results.isEmpty()) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = DuetColors.Accent) }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                itemsIndexed(results, key = { i, t -> "$i-${t.key}" }) { _, t ->
                    val inIt = t.key in have || t.key in added.value
                    Row(
                        Modifier.fillMaxWidth().clip(duetShape(8)).clickable(enabled = !inIt, role = Role.Button) { onAdd(t); added.value = added.value + t.key }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Artwork(t.artworkUrl, diagonal(0xFF3A3A3A, 0xFF111111), size = 44, radius = 6)
                        Column(Modifier.weight(1f)) {
                            Text(t.title, style = DuetType.RowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(t.artist, sources[t.sourceId]?.shortName).joinToString(" · "), style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1)
                        }
                        Icon(if (inIt) DuetIcons.Check else DuetIcons.Add, if (inIt) "Added" else "Add ${t.title}",
                            tint = if (inIt) DuetColors.Accent else DuetColors.Text, modifier = Modifier.size(22.dp))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Asks for a name (new playlist, rename). */
@Composable
fun NameDialog(title: String, initial: String, onDone: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DuetColors.SurfaceRaised,
        titleContentColor = DuetColors.Text,
        title = { Text(title) },
        text = {
            androidx.compose.material3.OutlinedTextField(
                name, { name = it }, singleLine = true, placeholder = { Text("Name", color = DuetColors.TextDim) },
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedTextColor = DuetColors.Text, unfocusedTextColor = DuetColors.Text,
                    focusedBorderColor = DuetColors.Accent, unfocusedBorderColor = DuetColors.Line, cursorColor = DuetColors.Accent,
                ),
            )
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { onDone(name) }) { Text("Save", color = DuetColors.Accent) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel", color = DuetColors.TextDim) } },
    )
}
