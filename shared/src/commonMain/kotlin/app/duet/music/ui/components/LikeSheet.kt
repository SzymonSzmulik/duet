package app.duet.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.domain.Track
import app.duet.music.library.LikeWhere
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.DuetType

/**
 * "Where do you want to like this song?": on its own service (Spotify or YouTube Music), inside Duet only,
 * or both. The service option is always shown, and says so when that service is signed out.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LikeSheet(
    track: Track,
    serviceName: String?,
    signedIn: Boolean,
    onPick: (LikeWhere) -> Unit,
    onDismiss: () -> Unit,
    autoDownloadAppLikes: Boolean = true,
    /** Draw the card in place (for the tutorial spotlight) instead of in a modal sheet that would cover the tour. */
    inline: Boolean = false,
) {
    if (inline) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            LikeCard(track, serviceName, signedIn, onPick, autoDownloadAppLikes)
        }
    } else ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        contentColor = DuetColors.Text,
        tonalElevation = 0.dp,
        dragHandle = null,
        shape = RoundedCornerShape(0.dp),
    ) {
        LikeCard(track, serviceName, signedIn, onPick, autoDownloadAppLikes)
    }
}

@Composable
private fun LikeCard(
    track: Track,
    serviceName: String?,
    signedIn: Boolean,
    onPick: (LikeWhere) -> Unit,
    autoDownloadAppLikes: Boolean,
) {
    val shape = RoundedCornerShape(19.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 8.dp)
            .navigationBarsPadding().padding(bottom = 12.dp)
            .clip(shape).background(DuetColors.Surface)
            .border(1.dp, DuetColors.Line.copy(alpha = 0.55f), shape)
            .padding(bottom = 8.dp),
    ) {
        Text(
            "Like “${track.title}”?",
            style = DuetType.SectionTitle, maxLines = 2,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
        Text(
            "Choose where this song is saved. You can change it per song.",
            style = DuetType.RowSub, color = DuetColors.TextDim,
            modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 8.dp),
        )
        HorizontalDivider(color = DuetColors.Line)
        if (serviceName != null) {
            LikeOption(
                title = serviceName,
                detail = if (signedIn) "Save to your $serviceName liked songs" else "Sign in to $serviceName to save likes there",
                sourceIds = serviceSources(serviceName).ifEmpty { listOf(track.sourceId) },
            ) { onPick(LikeWhere.Service) }
        }
        LikeOption(
            title = "Duet app only",
            detail = if (autoDownloadAppLikes) "Saved inside Duet · downloads automatically" else "Saved inside Duet",
        ) { onPick(LikeWhere.Duet) }
        if (serviceName != null) {
            LikeOption(
                title = "Both",
                detail = "$serviceName and Duet app",
                sourceIds = listOf("ytmusic", "spotify"),
            ) { onPick(LikeWhere.Both) }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** The source id a provider name stands for, so its dot is that service's own colour. */
private fun serviceSources(serviceName: String?): List<String> = when {
    serviceName == null -> emptyList()
    serviceName.contains("Spotify", ignoreCase = true) -> listOf("spotify")
    serviceName.contains("YouTube", ignoreCase = true) -> listOf("ytmusic")
    else -> emptyList()
}

@Composable
private fun LikeOption(title: String, detail: String, sourceIds: List<String> = emptyList(), onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = DuetType.RowTitle)
            Text(detail, style = DuetType.RowSub, color = DuetColors.TextDim, fontSize = 12.sp)
        }
        if (sourceIds.isNotEmpty()) SourceDot(sourceIds, size = 8)
    }
}
