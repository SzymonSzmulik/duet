package app.duet.music.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import app.duet.music.DuetGraph
import app.duet.music.FakeCache
import app.duet.music.FakeDownloads
import app.duet.music.FakePlayer
import app.duet.music.FakeSource
import app.duet.music.extension.SourceRegistry
import app.duet.music.settings.AppSettings
import app.duet.music.sources.radio.RadioProvider
import app.duet.music.track
import app.duet.music.ui.components.Tab
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Renders screens at the design artboard size (390x844 dp, density 2) to
 * shared/build/screenshots/ so they can be compared with design/screens without a phone.
 * Uses fake sources: no network.
 */
class ScreenshotTest {
    private val out = File("build/screenshots").apply { mkdirs() }

    private fun render(name: String, width: Int = 780, height: Int = 1688, content: @Composable () -> Unit) {
        val scene = ImageComposeScene(width = width, height = height, density = Density(2f), content = content)
        try {
            // Let fonts and first-frame effects settle.
            repeat(5) { scene.render(it * 100_000_000L) }
            val png = scene.render(600_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
            File(out, "$name.png").writeBytes(png)
        } finally {
            scene.close()
        }
        assertTrue(File(out, "$name.png").length() > 0)
    }

    private val ytId = "app.duet.source.ytmusic"
    private val spId = "app.duet.source.spotify"
    // Two services, so the All / YT Music / Spotify filter and the split source dots all show up in a shot.
    // Same artists, albums and playlists as the HTML mockup fixtures; durations 2:39 to 4:02.
    private val yt = FakeSource(
        ytId, shortName = "YT Music", color = 0xFFFF2D3F, signedInAccount = true, accountName = "Szymon Szmulik",
        results = listOf(
            track(ytId, "1", "Teeth", "Marlowe Finch", album = "Hollow Teeth", durationMs = 222_000),
            track(ytId, "2", "teeth · slowed", "Marlowe Finch", album = "Hollow Teeth", durationMs = 202_000),
            track(ytId, "3", "Paper Lanterns", "Koi & Co.", album = "Night Market", durationMs = 178_000),
            track(ytId, "4", "Warm & Slow", "Koi & Co.", album = "Night Market", durationMs = 197_000),
        ),
        // Only in similar(): gives Home mixes 7 songs and playlist recommendations extra tracks.
        similarOnly = listOf(
            track(ytId, "5", "Night Bus", "Night Signal", album = "Low Light", durationMs = 185_000),
            track(ytId, "6", "Harbour Lights", "Marlowe Finch", album = "Hollow Teeth", durationMs = 203_000),
        ),
        libraryItems = listOf(
            app.duet.music.domain.Collection(ytId, "artist-1", app.duet.music.domain.SearchKind.Artists, "Marlowe Finch", "Artist"),
            app.duet.music.domain.Collection(ytId, "artist-2", app.duet.music.domain.SearchKind.Artists, "Koi & Co.", "Artist"),
            app.duet.music.domain.Collection(ytId, "album-1", app.duet.music.domain.SearchKind.Albums, "Night Market", "Koi & Co."),
            app.duet.music.domain.Collection(ytId, "album-2", app.duet.music.domain.SearchKind.Albums, "Hollow Teeth", "Marlowe Finch"),
            app.duet.music.domain.Collection(ytId, "playlist-1", app.duet.music.domain.SearchKind.Playlists, "Discovered Weekly", "30 songs"),
            app.duet.music.domain.Collection(ytId, "playlist-2", app.duet.music.domain.SearchKind.Playlists, "Warm & Slow", "12 songs"),
            app.duet.music.domain.Collection(ytId, "playlist-3", app.duet.music.domain.SearchKind.Playlists, "Focus Flow", "24 songs"),
        ),
        collectionTracks = mapOf(
            "$ytId:album-1" to listOf(
                track(ytId, "nm-1", "Paper Lanterns", "Koi & Co.", album = "Night Market", durationMs = 178_000),
                track(ytId, "nm-2", "Warm & Slow", "Koi & Co.", album = "Night Market", durationMs = 197_000),
                track(ytId, "nm-3", "Night Market", "Koi & Co.", album = "Night Market", durationMs = 181_000),
                track(ytId, "nm-4", "Paper Moon", "Koi & Co.", album = "Night Market", durationMs = 190_000),
                track(ytId, "nm-5", "Low Tide", "Koi & Co.", album = "Night Market", durationMs = 204_000),
                track(ytId, "nm-6", "Red Lantern", "Koi & Co.", album = "Night Market", durationMs = 166_000),
                track(ytId, "nm-7", "Closing Time", "Koi & Co.", album = "Night Market", durationMs = 211_000),
            ),
        ),
    )
    private val sp = FakeSource(
        spId, shortName = "Spotify", color = 0xFF1ED760, signedInAccount = true, accountName = "Szymon Szmulik",
        results = listOf(
            track(spId, "1", "Solstice", "Night Signal", album = "Low Light", durationMs = 208_000),
            track(spId, "2", "Late Night Drive", "Night Signal", album = "Low Light", durationMs = 231_000),
            track(spId, "3", "Discovered Weekly", "Hale Verdant", durationMs = 192_000),
        ),
        // Recommended songs on a playlist ending in a Spotify track.
        similarOnly = listOf(
            track(spId, "4", "Streetlights", "Night Signal", album = "Low Light", durationMs = 201_000),
            track(spId, "5", "Quiet Hours", "Hale Verdant", durationMs = 171_000),
            track(spId, "6", "After Hours", "Koi & Co.", album = "Night Market", durationMs = 224_000),
        ),
        libraryItems = listOf(
            app.duet.music.domain.Collection(spId, "artist-3", app.duet.music.domain.SearchKind.Artists, "Night Signal", "Artist"),
            app.duet.music.domain.Collection(spId, "album-3", app.duet.music.domain.SearchKind.Albums, "Low Light", "Night Signal"),
            app.duet.music.domain.Collection(spId, "playlist-4", app.duet.music.domain.SearchKind.Playlists, "Late Night Drive", "48 songs"),
            app.duet.music.domain.Collection(spId, "playlist-5", app.duet.music.domain.SearchKind.Playlists, "Focus Flow", "24 songs"),
        ),
    )

    @Test
    fun screens() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        try {
            val store = MapSettings()
            val downloads = FakeDownloads()
            val cache = FakeCache()
            // Local answers for radio, lyrics and shared styles, so screenshots show content instead of loading.
            val countries = """[{"iso_3166_1":"PL","name":"Poland","stationcount":420},{"iso_3166_1":"US","name":"United States","stationcount":900}]"""
            val stations = """[
                {"stationuuid":"r1","name":"Radio Nowy Świat","url_resolved":"https://example.test/1","hls":0,"codec":"MP3","country":"Poland","tags":"news,talk","bitrate":128},
                {"stationuuid":"r2","name":"Chillhop Radio","url_resolved":"https://example.test/2","hls":0,"codec":"MP3","country":"Poland","tags":"chillout,hiphop","bitrate":128},
                {"stationuuid":"r3","name":"Classic FM","url_resolved":"https://example.test/3","hls":0,"codec":"AAC","country":"United Kingdom","tags":"classical","bitrate":256},
                {"stationuuid":"r4","name":"Jazz24","url_resolved":"https://example.test/4","hls":0,"codec":"MP3","country":"United States","tags":"jazz","bitrate":128}
            ]"""
            val lyrics = """{"trackName":"Teeth","artistName":"Marlowe Finch","duration":222,"syncedLyrics":"[00:00.00] Teeth\n[00:12.00] Slow bloom in the hollow\n[00:24.00] Copper rain on the window\n[00:38.00] Midnight static in my head\n[00:52.00] Paper lanterns in the road\n[01:06.00] Every streetlight knows your name\n[01:20.00] Hollow teeth and golden hour\n[01:34.00] We were young enough to stay"}"""
            val themes = """{"ok":true,"themes":[
                {"id":"t1","name":"Midnight Paper","author":"sam","code":"paper|4283215696|Seek=Dots","likes":18,"description":"Flat dark paper with dots","tags":["dark","minimal"]},
                {"id":"t2","name":"Warm Mono","author":"alex","code":"mono|4292352237|","likes":9,"description":"Black and white, tight corners","tags":["minimal","clean"]},
                {"id":"t3","name":"Soft Studio","author":"kim","code":"studio|4288736639|","likes":4,"description":"Glow and Instrument Sans","tags":["dark","bold"]}
            ]}"""
            val ownerFeed = """{"versionCode":46,"versionName":"0.25.2","apkUrl":"https://example.test/owner.apk","testerApkUrl":"https://example.test/tester.apk","releaseApkUrl":"https://example.test/release.apk","controlUrl":"https://script.test/exec"}"""
            val testerFeed = """{"versionCode":46,"versionName":"0.25.2","apkUrl":"https://example.test/tester.apk"}"""
            val releaseFeed = """{"versionCode":45,"versionName":"0.25.1","apkUrl":"https://example.test/release.apk"}"""
            val http = HttpClient(MockEngine { req ->
                val host = req.url.host
                val path = req.url.encodedPath
                respond(when {
                    host.endsWith("radio-browser.info") -> if (path.contains("countries")) countries else stations
                    host == "lrclib.net" -> lyrics
                    host == "script.google.com" -> themes
                    host == "owner.release.test" -> ownerFeed
                    host == "testers.release.test" -> testerFeed
                    host == "everyone.release.test" -> releaseFeed
                    else -> """{"ok":true}"""
                })
            })
            val releases = app.duet.music.update.ReleaseControls(
                http, scope,
                ownerFeed = "https://owner.release.test/feed.json",
                testerFeed = "https://testers.release.test/feed.json",
                releaseFeed = "https://everyone.release.test/feed.json",
                key = "",
            )
            val graph = DuetGraph(SourceRegistry(listOf(yt, sp, RadioProvider(http))), listOf(FakePlayer(initialPositionMs = 68_000, durationMs = 222_000)), scope, AppSettings(store), "0.25.2",
                http = http, downloads = downloads, cache = cache,
                releases = releases,
                likes = app.duet.music.library.LikedSongs(store),
                history = app.duet.music.player.PlayHistory(store),
                playlists = app.duet.music.library.Playlists(store),
                favouriteStations = app.duet.music.sources.radio.FavouriteStations(store),
                searchHistory = app.duet.music.search.SearchHistory(store))
            graph.settings.finishTutorial()
            Tab.entries.forEach { tab -> render("tab-${tab.name.lowercase()}") { App(graph, intro = false, initialTab = tab) } }
            render("settings") { App(graph, intro = false, initialPages = listOf(Page.Settings)) }
            render("source-ytmusic") { App(graph, intro = false, initialPages = listOf(Page.Settings, Page.Source(ytId))) }

            graph.search.onQueryChange("teeth")
            graph.search.submit()
            graph.player.playAll(kotlinx.coroutines.runBlocking { yt.search("") }, 0)
            render("search-results-playing") { App(graph, intro = false, initialTab = Tab.Search) }
            render("now-playing") { App(graph, intro = false, initialPages = listOf(Page.NowPlaying)) }

            graph.settings.setAccent(AppSettings.ACCENTS[1])
            render("now-playing-violet") { App(graph, intro = false, initialPages = listOf(Page.NowPlaying)) }

            // Every style, Home and Now Playing.
            app.duet.music.ui.theme.DuetStyles.forEach { st ->
                graph.settings.chooseStyle(st.id, st.accent)
                render("style-${st.id}-home") { App(graph, intro = false, initialTab = Tab.Home) }
                render("style-${st.id}-player") { App(graph, intro = false, initialPages = listOf(Page.NowPlaying)) }
            }
            graph.settings.setLightMode(true)
            graph.settings.chooseStyle("nothing", app.duet.music.ui.theme.styleById("nothing").accent)
            render("style-nothing-light-home") { App(graph, intro = false, initialTab = Tab.Home) }
            graph.settings.setLightMode(false)
            // A highlight colour of your own reaches the glow, tabs and play button.
            graph.settings.setAccent(0xFF38BDF8)
            render("style-nothing-blue-home") { App(graph, intro = false, initialTab = Tab.Home) }
            render("style-nothing-blue-player") { App(graph, intro = false, initialPages = listOf(Page.NowPlaying)) }
            render("appearance") { App(graph, intro = false, initialPages = listOf(Page.Settings, Page.SettingsGroup(app.duet.music.ui.settings.SettingsGroup.Appearance))) }
            // Every screen in the real app with the default Paper style (phone).
            graph.settings.chooseStyle("paper", app.duet.music.ui.theme.styleById("paper").accent)
            graph.settings.setLightMode(false)
            // Songs from both services in one list, so rows, covers and the split source dot all show.
            val songs = kotlinx.coroutines.runBlocking { yt.search("") + sp.search("") }
            graph.player.playAll(songs, 0)
            // 128 liked songs in total, so the Liked Songs shortcut reads "Playlist · 128 songs".
            val likedArtists = listOf(
                "Marlowe Finch" to "Hollow Teeth", "Koi & Co." to "Night Market",
                "Night Signal" to "Low Light", "Hale Verdant" to null,
            )
            (1..(128 - songs.size)).forEach { i ->
                val (artist, album) = likedArtists[(i - 1) % likedArtists.size]
                val title = listOf("Slow Bloom", "Copper Rain", "Midnight Static", "Golden Hour")[(i - 1) % 4]
                graph.likes.addDuet(
                    track(
                        if (i % 2 == 0) spId else ytId, "liked-$i", "$title ${(i - 1) / 4 + 1}", artist,
                        album = album, durationMs = 159_000L + (i * 7_000L) % 84_000L, explicit = i % 9 == 0,
                    ),
                )
            }
            songs.forEach { graph.likes.addDuet(it); graph.history.add(it) }
            val spSeven = songs.filter { it.sourceId == spId } + listOf(
                track(spId, "pl-sp-1", "Midnight Rain", "Night Signal", album = "Low Light", durationMs = 188_000, explicit = true),
                track(spId, "pl-sp-2", "Paper Streets", "Hale Verdant", durationMs = 171_000),
                track(spId, "pl-sp-3", "Neon Signs", "Night Signal", album = "Low Light", durationMs = 199_000),
                track(spId, "pl-sp-4", "Golden Hour", "Hale Verdant", durationMs = 205_000),
            )
            val ytSeven = songs.filter { it.sourceId == ytId } + listOf(
                track(ytId, "pl-yt-1", "Night Market", "Koi & Co.", album = "Night Market", durationMs = 181_000),
                track(ytId, "pl-yt-2", "Slow Tide", "Marlowe Finch", album = "Hollow Teeth", durationMs = 194_000),
                track(ytId, "pl-yt-3", "Streetlights", "Night Signal", album = "Low Light", durationMs = 201_000),
            )
            val pl = graph.playlists.create("Late Night Drive").also { graph.playlists.addAll(it.id, spSeven) }
            graph.playlists.create("Warm & Slow").also { graph.playlists.addAll(it.id, ytSeven) }
            graph.playlists.create("Focus Flow").also { graph.playlists.addAll(it.id, spSeven.take(3) + ytSeven.take(4)) }
            downloads.saved.value = spSeven.take(2)
            cache.cachedKeys.value = songs.take(3).map { it.key }.toSet()
            val coll = app.duet.music.domain.Collection(ytId, "album-1", app.duet.music.domain.SearchKind.Albums, "Night Market", "Koi & Co.", null)
            render("paper-home") { App(graph, intro = false, initialTab = Tab.Home) }
            render("paper-search") { App(graph, intro = false, initialTab = Tab.Search) }
            render("paper-library") { App(graph, intro = false, initialTab = Tab.Library) }
            render("paper-radio") { App(graph, intro = false, initialTab = Tab.Radio) }
            render("paper-player") { App(graph, intro = false, initialPages = listOf(Page.NowPlaying)) }
            render("paper-lyrics") { App(graph, intro = false, initialPages = listOf(Page.Lyrics)) }
            render("paper-playlist") { App(graph, intro = false, initialPages = listOf(Page.PlaylistPage(pl.id))) }
            render("paper-liked") { App(graph, intro = false, initialPages = listOf(Page.Liked)) }
            render("paper-history") { App(graph, intro = false, initialPages = listOf(Page.History)) }
            render("paper-stats") { App(graph, intro = false, initialPages = listOf(Page.Stats)) }
            render("paper-downloads") { App(graph, intro = false, initialPages = listOf(Page.LocalPage(false))) }
            render("paper-cache") { App(graph, intro = false, initialPages = listOf(Page.LocalPage(true))) }
            render("paper-collection") { App(graph, intro = false, initialPages = listOf(Page.CollectionPage(coll))) }
            render("paper-car") { App(graph, intro = false, initialPages = listOf(Page.Car)) }
            render("paper-sound") { App(graph, intro = false, initialPages = listOf(Page.Sound)) }
            render("paper-settings") { App(graph, intro = false, initialPages = listOf(Page.Settings)) }
            app.duet.music.ui.settings.SettingsGroup.entries.forEach { g ->
                render("paper-settings-${g.name.lowercase()}") { App(graph, intro = false, initialPages = listOf(Page.Settings, Page.SettingsGroup(g))) }
            }
            render("paper-source") { App(graph, intro = false, initialPages = listOf(Page.Settings, Page.Source(ytId))) }
            render("paper-error-codes") { App(graph, intro = false, initialPages = listOf(Page.ErrorCodes)) }
            render("paper-error-alert") {
                app.duet.music.ui.theme.DuetTheme {
                    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(app.duet.music.ui.theme.DuetColors.Ground)) {
                        app.duet.music.ui.components.ErrorAlertHost(
                            listOf(app.duet.music.ui.components.ErrorAlert(1, app.duet.music.ui.components.ErrorCodes.player("The song's server said 403"), "Retry") {}),
                            onDismiss = {}, modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }
            }
            render("paper-style-editor") { App(graph, intro = false, initialPages = listOf(Page.StyleEditor(null))) }
            render("paper-theme-shop") { App(graph, intro = false, initialPages = listOf(Page.ThemeShop)) }
            render("paper-loading") { app.duet.music.ui.theme.DuetTheme { app.duet.music.ui.components.LoadingScreen() } }
            render("paper-like-sheet") {
                app.duet.music.ui.theme.DuetTheme { app.duet.music.ui.components.LikeSheet(songs.first(), "YouTube Music", true, {}, {}) }
            }
            graph.settings.setLightMode(true)
            render("paper-light-home") { App(graph, intro = false, initialTab = Tab.Home) }
            render("paper-light-settings") { App(graph, intro = false, initialPages = listOf(Page.Settings)) }
            graph.settings.setLightMode(false)
            // New users see the interactive tutorial; a bumped version shows it once more.
            graph.settings.replayTutorial()
            render("paper-tutorial") { App(graph, intro = false, initialPages = emptyList()) }
            render("paper-tutorial-playlist") { App(graph, intro = false, initialTutorialStep = 3) }
            render("paper-tutorial-like") { App(graph, intro = false, initialTutorialStep = 5) }
            render("paper-tutorial-style") { App(graph, intro = false, initialTutorialStep = 8) }
            graph.settings.finishTutorial()

            // The desktop layout: sidebar and player bar around the same screens, in a 1180x760 window.
            graph.settings.chooseStyle("paper", app.duet.music.ui.theme.styleById("paper").accent)
            graph.settings.setLightMode(false)
            render("desktop-home", width = 2360, height = 1520) { App(graph, intro = false, initialTab = Tab.Home, desktop = true) }
            render("desktop-style-editor", width = 2360, height = 1520) { App(graph, intro = false, initialPages = listOf(Page.StyleEditor(null)), desktop = true) }
            render("desktop-search", width = 2360, height = 1520) { App(graph, intro = false, initialTab = Tab.Search, desktop = true) }
            render("desktop-library", width = 2360, height = 1520) { App(graph, intro = false, initialTab = Tab.Library, desktop = true) }
            render("desktop-radio", width = 2360, height = 1520) { App(graph, intro = false, initialTab = Tab.Radio, desktop = true) }
            render("desktop-settings", width = 2360, height = 1520) { App(graph, intro = false, initialPages = listOf(Page.Settings), desktop = true) }
            render("desktop-player", width = 2360, height = 1520) { App(graph, intro = false, initialTab = Tab.Home, initialPages = listOf(Page.NowPlaying), desktop = true) }
            render("paper-desktop-home") { App(graph, intro = false, initialTab = Tab.Home, desktop = true) }
            render("paper-desktop-search") { App(graph, intro = false, initialTab = Tab.Search, desktop = true) }
            render("paper-desktop-library") { App(graph, intro = false, initialTab = Tab.Library, desktop = true) }
            render("paper-desktop-radio") { App(graph, intro = false, initialTab = Tab.Radio, desktop = true) }
            render("paper-desktop-player") { App(graph, intro = false, initialPages = listOf(Page.NowPlaying), desktop = true) }
            render("paper-desktop-playlist") { App(graph, intro = false, initialPages = listOf(Page.PlaylistPage(pl.id)), desktop = true) }
            render("paper-desktop-settings") { App(graph, intro = false, initialPages = listOf(Page.Settings), desktop = true) }
            render("paper-desktop-appearance") { App(graph, intro = false, initialPages = listOf(Page.Settings, Page.SettingsGroup(app.duet.music.ui.settings.SettingsGroup.Appearance)), desktop = true) }
            render("paper-desktop-style-editor") { App(graph, intro = false, initialPages = listOf(Page.StyleEditor(null)), desktop = true) }
            // An ultrawide monitor (3440x1440 points).
            render("desktop-player-ultrawide", width = 3440, height = 1440) { App(graph, intro = false, initialTab = Tab.Home, initialPages = listOf(Page.NowPlaying), desktop = true) }
            render("desktop-home-ultrawide", width = 3440, height = 1440) { App(graph, intro = false, initialTab = Tab.Home, desktop = true) }
            render("style-editor") { App(graph, intro = false, initialPages = listOf(Page.StyleEditor(null))) }
            // Templates and a shared style's page (fake list, no network).
            listOf("shelf", "night", "mono", "glass").forEach { id ->
                graph.settings.chooseStyle(id, app.duet.music.ui.theme.styleById(id).accent)
                render("template-$id-home") { App(graph, intro = false, initialTab = Tab.Home) }
            }
        } finally {
            scope.cancel()
        }
    }
}
