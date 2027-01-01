package com.m7mdov.music.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.m7mdov.music.R
import com.m7mdov.music.data.SongArt
import com.m7mdov.music.playback.PlayerState
import com.m7mdov.music.playback.SleepState
import com.m7mdov.music.ui.LyricsUi
import com.m7mdov.music.ui.MainViewModel
import com.m7mdov.music.ui.UiEvent
import com.m7mdov.music.ui.components.Artwork
import com.m7mdov.music.ui.components.EmptyState
import com.m7mdov.music.ui.components.IconAction
import com.m7mdov.music.ui.components.SmoothSlider
import com.m7mdov.music.ui.components.formatTime
import com.m7mdov.music.ui.components.pressable
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalReduceMotion
import com.m7mdov.music.ui.theme.LocalType
import com.m7mdov.music.ui.theme.Motion
import kotlinx.coroutines.delay

private enum class Pane { NONE, LYRICS, QUEUE }

@Composable
fun NowPlayingScreen(
    vm: MainViewModel,
    onClose: () -> Unit,
    onMore: () -> Unit,
    onSleep: () -> Unit,
    onEq: () -> Unit,
) {
    val p by vm.player.collectAsStateWithLifecycle()
    val sleep by vm.sleep.collectAsStateWithLifecycle()
    val c = LocalColors.current
    val t = LocalType.current
    val reduce = LocalReduceMotion.current
    var pane by remember { mutableStateOf(Pane.NONE) }
    var dragY by remember { mutableFloatStateOf(0f) }
    BackHandler { if (pane != Pane.NONE) pane = Pane.NONE else onClose() }

    val now = p.current
    val art = remember(now?.songId, now?.albumId) { now?.songId?.let { SongArt(it, now.albumId ?: 0L) } }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { translationY = dragY.coerceAtLeast(0f) }
            .background(
                Brush.verticalGradient(
                    if (c.isDark) listOf(c.elevated, c.background) else listOf(c.background, c.elevated),
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { if (dragY > 220f) onClose(); dragY = 0f },
                    onDragCancel = { dragY = 0f },
                ) { _, d -> dragY += d }
            }
            .statusBarsPadding().navigationBarsPadding()
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(36.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(c.tertiary))
                IconAction(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.close), onClose, Modifier.align(Alignment.CenterStart), tint = c.secondary)
            }
            if (now == null) {
                EmptyState(Icons.Rounded.PlayArrow, stringResource(R.string.nothing_playing_title), stringResource(R.string.nothing_playing_message))
                return@Column
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (pane) {
                    Pane.NONE -> {
                        val scale by animateFloatAsState(
                            if (p.isPlaying || reduce) 1f else 0.82f, Motion.travel, label = "art",
                        )
                        Artwork(
                            art, url = now.artworkUrl, corner = 12.dp,
                            modifier = Modifier.align(Alignment.Center).widthIn(max = 420.dp).fillMaxWidth().aspectRatio(1f)
                                .graphicsLayer { scaleX = scale; scaleY = scale },
                        )
                    }
                    Pane.LYRICS -> LyricsPane(vm)
                    Pane.QUEUE -> QueuePane(vm, p)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(now.title, style = t.title3, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = if (now.isRadio) (p.streamTitle ?: now.subtitle) else now.subtitle
                    Text(sub.ifBlank { stringResource(R.string.unknown_artist) }, style = t.body, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconAction(Icons.Rounded.MoreHoriz, stringResource(R.string.more), onMore, tint = c.label)
            }
            Spacer(Modifier.height(8.dp))
            if (now.isRadio) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Rounded.Radio, null, Modifier.size(16.dp), tint = c.accent)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (p.isBuffering) R.string.buffering else R.string.live), style = t.footnote, color = c.accent)
                }
            } else {
                Progress(vm, p)
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically,
            ) {
                // Transport keeps LTR-independent semantic order: previous is on the start side.
                IconAction(Icons.Rounded.FastForward, stringResource(R.string.previous), { vm.onEvent(UiEvent.Previous) }, size = 40.dp, enabled = !now.isRadio)
                IconAction(
                    if (p.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    stringResource(if (p.isPlaying) R.string.pause else R.string.play),
                    { vm.onEvent(UiEvent.Toggle) }, size = 56.dp, modifier = Modifier.size(72.dp),
                )
                IconAction(Icons.Rounded.FastRewind, stringResource(R.string.next), { vm.onEvent(UiEvent.Next) }, size = 40.dp, enabled = !now.isRadio)
            }
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Toggle(Icons.Rounded.Lyrics, stringResource(R.string.lyrics), pane == Pane.LYRICS) { pane = if (pane == Pane.LYRICS) Pane.NONE else Pane.LYRICS }
                Toggle(Icons.Rounded.Shuffle, stringResource(R.string.shuffle), p.shuffle) { vm.onEvent(UiEvent.ToggleShuffle) }
                Toggle(
                    if (p.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    stringResource(R.string.repeat), p.repeat != Player.REPEAT_MODE_OFF,
                ) { vm.onEvent(UiEvent.CycleRepeat) }
                Toggle(Icons.Rounded.Bedtime, sleepLabel(sleep), sleep != SleepState.Off, onSleep)
                Toggle(Icons.Rounded.Tune, stringResource(R.string.equalizer), false, onEq)
                Toggle(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.up_next), pane == Pane.QUEUE) { pane = if (pane == Pane.QUEUE) Pane.NONE else Pane.QUEUE }
            }
        }
    }
}

