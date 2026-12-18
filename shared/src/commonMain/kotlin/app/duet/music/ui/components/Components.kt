package app.duet.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.duetShape
import app.duet.music.ui.theme.DuetDimens
import app.duet.music.ui.theme.DuetIcons
import app.duet.music.ui.theme.DuetType
import coil3.compose.AsyncImage

/**
 * Source is always mark + text, never colour alone (SPEC §1). The mark takes the highlight colour, not the
 * service's own red or green, so a style's colours are the only colours on screen (D67).
 */
@Composable
fun SourceLine(
    text: String, textColor: Color = DuetColors.TextDim, dotSize: Int = 6, fontSize: Int = 13,
    /** The services behind the row. When set, a coloured dot follows the text instead of naming them (D79). */
    sourceIds: List<String> = emptyList(),
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        // Without a service to show, the old plain mark still opens the line.
        if (sourceIds.isEmpty()) Box(Modifier.size(dotSize.dp).background(DuetColors.Accent, duetShape(2)))
        Text(
            text, color = textColor, style = DuetType.RowSub.copy(fontSize = fontSize.sp),
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
        )
        SourceDot(sourceIds)
    }
}

/** Square artwork: a remote image when [url] is set, else the [placeholder] gradient. */
@Composable
fun Artwork(url: String?, placeholder: Brush, size: Int, radius: Int, modifier: Modifier = Modifier) {
    val shape = duetShape(radius)
    Box(modifier.size(size.dp).clip(shape).background(placeholder)) {
        if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
    }
}

/**
 * Square artwork with the stand-in picture drawn from the item's own id: the wash plus a few large abstract
 * shapes, so a list without covers still reads as a list of different records.
 */
@Composable
fun Artwork(url: String?, seed: String, size: Int, radius: Int, modifier: Modifier = Modifier) {
    val shape = duetShape(radius)
    Box(modifier.size(size.dp).clip(shape).background(placeholderArt(seed)).placeholderShapes(seed)) {
        if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
    }
}

/**
 * A list's cover: the first four songs' artwork as a 2x2 mosaic, as playlists are shown everywhere. One song
 * fills the square on its own; an empty list draws the stand-in picture.
 */
@Composable
fun TrackMosaic(tracks: List<app.duet.music.domain.Track>, size: Int, modifier: Modifier = Modifier) {
    val cover = tracks.take(4)
    val shape = duetShape(17)
    when {
        cover.isEmpty() -> Artwork(null, seed = "empty", size = size, radius = 17, modifier = modifier)
        cover.size == 1 -> Artwork(cover[0].artworkUrl, seed = cover[0].key, size = size, radius = 17, modifier = modifier)
        else -> {
            val cell = (size - 2) / 2
            // Always 2x2: two songs repeat, three songs reuse the first in the last cell.
            val tiles = when (cover.size) {
                2 -> cover + cover
                3 -> cover + cover.take(1)
                else -> cover
            }
            Column(
                modifier.size(size.dp).clip(shape).background(DuetColors.Ground),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                tiles.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        row.forEach { t -> Artwork(t.artworkUrl, seed = t.key, size = cell, radius = 0) }
                    }
                }
            }
        }
    }
}

/** The wide Play button at the head of a list: a full-radius pill in the highlight colour, 44 dp tall. */
@Composable
fun PlayPill(modifier: Modifier = Modifier, label: String = "Play", onClick: () -> Unit) {
    Row(
        modifier.height(DuetDimens.MinTouchTarget.dp).clip(duetShape(22)).background(DuetColors.Accent).pressScale()
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(DuetIcons.Play, contentDescription = null, tint = DuetColors.OnAccent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, style = DuetType.Chip.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = DuetColors.OnAccent, maxLines = 1)
    }
}

fun diagonal(vararg colors: Long): Brush = Brush.linearGradient(colors.map { Color(it) })

data class MiniPlayerUi(
    val title: String,
    val sourceName: String,
    val sourceColor: Color,
    val artworkUrl: String?,
    val isPlaying: Boolean,
    val isLoading: Boolean,
    /** 0..1, or null when the length is unknown. */
    val progress: Float?,
    val error: String? = null,
    /** The line under the title: the artist on its own, with the service shown as a dot beside it. */
    val artist: String = "",
    /** The song's source, for the dot; empty draws no dot. */
    val sourceIds: List<String> = emptyList(),
    /** The key of the loaded song, so the placeholder art differs per song. */
    val trackKey: String = title,
)

