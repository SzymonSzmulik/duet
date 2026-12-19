package app.duet.music.ui.settings

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import app.duet.music.update.AppUpdates
import app.duet.music.update.ReleaseControls
import app.duet.music.update.UpdateState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.extension.Capability
import app.duet.music.extension.ExtensionSetting
import app.duet.music.extension.SourceProvider
import app.duet.music.extension.SourceRegistry
import app.duet.music.settings.AppSettings
import app.duet.music.settings.Flag
import app.duet.music.downloads.Downloads
import app.duet.music.ui.components.Chip
import app.duet.music.ui.components.PageScaffold
import app.duet.music.ui.theme.DuetColors
import app.duet.music.ui.theme.duetShape
import app.duet.music.ui.theme.DuetDimens
import app.duet.music.ui.theme.DuetIcons
import app.duet.music.ui.theme.DuetType

/** The account button on Home: a plain icon, like Settings beside it (no filled disc). */
@Composable
fun AvatarButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(DuetDimens.MinTouchTarget.dp)) {
        Icon(DuetIcons.Person, contentDescription = "Profile and accounts", tint = DuetColors.Text, modifier = Modifier.size(22.dp))
    }
}

/**
 * Behind the avatar (pattern from Myspoti's profile sheet): one row per source with its account
 * state, then Settings and Sources.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(sources: SourceRegistry, onOpenSettings: () -> Unit, onOpenSource: (String) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DuetColors.Surface,
        contentColor = DuetColors.Text,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(DuetType.titled("Accounts"), style = DuetType.SectionTitle, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            sources.providers.forEach { p ->
                NavRow(title = serviceTitle(p), detail = accountStatusOf(p), dot = DuetColors.Accent) { onOpenSource(p.manifest.id) }
            }
            HorizontalDivider(color = DuetColors.Line, modifier = Modifier.padding(vertical = 8.dp))
            NavRow(title = "Settings", detail = "", icon = DuetIcons.Settings, onClick = onOpenSettings)
        }
    }
}

/**
 * Settings: one scrolling page, as the HTML has it: profile, Accounts, Playback, Downloads,
 * Playlists and About, each group in a rounded card.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    sources: SourceRegistry,
    appVersion: String,
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit,
    downloads: Downloads? = null,
    cache: app.duet.music.library.MediaCache? = null,
    updates: AppUpdates? = null,
    onShowTutorial: () -> Unit = {},
    onOpenErrorCodes: () -> Unit = {},
    /** Opens the playlist migration page. */
    onMovePlaylists: () -> Unit,
) {
    // One scrolling page, as the design has it: profile, then every group in a rounded card.
    app.duet.music.ui.components.PageChrome(onBack) {
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(bottom = app.duet.music.ui.theme.DuetDimens.BottomSpace.dp),
        ) {
            Text(
                DuetType.titled("Settings"), style = DuetType.ScreenTitle,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp),
            )
            ProfileRow(sources)
            Heading("Accounts")
            SettingsCard {
                orderedServices(sources).forEach { p -> ServiceRow(p) { onOpenSource(p.manifest.id) } }
            }
            Heading("Playback")
            PlaybackGroup(settings)
            if (downloads != null || cache != null) { Heading("Downloads"); StorageGroup(settings, downloads, cache) }
            Heading("Playlists")
            PlaylistsGroup(onMovePlaylists)
            Heading("About")
            AboutGroup(appVersion, updates, sources, onShowTutorial, onOpenErrorCodes)
        }
    }
}

@Composable
private fun PlaylistsGroup(onMovePlaylists: () -> Unit) {
    SettingsCard {
        NavRow(
            title = "Move playlists between services",
            detail = "YouTube Music \u2194 Spotify",
            icon = DuetIcons.Repeat,
            onClick = onMovePlaylists,
        )
    }
}

