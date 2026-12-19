package app.duet.music.ui.search

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.duet.music.domain.Collection
import app.duet.music.domain.SearchKind
import app.duet.music.domain.Track
import app.duet.music.extension.PlaylistEdit
import app.duet.music.extension.SourceRegistry
import app.duet.music.ui.library.AddSongsSheet
import app.duet.music.ui.library.NameDialog
import app.duet.music.ui.library.PlaylistDownloadButton
import app.duet.music.ui.library.PlaylistHero
import app.duet.music.ui.library.PlaylistSort
import app.duet.music.ui.library.SortControl
import app.duet.music.ui.library.swipeToQueue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import app.duet.music.ui.components.Artwork
import app.duet.music.ui.components.EmptyState
import app.duet.music.ui.components.ExplicitBadge
import app.duet.music.ui.components.MigrateGlyph
import app.duet.music.ui.components.PageScaffold
import app.duet.music.ui.components.staggerReveal
import app.duet.music.ui.components.PrimaryButton
import app.duet.music.ui.components.RemoveDownloadDialog
import app.duet.music.ui.components.SourceMarks
import app.duet.music.ui.components.trackClick
import app.duet.music.ui.components.SourceLine
import app.duet.music.ui.player.formatTime
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.duetShape
import app.duet.music.ui.theme.DuetDimens
import app.duet.music.ui.theme.DuetIcons
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.duet.music.ui.theme.DuetType