@Composable
fun MiniPlayer(ui: MiniPlayerUi, onTogglePlay: () -> Unit, onOpen: () -> Unit, modifier: Modifier = Modifier, onPrevious: (() -> Unit)? = null, onNext: (() -> Unit)? = null, liked: Boolean? = null, onToggleLike: () -> Unit = {}) {
    // A card in the song's colour: artwork, title, previous / play / next as plain icons; a line of progress along the bottom edge.
    // Its size comes from the style: a flat slim bar, a card, or a large card.
    val size = app.duet.music.ui.theme.LocalStyle.current.miniSize
    val (height, art) = when (size) { app.duet.music.ui.theme.MiniSize.Slim -> 56 to 40; app.duet.music.ui.theme.MiniSize.Card -> 54 to 40; app.duet.music.ui.theme.MiniSize.Large -> 84 to 64 }
    val spin by rememberInfiniteTransition(label = "miniSpin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(16_000, easing = LinearEasing)), label = "miniSpinAngle",
    )
    // calc(var(--radius) * .85) in the design: a card with corners just softer than the page's own.
    val shape = if (size == app.duet.music.ui.theme.MiniSize.Slim) duetShape(0) else duetShape(15)
    Box(
        modifier
            .fillMaxWidth()
            .height(height.dp)
            .clip(shape)
            .background(miniTint(ui.artworkUrl))
            .border(1.dp, DuetColors.Line, shape)
            .pressScale()
            // A tap opens the player; so does a swipe up, the gesture every music app uses for this.
            .pointerInput(onOpen) {
                var travel = 0f
                detectVerticalDragGestures(
                    onDragStart = { travel = 0f },
                    onDragEnd = { if (travel < -32f) onOpen() },
                ) { _, delta -> travel += delta }
            }
            .clickable(role = Role.Button, onClickLabel = "Open player", onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxHeight().padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            androidx.compose.animation.Crossfade(ui.artworkUrl, label = "miniArt") { url ->
                // A disc always; it turns while the song plays.
                Artwork(url, seed = ui.trackKey, size = art, radius = art / 2, modifier = Modifier.graphicsLayer { rotationZ = if (ui.isPlaying) spin else 0f })
            }
            Column(Modifier.weight(1f)) {
                Text(ui.title, style = DuetType.RowTitle.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                // The artist on its own, with the service as a dot beside it instead of its name in words (D79).
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        ui.error ?: ui.artist.ifBlank { ui.sourceName }, color = DuetColors.TextDimOnTint,
                        style = DuetType.RowSub.copy(fontSize = 10.5f.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (ui.error == null && ui.sourceIds.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        SourceDot(ui.sourceIds)
                    }
                }
            }
            val label = when {
                ui.isLoading -> "Loading"
                ui.isPlaying -> "Pause"
                else -> "Play"
            }
            val style = app.duet.music.ui.theme.LocalStyle.current
            if (style.miniLike && liked != null) IconButton(onClick = onToggleLike, modifier = Modifier.size(40.dp)) {
                Icon(if (liked) DuetIcons.HeartFilled else DuetIcons.Heart, contentDescription = if (liked) "Unlike" else "Like", tint = DuetColors.Text, modifier = Modifier.size(22.dp))
            }
            if (onPrevious != null && style.miniPrevious) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(40.dp)) {
                    Icon(DuetIcons.Previous, contentDescription = "Previous", tint = DuetColors.Text, modifier = Modifier.size(22.dp))
                }
            }
            RingButton(size = 40, onClick = onTogglePlay, label = label, enabled = !ui.isLoading) {
                Icon(if (ui.isPlaying) DuetIcons.Pause else DuetIcons.Play, contentDescription = null,
                    tint = if (ui.isLoading) DuetColors.TextDimOnTint else DuetColors.Text, modifier = Modifier.size(24.dp))
            }
            if (onNext != null && !style.miniLike) {
                IconButton(onClick = onNext, modifier = Modifier.size(40.dp)) {
                    Icon(DuetIcons.Next, contentDescription = "Next", tint = DuetColors.Text, modifier = Modifier.size(22.dp))
                }
            }
        }
        if (app.duet.music.ui.theme.LocalStyle.current.miniProgress) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(2.dp).background(DuetColors.Text.copy(alpha = 0.2f))) {
            Box(Modifier.fillMaxWidth(ui.progress ?: 0f).height(2.dp).background(DuetColors.Accent))
        }
    }
}