@Composable
private fun PlaybackGroup(settings: AppSettings) {
    val videoOn by settings.flag(Flag.VideoPlayback).collectAsState()
    val saver by settings.flag(Flag.DataSaver).collectAsState()
    val stopOnSwipe by settings.flag(Flag.StopWhenSwiped).collectAsState()
    val crossfade by settings.crossfadeSeconds.collectAsState()
    val sleep by settings.sleepMinutes.collectAsState()
    val desktop = app.duet.music.ui.desktop.LocalDesktop.current
    Column {
        SettingsCard {
            FlagRow(settings, Flag.DataSaver)
            // Where data saver applies can be set before it is turned on, so the choice is ready when it is.
            ChoiceRow(settings, app.duet.music.settings.Choice.DataSaverWhere, enabled = saver, icon = DuetIcons.Stats)
            // Wi-Fi and mobile data are separate choices: most people want more on Wi-Fi and less off it. Data
            // saver overrides both with the lowest quality, so while it is on these two are greyed out.
            val qualityNote = if (saver) "Data saver is on: Low" else ""
            ChoiceRow(settings, app.duet.music.settings.Choice.WifiQuality, enabled = !saver, detail = qualityNote, icon = DuetIcons.Sound)
            ChoiceRow(settings, app.duet.music.settings.Choice.MobileQuality, enabled = !saver, detail = qualityNote, icon = DuetIcons.Radio)
            SwitchRow(
                Flag.VideoPlayback.title,
                if (saver) "Off while data saver is on" else Flag.VideoPlayback.detail,
                on = videoOn && !saver, enabled = !saver, icon = flagIcon(Flag.VideoPlayback),
            ) { settings.setFlag(Flag.VideoPlayback, it) }
            SliderRow(
                "Crossfade", crossfade, 0..12,
                text = "$crossfade s", icon = DuetIcons.Queue,
            ) { settings.setCrossfadeSeconds(it) }
            FlagRow(settings, Flag.Gapless)
            FlagRow(settings, Flag.NormalizeVolume)
            FlagRow(settings, Flag.AllowExplicit)
            FlagRow(settings, Flag.AutoplayWhenQueueEnds, title = "Autoplay when queue ends")
            FlagRow(settings, Flag.AutoDownloadAppLikes)
            if (!desktop) {
                val stopIcon = flagIcon(Flag.StopWhenSwiped)
                SwitchRow(Flag.StopWhenSwiped.title, Flag.StopWhenSwiped.detail, on = stopOnSwipe, icon = stopIcon) {
                    settings.setFlag(Flag.StopWhenSwiped, it)
                    // Android still reads the old inverse flag until its service moves over.
                    settings.setFlag(Flag.KeepPlayingInBackground, !it)
                }
            }
        }
    }
}

@Composable
private fun StorageGroup(settings: AppSettings, downloads: Downloads?, cache: app.duet.music.library.MediaCache?) {
    Column {
        if (downloads != null) {
            Section("Downloads")
            SettingsCard {
                if (!app.duet.music.ui.desktop.LocalDesktop.current) FlagRow(settings, Flag.DownloadWifiOnly)
                if (!app.duet.music.ui.desktop.LocalDesktop.current) FlagRow(settings, Flag.DownloadOverMobile)
                ChoiceRow(settings, app.duet.music.settings.Choice.DownloadQuality, icon = DuetIcons.Download)
                val saved by downloads.saved.collectAsState()
                InfoRow("Saved songs", "${saved.size} ${if (saved.size == 1) "song" else "songs"} · ${formatBytes(downloads.bytesUsed())}", icon = DuetIcons.Download)
                if (saved.isNotEmpty()) {
                    var confirm by remember { mutableStateOf(false) }
                    NavRow(
                        title = if (confirm) "Tap again to delete all" else "Delete all saved songs",
                        detail = if (confirm) "This can't be undone" else if (app.duet.music.ui.desktop.LocalDesktop.current) "Frees the space on this Mac" else "Frees the space on this phone",
                        icon = DuetIcons.Clear,
                    ) { if (confirm) { downloads.deleteAll(); confirm = false } else confirm = true }
                }
            }
        }

        if (cache != null) {
            Section("Cache")
            SettingsCard {
                val keys by cache.cachedKeys.collectAsState()
                InfoRow("Cached songs", "${keys.size} · ${formatBytes(cache.bytesUsed())}", icon = DuetIcons.Download)
                var confirmCache by remember { mutableStateOf(false) }
                NavRow(
                    title = if (confirmCache) "Tap again to clear" else "Clear cache",
                    detail = "Songs you've played play offline until you clear this",
                    icon = DuetIcons.Clear,
                ) { if (confirmCache) { cache.clear(); confirmCache = false } else confirmCache = true }
            }
        }
    }
}

