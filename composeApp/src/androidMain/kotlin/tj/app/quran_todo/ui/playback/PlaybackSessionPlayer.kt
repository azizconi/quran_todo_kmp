package tj.app.quran_todo.ui.playback

import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import tj.app.quran_todo.common.audio.PlaybackPosition
import tj.app.quran_todo.common.audio.ReaderAudioState

/** What the media session needs to name an ayah: the surah and the reciter in the language of the app. */
internal interface PlaybackMetadata {
    fun surahTitle(surahNumber: Int): String
    fun reciterName(): String

    /** Encoded image shown as the cover on the lock screen and in the notification, or null. */
    fun artwork(): ByteArray?
}

/** The playback controller's state in the terms of a media player. Pure, see [sessionSnapshotOf]. */
internal data class SessionSnapshot(
    val hasMedia: Boolean,
    val surahNumber: Int,
    val ayahCount: Int,
    val index: Int,
    /** "Play when ready": the ayah sequence is running (also during the silent pause between ayahs). */
    val playWhenReady: Boolean,
    /** The next ayah is being fetched. */
    val buffering: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    /** The position is moving right now, so the system may extrapolate it between updates. */
    val advancing: Boolean,
    val hasError: Boolean,
) {
    /** The part that makes the media session send an update; the position alone does not. */
    fun withoutPosition() = copy(positionMs = 0)
}

internal fun sessionSnapshotOf(now: NowPlaying?, state: ReaderAudioState, position: PlaybackPosition): SessionSnapshot {
    if (now == null || now.ayahs.isEmpty()) {
        return SessionSnapshot(
            hasMedia = false, surahNumber = 0, ayahCount = 0, index = 0, playWhenReady = false,
            buffering = false, positionMs = 0, durationMs = 0, advancing = false, hasError = false,
        )
    }
    return SessionSnapshot(
        hasMedia = true,
        surahNumber = now.surahNumber,
        ayahCount = now.ayahs.size,
        index = state.index.coerceIn(now.ayahs.indices),
        playWhenReady = state.isPlaying,
        buffering = state.isPlaying && state.isPreparing,
        positionMs = position.positionMs,
        durationMs = position.durationMs,
        advancing = state.isPlaying && !state.isPreparing && state.pauseRemainingSeconds == 0 &&
            position.durationMs > 0 && position.positionMs < position.durationMs,
        hasError = state.hasError,
    )
}

/**
 * The playlist the media session shows while the listening queue ("Listen to the old") plays: the ayahs of every passage of the
 * queue in a row, so that "next" always has a next item (the last ayah of a surah included) and the notification names the surah and
 * the ayah of the passage that sounds. Pure; [flat] is a position in that list.
 */
internal object QueuePlaylist {
    /** How many items the passages [upTo] (exclusive) have in front of them: the position of the first ayah of that passage. */
    fun offsetOf(queue: ListenQueue, upTo: Int): Int =
        queue.items.take(upTo.coerceIn(0, queue.items.size)).sumOf { it.endAyah - it.startAyah + 1 }

    fun size(queue: ListenQueue): Int = offsetOf(queue, queue.items.size)

    /** The position of the ayah [ayahInSurah] of the passage the queue is at; an ayah outside the passage is held inside it. */
    fun flatIndex(queue: ListenQueue, ayahInSurah: Int): Int {
        val item = queue.current ?: return 0
        val inside = (ayahInSurah - item.startAyah).coerceIn(0, item.endAyah - item.startAyah)
        return offsetOf(queue, queue.position) + inside
    }

    /** The passage (position in the queue) and the ayah of the item at [flat]; null when there is no such item. */
    fun locate(queue: ListenQueue, flat: Int): Pair<Int, Int>? {
        if (flat < 0) return null
        var left = flat
        queue.items.forEachIndexed { position, item ->
            val count = item.endAyah - item.startAyah + 1
            if (left < count) return position to (item.startAyah + left)
            left -= count
        }
        return null
    }
}

/**
 * The player the media session (notification, lock screen, headset, Bluetooth) talks to. It plays nothing:
 * it mirrors [PlaybackController] (the ayahs of the surah are its playlist, the current ayah its current
 * item) and turns the commands it receives into calls to the controller.
 *
 * Without audio it is idle with an empty playlist, which removes the notification. A stopped or failed
 * sequence is shown as paused, so the play button of the notification retries.
 */
