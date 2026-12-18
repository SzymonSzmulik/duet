package app.duet.music.ui.home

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.domain.Collection
import app.duet.music.domain.SearchKind
import app.duet.music.domain.Shelf
import app.duet.music.domain.Track
import app.duet.music.ui.components.Artwork
import app.duet.music.ui.components.pressScale
import app.duet.music.ui.components.trackClick
import app.duet.music.ui.components.diagonal
import app.duet.music.ui.components.SourceDot
import app.duet.music.ui.components.placeholderArt
import app.duet.music.ui.components.placeholderShapes
import app.duet.music.ui.player.formatTime
import app.duet.music.ui.songCount
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import app.duet.music.ui.settings.AvatarButton
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.duetShape
import app.duet.music.ui.theme.DuetDimens
import app.duet.music.ui.theme.DuetIcons
import app.duet.music.ui.theme.DuetType

data class HomeUi(
    /** The headline: "Good morning" / "Good afternoon" / "Good evening". */
    val headline: String,
    val recent: List<Track>,
    val saved: List<Track>,
    val shelves: List<Shelf>,
    /** Songs like the last one played (YouTube Music-style "Quick picks"). */
    val quickPicks: List<Track> = emptyList(),
    /** Which of Home's own sections to show (Settings > Home). */
    val showQuickPicks: Boolean = true,
    val showJumpBackIn: Boolean = true,
    val showSaved: Boolean = true,
    val showRecent: Boolean = true,
    /** Song mixes at the bottom (Settings > Home > Mixes); internet radio lives in the Radio tab. */
    val radioSeeds: List<Track> = emptyList(),
    /** Songs in each mix, by seed key; missing until loaded. */
    val mixCounts: Map<String, Int> = emptyMap(),
    /** Your own playlists shown as mixes (names, art and source dots); empty falls back to radio seeds. */
    val mixes: List<HomeShortcut> = emptyList(),
    val showRadio: Boolean = true,
    /** The services Home can show, as (id, short name, colour); the switch only appears with two or more. */
    val services: List<Triple<String, String, Long>> = emptyList(),
    /** The service shown, or null for both. */
    val only: String? = null,
    /** Small two-column tiles at the top (your playlists, then recent songs), Spotify-style; at most six. */
    val shortcuts: List<HomeShortcut> = emptyList(),
    /** Custom boxes added in Settings > Home page, as "album|<query>" or "text|<text>". */
    val boxes: List<String> = emptyList(),
    /** The signed-in account's name, for the header style "Greeting + your name". */
    val userName: String? = null,
    /**
     * The song to pick up where you left off. Set only on a cold start, when nothing is loaded in the player
     * yet; once something plays, the mini player does this job and the card would say the same thing twice.
     */
    val resume: Track? = null,
    /** How far into [resume] the player is, for the "left" time. */
    val resumePositionMs: Long = 0L,
)

