package app.duet.music.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import app.duet.music.ui.theme.LocalReduceMotion

/**
 * Material 3 Expressive list reveal: each row fades and springs up from 12 dp, staggered by [index]
 * (capped at 6). Skipped entirely when the device asks for reduced motion.
 */
@Composable
fun Modifier.staggerReveal(index: Int): Modifier {
    if (LocalReduceMotion.current) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            1f,
            tween(
                durationMillis = 240, delayMillis = index.coerceAtMost(6) * 16,
                easing = FastOutSlowInEasing,
            ),
        )
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 12.dp.toPx()
    }
}
