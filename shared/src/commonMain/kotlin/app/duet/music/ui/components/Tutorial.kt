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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

data class TutorialStep(val title: String, val body: String, val target: TutorialTarget)

/** The interactive tour: each step opens the real screen it talks about behind the card. */
fun tutorialSteps(hasTrack: Boolean): List<TutorialStep> = buildList {
    add(TutorialStep("This is Home", "Your music from YouTube Music and Spotify in one place. Tap All, YT Music or Spotify to filter every section.", TutorialTarget.Home))
    if (hasTrack) add(TutorialStep("Now Playing", "Swipe down to close. Artwork, title, artist and source all follow what is actually playing.", TutorialTarget.Player))
    add(TutorialStep("Search once", "Type a song, artist or album. Duet looks on both services and shows each song once.", TutorialTarget.Search))
    add(TutorialStep("Your library", "Liked songs, downloads and playlists you make from both services live here.", TutorialTarget.Library))
    add(TutorialStep("Settings, data saver & quality", "Style, theme, quality, downloads and data saver live in Settings. Your setup is saved on this device.", TutorialTarget.Settings))
    add(TutorialStep("Errors pop out with a code", "Errors slide in at the top with a code. Look up what it means here in Settings > Error codes.", TutorialTarget.ErrorCodes))
}

/** The short animated launch screen: a spinning disc, sound bars, the wordmark. */
@Composable
fun LoadingScreen() {
    val spin by rememberInfiniteTransition(label = "loadSpin").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "loadSpinAngle",
    )
    Box(Modifier.fillMaxSize().background(DuetColors.Ground), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(5) { i -> LoadBar(i) }
            }
            Text(DuetType.titled("Duet"), style = DuetType.Display(28), color = DuetColors.Text)
            Text("Tuning your library…", style = DuetType.RowSub, color = DuetColors.TextDim)
        }
    }
}

@Composable
private fun LoadBar(i: Int) {
    val scale by rememberInfiniteTransition(label = "loadBar$i").animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520 + i * 80, easing = LinearEasing), RepeatMode.Reverse),
        label = "loadBarScale$i",
    )
    Box(Modifier.width(3.dp).height(18.dp).graphicsLayer { scaleY = scale }.background(DuetColors.Text.copy(alpha = 0.75f), duetShape(2)))
}

/** A full-screen interactive tour card over the real screen opened for the current step. */
@Composable
fun TutorialOverlay(steps: List<TutorialStep>, index: Int, onBack: () -> Unit, onNext: () -> Unit, onSkip: () -> Unit) {
    val step = steps.getOrNull(index) ?: return
    val last = index >= steps.lastIndex
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f))
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onNext)) {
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
                Text("${index + 1} / ${steps.size}", fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold, color = DuetColors.TextDim, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    steps.indices.forEach { i ->
                        val w by animateDpAsState(if (i == index) 14.dp else 5.dp, label = "tourDot")
                        Box(Modifier.size(width = w, height = 5.dp).clip(CircleShape).background(if (i == index) DuetColors.Accent else DuetColors.Line))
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
                if (index > 0) TutorialButton("Back", filled = false, onClick = onBack)
                TutorialButton(if (last) "Done" else "Next", filled = true, onClick = onNext)
            }
        }
    }
}

@Composable
private fun TutorialButton(label: String, filled: Boolean, onClick: () -> Unit) {
    val shape = duetShape(9)
    Box(
        Modifier.clip(shape)
            .then(if (filled) Modifier.background(DuetColors.Accent) else Modifier.background(DuetColors.Surface))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = DuetType.Chip.copy(fontSize = 13.sp), color = if (filled) DuetColors.OnAccent else DuetColors.Text, textAlign = TextAlign.Center)
    }
}