@Composable
private fun AboutGroup(appVersion: String, updates: AppUpdates?, sources: SourceRegistry, onShowTutorial: () -> Unit, onOpenErrorCodes: () -> Unit) {
    var showNotices by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    val connected = connectedServices(sources)
    Column {
        SettingsCard {
            InfoRow("Version", appVersion, icon = DuetIcons.Info)
            NavRow(title = "Show the tutorial", detail = "Replay the interactive walkthrough", icon = DuetIcons.Info, onClick = onShowTutorial)
            NavRow(title = "Error codes", detail = "What each pop-out error code means", icon = DuetIcons.Info, onClick = onOpenErrorCodes)
            NavRow(title = "Privacy", detail = if (showPrivacy) "Tap to hide" else "Your data stays on this device", icon = DuetIcons.Info) { showPrivacy = !showPrivacy }
            if (showPrivacy) InfoRow("Privacy", "No tracking. Library, history, downloads and settings stay on this phone.", icon = DuetIcons.Info)
            if (updates != null) {
                val update by updates.state.collectAsState()
                NavRow(
                    title = if (update is UpdateState.Available) "Update to ${(update as UpdateState.Available).info.versionName}" else "Check for updates",
                    detail = when (val u = update) {
                        UpdateState.Idle -> ""
                        UpdateState.Checking -> "Checking…"
                        UpdateState.UpToDate -> "You're on the latest version"
                        is UpdateState.Available -> "New version available"
                        is UpdateState.Downloading -> if (u.progress < 0) "Downloading…" else "Downloading ${(u.progress * 100).toInt()}%"
                        is UpdateState.Failed -> u.message
                    },
                    icon = DuetIcons.Download,
                ) {
                    when (val u = update) {
                        is UpdateState.Available -> updates.download(u.info)
                        is UpdateState.Downloading, UpdateState.Checking -> {}
                        else -> updates.check()
                    }
                }
            }
            InfoRow("License", "GPL-3.0", icon = DuetIcons.Info)
            NavRow(title = "Open-source notices", detail = if (showNotices) "Tap to hide" else "The free software Duet is built with", icon = DuetIcons.Info) {
                showNotices = !showNotices
            }
            if (showNotices) {
                NOTICES.forEach { (name, license) -> InfoRow(name, license, icon = DuetIcons.Info) }
            }
            if (connected.isNotEmpty()) {
                var confirm by remember { mutableStateOf(false) }
                NavRow(title = "Sign out of all accounts", detail = "Signs out of " + connected.joinToString(", ") { it.manifest.name }, icon = DuetIcons.Clear, danger = true) { confirm = true }
                if (confirm) app.duet.music.ui.components.ConfirmDialog(
                    "Sign out of all accounts?",
                    "Duet will sign out of " + connected.joinToString(", ") { it.manifest.name } + ". Your downloads and playlists stay on this device.",
                    "Sign out",
                    onConfirm = { connected.forEach { it.account?.signOut() }; confirm = false },
                    onDismiss = { confirm = false },
                )
            }
        }
    }
}