@Composable
private fun sleepLabel(s: SleepState): String = when (s) {
    SleepState.Off -> stringResource(R.string.sleep_timer)
    SleepState.EndOfSong -> stringResource(R.string.sleep_end_song)
    is SleepState.Running -> formatTime(s.remainingMs)
}

@Composable
private fun Toggle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val c = LocalColors.current
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(if (on) c.card else c.background.copy(alpha = 0f)),
        contentAlignment = Alignment.Center,
    ) { IconAction(icon, label, onClick, tint = if (on) c.accent else c.secondary, size = 22.dp) }
}

/** Polls position only while this composable is visible. */
@Composable
private fun Progress(vm: MainViewModel, p: PlayerState) {
    val c = LocalColors.current
    val t = LocalType.current
    var pos by remember { mutableLongStateOf(vm.positionMs()) }
    var drag by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(p.isPlaying, p.current?.mediaId) {
        pos = vm.positionMs()
        while (p.isPlaying) { delay(500); pos = vm.positionMs() }
    }
    val dur = p.durationMs.coerceAtLeast(1)
    val frac = drag ?: (pos.toFloat() / dur).coerceIn(0f, 1f)
    Column {
        SmoothSlider(
            frac, { drag = it },
            onFinished = { drag?.let { vm.onEvent(UiEvent.Seek((it * dur).toLong())); pos = (it * dur).toLong() }; drag = null },
            active = c.label, inactive = c.tertiary, label = stringResource(R.string.position),
        )
        Row(Modifier.fillMaxWidth()) {
            val shown = (frac * dur).toLong()
            Text(formatTime(shown), style = t.numbers.copy(fontSize = t.caption1.fontSize), color = c.secondary)
            Spacer(Modifier.weight(1f))
            Text("-" + formatTime(p.durationMs - shown), style = t.numbers.copy(fontSize = t.caption1.fontSize), color = c.secondary)
        }
    }
}

@Composable
private fun LyricsPane(vm: MainViewModel) {
    val ui by vm.lyrics.collectAsStateWithLifecycle()
    val p by vm.player.collectAsStateWithLifecycle()
    val c = LocalColors.current
    val t = LocalType.current
    when (val l = ui) {
        LyricsUi.None, LyricsUi.NotFound -> EmptyState(Icons.Rounded.Lyrics, stringResource(R.string.no_lyrics_title), stringResource(R.string.no_lyrics_message))
        LyricsUi.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(stringResource(R.string.loading), style = t.body, color = c.secondary) }
        is LyricsUi.Loaded -> {
            val lines = l.lyrics.lines
            val state = rememberLazyListState()
            var pos by remember { mutableLongStateOf(vm.positionMs()) }
            if (l.lyrics.synced) {
                LaunchedEffect(p.isPlaying) { pos = vm.positionMs(); while (p.isPlaying) { delay(250); pos = vm.positionMs() } }
            }
            val active by remember(lines) {
                derivedStateOf { if (!l.lyrics.synced) -1 else lines.indexOfLast { it.timeMs in 0..pos } }
            }
            LaunchedEffect(active) { if (active > 0) state.animateScrollToItem((active - 1).coerceAtLeast(0)) }
            LazyColumn(state = state, contentPadding = PaddingValues(vertical = 24.dp)) {
                itemsIndexed(lines, key = { i, _ -> i }, contentType = { _, _ -> "line" }) { i, line ->
                    val on = !l.lyrics.synced || i == active
                    Text(
                        line.text.ifBlank { "♪" },
                        style = t.title2, color = if (on) c.label else c.tertiary,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                            .pressable(enabled = l.lyrics.synced && line.timeMs >= 0, scale = 0.98f) { vm.onEvent(UiEvent.Seek(line.timeMs)) }
                            .padding(vertical = 6.dp),
                    )
                }
                item(key = "src") { Text(l.lyrics.source, style = t.footnote, color = c.tertiary, modifier = Modifier.padding(top = 16.dp)) }
            }
        }
    }
}

@Composable
private fun QueuePane(vm: MainViewModel, p: PlayerState) {
    val c = LocalColors.current
    val t = LocalType.current
    if (p.upNext.isEmpty()) {
        EmptyState(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.queue_empty_title), stringResource(R.string.queue_empty_message))
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        item(key = "h") { Text(stringResource(R.string.up_next), style = t.headline, color = c.label, modifier = Modifier.padding(vertical = 8.dp)) }
        itemsIndexed(p.upNext, key = { _, e -> e.index.toString() + e.item.mediaId }, contentType = { _, _ -> "q" }) { pos, e ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).pressable(scale = 0.99f) { vm.onEvent(UiEvent.SkipTo(e.index)) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(e.item.songId?.let { SongArt(it, e.item.albumId ?: 0L) }, Modifier.size(44.dp), corner = 6.dp, url = e.item.artworkUrl)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.item.title, style = t.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(e.item.subtitle, style = t.footnote, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (pos > 0) {
                    IconAction(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.move_up), {
                        vm.onEvent(UiEvent.MoveQueue(e.index, p.upNext[pos - 1].index))
                    }, Modifier.graphicsLayer { rotationZ = 180f }, tint = c.secondary)
                }
                IconAction(Icons.Rounded.Close, stringResource(R.string.remove), { vm.onEvent(UiEvent.RemoveQueue(e.index)) }, tint = c.secondary, size = 20.dp)
            }
        }
    }
}
