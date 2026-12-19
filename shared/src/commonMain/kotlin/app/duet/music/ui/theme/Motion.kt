package app.duet.music.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** True when the device asks for reduced motion: staggered reveals and ambient drift are skipped. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** System setting for reduced motion (Android: animator duration scale 0). */
@Composable
expect fun rememberReduceMotion(): Boolean
