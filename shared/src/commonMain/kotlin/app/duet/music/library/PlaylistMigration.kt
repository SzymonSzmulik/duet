package app.duet.music.library

import app.duet.music.domain.Collection
import app.duet.music.domain.Track
import app.duet.music.downloads.SongMatch
import app.duet.music.extension.SourceRegistry

/** One playlist row on the Move playlists page. */
data class MigrationCandidate(
    val key: String,
    val title: String,
    val ownerName: String,
    val countText: String,
    val collection: Collection? = null,
    val duetId: String? = null,
    val artworkUrl: String? = null,
)

/** What happened when one playlist was moved to the other service. */
data class MigrationResult(
    val playlistName: String?,
    val targetName: String,
    val matched: Int,
    val skipped: Int,
) {
    val total: Int get() = matched + skipped
}

/**
 * Moves a playlist to another service: every song is matched by title, artist and length on the target
 * service (SongMatch), and the matches become a new Duet playlist named after the target. Songs that
 * cannot be matched are counted as skipped (E-MIG-01 in ErrorCodes).
 */
class PlaylistMigrator(private val sources: SourceRegistry, private val playlists: Playlists) {
    suspend fun migrate(name: String, tracks: List<Track>, targetSourceId: String): MigrationResult {
        val target = sources[targetSourceId]
        val targetName = target?.shortName ?: targetSourceId
        if (target == null || tracks.isEmpty()) return MigrationResult(null, targetName, 0, tracks.size)
        val matched = mutableListOf<Track>()
        var skipped = 0
        for (t in tracks) {
            val hit = if (t.sourceId == targetSourceId) t else {
                val results = runCatching { target.search(SongMatch.query(t)) }.getOrDefault(emptyList())
                    .filter { it.sourceId == targetSourceId }
                SongMatch.best(t, results)
            }
            if (hit != null) matched += hit else skipped++
        }
        if (matched.isEmpty()) return MigrationResult(null, targetName, 0, skipped)
        val created = playlists.create("$name (${target.shortName})").also { playlists.addAll(it.id, matched) }
        return MigrationResult(created.name, targetName, matched.size, skipped)
    }

    /** Loads a service playlist's songs, or a Duet playlist's stored songs; empty on failure. */
    suspend fun tracksOf(candidate: MigrationCandidate): List<Track> {
        if (candidate.duetId != null) return playlists[candidate.duetId]?.tracks.orEmpty()
        val c = candidate.collection ?: return emptyList()
        return runCatching { sources[c.sourceId]?.collectionTracks(c).orEmpty() }.getOrDefault(emptyList())
    }
}
