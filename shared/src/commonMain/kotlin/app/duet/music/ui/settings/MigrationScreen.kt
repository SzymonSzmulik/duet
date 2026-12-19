package app.duet.music.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.domain.Collection
import app.duet.music.domain.SearchKind
import app.duet.music.extension.SourceProvider
import app.duet.music.extension.SourceRegistry
import app.duet.music.library.MigrationCandidate
import app.duet.music.library.PlaylistMigrator
import app.duet.music.library.Playlists
import app.duet.music.ui.components.Artwork
import app.duet.music.ui.components.MigrateGlyph
import app.duet.music.ui.components.PageScaffold
import app.duet.music.ui.components.pressScale
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.DuetDimens
import app.duet.music.ui.theme.DuetIcons
import app.duet.music.ui.theme.DuetType
import app.duet.music.ui.theme.duetShape
import kotlinx.coroutines.launch

/**
 * Move playlists between YouTube Music and Spotify (the HTML's migration page): pick a direction,
 * tick playlists, and Duet matches each song on the other service and saves the matches as a new
 * Duet playlist. Unmatched songs are reported with E-MIG-01.
 */
@Composable
fun MigrationScreen(
    sources: SourceRegistry,
    playlists: Playlists,
    libraryItems: List<Collection>,
    onBack: () -> Unit,
) {
    val yt = sources.music.firstOrNull { it.manifest.id.endsWith("ytmusic") }
    val sp = sources.music.firstOrNull { it.manifest.id.endsWith("spotify") }
    val ytName = yt?.shortName ?: "YT Music"
    val spName = sp?.shortName ?: "Spotify"
    var direction by remember { mutableStateOf("yt2sp") }
    var candidates by remember { mutableStateOf<List<MigrationCandidate>>(emptyList()) }
    val selected = remember { mutableStateListOf<String>() }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val migrator = remember(sources, playlists) { PlaylistMigrator(sources, playlists) }

    LaunchedEffect(sources, libraryItems, playlists) {
        val found = LinkedHashMap<String, MigrationCandidate>()
        val collections = (libraryItems + sources.music.flatMap { p ->
            runCatching { p.library() }.getOrDefault(emptyList())
        }).filter {
            it.kind == SearchKind.Playlists &&
                !it.title.equals("Liked Songs", true) && !it.title.equals("Liked music", true)
        }.distinctBy { it.key }
        collections.forEach { c ->
            found[c.key] = MigrationCandidate(
                key = c.key, title = c.title,
                ownerName = sources[c.sourceId]?.shortName ?: c.sourceId,
                countText = c.subtitle.substringAfter("\u00b7", c.subtitle).trim().ifBlank { "Playlist" },
                collection = c, artworkUrl = c.artworkUrl,
            )
        }
        // Duet's own playlists can be moved too; skip ones whose name is already shown from a service.
        playlists.list.value.reversed().forEach { p ->
            val key = "duet:${p.id}"
            if (found.values.none { it.title.equals(p.name, true) } && key !in found) {
                found[key] = MigrationCandidate(
                    key = key, title = p.name, ownerName = "Duet",
                    countText = if (p.tracks.size == 1) "1 song" else "${p.tracks.size} songs",
                    duetId = p.id, artworkUrl = p.tracks.firstOrNull()?.artworkUrl,
                )
            }
        }
        candidates = found.values.toList()
        if (selected.isEmpty()) candidates.firstOrNull()?.let { selected += it.key }
    }

    val target = if (direction == "yt2sp") sp else yt
    val targetName = if (direction == "yt2sp") spName else ytName
    val fromName = if (direction == "yt2sp") ytName else spName

    PageScaffold("Move playlists", onBack, kicker = "Move playlists") {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                "Pick a direction, select playlists, and Duet matches the songs on the other service.",
                style = DuetType.RowSub.copy(fontSize = 11.5.sp), color = DuetColors.TextDim, lineHeight = 17.sp,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DirectionButton("$ytName \u2192 $spName", direction == "yt2sp", Modifier.weight(1f)) {
                    direction = "yt2sp"; result = ""
                }
                DirectionButton("$spName \u2192 $ytName", direction == "sp2yt", Modifier.weight(1f)) {
                    direction = "sp2yt"; result = ""
                }
            }
            if (candidates.isEmpty()) {
                Text("No playlists to move yet. Sign in and sync your library first.", style = DuetType.RowSub, color = DuetColors.TextDim,
                    modifier = Modifier.padding(vertical = 18.dp))
            }
            candidates.forEach { c ->
                val on = c.key in selected
                MigrationRow(c, on) {
                    if (on) selected -= c.key else selected += c.key
                    result = ""
                }
            }
            Spacer(Modifier.height(4.dp))
            val count = selected.size
            Row(
                Modifier.fillMaxWidth().height(44.dp).clip(duetShape(22)).background(DuetColors.Accent).pressScale()
                    .clickable(enabled = !busy && target != null, role = Role.Button) {
                        if (selected.isEmpty()) { result = "Select at least one playlist."; return@clickable }
                        val t = target ?: return@clickable
                        busy = true
                        result = ""
                        scope.launch {
                            var moved = 0; var matched = 0; var skipped = 0; val names = mutableListOf<String>()
                            for (key in selected.toList()) {
                                val c = candidates.firstOrNull { it.key == key } ?: continue
                                val tracks = migrator.tracksOf(c)
                                val r = migrator.migrate(c.title, tracks, t.manifest.id)
                                if (r.playlistName != null) { moved++; names += c.title }
                                matched += r.matched; skipped += r.skipped
                            }
                            result = buildString {
                                append("Moved $moved playlist(s) to $targetName")
                                if (names.isNotEmpty()) append(": ${names.joinToString(", ")}")
                                append(". $matched of ${matched + skipped} songs matched and added.")
                                if (skipped > 0) append(" $skipped skipped (E-MIG-01).")
                            }
                            busy = false
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(MigrateGlyph, null, tint = DuetColors.OnAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    if (busy) "Moving\u2026" else "Move $count playlist${if (count == 1) "" else "s"} to $targetName",
                    style = DuetType.Chip.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold), color = DuetColors.OnAccent, maxLines = 1,
                )
            }
            Text(
                result, style = DuetType.RowSub.copy(fontSize = 11.5.sp), color = DuetColors.TextDim, lineHeight = 17.sp,
                modifier = Modifier.padding(top = 10.dp).height(40.dp).semantics { contentDescription = result },
            )
        }
    }
}