/** An album's or playlist's songs, or an artist's top songs. Tap a song to play from there. */
@Composable
fun CollectionScreen(
    collection: Collection, sources: SourceRegistry, playingKey: String?, onPlay: (List<Track>, Int) -> Unit, onBack: () -> Unit,
    /** Songs already on the device (Downloaded, Cached): shown as they are, not loaded from a source. */
    preloaded: List<Track>? = null,
    /** Downloaded page: shows a remove button on each song that deletes its file. */
    onRemove: ((Track) -> Unit)? = null,
    /** Downloads ask first (a file is deleted); a playlist removes the song straight away. */
    askBeforeRemove: Boolean = true,
    /** Albums and playlists from a service: "Save to my playlists" copies the songs into a new Duet playlist. */
    onCopy: ((List<Track>) -> Unit)? = null,
    /** After a change to your playlist on the service (so Library can reload it). */
    onEdited: () -> Unit = {},
    /** Deletes your playlist on the service (or unfollows it); true when the service took it. Closes the page then. */
    onRemoveFromLibrary: (suspend (Collection) -> Boolean)? = null,
    /** Shows a button that saves every song here to the device. */
    downloads: app.duet.music.downloads.Downloads? = null,
    /** True while the loaded song is actually playing, for the moving bars on its row. */
    playing: Boolean = false,
    /** A swipe to queue or the recommended + button: puts a song at the end of the queue. */
    onAddToQueue: (Track) -> Unit = {},
    /** The top-right button: move this collection to another service, when the app offers it. */
    onMigrate: (() -> Unit)? = null,
) {
    val source = sources[collection.sourceId]
    // Your own playlist on a service you're signed in to: add, take out, move and rename here; the service checks you may.
    val editable = preloaded == null && source != null && source.account?.signedIn?.collectAsState()?.value == true &&
        source.addablePlaylists(listOf(collection)).isNotEmpty()
    val scope = rememberCoroutineScope()
    var editing by remember(collection.key) { mutableStateOf(false) }
    var busy by remember(collection.key) { mutableStateOf(false) }
    var note by remember(collection.key) { mutableStateOf<String?>(null) }
    var title by remember(collection.key) {
        mutableStateOf(if (collection.id == "liked" || collection.title.equals("Liked songs", ignoreCase = true)) "Liked Songs" else collection.title)
    }
    var adding by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    val refused = "${source?.manifest?.name ?: "The service"} didn't take that change. You can only edit playlists you made or can edit."
    var removing by remember { mutableStateOf<Track?>(null) }
    removing?.let { t -> RemoveDownloadDialog(t.title, onConfirm = { onRemove?.invoke(t) }, onDismiss = { removing = null }) }
    var tracks by remember(collection.key) { mutableStateOf(preloaded) }
    if (preloaded != null) tracks = preloaded
    var failed by remember(collection.key) { mutableStateOf(false) }
    if (preloaded == null) LaunchedEffect(collection.key) {
        runCatching { source?.collectionTracks(collection).orEmpty() }
            .onSuccess { tracks = it }.onFailure { failed = true; tracks = emptyList() }
    }
    /** Sends [edit] to the service and runs [onOk] once it took it. One change at a time. */
    fun change(edit: PlaylistEdit, onOk: () -> Unit) {
        if (busy || source == null) return
        busy = true; note = null
        scope.launch {
            val ok = try { source.editPlaylist(collection, edit) } catch (e: CancellationException) { throw e } catch (e: Exception) { false }
            if (ok) { onOk(); onEdited() } else note = refused
            busy = false
        }
    }
    if (adding && source != null) AddSongsSheet(
        SourceRegistry(listOf(source)), have = tracks.orEmpty().mapTo(HashSet()) { it.key },
        onAdd = { t ->
            scope.launch {
                val ok = try { source.addToPlaylist(collection, t) } catch (e: CancellationException) { throw e } catch (e: Exception) { false }
                if (ok) { tracks = tracks.orEmpty() + t; onEdited() } else note = refused
            }
        },
        onDismiss = { adding = false },
    )
    var deleting by remember { mutableStateOf(false) }
    if (deleting && source != null && onRemoveFromLibrary != null) app.duet.music.ui.library.RemoveFromLibraryDialog(
        collection, source.manifest.name, onDismiss = { deleting = false },
        onConfirm = {
            busy = true; note = null
            scope.launch { if (onRemoveFromLibrary(collection)) onBack() else note = refused; busy = false }
        },
    )
    if (renaming) NameDialog("Rename playlist", title, onDismiss = { renaming = false }, onDone = { name ->
        renaming = false
        val n = name.trim()
        if (n.isNotEmpty() && n != title) change(PlaylistEdit.Rename(n)) { title = n }
    })
    val what = when (collection.kind) {
        SearchKind.Artists -> "Top songs"
        SearchKind.Albums -> "Album"
        SearchKind.Playlists -> "Playlist"
        SearchKind.Songs, SearchKind.Videos -> ""
    }
    // Only Liked Songs and the library's own collections carry a kicker; albums and playlists do not.
    val kicker = if (collection.sourceId == "local" || collection.id == "spotify:collection:tracks") "Collection" else null
    val owner = collection.subtitle.removePrefix("$what · ").substringBefore(" · ").trim()
        .takeIf { it.isNotEmpty() && !it.endsWith(" song") && !it.endsWith(" songs") }
        ?: source?.manifest?.name ?: "Duet"
    val savedKeys = downloads?.saved?.collectAsState()?.value.orEmpty().mapTo(HashSet()) { it.key }
    var sort by remember(collection.key) { mutableStateOf(PlaylistSort.Custom) }
    // Songs like the last one in the list, from the service it came from; empty when it has none.
    var recommended by remember(collection.key) { mutableStateOf<List<Track>>(emptyList()) }
    val seed = tracks?.lastOrNull()
    LaunchedEffect(collection.key, seed?.key, tracks?.size) {
        val from = seed
        recommended = if (from == null) emptyList() else {
            val have = tracks.orEmpty().mapTo(HashSet()) { it.key }
            runCatching { sources[from.sourceId]?.similar(from).orEmpty() }.getOrDefault(emptyList())
                .filter { it.key !in have }.distinctBy { it.key }.take(3)
        }
    }
    app.duet.music.ui.components.PageChrome(onBack, action = {
        app.duet.music.ui.components.RoundIconButton(
            MigrateGlyph, "Move playlist to another service", onClick = { onMigrate?.invoke() },
        )
    }) {
        val list = tracks
        if (list == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = DuetColors.Accent) }
        else {
            val shown = if (editing) list else when (sort) {
                PlaylistSort.Custom -> list
                PlaylistSort.Title -> list.sortedBy { it.title.lowercase() }
                PlaylistSort.Artist -> list.sortedBy { it.artist.lowercase() }
                PlaylistSort.RecentlyAdded -> list.asReversed()
            }
            val totalMin = (list.sumOf { it.durationMs ?: 0L } / 60_000L).toInt()
            val countLabel = if (list.size == 1) "1 song" else "${list.size} songs"
            val meta = listOfNotNull(owner, countLabel, totalMin.takeIf { it > 0 }?.let { "$it min" }).joinToString(" · ")
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = app.duet.music.ui.theme.DuetDimens.BottomSpace.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item {
                    // The hero: a square cover on the left, what this is and what is in it on the right.
                    val heroSources = SourceMarks.of(list).ifEmpty { listOf(collection.sourceId) }
                    val onEditHero: (() -> Unit)? = if (editable) { { editing = !editing } } else null
                    PlaylistHero(list, title, kicker, meta, sourceIds = heroSources, onEdit = onEditHero)
                        if (list.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            app.duet.music.ui.components.PlayPill(Modifier.weight(1f)) { onPlay(shown, 0) }
                            app.duet.music.ui.components.RoundIconButton(DuetIcons.Shuffle, "Shuffle $title") { onPlay(shown.shuffled(), 0) }
                            PlaylistDownloadButton(list, downloads)
                        }
                        if (list.size > 1 && !editing) Box(Modifier.padding(bottom = 6.dp)) { SortControl(sort) { sort = it } }
                        if (editable && editing) Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EditChip("+ Add songs") { adding = true }
                            EditChip("Done") { editing = false }
                            EditChip("Rename") { renaming = true }
                        }
                        if (editing && onRemoveFromLibrary != null && source?.canRemoveFromLibrary(collection) == true) EditChip("Delete playlist") { if (!busy) deleting = true }
                        note?.let { Text(it, style = DuetType.RowSub, color = DuetColors.Accent, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
                        if (onCopy != null && collection.kind != SearchKind.Artists) Text(
                            "+ Save to my playlists", style = DuetType.Chip, color = DuetColors.TextDim,
                            modifier = Modifier.clip(duetShape(20)).clickable(role = Role.Button) { onCopy(list) }.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                }
                if (list.isEmpty()) item {
                    if (editable) Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        EmptyState(icon = DuetIcons.Add, title = "No songs yet", body = "Tap Add songs to fill it.")
                        EditChip("+ Add songs") { adding = true }
                    } else Column(Modifier.fillMaxWidth().padding(vertical = 24.dp)) {
                        EmptyState(
                            icon = DuetIcons.Info,
                            title = if (failed) "Couldn't load the songs" else "No songs here",
                            body = if (failed) "Check your internet and open it again." else "This one has no songs Duet can play.",
                        )
                    }
                } else {
                    itemsIndexed(shown, key = { i, t -> "$i-${t.key}" }) { i, t ->
                        val loaded = t.key == playingKey
                        val offline = t.key in savedKeys || (collection.sourceId == "local" && (collection.id == "downloaded" || collection.id == "cached"))
                        val menu = app.duet.music.ui.components.LocalTrackMenu.current
                        Row(
                            Modifier.fillMaxWidth().staggerReveal(i).heightIn(min = 56.dp).clip(duetShape(8))
                                .then(if (editing) Modifier else Modifier.swipeToQueue { onAddToQueue(t) })
                                .then(if (editing) Modifier else Modifier.trackClick(t) { onPlay(shown, i) }).padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Artwork(t.artworkUrl, seed = t.key, size = 44, radius = 6)
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    // The loaded song carries moving bars before its name, as every list in the app does.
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
                                fun swapped(l: List<Track>, a: Int) = l.toMutableList().also { m -> val x = m[a]; m[a] = m[a - 1]; m[a - 1] = x }
                                IconButton(onClick = { change(PlaylistEdit.MoveUp(i)) { tracks = tracks?.let { swapped(it, i) } } }, enabled = !busy && i > 0) {
                                    Icon(DuetIcons.ChevronDown, "Move ${t.title} up", tint = DuetColors.Text, modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 180f })
                                }
                                IconButton(onClick = { change(PlaylistEdit.MoveUp(i + 1)) { tracks = tracks?.let { swapped(it, i + 1) } } }, enabled = !busy && i < list.lastIndex) {
                                    Icon(DuetIcons.ChevronDown, "Move ${t.title} down", tint = DuetColors.Text, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { change(PlaylistEdit.Remove(i, t)) { tracks = tracks?.filterIndexed { j, _ -> j != i } } }, enabled = !busy) {
                                    Icon(DuetIcons.Clear, "Remove ${t.title} from playlist", tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    t.durationMs?.let { Text(formatTime(it), style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1) }
                                    if (offline) Icon(DuetIcons.Check, contentDescription = "Saved on this phone", tint = DuetColors.TextDim, modifier = Modifier.size(13.dp))
                                }
                                // Downloads keep a direct remove button; Liked and other lists drop it from the row.
                                if (onRemove != null && askBeforeRemove) IconButton(onClick = { removing = t }, modifier = Modifier.size(44.dp)) {
                                    Icon(DuetIcons.Clear, "Remove download", tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { menu(t) }, modifier = Modifier.size(44.dp)) {
                                    Icon(DuetIcons.More, contentDescription = "More options for ${t.title}", tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    // The count and length again at the end, so a long list says what it held without scrolling back.
                    item {
                        Text(
                            countLabel + if (totalMin > 0) " · $totalMin min" else "",
                            style = DuetType.RowSub, color = DuetColors.TextDim,
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                        )
                    }
                    // Songs like the ones already here; "+" puts one in the queue without leaving the page.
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
    }
}

@Composable
private fun EditChip(label: String, onClick: () -> Unit) =
    Text(label, style = DuetType.Chip, color = DuetColors.Text, modifier = Modifier.clip(duetShape(8)).background(DuetColors.Surface)
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp))
