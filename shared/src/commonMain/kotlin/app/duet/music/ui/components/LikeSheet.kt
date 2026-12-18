package app.duet.music.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DuetColors.Surface,
        contentColor = DuetColors.Text,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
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
                detail = "Saved inside Duet",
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
