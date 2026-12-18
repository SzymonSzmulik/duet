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

/** The pages the Settings menu opens, in menu order. */
enum class SettingsGroup(val title: String, val icon: ImageVector) {
    Appearance("Appearance", DuetIcons.Appearance),
    Playback("Playback", DuetIcons.Play),
    HomePage("Home page", DuetIcons.Home),
    Services("Music services", DuetIcons.Extension),
    Storage("Downloads and storage", DuetIcons.Download),
    Releases("Releases", DuetIcons.Share),
    About("About", DuetIcons.Info),
}

/**
 * Settings: a short menu of groups under headings (the owner's reference: Metrolist/SpatialFlow);
 * each group opens as its own page. [group] null shows the menu.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    sources: SourceRegistry,
    appVersion: String,
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit,
    group: SettingsGroup? = null,
    onOpenGroup: (SettingsGroup) -> Unit = {},
    downloads: Downloads? = null,
    cache: app.duet.music.library.MediaCache? = null,
    /** The services' Home shelves right now, so each can be turned off. */
    shelves: List<app.duet.music.domain.Shelf> = emptyList(),
    onOpenSound: () -> Unit = {},
    onOpenCarMode: () -> Unit = {},
    updates: AppUpdates? = null,
    releases: ReleaseControls? = null,
    onShowTutorial: () -> Unit = {},
    onOpenErrorCodes: () -> Unit = {},
    onEditStyle: (String?) -> Unit = {},
    shop: app.duet.music.shop.ThemeShop? = null,
    onOpenShop: () -> Unit = {},
    /** Opens the playlist migration page; null shows a placeholder note until that page exists. */
    onMovePlaylists: (() -> Unit)? = null,
) {
    if (group == null) {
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
                ProfileRow(sources) { onOpenGroup(SettingsGroup.Services) }
                Heading("Accounts")
                SettingsCard {
                    orderedServices(sources).forEach { p -> ServiceRow(p) { onOpenSource(p.manifest.id) } }
                }
                Heading("Appearance")
                AppearanceGroup(settings, onEditStyle)
                Heading("Playback")
                PlaybackGroup(settings, onOpenSound = onOpenSound, onOpenCarMode = onOpenCarMode)
                Heading("Home page")
                HomeGroup(settings, sources, shelves)
                if (downloads != null || cache != null) StorageGroup(settings, downloads, cache)
                Heading("Playlists")
                PlaylistsGroup(onMovePlaylists)
                if (releases != null) {
                    Heading("Owner")
                    ReleasesSection(releases)
                }
                Heading("About")
                AboutGroup(appVersion, updates, sources, onShowTutorial, onOpenErrorCodes)
            }
        }
        return
    }
    PageScaffold(group.title, onBack) {
        when (group) {
            SettingsGroup.Appearance -> AppearanceGroup(settings, onEditStyle)
            SettingsGroup.HomePage -> HomeGroup(settings, sources, shelves)
            SettingsGroup.Playback -> PlaybackGroup(settings)
            SettingsGroup.Services -> Column {
                // One action for every account at once, behind a question, because it cannot be undone in a tap.
                val connected = connectedServices(sources)
                SettingsCard {
                    orderedServices(sources).forEach { p ->
                        ServiceRow(p) { onOpenSource(p.manifest.id) }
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
            SettingsGroup.Storage -> StorageGroup(settings, downloads, cache)
            SettingsGroup.Releases -> if (releases != null) ReleasesSection(releases) else ReleasesUnavailable()
            SettingsGroup.About -> AboutGroup(appVersion, updates, sources, onShowTutorial, onOpenErrorCodes)
        }
    }
}

@Composable
private fun PlaylistsGroup(onMovePlaylists: (() -> Unit)?) {
    var notReady by remember { mutableStateOf(false) }
    SettingsCard {
        NavRow(
            title = "Move playlists between services",
            detail = "YouTube Music \u2194 Spotify",
            icon = DuetIcons.Repeat,
        ) { if (onMovePlaylists != null) onMovePlaylists() else notReady = true }
    }
    if (notReady) androidx.compose.material3.AlertDialog(
        onDismissRequest = { notReady = false },
        containerColor = DuetColors.SurfaceRaised,
        titleContentColor = DuetColors.Text,
        title = { Text("Move playlists") },
        text = { Text("Moving playlists between services is not ready yet.", color = DuetColors.TextDim) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { notReady = false }) { Text("OK", color = DuetColors.Accent) } },
    )
}

@Composable
private fun AppearanceGroup(settings: AppSettings, onEditStyle: (String?) -> Unit) {
    val accent by settings.accent.collectAsState()
    val custom by settings.customLooks.collectAsState()
    val style = app.duet.music.ui.theme.LocalStyle.current
    val mine = custom.firstOrNull { it.id == style.id }
    var picking by remember { mutableStateOf(false) }
    val named = app.duet.music.ui.theme.HighlightChoices.firstOrNull { it.first == accent }?.second ?: "Custom"
    val themes = listOf("System", "Light", "Dark")
    val theme = if (style.isLight) "Light" else "Dark"
    val systemLight = !androidx.compose.foundation.isSystemInDarkTheme()
    Column {
        SettingsCard {
            StyleRow(styleDisplayName(style)) { onEditStyle(mine?.id) }
            // Dark or light, or whatever the device is set to.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DuetIcons.Appearance, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Text("Theme", style = DuetType.RowTitle, modifier = Modifier.weight(1f))
                Row(
                    Modifier.clip(duetShape(9)).background(DuetColors.SurfaceRaised).border(1.dp, DuetColors.Line, duetShape(9)).padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    themes.forEach { t ->
                        val chosen = t == theme
                        Box(
                            Modifier.clip(duetShape(7)).background(if (chosen) DuetColors.Text.copy(alpha = if (style.isLight) 0.16f else 0.14f) else Color.Transparent)
                                .selectable(chosen, role = Role.RadioButton) {
                                    when (t) {
                                        "Light" -> settings.setLightMode(true)
                                        "Dark" -> settings.setLightMode(false)
                                        else -> settings.setLightMode(systemLight)
                                    }
                                }.padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                t, style = DuetType.RowSub.copy(fontSize = 11.sp, fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (chosen) DuetColors.Text else DuetColors.TextDim, maxLines = 1,
                            )
                        }
                    }
                }
            }
            // The colour itself sits behind one row: the swatch says which it is, the chevron opens the rest.
            Row(
                Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
                    .clickable(role = Role.Button, onClickLabel = "Highlight colour, now $named") { picking = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DuetIcons.Info, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Text("Highlight colour", style = DuetType.RowTitle, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(26.dp).clip(CircleShape).background(DuetColors.SurfaceRaised).border(1.dp, DuetColors.TextDim.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(20.dp).clip(CircleShape).background(Color(accent)).border(1.dp, DuetColors.Line, CircleShape))
                }
                Spacer(Modifier.width(8.dp))
                Icon(DuetIcons.ChevronRight, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
            }
        }
        if (picking) HighlightPicker(accent, onPick = { settings.setAccent(it); picking = false }, onDismiss = { picking = false })
    }
}

/** The eight set colours, plus any colour by its hex code. Picking one changes the highlight everywhere. */
@Composable
private fun HighlightPicker(accent: Long, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    var typing by remember { mutableStateOf(false) }
    if (typing) {
        app.duet.music.ui.library.NameDialog(
            "Highlight colour", "#" + (accent and 0xFFFFFF).toString(16).padStart(6, '0'),
            onDone = { text ->
                val hex = text.trim().removePrefix("#")
                hex.toLongOrNull(16)?.takeIf { hex.length == 6 }?.let { onPick(0xFF000000L or it) } ?: onDismiss()
            },
            onDismiss = { typing = false },
        )
        return
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DuetColors.SurfaceRaised,
        titleContentColor = DuetColors.Text,
        title = { Text("Highlight colour") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                app.duet.music.ui.theme.HighlightChoices.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (argb, name) ->
                            val selected = argb == accent
                            Box(
                                Modifier.size(DuetDimens.MinTouchTarget.dp)
                                    .selectable(selected = selected, role = Role.RadioButton, onClick = { onPick(argb) })
                                    .semantics { contentDescription = name },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(32.dp).clip(CircleShape).background(Color(argb))
                                        .border(if (selected) 2.dp else 1.dp, if (selected) DuetColors.Text else DuetColors.TextDim.copy(alpha = 0.4f), CircleShape),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { typing = true }) { Text("Custom…", color = DuetColors.Accent) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Close", color = DuetColors.TextDim) } },
    )
}

@Composable
private fun PlaybackGroup(settings: AppSettings, onOpenSound: (() -> Unit)? = null, onOpenCarMode: (() -> Unit)? = null) {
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
            if (onOpenSound != null) NavRow(title = "Sound", detail = "", icon = DuetIcons.Sound, onClick = onOpenSound)
            // Car mode is for a phone in a car; a computer has no use for it.
            if (!desktop && onOpenCarMode != null) NavRow(title = "Car mode", detail = "", icon = DuetIcons.Car, onClick = onOpenCarMode)
        }
        Section("Sleep timer")
        SettingsCard {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DuetIcons.Sleep, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (sleep == 0) "Off" else "Pauses in $sleep min", style = DuetType.RowTitle)
                    Row(
                        Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(0 to "Off", 15 to "15 min", 30 to "30 min", 60 to "1 hour").forEach { (m, label) ->
                            Chip(label, selected = sleep == m) { settings.setSleepMinutes(m) }
                        }
                    }
                }
            }
        }
        Section("Now playing")
        SettingsCard {
            FlagRow(settings, Flag.LyricsButton)
            FlagRow(settings, Flag.SourceLine)
        }
        // Phone-only: they need Android's audio, headphone and car features, so a Mac does not show them.
        if (!desktop) {
            Section("More on this phone")
            SettingsCard {
                FlagRow(settings, Flag.SkipSilence)
                FlagRow(settings, Flag.PauseOnUnplug)
                FlagRow(settings, Flag.AutoPlayRadioInCar)
            }
        }
    }
}

