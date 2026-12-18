package app.duet.music

import app.duet.music.library.LikeWhere
import app.duet.music.settings.AppSettings
import app.duet.music.ui.components.ErrorCodes
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LikesAndErrorsTest {
    private fun graph(source: FakeSource, scope: CoroutineScope, settings: AppSettings = AppSettings(MapSettings())) =
        DuetGraph(app.duet.music.extension.SourceRegistry(listOf(source)), listOf(FakePlayer()), scope, settings, "test",
            likes = app.duet.music.library.LikedSongs(MapSettings()))

    @Test
    fun likeChooserSavesToDuetServiceOrBothAndUnlikesWhereItWasLiked() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        try {
            val source = FakeSource("yt", signedInAccount = true)
            val g = graph(source, scope)
            val song = track("yt", "1")

            g.like(song, LikeWhere.Service)
            assertEquals(listOf(song.key to true), source.likedCalls)
            assertTrue(g.likes.isLiked(song))
            assertFalse(g.likes.isDuetLiked(song))
            assertTrue(g.likes.list.value.isEmpty())

            g.unlike(song)
            assertEquals(listOf(song.key to true, song.key to false), source.likedCalls)
            assertFalse(g.likes.isLiked(song))

            g.like(song, LikeWhere.Duet)
            assertTrue(g.likes.isDuetLiked(song))
            assertEquals(2, source.likedCalls.size)
            g.unlike(song)

            g.like(song, LikeWhere.Both)
            assertTrue(g.likes.isDuetLiked(song))
            assertTrue(g.likes.isProviderLiked(song))
            assertEquals(listOf(song.key to true, song.key to false, song.key to true), source.likedCalls)
            assertNull(g.likeError.value)
        } finally { scope.cancel() }
    }

    @Test
    fun failedOrSignedOutServiceLikeStaysInDuetAndRaisesACode() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        try {
            val failing = FakeSource("yt", signedInAccount = true, failLike = true)
            val g = graph(failing, scope)
            val song = track("yt", "2")
            g.like(song, LikeWhere.Service)
            assertTrue(g.likes.isDuetLiked(song))
            assertEquals("E-LIKE-01", g.likeError.value?.code)
            g.clearLikeError()
            assertNull(g.likeError.value)

            val signedOut = FakeSource("spotify", shortName = "Spotify")
            val g2 = graph(signedOut, scope)
            val s2 = track("spotify", "3")
            g2.like(s2, LikeWhere.Both)
            assertTrue(g2.likes.isDuetLiked(s2))
            assertEquals("E-AUTH-01", g2.likeError.value?.code)
            assertTrue(signedOut.likedCalls.isEmpty())
        } finally { scope.cancel() }
    }

    @Test
    fun playerAndDownloadErrorsMapToTheDocumentedCodes() {
        assertEquals("E-PLAY-01", ErrorCodes.player("The song's server said 403").code)
        assertEquals("E-PLAY-01", ErrorCodes.player("Stream link expired").code)
        assertEquals("E-PLAY-02", ErrorCodes.player("No player can play this item").code)
        assertEquals("E-PLAY-02", ErrorCodes.player("Source app.duet.source.ytmusic is not installed").code)
        assertEquals("E-SPOT-01", ErrorCodes.player("Spotify session lost").code)
        assertEquals("E-AUTH-01", ErrorCodes.player("Please sign in again").code)
        assertEquals("E-NET-01", ErrorCodes.player("Unable to resolve host").code)

        assertEquals("E-DL-01", ErrorCodes.download("No space left on this device").code)
        assertEquals("E-DL-02", ErrorCodes.download("The song is not available on the source").code)
        assertEquals("E-DL-03", ErrorCodes.download("Download stopped at 10 of 100 bytes").code)
        assertEquals("E-DL-04", ErrorCodes.download("Network changed while downloading").code)
        assertEquals("E-DL-03", ErrorCodes.download(null).code)
        assertTrue(ErrorCodes.all.isNotEmpty())
        assertEquals(12, ErrorCodes.all.size)
    }

    @Test
    fun tutorialVersionBumpsAndReplaysFromSettings() {
        val store = MapSettings()
        val s = AppSettings(store)
        assertEquals(0, s.tutorialVersion.value)
        s.finishTutorial()
        assertEquals(AppSettings.TUTORIAL_VERSION, s.tutorialVersion.value)
        assertTrue(s.flag(app.duet.music.settings.Flag.TutorialSeen).value)
        // A restart keeps it finished.
        val again = AppSettings(store)
        assertEquals(AppSettings.TUTORIAL_VERSION, again.tutorialVersion.value)
        again.replayTutorial()
        assertEquals(0, again.tutorialVersion.value)
        assertFalse(again.flag(app.duet.music.settings.Flag.TutorialSeen).value)
        assertEquals(0, AppSettings(store).tutorialVersion.value)
    }
}