/** A plain icon button (the player's controls, the mini player's play): no ring, no disc. */
@Composable
fun RingButton(size: Int, onClick: () -> Unit, label: String, enabled: Boolean = true, content: @Composable () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(duetShape(8))
            .pressScale()
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Shrinks a little while pressed and springs back: the tactile feel the whole app shares. */
fun Modifier.pressScale(): Modifier = composed {
    var pressed by remember { androidx.compose.runtime.mutableStateOf(false) }
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.95f else 1f, androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 700f), label = "press",
    )
    // Watches the touch without consuming it, so the clickable underneath still works.
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                    pressed = e.changes.any { it.pressed }
                }
            }
        }
}

/** The mini player's colour: the song's artwork colour, mixed into the ground so the style's text stays readable. */
@Composable
internal fun miniTint(art: String?): Color {
    val c = app.duet.music.ui.player.rememberArtColor(art, fallback = DuetColors.MiniPlayerTint)
    when (app.duet.music.ui.theme.LocalStyle.current.miniColor) {
        app.duet.music.ui.theme.MiniColor.Glass, app.duet.music.ui.theme.MiniColor.Plain -> return DuetColors.MiniPlayerTint
        app.duet.music.ui.theme.MiniColor.Song -> {}
    }
    return androidx.compose.ui.graphics.lerp(DuetColors.Ground, c, if (app.duet.music.ui.theme.LocalStyle.current.isLight) 0.3f else 0.55f)
}

/** Two arrows swapping sides: move a playlist from one service to another. */
val MigrateGlyph: ImageVector = ImageVector.Builder(
    name = "Move to another service", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
).apply {
    listOf("M4 8h16M16 4l4 4-4 4M20 16H4M8 12l-4 4 4 4").forEach {
        addPath(pathData = addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }
}.build()

/** Three horizontal bars, the Library tab's mark. */
private val LibraryBars: ImageVector = ImageVector.Builder(
    name = "Library", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
).apply {
    listOf("M4 6h16M4 12h16M4 18h16").forEach {
        addPath(pathData = addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    }
}.build()

private val LibraryBarsFilled: ImageVector = ImageVector.Builder(
    name = "Library", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
).apply {
    addPath(pathData = addPathNodes("M4 5h16v2.4H4zM4 10.8h16v2.4H4zM4 16.6h16v2.4H4z"), fill = SolidColor(Color.Black))
}.build()

/** The small "E" beside a song's name when the song is explicit. */
@Composable
fun ExplicitBadge(modifier: Modifier = Modifier) {
    Box(modifier.size(14.dp).clip(duetShape(2)).background(DuetColors.SurfaceRaised), contentAlignment = Alignment.Center) {
        Text("E", style = DuetType.RowSub.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = DuetColors.TextDim, maxLines = 1)
    }
}

enum class Tab(val label: String, val icon: ImageVector, val iconFilled: ImageVector) {
    Home("Home", DuetIcons.Home, DuetIcons.HomeFilled),
    Search("Search", DuetIcons.Search, DuetIcons.SearchFilled),
    Library("Library", LibraryBars, LibraryBarsFilled),
    Radio("Radio", DuetIcons.Radio, DuetIcons.RadioFilled),
}

@Composable
fun TabBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val style = app.duet.music.ui.theme.LocalStyle.current
    // Floating: a rounded see-through bar inset from the edges (Look Studio "Floating bar").
    // The design's floating bar: a full-radius pill 12 dp in from each edge, raised off the ground, 58 dp tall.
    val bar = if (style.floatingTabs) Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp).fillMaxWidth().height(58.dp)
        .clip(duetShape(999)).background(DuetColors.SurfaceRaised.copy(alpha = 0.9f)).padding(horizontal = 6.dp)
        else Modifier.fillMaxWidth().height(DuetDimens.TabBarHeight.dp).padding(horizontal = 12.dp, vertical = 6.dp)
    Row(
        modifier.then(bar),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tab.entries.forEach { tab ->
            val active = tab == selected
            // The open tab is filled and takes the highlight colour; the rest stay dim outlines.
            val tint by androidx.compose.animation.animateColorAsState(if (!active) DuetColors.TextDim else DuetColors.Accent, label = "tab")
            val tabScale by androidx.compose.animation.core.animateFloatAsState(if (active) 1.12f else 1f, androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 520f), label = "tabScale")
            val icon = if (active) tab.iconFilled else tab.icon
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = DuetDimens.MinTouchTarget.dp).clip(duetShape(12))
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(tab) })
                    .semantics { contentDescription = tab.label; this.selected = active },
                contentAlignment = Alignment.Center,
            ) {
                if (style.tabLabels) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
                    Text(tab.label, fontSize = 10.sp, color = tint, maxLines = 1,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                } else Icon(icon, null, tint = tint, modifier = Modifier.size(25.dp))
            }
        }
    }
}

