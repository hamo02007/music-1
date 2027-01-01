package com.m7mdov.music.playback

import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.m7mdov.music.data.HistoryEntity
import com.m7mdov.music.data.MusicDao
import com.m7mdov.music.data.Song
import com.m7mdov.music.data.Station
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

@Immutable
data class NowItem(
    val mediaId: String,
    val title: String,
    val subtitle: String,
    val songId: Long?,
    val albumId: Long?,
    val isRadio: Boolean,
    val artworkUrl: String?,
)

@Immutable
data class QueueEntry(val index: Int, val item: NowItem)

@Immutable
data class PlayerState(
    val connected: Boolean = false,
    val current: NowItem? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val durationMs: Long = 0,
    val upNext: List<QueueEntry> = emptyList(),
    val shuffle: Boolean = false,
    val repeat: Int = Player.REPEAT_MODE_OFF,
    val streamTitle: String? = null,
)

class PlayerConnection(
    private val context: Context,
    private val scope: CoroutineScope,
    private val dao: () -> MusicDao,
    private val onEndOfItemPause: () -> Unit,
) {
    private var controller: MediaController? = null
    private var connecting = false
    private val pending = ArrayList<(MediaController) -> Unit>()
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** Read on demand (polled only by visible progress UI). */
    val positionMs: Long get() = controller?.currentPosition ?: 0L

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            sync(
                rebuildQueue = events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                )
            )
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId?.takeIf { it.startsWith("song:") }?.removePrefix("song:")?.toLongOrNull()
                ?: return
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val d = dao()
                    val h = d.history(id)
                    d.putHistory(HistoryEntity(id, (h?.playCount ?: 0) + 1, System.currentTimeMillis()))
                }
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) onEndOfItemPause()
        }
    }

    fun connect() {
        if (controller != null || connecting) return
        connecting = true
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            connecting = false
            runCatching { future.get() }.onSuccess { c ->
                controller = c
                c.addListener(listener)
                sync(rebuildQueue = true)
                pending.forEach { it(c) }
                pending.clear()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else {
            pending += block
            connect()
        }
    }

    private fun sync(rebuildQueue: Boolean) {
        val c = controller ?: return
        val current = c.currentMediaItem?.toNow()
        val upNext = if (rebuildQueue || _state.value.upNext.isEmpty()) buildUpNext(c) else _state.value.upNext
        val liveTitle = c.mediaMetadata.title?.toString()
        _state.value = PlayerState(
            connected = true,
            current = current,
            isPlaying = c.isPlaying,
            isBuffering = c.playbackState == Player.STATE_BUFFERING,
            durationMs = c.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L,
            upNext = upNext,
            shuffle = c.shuffleModeEnabled,
            repeat = c.repeatMode,
            streamTitle = if (current?.isRadio == true && liveTitle != current.title) liveTitle else null,
        )
    }

    /** Items after the current one, in real play order (respects shuffle). */
    private fun buildUpNext(c: MediaController): List<QueueEntry> {
        val tl = c.currentTimeline
        if (tl.isEmpty) return emptyList()
        val out = ArrayList<QueueEntry>()
        var i = tl.getNextWindowIndex(c.currentMediaItemIndex, Player.REPEAT_MODE_OFF, c.shuffleModeEnabled)
        while (i != C.INDEX_UNSET && out.size < 500) {
            out += QueueEntry(i, c.getMediaItemAt(i).toNow())
            i = tl.getNextWindowIndex(i, Player.REPEAT_MODE_OFF, c.shuffleModeEnabled)
        }
        return out
    }

    // ---- Commands ----

    fun playSongs(songs: List<Song>, startIndex: Int = 0, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        withController { c ->
            val start = if (shuffle) Random.nextInt(songs.size) else startIndex.coerceIn(0, songs.lastIndex)
            c.setMediaItems(songs.map { it.toMediaItem() }, start, 0L)
            c.shuffleModeEnabled = shuffle
            c.prepare()
            c.play()
        }
    }

    fun playStation(station: Station) = withController { c ->
        c.setMediaItem(station.toMediaItem())
        c.shuffleModeEnabled = false
        c.repeatMode = Player.REPEAT_MODE_OFF
        c.prepare()
        c.play()
    }

    fun toggle() = withController { c ->
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun next() = withController { it.seekToNextMediaItem() }
    fun previous() = withController { c -> if (c.currentPosition > 3000) c.seekTo(0) else c.seekToPreviousMediaItem() }
    fun seekTo(ms: Long) = withController { it.seekTo(ms) }
    fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    fun cycleRepeat() = withController { c ->
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun playNext(song: Song) = withController { c ->
        val idx = if (c.mediaItemCount == 0) 0 else c.currentMediaItemIndex + 1
        c.addMediaItem(idx, song.toMediaItem())
        if (c.mediaItemCount == 1) { c.prepare(); c.play() }
    }

    fun addToQueue(song: Song) = withController { c ->
        c.addMediaItem(song.toMediaItem())
        if (c.mediaItemCount == 1) { c.prepare(); c.play() }
    }

    fun skipTo(index: Int) = withController { it.seekToDefaultPosition(index); it.play() }
    fun moveItem(from: Int, to: Int) = withController { c ->
        if (from in 0 until c.mediaItemCount && to in 0 until c.mediaItemCount) c.moveMediaItem(from, to)
    }
    fun removeItem(index: Int) = withController { c -> if (index in 0 until c.mediaItemCount) c.removeMediaItem(index) }

    companion object {
        private val ALBUM_ART: Uri = Uri.parse("content://media/external/audio/albumart")

        fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
            .setMediaId("song:$id")
            .setUri(uri)
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .setArtworkUri(ContentUris.withAppendedId(ALBUM_ART, albumId))
                    .setExtras(Bundle().apply { putLong("albumId", albumId) })
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .build()
            )
            .build()

        fun Station.toMediaItem(): MediaItem {
            val u = Uri.parse(url)
            return MediaItem.Builder()
                .setMediaId("radio:$uuid")
                .setUri(u)
                .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(u).build())
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(name)
                        .setArtist(tags)
                        .setStation(name)
                        .setArtworkUri(favicon.takeIf { it.startsWith("http") }?.let(Uri::parse))
                        .setIsPlayable(true)
                        .setIsBrowsable(false)
                        .build()
                )
                .build()
        }

        private fun MediaItem.toNow(): NowItem {
            val md = mediaMetadata
            val radio = mediaId.startsWith("radio:")
            return NowItem(
                mediaId = mediaId,
                title = md.title?.toString().orEmpty(),
                subtitle = (md.artist ?: md.station)?.toString().orEmpty(),
                songId = if (radio) null else mediaId.removePrefix("song:").toLongOrNull(),
                albumId = md.extras?.getLong("albumId"),
                isRadio = radio,
                artworkUrl = if (radio) md.artworkUri?.toString() else null,
            )
        }
    }
}