@Composable
private fun DirectionButton(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = duetShape(10)
    Box(
        modifier.height(38.dp).clip(shape)
            .background(if (selected) DuetColors.Text else DuetColors.Surface)
            .border(1.dp, if (selected) Color.Transparent else DuetColors.Line, shape)
            .pressScale().clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, style = DuetType.Chip.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
            color = if (selected) DuetColors.Ground else DuetColors.TextDim, maxLines = 1,
        )
    }
}

@Composable
private fun MigrationRow(c: MigrationCandidate, selected: Boolean, onClick: () -> Unit) {
    val shape = duetShape(11)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 7.dp).heightIn(min = 58.dp).clip(shape).background(DuetColors.Surface)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) DuetColors.Accent else DuetColors.Line, shape)
            .clickable(role = Role.Checkbox, onClick = onClick).padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Artwork(c.artworkUrl, seed = c.key, size = 38, radius = 8)
        Column(Modifier.weight(1f)) {
            Text(c.title, style = DuetType.RowTitle.copy(fontSize = 12.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${c.ownerName} \u00b7 ${c.countText}", style = DuetType.RowSub.copy(fontSize = 10.5.sp), color = DuetColors.TextDim, maxLines = 1)
        }
        Box(
            Modifier.size(18.dp).clip(CircleShape).background(if (selected) DuetColors.Accent else Color.Transparent)
                .border(1.5.dp, if (selected) DuetColors.Accent else DuetColors.Line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(DuetIcons.Check, contentDescription = "Selected", tint = DuetColors.OnAccent, modifier = Modifier.size(12.dp))
        }
    }
}
