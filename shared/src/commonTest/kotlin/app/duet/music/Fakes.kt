package app.duet.music

import app.duet.music.domain.Collection
import app.duet.music.domain.Track
import app.duet.music.downloads.Downloads
import app.duet.music.extension.ExtensionManifest
import app.duet.music.extension.ExtensionPermissions
import app.duet.music.extension.Playable
import app.duet.music.extension.SourceProvider
import app.duet.music.player.PlaybackStatus
import app.duet.music.player.SourcePlayer
import app.duet.music.player.SourcePlayerState
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSource(
    id: String,
    override val shortName: String = id,
    override val color: Long = 0xFFFF6B6B,
    private val results: List<Track> = emptyList(),
    /** Songs only returned as similar (recommendations), not in search results. */
    private val similarOnly: List<Track> = emptyList(),
    private val failSearch: String? = null,
    private val failResolve: String? = null,
    capabilities: Set<app.duet.music.extension.Capability> = emptySet(),
    /** Collections this account has in its library: playlists, albums, artists. */
    private val libraryItems: List<Collection> = emptyList(),
    /** Songs of each collection, by [Collection.key]; missing ones fall back to matching songs. */
    private val collectionTracks: Map<String, List<Track>> = emptyMap(),
    /** A signed-out account: null for none, true when signing in is needed to play, false when optional. */
    signedOutNeeded: Boolean? = null,
    /** A signed-in account (for likes and playlists); false leaves the source without an account unless [signedOutNeeded] is set. */
    signedInAccount: Boolean = false,
    /** The name shown after "Signed in as". */
    private val accountName: String = "Test",
    private val failLike: Boolean = false,
) : SourceProvider {
    override val account: app.duet.music.extension.SourceAccount? = if (signedInAccount || signedOutNeeded != null) {
        object : app.duet.music.extension.SourceAccount {
            override val status = kotlinx.coroutines.flow.MutableStateFlow(if (signedInAccount) "Signed in as $accountName" else "Not signed in")
            override val signedIn = kotlinx.coroutines.flow.MutableStateFlow(signedInAccount)
            override val neededToPlay = signedOutNeeded ?: false
            override fun signIn() { signedIn.value = true }
            override fun signOut() { signedIn.value = false }
        }
    } else null
    override val manifest = ExtensionManifest(id, shortName, "1", capabilities, ExtensionPermissions())
    override val accountStatus = "No account needed"
    /** Every like sent to the service, in order: the track key and whether it was liked or unliked. */
    val likedCalls = mutableListOf<Pair<String, Boolean>>()
    override suspend fun setLiked(track: Track, liked: Boolean): Boolean {
        likedCalls += track.key to liked
        return !failLike && account?.signedIn?.value == true
    }
    override suspend fun search(query: String): List<Track> = failSearch?.let { throw IllegalStateException(it) } ?: results
    override suspend fun library(): List<Collection> = libraryItems
    override suspend fun collectionTracks(collection: Collection): List<Track> =
        collectionTracks[collection.key] ?: when (collection.kind) {
            app.duet.music.domain.SearchKind.Albums -> (results + similarOnly).filter { it.album.equals(collection.title, ignoreCase = true) }
            app.duet.music.domain.SearchKind.Artists -> (results + similarOnly).filter { it.artist.equals(collection.title, ignoreCase = true) }
            app.duet.music.domain.SearchKind.Playlists -> (results + similarOnly).filter { it.sourceId == manifest.id }
            else -> emptyList()
        }
    /** Songs like [track]: the fake's search results plus [similarOnly], minus the seed, so tests and screenshots get recommendations. */
    override suspend fun similar(track: Track): List<Track> = (results + similarOnly).filter { it.key != track.key }
    override suspend fun resolve(track: Track): Playable {
        resolves++
        return failResolve?.let { throw IllegalStateException(it) } ?: Playable.Stream("https://${manifest.id}.test/${track.id}")
    }
    /** How many times a song was looked up. */
    var resolves = 0
}

class FakePlayer(
    private val initialPositionMs: Long = 0,
    private val durationMs: Long = 200_000,
    private val accepts: (Playable) -> Boolean = { it is Playable.Stream },
) : SourcePlayer {
    override val state = MutableStateFlow(SourcePlayerState())
    val played = mutableListOf<Playable>()
    var stops = 0
    override fun canPlay(playable: Playable) = accepts(playable)
    override fun play(playable: Playable) {
        played += playable
        state.value = SourcePlayerState(PlaybackStatus.Playing, positionMs = initialPositionMs, durationMs = durationMs)
    }
    override fun pause() { state.value = state.value.copy(status = PlaybackStatus.Paused) }
    override fun resume() { state.value = state.value.copy(status = PlaybackStatus.Playing) }
    override fun seekTo(positionMs: Long) { state.value = state.value.copy(positionMs = positionMs) }
    override fun stop() { stops++; state.value = SourcePlayerState() }
    /** Simulates the song finishing. */
    fun finish() { state.value = state.value.copy(status = PlaybackStatus.Ended) }
    /** Simulates playback progress. */
    fun advanceTo(positionMs: Long) { state.value = state.value.copy(positionMs = positionMs) }
}

fun track(
    source: String, id: String, title: String = "Song $id", artist: String = "Artist",
    album: String? = null, artworkUrl: String? = null, durationMs: Long = 134_000, explicit: Boolean = false,
) = Track(sourceId = source, id = id, title = title, artist = artist, album = album, artworkUrl = artworkUrl, durationMs = durationMs, explicit = explicit)

class FakeDownloads(initial: List<Track> = emptyList(), private val bytes: Long = 12_000_000) : Downloads {
    override val saved = MutableStateFlow(initial)
    override val inProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    override val lastError = MutableStateFlow<String?>(null)
    override fun download(track: Track) { saved.value = listOf(track) + saved.value.filter { it.key != track.key } }
    override fun delete(trackKey: String) { saved.value = saved.value.filter { it.key != trackKey } }
    override fun deleteAll() { saved.value = emptyList() }
    override fun localUri(trackKey: String): String? = saved.value.firstOrNull { it.key == trackKey }?.let { "file://${it.id}" }
    override fun bytesUsed(): Long = bytes
}

class FakeCache(initial: Set<String> = emptySet(), private val bytes: Long = 8_000_000) : app.duet.music.library.MediaCache {
    override val cachedKeys = MutableStateFlow(initial)
    override fun bytesUsed(): Long = bytes
    override fun clear() { cachedKeys.value = emptySet() }
}