/** One service's account row: its own badge, its name, and where its account stands. */
@Composable
private fun ServiceRow(p: SourceProvider, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
            .clickable(role = Role.Button, onClickLabel = serviceTitle(p), onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ServiceLogo(p.manifest.id)
        Column(Modifier.weight(1f)) {
            Text(serviceTitle(p), style = DuetType.RowTitle)
            Text(accountStatusOf(p).removePrefix("Signed in as "), style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1)
        }
        Icon(DuetIcons.ChevronRight, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
    }
}

/**
 * The row at the top of Settings: who is signed in, counted. It is the way into the accounts page, so the
 * count has to be the real one.
 */
@Composable
private fun ProfileRow(sources: SourceRegistry) {
    val connected = sources.providers.count { it.account?.signedIn?.collectAsState()?.value == true }
    SettingsCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(46.dp).clip(CircleShape).background(DuetColors.Accent), contentAlignment = Alignment.Center) {
                Text("S", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DuetColors.OnAccent)
            }
            Column(Modifier.weight(1f)) {
                Text("Szymon", style = DuetType.RowTitle)
                Text(
                    if (connected == 1) "1 service connected" else "$connected services connected",
                    style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1,
                )
            }
        }
    }
}

/** The full service name for account rows; the short "YT Music" is only for the Home filter. */
private fun serviceTitle(p: SourceProvider): String =
    if (p.manifest.id.endsWith("ytmusic")) "YouTube Music" else p.manifest.name

/** Spotify first, YouTube Music next, then anything else. */
private fun orderedServices(sources: SourceRegistry): List<SourceProvider> =
    sources.music.sortedBy { p ->
        when {
            p.manifest.id.endsWith("spotify") -> 0
            p.manifest.id.endsWith("ytmusic") -> 1
            else -> 2
        }
    }

@Composable
private fun connectedServices(sources: SourceRegistry): List<SourceProvider> =
    orderedServices(sources).filter { it.account?.signedIn?.collectAsState()?.value == true }

/** A closer Spotify / YouTube Music badge for the accounts card; other sources keep the shared mark. */
@Composable
private fun ServiceLogo(sourceId: String) {
    val spotify = sourceId.endsWith("spotify")
    val yt = sourceId.endsWith("ytmusic")
    if (!spotify && !yt) {
        app.duet.music.ui.components.ServiceMark(sourceId)
        return
    }
    Canvas(Modifier.size(24.dp)) {
        val d = size.minDimension
        if (spotify) {
            drawCircle(Color(0xFF1ED760), radius = d / 2f)
            listOf(0.36f to 0.58f, 0.50f to 0.48f, 0.63f to 0.38f).forEachIndexed { i, (y, span) ->
                val half = span / 2f
                val path = Path().apply {
                    moveTo(d * (0.5f - half), d * y)
                    quadraticBezierTo(d * 0.5f, d * (y - 0.10f), d * (0.5f + half), d * y)
                }
                drawPath(path, Color(0xFF111111), style = Stroke(width = d * (0.09f - i * 0.012f), cap = StrokeCap.Round))
            }
        } else {
            drawCircle(Color(0xFFFF2D3F), radius = d / 2f)
            val path = Path().apply {
                moveTo(d * 0.40f, d * 0.30f)
                lineTo(d * 0.72f, d * 0.50f)
                lineTo(d * 0.40f, d * 0.70f)
                close()
            }
            drawPath(path, Color.White)
        }
    }
}

/** A group of rows on a 19 dp rounded surface card with a subtle border and hairline dividers between rows. */
@Composable
private fun SettingsCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(19.dp)
    val dividerYs = remember { mutableStateListOf<Int>() }
    val divider = DuetColors.Line.copy(alpha = 0.55f)
    Layout(
        content = content,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(shape)
            .background(DuetColors.Surface)
            .border(1.dp, divider, shape)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val inset = 14.dp.toPx()
                dividerYs.forEach { y ->
                    drawLine(divider, Offset(inset, y.toFloat()), Offset(size.width - inset, y.toFloat()), strokeWidth = stroke)
                }
            },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = width, maxWidth = width)) }
        dividerYs.clear()
        var total = 0
        placeables.forEachIndexed { i, p ->
            if (i > 0) dividerYs.add(total)
            total += p.height
        }
        layout(width, total) {
            var y = 0
            placeables.forEach { p -> p.placeRelative(0, y); y += p.height }
        }
    }
}

