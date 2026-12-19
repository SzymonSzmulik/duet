package app.duet.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.duetShape
import app.duet.music.ui.theme.DuetType

/** The screen behind each step of the interactive tour. */
enum class TutorialTarget { Home, Search, Library, Player, Like, Playlist, Settings, ErrorCodes, Migration }

/** The spotlight hole for a tour step, as fractions of the screen (0..1). */
data class Spotlight(val x: Float, val y: Float, val w: Float, val h: Float)

data class TutorialStep(
    val title: String,
    val body: String,
    val target: TutorialTarget,
    val spotlight: Spotlight? = null,
)

/** The interactive tour: each step opens the real screen it talks about behind the card. */
fun tutorialSteps(hasTrack: Boolean): List<TutorialStep> = listOf(
    TutorialStep(
        "This is Home",
        "Your music from YouTube Music and Spotify in one place. Tap Both, YT Music or Spotify to filter every section.",
        TutorialTarget.Home, Spotlight(0.03f, 0.02f, 0.94f, 0.14f),
    ),
    TutorialStep(
        "All, YT Music or Spotify",
        "The segmented filter stays on screen. All is a mixed list so small 8pt source dots show on subtitles; pick one service and they disappear.",
        TutorialTarget.Home, Spotlight(0.05f, 0.105f, 0.90f, 0.05f),
    ),
    TutorialStep(
        "Mixes and playlists",
        "Cards are albums, playlists and tracks. Artists get circles. Snap along a carousel or tap a card to open it.",
        TutorialTarget.Home, Spotlight(0.03f, 0.36f, 0.94f, 0.28f),
    ),
    TutorialStep(
        "Playlist page",
        "Cover mosaic, Play, Shuffle, Download, sorting, source dots and the loaded track marked with the accent title + equaliser.",
        TutorialTarget.Playlist, Spotlight(0.03f, 0.07f, 0.94f, 0.31f),
    ),
    TutorialStep(
        "Now Playing",
        "Swipe down to close. Artwork, title, artist and source dot all follow what is actually playing.",
        if (hasTrack) TutorialTarget.Player else TutorialTarget.Home, Spotlight(0.10f, 0.28f, 0.80f, 0.40f),
    ),
    TutorialStep(
        "Liking a song",
        "Tap Like and choose Spotify, YouTube Music, Duet or both. Likes saved in Duet can download automatically.",
        if (hasTrack) TutorialTarget.Like else TutorialTarget.Home,
        if (hasTrack) Spotlight(0.03f, 0.64f, 0.94f, 0.35f) else null,
    ),
    TutorialStep(
        "Settings, data saver & quality",
        "Data saver can apply on mobile only or Wi-Fi + mobile, sets the lowest quality and turns videos off. Pick Wi-Fi and mobile quality separately.",
        TutorialTarget.Settings, Spotlight(0.05f, 0.22f, 0.90f, 0.26f),
    ),
    TutorialStep(
        "Errors pop out with a code",
        "Errors slide in at the top with a code. Look up what it means here in Settings > Error codes.",
        TutorialTarget.ErrorCodes, Spotlight(0.05f, 0.14f, 0.90f, 0.42f),
    ),
    TutorialStep(
        "Move playlists between services",
        "Settings > Playlists moves a playlist from YouTube Music to Spotify or back: Duet matches each song on the other service and saves the matches as a new playlist.",
        TutorialTarget.Migration, Spotlight(0.03f, 0.10f, 0.94f, 0.58f),
    ),
)

/** The short animated launch screen: a spinning disc, sound bars, the wordmark, a thin progress line. */
@Composable
fun LoadingScreen() {
    val spin by rememberInfiniteTransition(label = "loadSpin").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "loadSpinAngle",
    )
    val ringAccent = DuetColors.Accent
    Box(Modifier.fillMaxSize().background(DuetColors.Ground), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(92.dp).drawBehind {
                    // The dashed ring inside the disc, as in the mockup.
                    drawCircle(
                        color = ringAccent.copy(alpha = 0.55f), radius = 30.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
                    )
                },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(92.dp).graphicsLayer { rotationZ = spin }.clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(
                                    DuetColors.Accent.copy(alpha = 0.85f), DuetColors.Accent.copy(alpha = 0.25f),
                                    DuetColors.Accent.copy(alpha = 0.55f), DuetColors.Accent.copy(alpha = 0.85f),
                                ),
                            ),
                            CircleShape,
                        ).border(6.dp, DuetColors.Surface.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(DuetColors.Ground).border(5.dp, DuetColors.Text, CircleShape))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(5) { i -> LoadBar(i) }
            }
            Text(DuetType.titled("Duet"), style = DuetType.Display(28), color = DuetColors.Text)
            Text("Tuning your library…", style = DuetType.RowSub, color = DuetColors.TextDim)
            LoadLine()
        }
    }
}

@Composable
private fun LoadBar(i: Int) {
    val heights = listOf(8, 16, 22, 12, 18)
    val scale by rememberInfiniteTransition(label = "loadBar$i").animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(450, delayMillis = i * 120, easing = LinearEasing), RepeatMode.Reverse),
        label = "loadBarScale$i",
    )
    Box(Modifier.width(4.dp).height(heights[i % heights.size].dp).graphicsLayer { scaleY = scale }.background(DuetColors.Accent, duetShape(2)))
}