/**
 * A choice in a row of choices (genres, filters, sound presets), as a plain word: the chosen one bright, bold and
 * underlined, the rest dim; the same look as the service switch.
 */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Chip(text: String, selected: Boolean, onLongClickLabel: String? = null, onLongClick: (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
    val color by androidx.compose.animation.animateColorAsState(if (selected) DuetColors.Text else DuetColors.TextDim, label = "chip")
    // The end padding plus the rows' 8dp spacing leaves ~20dp between words, with the first word on the margin.
    Column(
        Modifier.width(androidx.compose.foundation.layout.IntrinsicSize.Max).height(DuetDimens.MinTouchTarget.dp)
            .then(when {
                onClick != null && onLongClick != null -> Modifier.semantics { this.selected = selected }
                    .combinedClickable(role = Role.Tab, onLongClickLabel = onLongClickLabel, onLongClick = onLongClick, onClick = onClick)
                onClick != null -> Modifier.selectable(selected = selected, role = Role.Tab, onClick = onClick)
                else -> Modifier
            })
            .padding(end = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, style = DuetType.Chip.copy(fontSize = 15.sp), fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = color, maxLines = 1)
        val mark = if (app.duet.music.ui.theme.LocalStyle.current.accentEverywhere) DuetColors.Accent else DuetColors.Text
        Box(Modifier.padding(top = 4.dp).height(2.dp).fillMaxWidth().background(if (selected) mark else Color.Transparent))
    }
}

/**
 * Saves every song in [tracks] to the device in one tap (songs already saved are skipped). Shows a tick once
 * all are saved and "saved/total" while it works. Nothing when no service can be downloaded from.
 */
@Composable
fun DownloadAllButton(tracks: List<app.duet.music.domain.Track>, downloads: app.duet.music.downloads.Downloads?, sources: app.duet.music.extension.SourceRegistry) {
    if (downloads == null || tracks.isEmpty() ||
        sources.providers.none { app.duet.music.extension.Capability.Download in it.manifest.capabilities }) return
    val saved = downloads.saved.collectAsState().value.mapTo(HashSet()) { it.key }
    val busy = downloads.inProgress.collectAsState().value.keys
    val done = tracks.count { it.key in saved }
    val working = tracks.any { it.key in busy }
    val all = done == tracks.size
    val what = when {
        all -> "All songs downloaded"
        working -> "Downloading, $done of ${tracks.size} saved"
        else -> "Download all songs"
    }
    Row(
        Modifier.clip(duetShape(8)).border(1.dp, DuetColors.Line, duetShape(8))
            .clickable(enabled = !all && !working, role = Role.Button) { tracks.forEach(downloads::download) }
            .semantics(mergeDescendants = true) { contentDescription = what }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(if (all) DuetIcons.Check else DuetIcons.Download, null, tint = if (all) DuetColors.Accent else DuetColors.Text, modifier = Modifier.size(20.dp))
        if (working) Text("$done/${tracks.size}", style = DuetType.Chip, color = DuetColors.TextDim)
    }
}

/** Asks before a saved song's file is deleted from the phone. */
@Composable
fun RemoveDownloadDialog(title: String, onConfirm: () -> Unit, onDismiss: () -> Unit) =
    ConfirmDialog("Remove download?", "\"$title\" will be deleted from this phone. You can still stream it or save it again.", "Remove", onConfirm, onDismiss)

/** Asks before something is deleted or removed; [onConfirm] runs, then the dialog closes. */
@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DuetColors.SurfaceRaised,
        titleContentColor = DuetColors.Text,
        textContentColor = DuetColors.TextDim,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm, color = DuetColors.Accent) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel", color = DuetColors.TextDim) }
        },
    )
}

/** Opens the song menu (Play next, Add to queue, …) for a track; provided by the app. */
val LocalTrackMenu = androidx.compose.runtime.staticCompositionLocalOf<(app.duet.music.domain.Track) -> Unit> { {} }

/** Tap plays, long press opens the song menu. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Modifier.trackClick(track: app.duet.music.domain.Track, onClick: () -> Unit): Modifier = composed {
    val menu = LocalTrackMenu.current
    combinedClickable(role = Role.Button, onClickLabel = "Play", onLongClickLabel = "More options", onLongClick = { menu(track) }, onClick = onClick)
}
