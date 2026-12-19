package app.duet.music.ui.library

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import app.duet.music.domain.Track
import app.duet.music.extension.SourceRegistry
import app.duet.music.library.Playlists
import app.duet.music.ui.components.Artwork
import app.duet.music.ui.components.EmptyState
import app.duet.music.ui.components.ExplicitBadge
import app.duet.music.ui.components.MigrateGlyph
import app.duet.music.ui.components.PageScaffold
import app.duet.music.ui.components.PrimaryButton
import app.duet.music.ui.components.SourceDot
import app.duet.music.ui.components.SourceMarks
import app.duet.music.ui.components.diagonal
import app.duet.music.ui.components.staggerReveal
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
    /** The top-right button: move this playlist to another service, when the app offers it. */
    onMigrate: (() -> Unit)? = null,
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
                .filter { it.key !in have }.distinctBy { it.key }.take(3)
        }
    }

    var sort by remember(id) { mutableStateOf(PlaylistSort.Custom) }
    // "Custom order" is the order you put the songs in, so it is the list as stored; the rest sort a copy.
    val shown = remember(p.tracks, sort) {
        when (sort) {
            PlaylistSort.Custom -> p.tracks
            PlaylistSort.Title -> p.tracks.sortedBy { it.title.lowercase() }
            PlaylistSort.Artist -> p.tracks.sortedBy { it.artist.lowercase() }
            PlaylistSort.RecentlyAdded -> p.tracks.asReversed()
        }
    }
    // Moving songs up and down edits the stored order, so editing always shows that order.
    val visible = if (editing) p.tracks else shown

    val totalMin = (p.tracks.sumOf { it.durationMs ?: 0L } / 60_000L).toInt()
    // The owner is the one service every song comes from; a Duet playlist mixing services says Duet.
    val owner = p.tracks.mapNotNull { SourceMarks.nameOf(it.sourceId) }.distinct().singleOrNull() ?: "Duet"
    val heroSources = SourceMarks.of(p.tracks)
    val meta = "$owner · " + (if (p.tracks.size == 1) "1 song" else "${p.tracks.size} songs") + if (totalMin > 0) " · ${totalMin} min" else ""
    app.duet.music.ui.components.PageChrome(onBack, action = {
        app.duet.music.ui.components.RoundIconButton(
            MigrateGlyph, "Move playlist to another service", onClick = { onMigrate?.invoke() },
        )
    }) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = app.duet.music.ui.theme.DuetDimens.BottomSpace.dp)) {
            item {
                // The hero: a square cover on the left, what this is and what is in it on the right.
                PlaylistHero(p.tracks, p.name, kicker = null, meta = meta, sourceIds = heroSources, onEdit = { editing = true })
                // One wide Play, then round buttons for everything else, as the design has it.
                Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (visible.isNotEmpty()) app.duet.music.ui.components.PlayPill(Modifier.weight(1f)) { onPlay(visible, 0) }
                    if (visible.isNotEmpty()) app.duet.music.ui.components.RoundIconButton(DuetIcons.Shuffle, "Shuffle ${p.name}") { onPlay(visible.shuffled(), 0) }
                    PlaylistDownloadButton(p.tracks, downloads)
                }
                if (visible.size > 1 && !editing) SortControl(sort) { sort = it }
                if (editing || p.tracks.isEmpty()) Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("+ Add songs") { adding = true }
                    if (editing) Chip("Done") { editing = false }
                }
                if (editing) Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Rename") { renaming = true }
                    Chip("Delete playlist") { deleting = true }
                }
            }
            if (p.tracks.isEmpty()) item {
                EmptyState(icon = DuetIcons.Add, title = "No songs yet", body = "Tap Add songs, or hold any song and choose Add to playlist.")
            }
            itemsIndexed(visible, key = { _, t -> t.key }) { i, t ->
                val loaded = t.key == playingKey
                val offline = t.key in savedKeys
                Row(
                    Modifier.fillMaxWidth().animateItem().staggerReveal(i).heightIn(min = 56.dp).clip(duetShape(8))
                        // A swipe to the right puts the song next in the queue, the gesture the song menu also offers.
                        .then(if (editing) Modifier else Modifier.swipeToQueue { onAddToQueue(t) })
                        .then(if (editing) Modifier else Modifier.trackClick(t) { onPlay(visible, i) }).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Artwork(t.artworkUrl, seed = t.key, size = 44, radius = 6)
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            // The loaded song carries moving bars before its name, so it is clear which row the player is on.
                            if (loaded) app.duet.music.ui.components.PlayingBars(playing = playing)
                            Text(t.title, style = DuetType.RowTitle.copy(fontSize = 12.5f.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (loaded) DuetColors.Accent else DuetColors.Text, modifier = Modifier.weight(1f, fill = false))
                            if (t.explicit) ExplicitBadge()
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(t.artist, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false))
                            app.duet.music.ui.components.SourceDot(listOf(t.sourceId), size = 7)
                        }
                    }
                    if (editing) {
                        IconButton(onClick = { playlists.move(id, i, i - 1) }, enabled = i > 0) {
                            Icon(DuetIcons.ChevronDown, "Move ${t.title} up", tint = DuetColors.Text, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 180f })
                        }
                        IconButton(onClick = { playlists.move(id, i, i + 1) }, enabled = i < p.tracks.size - 1) {
                            Icon(DuetIcons.ChevronDown, "Move ${t.title} down", tint = DuetColors.Text, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { playlists.remove(id, t) }) { Icon(DuetIcons.Clear, "Remove ${t.title} from playlist", tint = DuetColors.TextDim, modifier = Modifier.size(20.dp)) }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            t.durationMs?.let { Text(formatTime(it), style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1) }
                            if (offline) Icon(DuetIcons.Check, contentDescription = "Saved on this phone", tint = DuetColors.TextDim, modifier = Modifier.size(13.dp))
                        }
                        val menu = app.duet.music.ui.components.LocalTrackMenu.current
                        IconButton(onClick = { menu(t) }, modifier = Modifier.size(44.dp)) {
                            Icon(DuetIcons.More, contentDescription = "More options for ${t.title}", tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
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
                        Modifier.fillMaxWidth().staggerReveal(i).heightIn(min = 56.dp).clip(duetShape(8))
                            .trackClick(t) { onPlay(recommended, i) }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Artwork(t.artworkUrl, seed = t.key, size = 44, radius = 6)
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(t.title, style = DuetType.RowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                if (t.explicit) ExplicitBadge()
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(t.artist, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false))
                                app.duet.music.ui.components.SourceDot(listOf(t.sourceId), size = 7)
                            }
                        }
                        IconButton(onClick = { onAddToQueue(t) }, modifier = Modifier.size(44.dp)) {
                            Icon(DuetIcons.Add, contentDescription = "Add ${t.title} to queue", tint = DuetColors.Text, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/** The shared hero of a playlist or collection page: 142 dp mosaic cover, optional kicker, title and meta line. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun PlaylistHero(
    tracks: List<Track>, title: String, kicker: String?, meta: String,
    sourceIds: List<String> = emptyList(),
    /** Long press the hero to enter edit mode, where the rename and reorder buttons live. */
    onEdit: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 16.dp)
            .then(if (onEdit != null) Modifier.combinedClickable(onClickLabel = "Edit playlist", onClick = {}, onLongClick = onEdit) else Modifier),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        app.duet.music.ui.components.TrackMosaic(tracks, size = 142)
        Column(Modifier.weight(1f).padding(bottom = 4.dp)) {
            if (!kicker.isNullOrBlank()) Text(
                kicker.uppercase(), style = DuetType.RowSub.copy(fontSize = 10.sp, letterSpacing = 0.9.sp, fontWeight = FontWeight.SemiBold),
                color = DuetColors.TextDim, maxLines = 1,
            )
            Text(
                DuetType.titled(title), style = DuetType.Display(21), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp).semantics { heading() },
            )
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SourceDot(sourceIds, size = 7, modifier = Modifier.padding(top = 4.dp))
                Text(meta, style = DuetType.RowSub.copy(fontSize = 10.sp), color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false))
            }
        }
    }
}

