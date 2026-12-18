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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.duetShape
import app.duet.music.ui.theme.DuetType

/** The screen behind each step of the interactive tour. */
enum class TutorialTarget { Home, Search, Library, Player, Settings, ErrorCodes }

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
        TutorialTarget.Home, Spotlight(0.03f, 0.035f, 0.94f, 0.085f),
    ),
    TutorialStep(
        "All, YT Music or Spotify",
        "The segmented filter stays on screen. All is a mixed list so small 8pt source dots show on subtitles; pick one service and they disappear.",
        TutorialTarget.Home, Spotlight(0.05f, 0.08f, 0.90f, 0.14f),
    ),
    TutorialStep(
        "Mixes and playlists",
        "Cards are albums, playlists and tracks. Artists get circles. Snap along a carousel or tap a card to open it.",
        TutorialTarget.Home, Spotlight(0.03f, 0.36f, 0.94f, 0.28f),
    ),
    TutorialStep(
        "Playlist page",
        "Cover mosaic, Play, Shuffle, Download, sorting, source dots and the loaded track marked with the accent title + equaliser.",
        TutorialTarget.Library, Spotlight(0.03f, 0.10f, 0.94f, 0.32f),
    ),
    TutorialStep(
        "Now Playing",
        "Swipe down to close. Artwork, title, artist and source dot all follow what is actually playing.",
        if (hasTrack) TutorialTarget.Player else TutorialTarget.Home, Spotlight(0.10f, 0.28f, 0.80f, 0.40f),
    ),
    TutorialStep(
        "Liking a song",
        "Tap Like and choose Spotify, YouTube Music, Duet or both. Likes saved in Duet can download automatically.",
        if (hasTrack) TutorialTarget.Player else TutorialTarget.Home, Spotlight(0.08f, 0.62f, 0.84f, 0.24f),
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
        "Make it yours",
        "Every control on the right changes the preview live and shows where it went. Your setup is saved on this device.",
        TutorialTarget.Settings, Spotlight(0.05f, 0.14f, 0.90f, 0.32f),
    ),
)

/** The short animated launch screen: a spinning disc, sound bars, the wordmark, a thin progress line. */
@Composable
fun LoadingScreen() {
    val spin by rememberInfiniteTransition(label = "loadSpin").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "loadSpinAngle",
    )
    Box(Modifier.fillMaxSize().background(DuetColors.Ground), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(92.dp).drawBehind {
                    // The dashed ring inside the disc, as in the mockup.
                    drawCircle(
                        color = Color.White.copy(alpha = 0.3f), radius = 30.dp.toPx(),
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

/** A full-screen interactive tour card over the real screen opened for the current step. */
@Composable
fun TutorialOverlay(steps: List<TutorialStep>, index: Int, onBack: () -> Unit, onNext: () -> Unit, onSkip: () -> Unit) {
    val step = steps.getOrNull(index) ?: return
    val last = index >= steps.lastIndex
    Box(Modifier.fillMaxSize().drawBehind {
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
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(12.dp)
                .widthIn(max = 460.dp)
                .clip(duetShape(16)).background(DuetColors.SurfaceRaised)
                .border(1.dp, DuetColors.Line, duetShape(16))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${index + 1} / ${steps.size}", fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold, color = DuetColors.TextDim, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.indices.forEach { i ->
                        val w by animateDpAsState(if (i == index) 14.dp else 5.dp, label = "tourDot")
                        Box(Modifier.size(width = w, height = 5.dp).clip(CircleShape).background(if (i == index) Color.White else Color.White.copy(alpha = 0.22f)))
                    }
                }
            }
            Text(step.title, style = DuetType.SectionTitle.copy(fontSize = 18.sp))
            Text(step.body, style = DuetType.RowSub, color = DuetColors.TextDim, lineHeight = 19.sp)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Skip", style = DuetType.Chip.copy(fontSize = 13.sp), color = DuetColors.TextDim,
                    modifier = Modifier.clip(duetShape(8)).clickable(role = Role.Button, onClick = onSkip).padding(horizontal = 10.dp, vertical = 10.dp),
                )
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
        else -> DuetColors.Surface
    }
    val textColor = when {
        !enabled -> DuetColors.TextDim.copy(alpha = 0.5f)
        filled -> DuetColors.OnAccent
        else -> DuetColors.Text
    }
    Box(
        Modifier.clip(shape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = DuetType.Chip.copy(fontSize = 13.sp), color = textColor, textAlign = TextAlign.Center)
    }
}