@Composable
private fun HomeGroup(settings: AppSettings, sources: SourceRegistry, shelves: List<app.duet.music.domain.Shelf>) {
    Column {
        val hidden by settings.hiddenSections.collectAsState()
        var showMore by remember { mutableStateOf(false) }
        var addingBox by remember { mutableStateOf<String?>(null) }
        SettingsCard {
            listOf(
                app.duet.music.settings.HomeSection.Resume to "Pick up where you left off",
                app.duet.music.settings.HomeSection.Radio to "Your playlists and radio mixes",
                app.duet.music.settings.HomeSection.JumpBackIn to "Tiles for playlists, albums and artists",
                app.duet.music.settings.HomeSection.Recent to "Your latest songs",
            ).forEach { (sec, detail) ->
                SwitchRow(sec.title, detail, on = sec.id !in hidden, icon = DuetIcons.Home) { settings.setSectionShown(sec.id, it) }
            }
        }
        Section("Home boxes")
        SettingsCard {
            NavRow(title = "Add album box", detail = "Pin an album to Home", icon = DuetIcons.Add) { addingBox = "album" }
            NavRow(title = "Add text box", detail = "Write a note on Home", icon = DuetIcons.Add) { addingBox = "text" }
        }
        addingBox?.let { kind ->
            app.duet.music.ui.library.NameDialog(
                if (kind == "album") "Add album box" else "Add text box", "",
                onDone = { value ->
                    addingBox = null
                    val text = value.trim().replace('\n', ' ')
                    if (text.isNotEmpty()) settings.addHomeBox("$kind|$text")
                },
                onDismiss = { addingBox = null },
            )
        }
        Spacer(Modifier.height(12.dp))
        SettingsCard {
            NavRow(
                title = "More sections",
                detail = if (showMore) "Tap to hide" else "Quick picks, Saved on this phone and service shelves",
                icon = DuetIcons.Home,
            ) { showMore = !showMore }
        }
        if (showMore) {
            val shelfIds = (shelves.map { "${it.sourceId}:${it.title}" } + hidden.filter { ':' in it && it.substringBefore(':').contains('.') }).distinct()
            SettingsCard {
                SwitchRow(app.duet.music.settings.HomeSection.QuickPicks.title, "", on = app.duet.music.settings.HomeSection.QuickPicks.id !in hidden, icon = DuetIcons.Home) {
                    settings.setSectionShown(app.duet.music.settings.HomeSection.QuickPicks.id, it)
                }
                SwitchRow(app.duet.music.settings.HomeSection.Saved.title, "", on = app.duet.music.settings.HomeSection.Saved.id !in hidden, icon = DuetIcons.Home) {
                    settings.setSectionShown(app.duet.music.settings.HomeSection.Saved.id, it)
                }
                shelfIds.forEach { id ->
                    val source = sources[id.substringBeforeLast(':').substringBefore(':')]
                    val title = id.substringAfter(':')
                    SwitchRow(title, source?.manifest?.name ?: "", on = id !in hidden, icon = DuetIcons.Extension) { settings.setSectionShown(id, it) }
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
private fun ProfileRow(sources: SourceRegistry, onClick: () -> Unit) {
    val connected = sources.providers.count { it.account?.signedIn?.collectAsState()?.value == true }
    SettingsCard {
        Row(
            Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
                .clickable(role = Role.Button, onClickLabel = "Accounts", onClick = onClick)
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

@Composable
private fun MenuCard(group: SettingsGroup, onOpen: (SettingsGroup) -> Unit) = MenuCard(group.title, group.icon) { onOpen(group) }

/** One menu entry: the same plain row as on the Settings pages (icon, title, chevron). */
@Composable
private fun MenuCard(title: String, icon: ImageVector, onClick: () -> Unit) = NavRow(title, "", icon = icon, onClick = onClick)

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

/** Shown on builds without release controls (anything but Duet Owner). */
@Composable
private fun ReleasesUnavailable() {
    SettingsCard {
        InfoRow("Releases", "Not available", icon = DuetIcons.Info)
        Text(
            "Release controls are only available in the Duet Owner build.",
            style = DuetType.RowSub, color = DuetColors.TextDim,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

/** Duet Owner: what testers and everyone have, and buttons to send the owner build on. */
@Composable
private fun ReleasesSection(releases: ReleaseControls) {
    LaunchedEffect(Unit) { releases.refresh() }
    val r by releases.releases.collectAsState()
    val busy by releases.busy.collectAsState()
    val message by releases.message.collectAsState()
    val owner = r?.owner
    fun shown(info: app.duet.music.update.UpdateInfo?) = info?.versionName?.takeIf { it.isNotBlank() } ?: "—"
    SettingsCard {
        InfoRow("Owner", shown(owner), icon = DuetIcons.Info)
        InfoRow("Testers", shown(r?.testers), icon = DuetIcons.Info)
        InfoRow("Everyone", shown(r?.everyone), icon = DuetIcons.Info)
        if (owner != null && owner.versionCode > 0) {
            if (owner.versionCode > (r?.testers?.versionCode ?: 0)) {
                NavRow(title = "Send ${owner.versionName} to testers", detail = if (busy) "Sending…" else "", icon = DuetIcons.Person) {
                    releases.send(ReleaseControls.Target.Testers)
                }
            }
            if (owner.versionCode > (r?.everyone?.versionCode ?: 0)) {
                var confirm by remember(owner.versionCode) { mutableStateOf(false) }
                NavRow(
                    title = if (confirm) "Tap again to release" else "Release ${owner.versionName} to everyone",
                    detail = if (busy) "Sending…" else "",
                    icon = DuetIcons.Download,
                ) { if (confirm) { releases.send(ReleaseControls.Target.Everyone); confirm = false } else confirm = true }
            }
        }
        if (message.isNotEmpty()) {
            Text(message, style = DuetType.RowSub, color = DuetColors.TextDim, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
        }
    }
}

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
    val dangerColor = if (app.duet.music.ui.theme.LocalStyle.current.isLight) Color(0xFFC62828) else Color(0xFFFF6B6B)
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

/** The style's name as Settings shows it: the stock look is "Default", others use their own name. */
@Composable
internal fun styleDisplayName(style: app.duet.music.ui.theme.DuetStyle): String =
    if (style.id == AppSettings.DEFAULT_STYLE) "Default" else style.lookName

/** "Style" row: the current style's name under the title and "Edit" on the right; opens the style editor. */
@Composable
private fun StyleRow(name: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
            .clickable(role = Role.Button, onClickLabel = "Edit style, now $name", onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(DuetIcons.Appearance, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text("Style", style = DuetType.RowTitle)
            Text(name, style = DuetType.RowSub, color = DuetColors.TextDim)
        }
        Text("Edit", style = DuetType.RowSub, color = DuetColors.TextDim)
        Icon(DuetIcons.ChevronRight, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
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