/** One small tile at the top of Home, and one cell of "Jump back in". */
data class HomeShortcut(
    val key: String,
    val title: String,
    val artworkUrl: String?,
    /** What it is and whose it is: "Playlist · 30 songs", "Album · Koi & Co.", "Artist". */
    val subtitle: String = "",
    /** The services behind it, for the source dot; empty draws no dot. */
    val sourceIds: List<String> = emptyList(),
    /** Artists are drawn as a circle, everything else as a rounded square. */
    val circle: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Whether rows and cards on Home draw their source dot. It is off while Home is filtered to one service,
 * because the filter already says which service everything came from (D79).
 */
private val LocalShowSourceDots = staticCompositionLocalOf { true }

/**
 * Home, as music apps do it: a greeting, the last songs you played as a two-column grid, then
 * shelves of cards (your saved songs, and what YouTube Music suggests).
 */
@Composable
fun HomeScreen(
    ui: HomeUi,
    contentPadding: PaddingValues,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onOpenCollection: (Collection) -> Unit,
    onSearch: () -> Unit,
    onService: (String?) -> Unit = {},
    onStartRadio: (Track) -> Unit = {},
    onCarMode: () -> Unit = {},
    /** Opens the fuller list behind a section; the section's title says which one. Null hides every "See all". */
    onSeeAll: ((String) -> Unit)? = null,
) {
    val desktop = app.duet.music.ui.desktop.LocalDesktop.current
    val side = if (desktop) 28.dp else 20.dp
    // On the phone every section is 28 dp apart, so the page reads as separate blocks instead of one long list.
    val sectionGap = if (desktop) app.duet.music.ui.theme.LocalStyle.current.spacing.gap.dp else 28.dp
    CompositionLocalProvider(LocalShowSourceDots provides (ui.only == null)) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
        Modifier.fillMaxHeight().widthIn(max = if (desktop) 1280.dp else Dp.Infinity).fillMaxWidth()
            .verticalScroll(rememberScrollState()).statusBarsPadding().padding(contentPadding).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(sectionGap),
    ) {
        // Header and service filter stay one block, so section gaps only separate real sections.
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(if (desktop) 12.dp else 10.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = side, end = 8.dp, top = if (desktop) 20.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
                val header = app.duet.music.ui.theme.LocalStyle.current.homeHeader
                if (header == app.duet.music.ui.theme.HomeHeader.None) Spacer(Modifier.weight(1f))
                else Text(
                    DuetType.titled(when (header) {
                        app.duet.music.ui.theme.HomeHeader.Title -> "Home"
                        app.duet.music.ui.theme.HomeHeader.Name -> ui.headline + (ui.userName?.let { ", $it" } ?: "")
                        else -> ui.headline
                    }),
                    style = DuetType.Display(if (desktop) 26 else 23), maxLines = 2, modifier = Modifier.weight(1f),
                )
                // A round surface button with the plain Settings icon; the account lives inside Settings.
                Box(
                    Modifier.size(DuetDimens.MinTouchTarget.dp).clip(CircleShape).background(DuetColors.Surface)
                        .clickable(role = Role.Button, onClickLabel = "Settings", onClick = onSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(DuetIcons.Settings, contentDescription = "Settings", tint = DuetColors.Text, modifier = Modifier.size(22.dp))
                }
            }
            if (ui.services.size > 1 && app.duet.music.ui.theme.LocalStyle.current.serviceSwitch) Box(Modifier.padding(horizontal = side)) { app.duet.music.ui.components.ServiceSwitch(ui.services, ui.only, onService) }
        }

        // The design's order, top to bottom: pick up where you left off, your mixes, jump back in, recently
        // played. Everything the services add sits after those, so the page opens the same way every time.

        // Pick up where you left off, only on a cold start: once a song is loaded the mini player says this.
        ui.resume?.let { t -> ResumeCard(t, ui.resumePositionMs, side) { onPlay(listOf(t), 0) } }

        // Your mixes: your own playlists when you have some, otherwise endless mixes seeded by what you played.
        if (ui.showRadio && (ui.mixes.isNotEmpty() || ui.radioSeeds.isNotEmpty())) Shelf("Your mixes", onSeeAll?.let { { it("Your mixes") } }) {
            if (ui.mixes.isNotEmpty()) items(ui.mixes, key = { "mix-" + it.key }) { m ->
                Card(
                    m.artworkUrl, m.title, m.subtitle.removePrefix("Playlist · "), round = false, size = cardSize(),
                    seed = "mix-" + m.key, sourceIds = m.sourceIds, onClick = m.onClick,
                )
            } else items(ui.radioSeeds, key = { "radio-" + it.key }) { seed -> MixCard(seed, ui.mixCounts[seed.key]) { onStartRadio(seed) } }
        }

        // "Jump back in": two columns of small tiles, each naming what it is and whose it is.
        val jump = ui.shortcuts.ifEmpty {
            ui.recent.take(6).mapIndexed { i, t ->
                HomeShortcut(t.key, t.title, t.artworkUrl, t.artist, listOf(t.sourceId)) { onPlay(ui.recent, i) }
            }
        }
        if (ui.showJumpBackIn && jump.size > 1) JumpBackIn(jump.take(4), side, onSeeAll?.let { { it("Jump back in") } })

        if (ui.showRecent && ui.recent.isNotEmpty()) Shelf("Recently played", onSeeAll?.let { { it("Recently played") } }) {
            items(ui.recent.take(12).size) { i -> SongCard(ui.recent[i]) { onPlay(ui.recent, i) } }
        }

        // Quick picks: songs to start in one tap, as in YouTube Music.
        if (ui.showQuickPicks && ui.quickPicks.isNotEmpty()) QuickPicks(ui.quickPicks) { i -> onPlay(ui.quickPicks, i) }

        // The first service shelf as wide "made for you" cards, the rest as square cards.
        ui.shelves.forEachIndexed { index, shelf ->
            if (index == 0 && shelf.collections.isNotEmpty()) Shelf(shelf.title, onSeeAll?.let { { it(shelf.title) } }) {
                items(shelf.collections, key = { "hero-" + it.key }) { c -> HeroCard(c) { onOpenCollection(c) } }
            } else Shelf(shelf.title, onSeeAll?.let { { it(shelf.title) } }) {
                items(shelf.songs.size) { i -> SongCard(shelf.songs[i]) { onPlay(shelf.songs, i) } }
                items(shelf.collections, key = { it.key }) { c -> CollectionCard(c) { onOpenCollection(c) } }
            }
        }

        if (ui.showSaved && ui.saved.isNotEmpty()) {
            Shelf("Saved on this phone", onSeeAll?.let { { it("Saved on this phone") } }) {
                items(ui.saved.size) { i -> SongCard(ui.saved[i]) { onPlay(ui.saved, i) } }
            }
        }

        if (ui.boxes.isNotEmpty()) Shelf("Your boxes") {
            items(ui.boxes) { entry ->
                val kind = entry.substringBefore('|')
                val value = entry.substringAfter('|').trim()
                Row(
                    Modifier.size(width = 200.dp, height = 64.dp).clip(duetShape(19)).background(DuetColors.Surface).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(if (kind == "album") DuetIcons.Library else DuetIcons.Info, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (kind == "album") value else "Note", style = DuetType.RowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(if (kind == "album") "Album" else value, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (ui.recent.isEmpty() && ui.saved.isEmpty() && ui.shelves.isEmpty()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 48.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(DuetType.titled("Nothing here yet"), style = DuetType.SectionTitle)
                Text("Songs you play show up here.", style = DuetType.RowSub, color = DuetColors.TextDim)
                Text(
                    "Find music", style = DuetType.Chip, color = DuetColors.Ground,
                    modifier = Modifier.clip(duetShape(20)).background(DuetColors.Text)
                        .clickable(role = Role.Button, onClick = onSearch).padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
    }
    }
}

/**
 * "Pick up where you left off": one wide card with the last song's art, its name, and a play button.
 * Shown only while the player is empty, so it never repeats what the mini player already says.
 */
@Composable
private fun ResumeCard(t: Track, positionMs: Long, side: Dp, onPlay: () -> Unit) {
    Row(
        Modifier.padding(horizontal = side).fillMaxWidth().clip(duetShape(19)).background(DuetColors.Surface)
            .pressScale().trackClick(t, onPlay).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Artwork(t.artworkUrl, seed = t.key, size = 58, radius = 11)
        Column(Modifier.weight(1f)) {
            // The design's kicker: 10 px, letter-spaced and in capitals, over the song's name.
            Text(
                "PICK UP WHERE YOU LEFT OFF",
                style = DuetType.RowSub.copy(fontSize = 10.sp, letterSpacing = 0.9.sp, fontWeight = FontWeight.SemiBold),
                color = DuetColors.TextDim, maxLines = 1,
            )
            Text(t.title, style = DuetType.RowTitle.copy(fontSize = 16.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    t.artist.takeIf { it.isNotBlank() },
                    t.durationMs?.takeIf { it > 0 }?.let { formatTime((it - positionMs).coerceAtLeast(0)) + " left" },
                ).joinToString(" · "),
                style = DuetType.RowSub.copy(fontSize = 12.sp), color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier.size(DuetDimens.MinTouchTarget.dp).clip(duetShape(22)).background(DuetColors.Accent)
                .clickable(role = Role.Button, onClickLabel = "Play ${t.title}", onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) { Icon(DuetIcons.Play, contentDescription = null, tint = DuetColors.OnAccent, modifier = Modifier.size(20.dp)) }
    }
}

/** Section titles stay at least 18sp on desktop, where the 16sp phone size reads too small. */
@Composable
private fun sectionTitleStyle() = DuetType.SectionTitle.let {
    if (app.duet.music.ui.desktop.LocalDesktop.current && it.fontSize.value < 18f) it.copy(fontSize = 18.sp) else it
}

/** A section's title, with "See all" on the right when there is a fuller list to open. */
@Composable
private fun SectionHeader(title: String, onSeeAll: (() -> Unit)?, modifier: Modifier = Modifier) {
    val titleStyle = sectionTitleStyle()
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(DuetType.titled(title), style = titleStyle, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (onSeeAll != null) Text(
            "See all", style = DuetType.RowSub.copy(fontSize = 11.sp), color = DuetColors.TextDim, maxLines = 1,
            modifier = Modifier.clip(duetShape(8))
                .clickable(role = Role.Button, onClickLabel = "See all in $title", onClick = onSeeAll)
                .padding(horizontal = 8.dp, vertical = 12.dp),
        )
    }
}

/**
 * "Jump back in": two columns of flat tiles. 48 dp of art, the item's own name on top, what it is and whose it
 * is underneath, and no outline, so the artwork is the only edge on the row.
 */
@Composable
private fun JumpBackIn(items: List<HomeShortcut>, side: Dp, onSeeAll: (() -> Unit)?) {
    val cols = if (app.duet.music.ui.desktop.LocalDesktop.current) 3 else 2
    Column(Modifier.padding(horizontal = side), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader("Jump back in", onSeeAll)
        items.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { s ->
                    Row(
                        Modifier.weight(1f).heightIn(min = DuetDimens.MinTouchTarget.dp).clip(duetShape(8)).pressScale()
                            .clickable(role = Role.Button, onClickLabel = s.title, onClick = s.onClick),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Artwork(s.artworkUrl, seed = s.key, size = 48, radius = if (s.circle) 24 else 8)
                        Column(Modifier.weight(1f)) {
                            Text(s.title, style = DuetType.RowTitle.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (s.subtitle.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.subtitle, style = DuetType.RowSub.copy(fontSize = 11.sp), color = DuetColors.TextDim,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                if (LocalShowSourceDots.current) {
                                    Spacer(Modifier.width(5.dp))
                                    SourceDot(s.sourceIds, size = 7)
                                }
                            }
                        }
                    }
                }
                if (row.size < cols) repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * YouTube Music's "Quick picks": song rows, four to a column, columns swiped sideways; the next
 * column peeks in at the edge so it reads as scrollable.
 */
@Composable
private fun QuickPicks(songs: List<Track>, onPlay: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(DuetType.titled("Quick picks"), style = sectionTitleStyle(), modifier = Modifier.padding(horizontal = 20.dp))
        // List styles: the first five as plain rows.
        if (app.duet.music.ui.theme.LocalStyle.current.home == app.duet.music.ui.theme.HomeLayout.List) {
            songs.take(5).forEachIndexed { i, t ->
                Row(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(60.dp).clip(duetShape(8)).trackClick(t) { onPlay(i) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Artwork(t.artworkUrl, seed = t.key, size = 48, radius = 8)
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = DuetType.RowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.artist, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            return@Column
        }
        // A column is the screen's width less a peek of the next, and a swipe snaps to the next column.
        val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val column = maxWidth - 20.dp - 40.dp
        androidx.compose.foundation.lazy.grid.LazyHorizontalGrid(
            rows = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
            state = grid,
            flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(grid, androidx.compose.foundation.gestures.snapping.SnapPosition.Start),
            modifier = Modifier.fillMaxWidth().height((4 * 60).dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(songs.size) { i ->
                val t = songs[i]
                Row(
                    Modifier.width(column).height(60.dp).clip(duetShape(8)).trackClick(t) { onPlay(i) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Artwork(t.artworkUrl, seed = t.key, size = 48, radius = 8)
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = DuetType.RowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.artist, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        }
    }
}



/**
 * One of "Your mixes": the same card as every other shelf (art, a two-line name, one small line), so the shelf
 * reads as a row of mixes instead of a wall of posters.
 */
@Composable
private fun MixCard(seed: Track, songs: Int?, onClick: () -> Unit) {
    val artist = app.duet.music.lyrics.LyricsService.firstArtist(seed.artist).ifBlank { seed.title }
    Card(
        seed.artworkUrl, "$artist Mix", songs?.let(::songCount) ?: "Mix", round = false, size = cardSize(), seed = "mix-" + seed.key,
        sourceIds = listOf(seed.sourceId), onClick = onClick,
    )
}

/** A big landscape card: the art fills it, the title sits on a dark fade at the bottom. */
@Composable
private fun HeroCard(c: Collection, onClick: () -> Unit) {
    val desktop = app.duet.music.ui.desktop.LocalDesktop.current
    Box(
        Modifier.size(width = if (desktop) 200.dp else 170.dp, height = if (desktop) 150.dp else 128.dp)
            .clip(duetShape(14)).background(placeholderArt(c.key)).placeholderShapes(c.key).pressScale()
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        if (c.artworkUrl != null) coil3.compose.AsyncImage(
            model = c.artworkUrl, contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(c.title, style = DuetType.RowTitle.copy(fontSize = 16.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, color = Color.White)
            Text(c.subtitle, style = DuetType.RowSub.copy(fontSize = 12.sp), color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}


@Composable
private fun Shelf(title: String, onSeeAll: (() -> Unit)? = null, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title, onSeeAll, Modifier.padding(horizontal = 20.dp))
        // Cards settle with one at the left edge instead of stopping half cut.
        val row = androidx.compose.foundation.lazy.rememberLazyListState()
        LazyRow(
            state = row,
            flingBehavior = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(row, androidx.compose.foundation.gestures.snapping.SnapPosition.Start),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

private const val CARD = 126

@Composable
private fun SongCard(t: Track, onClick: () -> Unit) =
    Card(t.artworkUrl, t.title, t.artist, round = false, track = t, size = cardSize(), seed = t.key, sourceIds = listOf(t.sourceId), onClick = onClick)

/** Big-card styles show shelf cards larger. */
@Composable
private fun cardSize(): Int = with(app.duet.music.ui.theme.LocalStyle.current) { ((if (home == app.duet.music.ui.theme.HomeLayout.Big) 168 else CARD) * cardScale).toInt() }

@Composable
private fun CollectionCard(c: Collection, onClick: () -> Unit) =
    Card(c.artworkUrl, c.title, c.subtitle, round = c.kind == SearchKind.Artists, size = cardSize(), seed = c.key, sourceIds = listOf(c.sourceId), onClick = onClick)

/**
 * A card: art with tight corners, a two-line title, one line under it. Artists get a circle, everything else a
 * rounded square, so a person is told from a record at a glance.
 */
@Composable
private fun Card(
    art: String?, title: String, subtitle: String, round: Boolean, track: Track? = null, size: Int = CARD,
    seed: String = title, sourceIds: List<String> = emptyList(), onClick: () -> Unit,
) {
    // No clip on the whole card: a rounded clip cut the first letters of the bottom line.
    Column(Modifier.width(size.dp).pressScale().then(if (track != null) Modifier.trackClick(track, onClick) else Modifier.clickable(role = Role.Button, onClick = onClick))) {
        Artwork(art, seed = seed, size = size, radius = if (round) size / 2 else 14)
        Spacer(Modifier.height(8.dp))
        Text(title, style = DuetType.RowTitle.copy(fontSize = 13.sp, lineHeight = 16.sp), maxLines = 2, overflow = TextOverflow.Ellipsis,
            textAlign = if (round) androidx.compose.ui.text.style.TextAlign.Center else null, modifier = Modifier.fillMaxWidth())
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (round) Arrangement.Center else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(subtitle, style = DuetType.RowSub.copy(fontSize = 11.sp), color = DuetColors.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false))
            if (LocalShowSourceDots.current) {
                Spacer(Modifier.width(6.dp))
                SourceDot(sourceIds)
            }
        }
    }
}

/** The greeting for an hour of the day (0-23). */
fun greetingFor(hour: Int) = when (hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}