internal class PlaybackSessionPlayer(
    private val controller: PlaybackController,
    private val metadata: PlaybackMetadata,
    private val speed: () -> Float,
    looper: Looper = Looper.getMainLooper(),
) : SimpleBasePlayer(looper) {

    private var items: List<MediaItemData> = emptyList()
    private var itemsFor: ItemsKey? = null

    private class ItemsKey(val now: NowPlaying, val title: String, val reciter: String)

    /**
     * Keeps the session up to date: the player is told to refresh whenever the playlist, the current ayah,
     * the play state or the duration change. [reciter] changes the artist line. The 5-times-a-second position
     * ticks do not refresh anything: the position is extrapolated, and while it is moving the extrapolation
     * is corrected every [PositionResyncMillis] with the real position (it stands still while the system
     * holds the audio back, for example during a phone call).
     */
    fun attach(scope: CoroutineScope, reciter: Flow<Any>) {
        scope.launch {
            combine(
                controller.nowPlaying,
                stateWithoutTicks().map { (state, durationMs) ->
                    sessionSnapshotOf(controller.nowPlaying.value, state, PlaybackPosition(0, durationMs)).withoutPosition()
                }.distinctUntilChanged(),
                reciter,
                controller.listenQueue,
            ) { _, _, _, _ -> }.collect { invalidateState() }
        }
        scope.launch {
            stateWithoutTicks()
                .map { (state, durationMs) -> sessionSnapshotOf(controller.nowPlaying.value, state, PlaybackPosition(0, durationMs)).advancing }
                .distinctUntilChanged()
                .collectLatest { advancing ->
                    while (advancing) {
                        delay(PositionResyncMillis)
                        invalidateState()
                    }
                }
        }
    }

    /** The state with the duration of the ayah (it changes once per ayah); the position ticks are not part of it. */
    private fun stateWithoutTicks(): Flow<Pair<ReaderAudioState, Long>> =
        combine(controller.state, controller.position.map { it.durationMs }.distinctUntilChanged()) { state, durationMs -> state to durationMs }

    override fun getState(): State {
        val now = controller.nowPlaying.value
        val snapshot = sessionSnapshotOf(now, controller.state.value, controller.position.value)
        if (now == null || !snapshot.hasMedia) {
            return State.Builder().setAvailableCommands(IdleCommands).setPlaybackState(Player.STATE_IDLE).build()
        }
        // "Listen to the old": the playlist is the whole queue, so "next" goes on to the next passage and its surah.
        val queue = controller.listenQueue.value
        val queueItem = queue?.current
        val inQueue = queue != null && queueItem != null && queueItem.surah == now.surahNumber
        val playlist = (if (inQueue) queueItemsFor(queue!!) else itemsFor(now)).toMutableList()
        val current = if (inQueue) {
            QueuePlaylist.flatIndex(queue!!, snapshot.index + 1).coerceIn(0, playlist.lastIndex)
        } else {
            snapshot.index
        }
        playlist[current] = playlist[current].buildUpon()
            .setDurationUs(if (snapshot.durationMs > 0) snapshot.durationMs * 1_000L else androidx.media3.common.C.TIME_UNSET)
            .build()
        val playbackSpeed = speed()
        return State.Builder()
            .setAvailableCommands(ActiveCommands)
            .setPlayWhenReady(snapshot.playWhenReady, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(if (snapshot.buffering) Player.STATE_BUFFERING else Player.STATE_READY)
            .setPlaylist(playlist)
            .setCurrentMediaItemIndex(current)
            .setPlaybackParameters(PlaybackParameters(playbackSpeed))
            .setContentPositionMs(
                if (snapshot.advancing) {
                    PositionSupplier.getExtrapolating(snapshot.positionMs, playbackSpeed)
                } else {
                    PositionSupplier.getConstant(snapshot.positionMs)
                },
            )
            .build()
    }

    private var queueItems: List<MediaItemData> = emptyList()
    private var queueItemsFor: QueueItemsKey? = null

    private class QueueItemsKey(val items: List<ListenItem>, val titles: List<String>, val reciter: String)

    /** The ayahs of every passage of the queue, each titled with its own surah ("An-Naba - 5"). */
    private fun queueItemsFor(queue: ListenQueue): List<MediaItemData> {
        val titles = queue.items.map { metadata.surahTitle(it.surah) }
        val reciter = metadata.reciterName()
        val cached = queueItemsFor
        if (cached != null && cached.items == queue.items && cached.titles == titles && cached.reciter == reciter) return queueItems
        val artwork = metadata.artwork()
        queueItems = queue.items.flatMapIndexed { position, passage ->
            val count = passage.endAyah - passage.startAyah + 1
            (passage.startAyah..passage.endAyah).map { ayah ->
                val id = "q$position:${passage.surah}:$ayah"
                val mediaMetadata = MediaMetadata.Builder()
                    .setTitle("${titles[position]} · $ayah")
                    .setArtist(reciter)
                    .setAlbumTitle(titles[position])
                    .setTrackNumber(ayah - passage.startAyah + 1)
                    .setTotalTrackCount(count)
                    .setIsPlayable(true)
                    .setIsBrowsable(false)
                    .apply { if (artwork != null) setArtworkData(artwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
                    .build()
                MediaItemData.Builder(id)
                    .setMediaItem(MediaItem.Builder().setMediaId(id).setMediaMetadata(mediaMetadata).build())
                    .setIsSeekable(false)
                    .build()
            }
        }
        queueItemsFor = QueueItemsKey(queue.items, titles, reciter)
        return queueItems
    }

    private fun itemsFor(now: NowPlaying): List<MediaItemData> {
        val title = metadata.surahTitle(now.surahNumber)
        val reciter = metadata.reciterName()
        val cached = itemsFor
        if (cached != null && cached.now === now && cached.title == title && cached.reciter == reciter) return items
        val artwork = metadata.artwork()
        items = now.ayahs.map { ayah ->
            val id = "${now.surahNumber}:${ayah.numberInSurah}"
            val mediaMetadata = MediaMetadata.Builder()
                .setTitle("$title · ${ayah.numberInSurah}")
                .setArtist(reciter)
                .setAlbumTitle(title)
                .setTrackNumber(ayah.numberInSurah)
                .setTotalTrackCount(now.ayahs.size)
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .apply { if (artwork != null) setArtworkData(artwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER) }
                .build()
            MediaItemData.Builder(id)
                .setMediaItem(MediaItem.Builder().setMediaId(id).setMediaMetadata(mediaMetadata).build())
                .setIsSeekable(false)
                .build()
        }
        itemsFor = ItemsKey(now, title, reciter)
        return items
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        val state = controller.state.value
        val position = controller.position.value
        if (playWhenReady && !state.isPlaying) {
            val last = controller.nowPlaying.value?.ayahs?.lastIndex
            val finishedSurah = !state.canResume && last != null && state.index == last &&
                position.durationMs > 0 && position.positionMs >= position.durationMs
            if (finishedSurah) controller.select(0)
            controller.toggle()
        } else if (!playWhenReady && state.isPlaying) {
            controller.toggle()
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        val queue = controller.listenQueue.value
        if (queue != null && queue.current != null) {
            val current = QueuePlaylist.flatIndex(queue, controller.state.value.index + 1)
            when (mediaItemIndex) {
                // Next ayah; at the last ayah of a passage the controller goes on to the next passage.
                current + 1 -> controller.next()
                current - 1 -> controller.previous()
                else -> QueuePlaylist.locate(queue, mediaItemIndex)?.let { (position, ayah) -> controller.seekListenAyah(position, ayah) }
            }
            return Futures.immediateVoidFuture()
        }
        val current = controller.state.value.index
        when (mediaItemIndex) {
            current + 1 -> controller.next()
            current - 1 -> controller.previous()
            else -> {
                // The same ayah ("previous" after its first seconds) or a jump: play that ayah from its start.
                controller.select(mediaItemIndex)
                controller.toggle()
            }
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleStop(): ListenableFuture<*> {
        controller.stop()
        return Futures.immediateVoidFuture()
    }

    override fun handleRelease(): ListenableFuture<*> = Futures.immediateVoidFuture()

    private companion object {
        const val PositionResyncMillis = 2_000L

        val IdleCommands: Player.Commands = Player.Commands.Builder()
            .addAll(Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_METADATA)
            .build()

        val ActiveCommands: Player.Commands = Player.Commands.Builder()
            .addAll(
                Player.COMMAND_PLAY_PAUSE,
                Player.COMMAND_STOP,
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_MEDIA_ITEM,
                Player.COMMAND_GET_TIMELINE,
                Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                Player.COMMAND_GET_METADATA,
            )
            .build()
    }
}