/** A heading over a group of rows (every Settings page uses this one): uppercase, small, bold, dim. */
@Composable
private fun Heading(title: String) {
    Text(
        title.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DuetColors.TextDim,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 7.dp).semantics { heading() },
    )
}

private fun flagIcon(f: Flag): ImageVector = when (f) {
    Flag.TutorialSeen -> DuetIcons.Info
    Flag.SkipSilence -> DuetIcons.Sound
    Flag.PauseOnUnplug -> DuetIcons.Sound
    Flag.KeepPlayingInBackground, Flag.StopWhenSwiped -> DuetIcons.Play
    Flag.AutoDownloadAppLikes -> DuetIcons.Download
    Flag.LyricsButton -> DuetIcons.Lyrics
    Flag.SourceLine -> DuetIcons.Info
    Flag.AutoPlayRadioInCar -> DuetIcons.Car
    Flag.DownloadWifiOnly, Flag.DownloadOverMobile -> DuetIcons.Download
    Flag.DataSaver -> DuetIcons.Stats
    Flag.Gapless, Flag.NormalizeVolume -> DuetIcons.Sound
    Flag.AllowExplicit -> DuetIcons.Info
    Flag.AutoplayWhenQueueEnds, Flag.VideoPlayback -> DuetIcons.Play
}

