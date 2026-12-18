package app.duet.music.library

import app.duet.music.domain.Track
import app.duet.music.player.PlayHistory
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where a like is saved. */
enum class LikeWhere { Service, Duet, Both }

/** A like that could not be saved where it was asked; the app shows it as a pop-out alert. */
data class LikeError(val code: String, val title: String, val detail: String)

/**
 * Songs you liked (the heart), newest first, kept on the phone; the graph also tells the song's own service.
 * A song liked only on its service is kept in [providerKeys] so the heart stays filled, without joining Duet's own list.
 */
class LikedSongs(private val store: Settings = Settings()) {
    private val _list = MutableStateFlow(runCatching { PlayHistory.decode(store.getString(KEY, "[]")) }.getOrDefault(emptyList()))
    val list: StateFlow<List<Track>> = _list.asStateFlow()

    private val _providerKeys = MutableStateFlow(
        store.getString(KEY_PROVIDER, "").split('\n').filter { it.isNotBlank() }.toSet(),
    )

    fun isDuetLiked(t: Track) = _list.value.any { it.key == t.key }
    fun isProviderLiked(t: Track) = t.key in _providerKeys.value

    /** True when the song is liked anywhere: in Duet or on its own service. */
    fun isLiked(t: Track) = isDuetLiked(t) || isProviderLiked(t)

    /** Adds [t] to Duet's own liked songs once. */
    fun addDuet(t: Track) {
        if (isDuetLiked(t)) return
        _list.value = listOf(t) + _list.value
        store.putString(KEY, PlayHistory.encode(_list.value))
    }

    fun removeDuet(t: Track) {
        if (!isDuetLiked(t)) return
        _list.value = _list.value.filter { it.key != t.key }
        store.putString(KEY, PlayHistory.encode(_list.value))
    }

    fun addProvider(t: Track) {
        if (isProviderLiked(t)) return
        _providerKeys.value = _providerKeys.value + t.key
        store.putString(KEY_PROVIDER, _providerKeys.value.joinToString("\n"))
    }

    fun removeProvider(t: Track) {
        if (!isProviderLiked(t)) return
        _providerKeys.value = _providerKeys.value - t.key
        store.putString(KEY_PROVIDER, _providerKeys.value.joinToString("\n"))
    }

    /** Likes or unlikes [t] in Duet; returns the new state. Kept for callers with no chooser (notification, old code). */
    fun toggle(t: Track): Boolean {
        val liked = !isDuetLiked(t)
        if (liked) addDuet(t) else removeDuet(t)
        return liked
    }

    private companion object {
        const val KEY = "liked.songs"
        const val KEY_PROVIDER = "liked.providerKeys"
    }
}
