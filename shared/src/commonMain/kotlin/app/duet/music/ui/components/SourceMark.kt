package app.duet.music.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.duet.music.domain.Track
import app.duet.music.ui.theme.DuetColors

/**
 * Where a song or list came from, shown as a small coloured dot instead of a text tag (D79).
 *
 * The dot uses each service's own colour (YouTube Music red, Spotify green) and a split red/green dot when a
 * list holds both. This replaces the older rule that every mark took the style's highlight colour (D67): the
 * owner asked for the services to be told apart at a glance, and two fixed colours are the only way to do that.
 * Colour is never the only cue: every dot carries a content description for screen readers, and filtered lists
 * drop the dot entirely because the filter itself already names the service.
 */
object SourceMarks {
    val YouTubeMusic = Color(0xFFFF2D3F)
    val Spotify = Color(0xFF1ED760)

    /** The dot colour for a source id, or null for sources that are not a music service (radio, local). */
    fun colorOf(sourceId: String): Color? = when {
        sourceId.endsWith("ytmusic") -> YouTubeMusic
        sourceId.endsWith("spotify") -> Spotify
        else -> null
    }

    fun nameOf(sourceId: String): String? = when {
        sourceId.endsWith("ytmusic") -> "YouTube Music"
        sourceId.endsWith("spotify") -> "Spotify"
        else -> null
    }

    /** The distinct music-service source ids in a list of songs, in a stable order. */
    fun of(tracks: List<Track>): List<String> =
        tracks.map { it.sourceId }.distinct().filter { colorOf(it) != null }.sorted()
}

/**
 * One 8 dp dot per the given sources: a single colour for one service, split red/green for both.
 * Pass an empty list to draw nothing.
 */
@Composable
fun SourceDot(sourceIds: List<String>, size: Int = 8, modifier: Modifier = Modifier) {
    val colors = sourceIds.mapNotNull { SourceMarks.colorOf(it) }.distinct()
    if (colors.isEmpty()) return
    val names = sourceIds.mapNotNull { SourceMarks.nameOf(it) }.distinct()
    val label = if (names.size > 1) "On " + names.dropLast(1).joinToString(", ") + " and " + names.last() else "On " + names.first()
    val brush = if (colors.size == 1) {
        Brush.linearGradient(listOf(colors[0], colors[0]))
    } else {
        // A hard 50/50 split, not a blend: each half stays the service's own colour.
        Brush.horizontalGradient(0f to colors[0], 0.5f to colors[0], 0.5f to colors[1], 1f to colors[1])
    }
    Box(modifier.size(size.dp).clip(CircleShape).background(brush).semantics { contentDescription = label })
}

/** The dot for a single song. */
@Composable
fun SourceDot(track: Track, size: Int = 8, modifier: Modifier = Modifier) =
    SourceDot(listOf(track.sourceId), size, modifier)

/**
 * The round badge beside a service's account row: the service's own colour, with a simple mark on it.
 * Schematic on purpose, so it reads at 24 dp and carries no one else's artwork.
 */
@Composable
fun ServiceMark(sourceId: String, size: Int = 24, modifier: Modifier = Modifier) {
    val color = SourceMarks.colorOf(sourceId) ?: DuetColors.TextDim
    val name = SourceMarks.nameOf(sourceId) ?: ""
    val spotify = sourceId.endsWith("spotify")
    androidx.compose.foundation.Canvas(modifier.size(size.dp).semantics { contentDescription = name }) {
        val d = this.size.minDimension
        drawCircle(color, radius = d / 2f)
        if (spotify) {
            // Three curved lines across the face, thickest at the top, as the service's own mark has.
            listOf(0.34f to 0.26f, 0.47f to 0.20f, 0.60f to 0.15f).forEachIndexed { i, (y, inset) ->
                drawLine(
                    Color.White,
                    start = androidx.compose.ui.geometry.Offset(d * inset, d * y),
                    end = androidx.compose.ui.geometry.Offset(d * (1f - inset), d * (y - 0.03f)),
                    strokeWidth = d * (0.09f - i * 0.015f),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        } else {
            // A play triangle, as the video service's mark has.
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(d * 0.40f, d * 0.30f)
                lineTo(d * 0.72f, d * 0.50f)
                lineTo(d * 0.40f, d * 0.70f)
                close()
            }
            drawPath(p, Color.White)
        }
    }
}

/**
 * Four bars rising and falling: the mark on the row that is playing right now. Still bars when paused, so the
 * row still reads as "this is the loaded song".
 */
@Composable
fun PlayingBars(playing: Boolean, color: Color = DuetColors.Accent, height: Int = 14, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eq")
    val heights = listOf(0.45f, 1f, 0.7f, 0.9f).mapIndexed { i, peak ->
        if (!playing) 0.35f else transition.animateFloat(
            initialValue = 0.25f,
            targetValue = peak,
            animationSpec = infiniteRepeatable(tween(420 + i * 130, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Reverse),
            label = "bar$i",
        ).value
    }
    Row(
        modifier.height(height.dp).semantics { contentDescription = if (playing) "Playing" else "Loaded" },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        heights.forEach { h ->
            Box(Modifier.width(2.dp).fillMaxHeight(h).background(color, CircleShape))
        }
    }
}

/**
 * A gradient standing in for missing artwork. The colours come from the item's own id, so every item gets its
 * own picture and two rows never look like the same song.
 */
fun placeholderArt(seed: String): Brush {
    var h = 2166136261u.toInt()
    for (c in seed) { h = (h xor c.code) * 16777619 }
    val hue = ((h ushr 8) % 360).let { if (it < 0) it + 360 else it }
    val top = hsl(hue.toFloat(), 0.28f, 0.30f)
    val bottom = hsl(((hue + 38) % 360).toFloat(), 0.30f, 0.14f)
    return Brush.linearGradient(listOf(top, bottom))
}

private fun hsl(h: Float, s: Float, l: Float): Color {
    val c = (1f - kotlin.math.abs(2 * l - 1f)) * s
    val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
    val m = l - c / 2f
    val (r, g, b) = when {
        h < 60 -> Triple(c, x, 0f); h < 120 -> Triple(x, c, 0f); h < 180 -> Triple(0f, c, x)
        h < 240 -> Triple(0f, x, c); h < 300 -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}