@Composable
private fun LoadLine() {
    val slide by rememberInfiniteTransition(label = "loadLine").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "loadLineSlide",
    )
    Box(Modifier.width(140.dp).height(3.dp).clip(duetShape(2)).background(DuetColors.Text.copy(alpha = 0.12f))) {
        Box(
            Modifier.width(59.dp).fillMaxHeight().clip(duetShape(2)).background(DuetColors.Accent)
                .graphicsLayer { translationX = (-59f + slide * 199f) * density },
        )
    }
}

/** A compact interactive tour card placed just below (or above) the spotlight, over the real screen for the step. */
@Composable
fun TutorialOverlay(steps: List<TutorialStep>, index: Int, onBack: () -> Unit, onNext: () -> Unit, onSkip: () -> Unit) {
    val step = steps.getOrNull(index) ?: return
    val last = index >= steps.lastIndex
    BoxWithConstraints(Modifier.fillMaxSize().drawBehind {
        val dim = Color(0xFF050508).copy(alpha = 0.68f)
        val hole = step.spotlight
        if (hole == null) {
            drawRect(dim)
        } else {
            val left = hole.x * size.width
            val top = hole.y * size.height
            val w = hole.w * size.width
            val h = hole.h * size.height
            val right = left + w
            val bottom = top + h
            drawRect(dim, topLeft = Offset.Zero, size = Size(size.width, top.coerceAtLeast(0f)))
            drawRect(dim, topLeft = Offset(0f, bottom), size = Size(size.width, (size.height - bottom).coerceAtLeast(0f)))
            drawRect(dim, topLeft = Offset(0f, top.coerceAtLeast(0f)), size = Size(left.coerceAtLeast(0f), h))
            drawRect(dim, topLeft = Offset(right, top.coerceAtLeast(0f)), size = Size((size.width - right).coerceAtLeast(0f), h))
            drawRoundRect(
                color = Color.White, topLeft = Offset(left, top), size = Size(w, h),
                cornerRadius = CornerRadius(16.dp.toPx()), style = Stroke(width = 2.dp.toPx()),
            )
        }
    }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onNext)) {
        val density = LocalDensity.current
        var cardHeightPx by remember { mutableStateOf(0) }
        val cardWidth = minOf(300.dp, maxWidth - 24.dp)
        val gapPx = with(density) { 10.dp.toPx() }
        val marginPx = with(density) { 12.dp.toPx() }
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        val estimate = if (cardHeightPx > 0) cardHeightPx.toFloat() else with(density) { 190.dp.toPx() }
        val xPx = ((maxW - cardWidth.value * density.density) / 2f).coerceAtLeast(0f)
        val yPx = step.spotlight?.let { hole ->
            val below = (hole.y + hole.h) * maxH + gapPx
            val above = hole.y * maxH - estimate - gapPx
            when {
                below + estimate <= maxH - marginPx -> below
                above >= marginPx -> above
                else -> (maxH - estimate - marginPx).coerceAtLeast(marginPx)
            }
        } ?: ((maxH - estimate) / 2f).coerceAtLeast(marginPx)
        Column(
            Modifier.offset { IntOffset(xPx.toInt(), yPx.toInt()) }
                .width(cardWidth)
                .onSizeChanged { cardHeightPx = it.height }
                .clip(duetShape(16)).background(DuetColors.SurfaceRaised)
                .border(1.dp, DuetColors.Line, duetShape(16))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1} / ${steps.size}", fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold, color = DuetColors.TextDim, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.indices.forEach { i ->
                        val w by animateDpAsState(if (i == index) 14.dp else 5.dp, label = "tourDot")
                        Box(Modifier.size(width = w, height = 5.dp).clip(CircleShape).background(if (i == index) DuetColors.Text else DuetColors.Text.copy(alpha = 0.22f)))
                    }
                }
            }
            Text(step.title, style = DuetType.SectionTitle.copy(fontSize = 17.sp))
            Text(step.body, style = DuetType.RowSub, color = DuetColors.TextDim, lineHeight = 17.sp)
            Spacer(Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TutorialButton("Skip", filled = false, onClick = onSkip)
                Spacer(Modifier.weight(1f))
                TutorialButton("Back", filled = false, enabled = index > 0, onClick = onBack)
                TutorialButton(if (last) "Done" else "Next", filled = true, onClick = onNext)
            }
        }
    }
}

@Composable
private fun TutorialButton(label: String, filled: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = duetShape(9)
    val background = when {
        filled && enabled -> DuetColors.Accent
        filled -> DuetColors.Accent.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    val textColor = when {
        !enabled -> DuetColors.TextDim.copy(alpha = 0.35f)
        filled -> DuetColors.OnAccent
        else -> DuetColors.Text
    }
    Box(
        Modifier.clip(shape)
            .background(background)
            .then(if (!filled) Modifier.border(1.dp, DuetColors.Line, shape) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = DuetType.Chip.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold), color = textColor, textAlign = TextAlign.Center)
    }
}