/** One source's own page: account, its settings, and what it is allowed to do (SPEC §3b). */
@Composable
fun SourceScreen(provider: SourceProvider, settings: AppSettings, onBack: () -> Unit) {
    val store = remember(provider) { settings.forExtension(provider.manifest.id) }
    var showTech by remember { mutableStateOf(false) }
    PageScaffold(serviceTitle(provider), onBack) {
        Section("Account")
        InfoRow("Status", accountStatusOf(provider))
        provider.account?.let { account ->
            val signedIn by account.signedIn.collectAsState()
            // The action names the service, so it is never a guess which account is about to go.
            NavRow(
                title = (if (signedIn) "Sign out of " else "Sign in to ") + serviceTitle(provider),
                detail = "",
                icon = DuetIcons.Person,
                onClick = if (signedIn) account::signOut else account::signIn,
            )
        }

        if (provider.settings.isNotEmpty()) {
            Section("Options")
            provider.settings.forEach { s ->
                when (s) {
                    is ExtensionSetting.Toggle -> {
                        var on by remember(s.key) { mutableStateOf(store.getBoolean(s.key, s.default)) }
                        Row(
                            Modifier.fillMaxWidth()
                                .toggleable(value = on, role = Role.Switch) { on = it; store.putBoolean(s.key, it) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(s.title, style = DuetType.RowTitle)
                                Text(s.detail, style = DuetType.RowSub, color = DuetColors.TextDim)
                            }
                            Switch(
                                checked = on, onCheckedChange = null,
                                colors = SwitchDefaults.colors(checkedTrackColor = DuetColors.Accent, checkedThumbColor = DuetColors.OnAccent),
                            )
                        }
                    }
                }
            }
        }

        Section("What it does in Duet")
        val caps = provider.manifest.capabilities.map { capabilityLabel(it) }
        Text(
            caps.joinToString(", ").ifEmpty { "Search and playback work. Sign in to sync your library and likes." },
            style = DuetType.RowSub, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )

        NavRow(
            title = "Technical details",
            detail = if (showTech) "Tap to hide" else "Version, and the internet addresses it uses",
            icon = DuetIcons.Info,
        ) { showTech = !showTech }
        if (showTech) {
            InfoRow("Version", provider.manifest.version)
            InfoRow("ID", provider.manifest.id)
            Text("Connects to", style = DuetType.RowTitle, modifier = Modifier.padding(start = 20.dp, top = 8.dp))
            provider.manifest.permissions.networkHosts.forEach {
                Text(it, style = DuetType.RowSub, color = DuetColors.TextDim, modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp))
            }
            provider.manifest.permissions.accountScopes.forEach {
                Text(it, style = DuetType.RowSub, color = DuetColors.TextDim, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun FlagRow(settings: AppSettings, flag: Flag, title: String = flag.title) {
    val on by settings.flag(flag).collectAsState()
    SwitchRow(title, flag.detail, on, icon = flagIcon(flag)) { settings.setFlag(flag, it) }
}

/**
 * One on/off setting. The switch says which way it is without reading the words: off is a grey track with a
 * grey knob on the left, on is the highlight colour with a white knob on the right.
 * A disabled row is dimmed and ignores taps; [detail] should then say why.
 */
@Composable
private fun SwitchRow(title: String, detail: String, on: Boolean, enabled: Boolean = true, icon: ImageVector? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
            .toggleable(value = on, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = DuetType.RowTitle, color = if (enabled) DuetColors.Text else DuetColors.TextDim)
            if (detail.isNotEmpty()) Text(detail, style = DuetType.RowSub, color = DuetColors.TextDim)
        }
        DuetToggle(on, enabled)
    }
}

/** The switch itself: a track that fills with the highlight colour and a knob that slides across it. */
@Composable
private fun DuetToggle(on: Boolean, enabled: Boolean = true) {
    val track by animateColorAsState(
        when {
            !enabled -> DuetColors.TextDim.copy(alpha = 0.2f)
            on -> DuetColors.Accent
            else -> DuetColors.TextDim.copy(alpha = 0.35f)
        },
        label = "track",
    )
    val knob by animateColorAsState(if (on && enabled) Color.White else DuetColors.TextDim, label = "knob")
    val offset by androidx.compose.animation.core.animateDpAsState(
        if (on) 20.dp else 2.dp, androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 700f), label = "knobX",
    )
    Box(Modifier.size(width = 44.dp, height = 26.dp).clip(CircleShape).background(track)) {
        Box(Modifier.align(Alignment.CenterStart).padding(start = offset).size(22.dp).clip(CircleShape).background(knob))
    }
}

/**
 * A setting with a short list of answers. The row names the setting and the answer in use; tapping it steps to
 * the next answer, and the full list is read out to screen readers.
 */
@Composable
private fun ChoiceRow(settings: AppSettings, choice: app.duet.music.settings.Choice, enabled: Boolean = true, detail: String = "", icon: ImageVector? = null) {
    val value by settings.choice(choice).collectAsState()
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "${choice.title}, now $value, of ${choice.options.joinToString(", ")}") {
                settings.setChoice(choice, choice.options[(choice.options.indexOf(value) + 1) % choice.options.size])
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(choice.title, style = DuetType.RowTitle, color = if (enabled) DuetColors.Text else DuetColors.TextDim)
            if (detail.isNotEmpty()) Text(detail, style = DuetType.RowSub, color = DuetColors.TextDim)
        }
        Text(value, style = DuetType.RowSub, color = if (enabled) DuetColors.Accent else DuetColors.TextDim, maxLines = 1)
    }
}

