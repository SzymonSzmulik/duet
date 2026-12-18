package app.duet.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.library.LikeError
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.DuetType
import app.duet.music.ui.theme.duetShape
import kotlinx.coroutines.delay

/** One code shown on the Error codes page and on pop-out alerts (the owner's mockup list). */
data class DuetError(val code: String, val title: String, val detail: String, val ok: Boolean = false)

object ErrorCodes {
    val all = listOf(
        DuetError("E-DL-01", "Download failed", "No space left on this device."),
        DuetError("E-DL-02", "Download failed", "The song is not available on the source."),
        DuetError("E-DL-03", "Download incomplete", "The song stopped part-way. Retry to save it whole."),
        DuetError("E-DL-04", "Download interrupted", "Network changed while downloading."),
        DuetError("E-PLAY-01", "Stream link expired", "YouTube refused the link (403). Duet retries once automatically."),
        DuetError("E-PLAY-02", "No audio stream", "No playable stream was found for this song."),
        DuetError("E-AUTH-01", "Sign-in expired", "Sign in again to keep using this service."),
        DuetError("E-SPOT-01", "Spotify session lost", "Spotify refused the session. Sign in again."),
        DuetError("E-LIKE-01", "Like failed to sync", "The like was saved in Duet and will sync later."),
        DuetError("E-DS-01", "Videos paused", "Data saver is on. Turn it off to play YouTube Music videos."),
        DuetError("E-MIG-01", "Migration skipped a song", "The song could not be matched on the other service."),
        DuetError("E-NET-01", "No connection", "Check your network and try again."),
    )

    fun find(code: String): DuetError = all.firstOrNull { it.code == code } ?: DuetError(code, "Something went wrong", "Try again.")

    /** A playback error as a code, from the message the player reported. */
    fun player(message: String?): DuetError {
        val m = message.orEmpty().lowercase()
        return when {
            "spotify" in m && ("session" in m || "sign" in m || "auth" in m || "token" in m) -> find("E-SPOT-01")
            "sign" in m || "auth" in m || "cookie" in m || "login" in m || "account" in m -> find("E-AUTH-01")
            "403" in m || "expired" in m || "forbidden" in m || "unauthorised" in m || "unauthorized" in m -> find("E-PLAY-01")
            "network" in m || "connect" in m || "timeout" in m || "timed out" in m || "unknown host" in m || "offline" in m || "resolve" in m -> find("E-NET-01")
            else -> find("E-PLAY-02")
        }
    }

    /** A download error as a code, from the message the downloader reported. */
    fun download(message: String?): DuetError {
        val m = message.orEmpty().lowercase()
        return when {
            "space" in m || "storage" in m || "no room" in m -> find("E-DL-01")
            "not available" in m || "can't be saved" in m || "cannot be saved" in m || "no audio file" in m || "not downloadable" in m -> find("E-DL-02")
            "interrupted" in m || "network changed" in m -> find("E-DL-04")
            "stopped" in m || "part-way" in m || "incomplete" in m || "couldn't store" in m || "http " in m -> find("E-DL-03")
            "wi-fi" in m || "network" in m || "internet" in m || "connect" in m || "offline" in m -> find("E-NET-01").let { it.copy(detail = message?.takeIf { s -> s.isNotBlank() } ?: it.detail) }
            else -> find("E-DL-03").let { it.copy(detail = message?.takeIf { s -> s.isNotBlank() } ?: it.detail) }
        }
    }

    fun like(error: LikeError): DuetError {
        val base = find(error.code)
        return base.copy(title = error.title, detail = error.detail)
    }
}

/** One alert waiting at the top of the app; [id] is unique per alert. */
data class ErrorAlert(
    val id: Long,
    val error: DuetError,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

/** The slide-in alerts pinned to the top of the screen, newest first. */
@Composable
fun ErrorAlertHost(
    alerts: List<ErrorAlert>,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        alerts.forEach { alert ->
            androidx.compose.runtime.key(alert.id) {
                var shown by remember(alert.id) { mutableStateOf(false) }
                LaunchedEffect(alert.id) { shown = true }
                if (alert.error.ok) LaunchedEffect(alert.id) { delay(4500); onDismiss(alert.id) }
                AnimatedVisibility(
                    visible = shown,
                    enter = slideInVertically(tween(260)) { -it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(180)) { -it } + fadeOut(tween(160)),
                ) {
                    ErrorBanner(alert, onDismiss)
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(alert: ErrorAlert, onDismiss: (Long) -> Unit) {
    val shape = duetShape(14)
    val ok = alert.error.ok
    val tone = if (ok) Color(0xFF3FBF8F) else Color(0xFFFF6A5C)
    val onTone = if (ok) Color(0xFF08241A) else Color(0xFF1A0B09)
    val neutral = Color.White.copy(alpha = 0.14f)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(DuetColors.SurfaceRaised).border(1.dp, neutral, shape)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(tone),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (ok) "✓" else "!", color = onTone, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(alert.error.title, style = DuetType.RowTitle, maxLines = 1)
            Text(alert.error.detail, style = DuetType.RowSub.copy(fontSize = 12.sp), color = DuetColors.TextDim, maxLines = 3)
            Text(
                alert.error.code,
                style = DuetType.RowSub.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, letterSpacing = 0.4.sp),
                color = DuetColors.TextDim,
                modifier = Modifier.padding(top = 4.dp).clip(duetShape(4)).background(Color.White.copy(alpha = 0.09f)).padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (alert.actionLabel != null && alert.onAction != null) AlertSmallButton(alert.actionLabel) { alert.onAction() }
            AlertSmallButton("✕", contentDescription = "Dismiss") { onDismiss(alert.id) }
        }
    }
}

@Composable
private fun AlertSmallButton(label: String, contentDescription: String = label, onClick: () -> Unit) {
    Box(
        Modifier.clip(duetShape(6)).background(Color.White.copy(alpha = 0.14f))
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = DuetType.Chip.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold), color = Color.White, maxLines = 1)
    }
}