/** The left-aligned Sort word button; opens the four orders and applies the chosen one. */
@Composable
internal fun SortControl(sort: PlaylistSort, onSort: (PlaylistSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        Text(
            "Sort: " + sort.label, style = DuetType.RowSub.copy(fontWeight = FontWeight.SemiBold), color = DuetColors.TextDim, maxLines = 1,
            modifier = Modifier.heightIn(min = 44.dp).clip(duetShape(8))
                .clickable(role = Role.Button, onClickLabel = "Change the sort order, now " + sort.label) { open = true }
                .padding(vertical = 12.dp),
        )
        androidx.compose.material3.DropdownMenu(open, onDismissRequest = { open = false }, containerColor = DuetColors.SurfaceRaised, shape = duetShape(8)) {
            PlaylistSort.entries.forEach { s ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(s.label, color = if (s == sort) DuetColors.Accent else DuetColors.Text) },
                    onClick = { open = false; onSort(s) },
                )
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
internal fun Modifier.swipeToQueue(onQueue: () -> Unit): Modifier = composed {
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
internal fun PlaylistDownloadButton(tracks: List<Track>, downloads: app.duet.music.downloads.Downloads?) {
    if (tracks.isEmpty()) return
    if (downloads == null) {
        Box(Modifier.size(44.dp).clip(duetShape(22)), contentAlignment = Alignment.Center) {
            Icon(DuetIcons.Download, contentDescription = "Download all songs", tint = DuetColors.Text, modifier = Modifier.size(20.dp))
        }
        return
    }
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
    Text(label, style = DuetType.Chip, color = DuetColors.Text, modifier = modifier.heightIn(min = 40.dp).clip(duetShape(8))
        .background(DuetColors.Surface).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp))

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
