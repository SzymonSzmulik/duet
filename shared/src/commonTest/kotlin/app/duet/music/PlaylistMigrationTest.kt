package app.duet.music

import app.duet.music.extension.SourceRegistry
import app.duet.music.library.PlaylistMigrator
import app.duet.music.library.Playlists
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlaylistMigrationTest {
    private val spId = "app.duet.source.spotify"
    private val ytId = "app.duet.source.ytmusic"

    @Test
    fun matchesSongsOnTargetAndReportsSkipped() = runTest {
        val sp = FakeSource(spId, shortName = "Spotify", results = listOf(
            track(spId, "s1", "Teeth", "Marlowe Finch", durationMs = 222_000),
            track(spId, "s2", "Solstice", "Night Signal", durationMs = 208_000),
        ))
        val yt = FakeSource(ytId, shortName = "YT Music")
        val playlists = Playlists(MapSettings())
        val migrator = PlaylistMigrator(SourceRegistry(listOf(sp, yt)), playlists)
        val source = listOf(
            track(ytId, "y1", "Teeth", "Marlowe Finch", durationMs = 221_000),
            track(ytId, "y2", "Lost Song", "Nobody", durationMs = 100_000),
        )
        val result = migrator.migrate("Drive", source, spId)
        assertEquals(1, result.matched)
        assertEquals(1, result.skipped)
        assertEquals("Drive (Spotify)", result.playlistName)
        val made = playlists.list.value.single()
        assertEquals(listOf("s1"), made.tracks.map { it.id })
    }

    @Test
    fun noMatchesCreatesNoPlaylist() = runTest {
        val sp = FakeSource(spId, shortName = "Spotify", results = emptyList())
        val yt = FakeSource(ytId, shortName = "YT Music")
        val playlists = Playlists(MapSettings())
        val result = PlaylistMigrator(SourceRegistry(listOf(sp, yt)), playlists)
            .migrate("Drive", listOf(track(ytId, "y1", "Teeth", "Marlowe Finch")), spId)
        assertNull(result.playlistName)
        assertEquals(1, result.skipped)
        assertEquals(0, playlists.list.value.size)
    }
}
