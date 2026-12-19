package app.duet.music.ui.theme

import androidx.compose.runtime.Composable

// Computers have no shared reduce-motion query in this app yet; desktop keeps the full motion.
@Composable
actual fun rememberReduceMotion(): Boolean = false
