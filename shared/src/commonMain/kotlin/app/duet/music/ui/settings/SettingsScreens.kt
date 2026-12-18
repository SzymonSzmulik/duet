package app.duet.music.ui.settings

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
                NavRow(title = p.manifest.name, detail = accountStatusOf(p), dot = DuetColors.Accent) { onOpenSource(p.manifest.id) }
            }
            HorizontalDivider(color = DuetColors.Line, modifier = Modifier.padding(vertical = 8.dp))
            NavRow(title = "Settings", detail = "", icon = DuetIcons.Settings, onClick = onOpenSettings)
        }
    }
}

/** The pages the Settings menu opens, in menu order. */
enum class SettingsGroup(val title: String, val icon: ImageVector) {
    Appearance("Appearance", DuetIcons.Appearance),
    HomePage("Home page", DuetIcons.Home),
    Playback("Playback", DuetIcons.Play),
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
                    DuetType.titled("Settings"), style = DuetType.ScreenTitle.copy(fontSize = 24.sp),
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp),
                )
                ProfileRow(sources) { onOpenGroup(SettingsGroup.Services) }
                Heading("Accounts")
                val connected = sources.providers.filter { it.account?.signedIn?.collectAsState()?.value == true }
                SettingsCard {
                    sources.providers.forEach { p -> ServiceRow(p) { onOpenSource(p.manifest.id) } }
                    if (connected.isNotEmpty()) {
                        var confirm by remember { mutableStateOf(false) }
                        NavRow(title = "Sign out of all accounts", detail = "Signs out of " + connected.joinToString(", ") { it.manifest.name }, icon = DuetIcons.Clear) { confirm = true }
                        if (confirm) app.duet.music.ui.components.ConfirmDialog(
                            "Sign out of all accounts?",
                            "Duet will sign out of " + connected.joinToString(", ") { it.manifest.name } + ". Your downloads and playlists stay on this device.",
                            "Sign out",
                            onConfirm = { connected.forEach { it.account?.signOut() }; confirm = false },
                            onDismiss = { confirm = false },
                        )
                    }
                }
                Heading("Appearance")
                AppearanceGroup(settings, onEditStyle, shop, onOpenShop)
                Heading("Home page")
                HomeGroup(settings, sources, shelves)
                Heading("Playback")
                PlaybackGroup(settings, onOpenSound = onOpenSound, onOpenCarMode = onOpenCarMode)
                if (downloads != null || cache != null) StorageGroup(settings, downloads, cache)
                Heading("Playlists")
                PlaylistsGroup(onMovePlaylists)
                if (releases != null) {
                    Heading("Owner")
                    ReleasesSection(releases)
                }
                Heading("About")
                AboutGroup(appVersion, updates, onShowTutorial, onOpenErrorCodes)
            }
        }
        return
    }
    PageScaffold(group.title, onBack) {
        when (group) {
            SettingsGroup.Appearance -> AppearanceGroup(settings, onEditStyle, shop, onOpenShop)
            SettingsGroup.HomePage -> HomeGroup(settings, sources, shelves)
            SettingsGroup.Playback -> PlaybackGroup(settings)
            SettingsGroup.Services -> Column {
                // One action for every account at once, behind a question, because it cannot be undone in a tap.
                val connected = sources.providers.filter { it.account?.signedIn?.collectAsState()?.value == true }
                SettingsCard {
                    sources.providers.forEach { p ->
                        ServiceRow(p) { onOpenSource(p.manifest.id) }
                    }
                    if (connected.isNotEmpty()) {
                        var confirm by remember { mutableStateOf(false) }
                        NavRow(title = "Sign out of all accounts", detail = "Signs out of " + connected.joinToString(", ") { it.manifest.name }, icon = DuetIcons.Clear) { confirm = true }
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
            SettingsGroup.Releases -> if (releases != null) ReleasesSection(releases)
            SettingsGroup.About -> AboutGroup(appVersion, updates, onShowTutorial, onOpenErrorCodes)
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
private fun AppearanceGroup(settings: AppSettings, onEditStyle: (String?) -> Unit, shop: app.duet.music.shop.ThemeShop?, onOpenShop: () -> Unit) {
    val accent by settings.accent.collectAsState()
    val custom by settings.customLooks.collectAsState()
    val style = app.duet.music.ui.theme.LocalStyle.current
    // The whole look; picking one also takes its own highlight colour.
    val mine = custom.firstOrNull { it.id == style.id }
    var sharing by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val named = app.duet.music.ui.theme.HighlightChoices.firstOrNull { it.first == accent }?.second ?: "Custom"
    val themes = listOf("System", "Light", "Dark")
    val theme = if (style.isLight) "Light" else "Dark"
    val systemLight = !androidx.compose.foundation.isSystemInDarkTheme()
    Column {
        if (renaming && mine != null) app.duet.music.ui.library.NameDialog(
            "Rename style", mine.name,
            onDone = { text -> settings.saveCustomLook(mine.copy(name = app.duet.music.settings.CustomLook.cleanName(text))); renaming = false },
            onDismiss = { renaming = false },
        )
        if (sharing && shop != null && mine != null) ShareStyleDialog(shop, mine, onDismiss = { sharing = false })
        SettingsCard {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DuetIcons.Appearance, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Text("Style", style = DuetType.RowTitle)
            }
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (app.duet.music.ui.theme.DuetStyles + custom.map { app.duet.music.ui.theme.styleOf(it) }).forEach { st ->
                    val chosen = st.id == style.id
                    // The chosen style says Dark or Light; holding it switches.
                    app.duet.music.ui.components.Chip(
                        if (chosen) st.lookName + if (style.isLight) " · Light" else " · Dark" else st.lookName, chosen,
                        onLongClickLabel = if (style.isLight) "Switch to dark" else "Switch to light",
                        onLongClick = { if (!chosen) settings.chooseStyle(st.id, st.accent); settings.setLightMode(!style.isLight) },
                    ) { settings.chooseStyle(st.id, st.accent) }
                }
            }
            // Under the list: switch dark/light, make a new style, and change, rename or remove your own.
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Hold a style to switch between dark and light.", style = DuetType.RowSub, color = DuetColors.TextDim,
                    modifier = Modifier.weight(1f).padding(start = 6.dp))
                androidx.compose.material3.TextButton(onClick = { onEditStyle(null) }) {
                    Icon(DuetIcons.Add, contentDescription = null, tint = DuetColors.Text, modifier = Modifier.size(20.dp))
                    Text(" Add", color = DuetColors.Text)
                }
            }
            if (mine != null) Row(
                Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (shop != null) androidx.compose.material3.TextButton(onClick = { sharing = true }) { Text("Share", color = DuetColors.Text) }
                androidx.compose.material3.TextButton(onClick = { onEditStyle(mine.id) }) { Text("Edit", color = DuetColors.Text) }
                androidx.compose.material3.TextButton(onClick = { renaming = true }) { Text("Rename", color = DuetColors.Text) }
                androidx.compose.material3.TextButton(onClick = { settings.deleteCustomLook(mine.id) }) { Text("Delete", color = DuetColors.TextDim) }
            }
            if (shop != null) {
                val note by shop.message.collectAsState()
                note?.let { Text(it, style = DuetType.RowSub, color = DuetColors.Accent, modifier = Modifier.padding(horizontal = 14.dp)) }
                NavRow(title = "Shared styles", detail = "Try styles other people made", icon = DuetIcons.Library, onClick = onOpenShop)
            }
            // Dark or light, or whatever the device is set to.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(DuetIcons.Appearance, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(14.dp))
                Text("Theme", style = DuetType.RowTitle, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    themes.forEach { t ->
                        app.duet.music.ui.components.Chip(t, selected = t == theme) {
                            when (t) {
                                "Light" -> settings.setLightMode(true)
                                "Dark" -> settings.setLightMode(false)
                                else -> settings.setLightMode(systemLight)
                            }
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
                Column(Modifier.weight(1f)) {
                    Text("Highlight colour", style = DuetType.RowTitle)
                    Text(named + " · colours tabs, chosen words, the seek bar and the play button", style = DuetType.RowSub, color = DuetColors.TextDim)
                }
                Box(Modifier.size(24.dp).clip(CircleShape).background(Color(accent)).border(1.dp, DuetColors.Line, CircleShape))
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
                                        .then(if (selected) Modifier.border(2.dp, DuetColors.Text, CircleShape) else Modifier),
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
    val token by settings.listenBrainzToken.collectAsState()
    var editingToken by remember { mutableStateOf(false) }
    val sleep by settings.sleepMinutes.collectAsState()
    val desktop = app.duet.music.ui.desktop.LocalDesktop.current
    Column {
        SettingsCard {
            FlagRow(settings, Flag.DataSaver)
            // Where data saver applies can be set before it is turned on, so the choice is ready when it is.
            ChoiceRow(settings, app.duet.music.settings.Choice.DataSaverWhere, icon = DuetIcons.Stats)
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
                "Crossfade", "One song fades into the next", crossfade, 0..12,
                text = if (crossfade == 0) "Off" else "$crossfade s", icon = DuetIcons.Queue,
            ) { settings.setCrossfadeSeconds(it) }
            FlagRow(settings, Flag.Gapless)
            FlagRow(settings, Flag.NormalizeVolume)
            FlagRow(settings, Flag.AutoplayWhenQueueEnds)
            FlagRow(settings, Flag.AllowExplicit)
            FlagRow(settings, Flag.AutoDownloadAppLikes)
            if (!desktop) {
                val stopIcon = flagIcon(Flag.StopWhenSwiped)
                SwitchRow(Flag.StopWhenSwiped.title, Flag.StopWhenSwiped.detail, on = stopOnSwipe, icon = stopIcon) {
                    settings.setFlag(Flag.StopWhenSwiped, it)
                    // Android still reads the old inverse flag until its service moves over.
                    settings.setFlag(Flag.KeepPlayingInBackground, !it)
                }
            }
            // Scrobbling: ListenBrainz takes the user's own token, so Duet needs no app key.
            NavRow(
                title = "ListenBrainz",
                detail = if (token.isBlank()) "Off. Add your token from listenbrainz.org/settings to keep a record of what you play" else "On: songs you play are sent to ListenBrainz",
                icon = DuetIcons.History,
            ) { editingToken = true }
            if (onOpenSound != null) NavRow(title = "Sound", detail = "", icon = DuetIcons.Sound, onClick = onOpenSound)
            // Car mode is for a phone in a car; a computer has no use for it.
            if (!desktop && onOpenCarMode != null) NavRow(title = "Car mode", detail = "", icon = DuetIcons.Car, onClick = onOpenCarMode)
        }
        if (editingToken) app.duet.music.ui.library.NameDialog("ListenBrainz token", token,
            onDone = { settings.setListenBrainzToken(it); editingToken = false }, onDismiss = { editingToken = false })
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
        SettingsCard {
            app.duet.music.settings.HomeSection.entries.forEach { sec ->
                SwitchRow(sec.title, "", on = sec.id !in hidden, icon = DuetIcons.Home) { settings.setSectionShown(sec.id, it) }
            }
        }
        // Every shelf the services offer (e.g. Spotify's "Recommended radios", "Made for you"), plus any
        // turned off earlier that isn't offered right now.
        val shelfIds = (shelves.map { "${it.sourceId}:${it.title}" } + hidden.filter { ':' in it && it.substringBefore(':').contains('.') }).distinct()
        if (shelfIds.isNotEmpty()) {
            Section("From your services")
            SettingsCard {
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
private fun AboutGroup(appVersion: String, updates: AppUpdates?, onShowTutorial: () -> Unit, onOpenErrorCodes: () -> Unit) {
    var showNotices by remember { mutableStateOf(false) }
    Column {
        SettingsCard {
            InfoRow("Version", appVersion, icon = DuetIcons.Info)
            NavRow(title = "Show the tutorial", detail = "Replay the interactive walkthrough", icon = DuetIcons.Info, onClick = onShowTutorial)
            NavRow(title = "Error codes", detail = "What each pop-out error code means", icon = DuetIcons.Info, onClick = onOpenErrorCodes)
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
        }
    }
}

/** One service's account row: its own badge, its name, and where its account stands. */
@Composable
private fun ServiceRow(p: SourceProvider, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
            .clickable(role = Role.Button, onClickLabel = p.manifest.name, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        app.duet.music.ui.components.ServiceMark(p.manifest.id)
        Column(Modifier.weight(1f)) {
            Text(p.manifest.name, style = DuetType.RowTitle)
            Text(accountStatusOf(p), style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1)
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
                Icon(DuetIcons.Person, null, tint = DuetColors.OnAccent, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Your accounts", style = DuetType.RowTitle)
                Text(
                    if (connected == 1) "1 service connected" else "$connected services connected",
                    style = DuetType.RowSub, color = DuetColors.TextDim, maxLines = 1,
                )
            }
            Icon(DuetIcons.ChevronRight, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
        }
    }
}

/** A group of rows on a 19 dp rounded surface card with a subtle border. */
@Composable
private fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(19.dp)
    Column(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(shape)
            .background(DuetColors.Surface)
            .border(1.dp, DuetColors.Line.copy(alpha = 0.55f), shape),
        content = content,
    )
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
    PageScaffold(provider.manifest.name, onBack) {
        Section("Account")
        InfoRow("Status", accountStatusOf(provider))
        provider.account?.let { account ->
            val signedIn by account.signedIn.collectAsState()
            // The action names the service, so it is never a guess which account is about to go.
            NavRow(
                title = (if (signedIn) "Sign out of " else "Sign in to ") + provider.manifest.name,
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
            caps.joinToString(", ").ifEmpty { "Sign-in only for now. Search and playback are coming." },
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
private fun FlagRow(settings: AppSettings, flag: Flag) {
    val on by settings.flag(flag).collectAsState()
    SwitchRow(flag.title, flag.detail, on, icon = flagIcon(flag)) { settings.setFlag(flag, it) }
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

/** A setting measured in steps: the number in words on the right, a slider underneath. */
@Composable
private fun SliderRow(title: String, detail: String, value: Int, range: IntRange, text: String, icon: ImageVector? = null, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            if (icon != null) Icon(icon, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = DuetType.RowTitle)
                if (detail.isNotEmpty()) Text(detail, style = DuetType.RowSub, color = DuetColors.TextDim)
            }
            Text(text, style = DuetType.RowSub, color = DuetColors.Accent, maxLines = 1)
        }
        androidx.compose.material3.Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
            colors = androidx.compose.material3.SliderDefaults.colors(
                thumbColor = DuetColors.Accent, activeTrackColor = DuetColors.Accent, inactiveTrackColor = DuetColors.Line,
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "$title, $text" },
        )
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
private fun NavRow(title: String, detail: String, dot: Color? = null, icon: ImageVector? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = DuetDimens.MinTouchTarget.dp)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when {
            dot != null -> Box(Modifier.size(10.dp).background(dot, duetShape(2)))
            icon != null -> Icon(icon, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = DuetType.RowTitle)
            if (detail.isNotEmpty()) Text(detail, style = DuetType.RowSub, color = DuetColors.TextDim)
        }
        Icon(DuetIcons.ChevronRight, null, tint = DuetColors.TextDim, modifier = Modifier.size(20.dp))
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