/** A setting measured in steps: the number in words on the right, a compact slider underneath. */
@Composable
private fun SliderRow(title: String, value: Int, range: IntRange, text: String, icon: ImageVector? = null, onChange: (Int) -> Unit) {
    val span = (range.last - range.first).coerceAtLeast(1)
    val fraction = ((value - range.first).toFloat() / span).coerceIn(0f, 1f)
    var trackWidth by remember { mutableStateOf(1) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
        Text(title, style = DuetType.RowTitle, modifier = Modifier.weight(1f), maxLines = 1)
        Box(
            Modifier.width(110.dp).height(28.dp)
                .onSizeChanged { trackWidth = it.width }
                .semantics { contentDescription = "$title, $text" }
                .pointerInput(range, trackWidth) {
                    fun pick(x: Float) {
                        val f = (x / trackWidth.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onChange(range.first + (f * span).roundToInt())
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pick(down.position.x)
                        drag(down.id) { change ->
                            pick(change.position.x)
                            change.consume()
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(DuetColors.Line))
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).clip(CircleShape).background(DuetColors.Accent))
            Box(
                Modifier.offset { IntOffset((fraction * (trackWidth - 14.dp.toPx())).roundToInt(), 0) }
                    .size(14.dp).clip(CircleShape).background(DuetColors.Accent),
            )
        }
        Text(text, style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1)
    }
}

internal fun formatBytes(b: Long): String = when {
    b >= 1L shl 30 -> "${(b * 10 / (1L shl 30)) / 10.0} GB"
    b >= 1L shl 20 -> "${(b * 10 / (1L shl 20)) / 10.0} MB"
    else -> "${b / 1024} KB"
}

/** The source's account line, live for sources with a [SourceProvider.account]. */
@Composable
private fun accountStatusOf(p: SourceProvider): String =
    p.account?.status?.collectAsState()?.value ?: p.accountStatus

@Composable
private fun Section(title: String) = Heading(title)

@Composable
private fun InfoRow(title: String, value: String, icon: ImageVector? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
        Text(title, style = DuetType.RowTitle, modifier = Modifier.weight(1f))
        Text(value, style = DuetType.RowSub, color = DuetColors.TextDim)
    }
}

@Composable
private fun NavRow(title: String, detail: String, dot: Color? = null, icon: ImageVector? = null, danger: Boolean = false, onClick: () -> Unit) {
    val dangerColor = Color(0xFFFF6A5C)
    val titleColor = if (danger) dangerColor else DuetColors.Text
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            dot != null -> Box(Modifier.size(10.dp).background(dot, duetShape(2)))
            icon != null -> Icon(icon, null, tint = if (danger) dangerColor else DuetColors.TextDim, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = DuetType.RowTitle, color = titleColor)
            if (detail.isNotEmpty()) Text(detail, style = DuetType.RowSub, color = DuetColors.TextDim)
        }
        Icon(DuetIcons.ChevronRight, null, tint = if (danger) dangerColor else DuetColors.TextDim, modifier = Modifier.size(20.dp))
    }
}

/** Settings > About > Error codes: every pop-out code with what it means, from E-DL-01 to E-NET-01. */
@Composable
fun ErrorCodesScreen(onBack: () -> Unit) {
    PageScaffold("Error codes", onBack, subtitle = "Every pop-out error shows one of these codes. Quote it when reporting a bug.") {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            app.duet.music.ui.components.ErrorCodes.all.forEach { e ->
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.clip(duetShape(6)).background(DuetColors.Surface).padding(horizontal = 8.dp, vertical = 5.dp)) {
                        Text(e.code, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = DuetColors.Text, maxLines = 1)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(e.title, style = DuetType.RowTitle)
                        Text(e.detail, style = DuetType.RowSub, color = DuetColors.TextDim)
                    }
                }
            }
        }
    }
}

private fun capabilityLabel(c: Capability) = when (c) {
    Capability.Search -> "Search and play songs"
    Capability.Library -> "Your library"
    Capability.Radio -> "Radio"
    Capability.Lyrics -> "Lyrics"
    Capability.Download -> "Save songs to play offline"
    Capability.LiveRadio -> "Live radio stations"
}


/** Keep in step with docs/THIRD_PARTY.md and gradle/libs.versions.toml. */
private val NOTICES = listOf(
    "NewPipe Extractor" to "GPL-3.0",
    "Kotlin, Coroutines, Serialization" to "Apache-2.0",
    "Compose Multiplatform" to "Apache-2.0",
    "AndroidX Media3 (ExoPlayer)" to "Apache-2.0",
    "Ktor, OkHttp" to "Apache-2.0",
    "Coil" to "Apache-2.0",
    "Multiplatform Settings" to "Apache-2.0",
    "Instrument Sans" to "OFL-1.1",
)
