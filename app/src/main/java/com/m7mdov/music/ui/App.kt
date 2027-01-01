package com.m7mdov.music.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.m7mdov.music.R
import com.m7mdov.music.data.Song
import com.m7mdov.music.data.SongArt
import com.m7mdov.music.ui.components.AlertDialog
import com.m7mdov.music.ui.components.Artwork
import com.m7mdov.music.ui.components.GlassSurface
import com.m7mdov.music.ui.components.GlassSwitch
import com.m7mdov.music.ui.components.IconAction
import com.m7mdov.music.ui.components.LocalHazeState
import com.m7mdov.music.ui.components.Segmented
import com.m7mdov.music.ui.components.Sheet
import com.m7mdov.music.ui.components.SheetAction
import com.m7mdov.music.ui.components.SmoothSlider
import com.m7mdov.music.ui.components.glassSource
import com.m7mdov.music.ui.components.pressable
import com.m7mdov.music.ui.nav.MainTab
import com.m7mdov.music.ui.nav.Navigator
import com.m7mdov.music.ui.nav.Route
import com.m7mdov.music.ui.screens.AlbumDetailScreen
import com.m7mdov.music.ui.screens.AlbumsScreen
import com.m7mdov.music.ui.screens.ArtistDetailScreen
import com.m7mdov.music.ui.screens.ArtistsScreen
import com.m7mdov.music.ui.screens.FolderDetailScreen
import com.m7mdov.music.ui.screens.FoldersScreen
import com.m7mdov.music.ui.screens.HomeScreen
import com.m7mdov.music.ui.screens.LibraryScreen
import com.m7mdov.music.ui.screens.NowPlayingScreen
import com.m7mdov.music.ui.screens.PlaylistDetailScreen
import com.m7mdov.music.ui.screens.PlaylistsScreen
import com.m7mdov.music.ui.screens.RadioScreen
import com.m7mdov.music.ui.screens.SearchScreen
import com.m7mdov.music.ui.screens.SettingsScreen
import com.m7mdov.music.ui.screens.SongMenu
import com.m7mdov.music.ui.screens.SongsScreen
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalPerf
import com.m7mdov.music.ui.theme.LocalReduceMotion
import com.m7mdov.music.ui.theme.LocalType
import com.m7mdov.music.ui.theme.MusicTheme
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

private sealed interface Overlay {
    data class SongActions(val song: Song, val playlistId: Long?, val position: Int?) : Overlay
    data class AddTo(val song: Song) : Overlay
    data class NewPlaylist(val firstSong: Song?) : Overlay
    data class Rename(val id: Long, val name: String) : Overlay
    data class ConfirmDelete(val id: Long, val name: String) : Overlay
    data object Sleep : Overlay
    data object Eq : Overlay
}

private val audioPermission =
    if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun MusicRoot(vm: MainViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    MusicTheme(settings) { AppShell(vm) }
}

@Composable
private fun AppShell(vm: MainViewModel) {
    val context = LocalContext.current
    val c = LocalColors.current
    val reduce = LocalReduceMotion.current
    val perf = LocalPerf.current
    val nav = remember { Navigator() }
    val holder = rememberSaveableStateHolder()
    val haze = remember { HazeState() }
    var overlay by remember { mutableStateOf<Overlay?>(null) }
    var playerOpen by remember { mutableStateOf(false) }
    var hasPerm by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == android.content.pm.PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        hasPerm = r[audioPermission] == true
        if (hasPerm) vm.onEvent(UiEvent.PermissionGranted)
    }
    fun requestPerm() {
        val list = buildList {
            add(audioPermission)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permLauncher.launch(list.toTypedArray())
    }
    LaunchedEffect(Unit) { if (!hasPerm) requestPerm() else vm.onEvent(UiEvent.PermissionGranted) }
    // Re-check when returning from system settings.
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val now = ContextCompat.checkSelfPermission(context, audioPermission) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (now && !hasPerm) { hasPerm = true; vm.onEvent(UiEvent.PermissionGranted) }
        }
    }

    val onMenu: SongMenu = { s, pid, pos -> overlay = Overlay.SongActions(s, pid, pos) }
    BackHandler(enabled = overlay == null && !playerOpen && (nav.depth > 1 || nav.tab != MainTab.HOME)) { nav.pop() }

    Box(Modifier.fillMaxSize().background(c.background)) {
        val live = perf.maxLiveBlur > 0
        Box(Modifier.fillMaxSize().then(if (live) Modifier.glassSource(haze) else Modifier)) {
            val key = nav.key()
            AnimatedContent(
                targetState = key to nav.current,
                transitionSpec = {
                    if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else if (nav.lastWasPop) (slideInHorizontally(tween(300)) { -it / 3 } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(tween(210)) { it } + fadeOut(tween(150)))
                    else (slideInHorizontally(tween(300)) { it } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(tween(210)) { -it / 3 } + fadeOut(tween(150)))
                },
                contentKey = { it.first },
                label = "nav",
            ) { (k, route) ->
                holder.SaveableStateProvider(k) {
                    when (route) {
                        Route.Home -> HomeScreen(vm, nav, hasPerm, ::requestPerm)
                        Route.Radio -> RadioScreen(vm)
                        Route.Library -> LibraryScreen(vm, nav)
                        Route.Search -> SearchScreen(vm, nav, onMenu)
                        Route.Songs -> SongsScreen(vm, nav, onMenu)
                        Route.Albums -> AlbumsScreen(vm, nav)
                        Route.Artists -> ArtistsScreen(vm, nav)
                        Route.Folders -> FoldersScreen(vm, nav)
                        Route.Playlists -> PlaylistsScreen(vm, nav) { overlay = Overlay.NewPlaylist(null) }
                        Route.Settings -> SettingsScreen(vm, nav) { overlay = Overlay.Eq }
                        is Route.AlbumDetail -> AlbumDetailScreen(route.id, vm, nav, onMenu)
                        is Route.ArtistDetail -> ArtistDetailScreen(route.id, vm, nav, onMenu)
                        is Route.FolderDetail -> FolderDetailScreen(route.path, vm, nav, onMenu)
                        is Route.PlaylistDetail -> PlaylistDetailScreen(
                            route.id, vm, nav, onMenu,
                            onRename = { id, name -> overlay = Overlay.Rename(id, name) },
                            onDelete = { id -> overlay = Overlay.ConfirmDelete(id, vm.playlists.value.firstOrNull { it.id == id }?.name ?: "") },
                        )
                    }
                }
            }
        }
        androidx.compose.runtime.CompositionLocalProvider(LocalHazeState provides if (live) haze else null) {
            BottomChrome(vm, nav, live, Modifier.align(Alignment.BottomCenter)) { playerOpen = true }
        }
        AnimatedVisibility(
            playerOpen,
            enter = slideInVertically(tween(if (reduce) 0 else 350)) { it },
            exit = slideOutVertically(tween(if (reduce) 0 else 250)) { it },
        ) {
            NowPlayingScreen(
                vm, onClose = { playerOpen = false },
                onMore = {
                    val id = vm.player.value.current?.songId
                    val s = id?.let { vm.library.value.byId[it] }
                    if (s != null) overlay = Overlay.SongActions(s, null, null)
                },
                onSleep = { overlay = Overlay.Sleep },
                onEq = { overlay = Overlay.Eq },
            )
        }
        Overlays(vm, nav, overlay, { overlay = it }) { playerOpen = false }
    }
}

@Composable
private fun BottomChrome(vm: MainViewModel, nav: Navigator, live: Boolean, modifier: Modifier, onOpenPlayer: () -> Unit) {
    val p by vm.player.collectAsStateWithLifecycle()
    val c = LocalColors.current
    val t = LocalType.current
    Column(
        modifier.widthIn(max = 640.dp).fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val now = p.current
        if (now != null) {
            GlassSurface(RoundedCornerShape(16.dp), live, Modifier.fillMaxWidth().height(60.dp)) {
                Row(
                    Modifier.fillMaxSize().pressable(scale = 0.98f, onClick = onOpenPlayer).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(now.songId?.let { SongArt(it, now.albumId ?: 0L) }, Modifier.size(44.dp), corner = 8.dp, url = now.artworkUrl)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(now.title, style = t.subhead, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text((if (now.isRadio) p.streamTitle else null) ?: now.subtitle, style = t.caption1, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconAction(
                        if (p.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(if (p.isPlaying) R.string.pause else R.string.play), { vm.onEvent(UiEvent.Toggle) },
                    )
                    if (!now.isRadio) IconAction(Icons.Rounded.FastRewind, stringResource(R.string.next), { vm.onEvent(UiEvent.Next) })
                }
            }
        }
        GlassSurface(RoundedCornerShape(30.dp), live, Modifier.fillMaxWidth().height(62.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                TabItem(nav, MainTab.HOME, Icons.Outlined.Home, Icons.Rounded.Home, R.string.tab_home)
                TabItem(nav, MainTab.RADIO, Icons.Outlined.Radio, Icons.Rounded.Radio, R.string.tab_radio)
                TabItem(nav, MainTab.LIBRARY, Icons.Outlined.LibraryMusic, Icons.Rounded.LibraryMusic, R.string.tab_library)
                TabItem(nav, MainTab.SEARCH, Icons.Outlined.Search, Icons.Rounded.Search, R.string.tab_search)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TabItem(
    nav: Navigator, tab: MainTab,
    off: androidx.compose.ui.graphics.vector.ImageVector, on: androidx.compose.ui.graphics.vector.ImageVector, label: Int,
) {
    val c = LocalColors.current
    val t = LocalType.current
    val sel = nav.tab == tab
    val text = stringResource(label)
    Column(
        Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
            .background(if (sel) c.card.copy(alpha = 0.7f) else c.card.copy(alpha = 0f))
            .pressable(scale = 0.9f, role = Role.Tab) { nav.select(tab) }
            .semantics { selected = sel; contentDescription = text },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(if (sel) on else off, null, Modifier.size(24.dp), tint = if (sel) c.accent else c.label)
        Text(text, style = t.caption2, color = if (sel) c.accent else c.label, maxLines = 1)
    }
}

@Composable
private fun Overlays(vm: MainViewModel, nav: Navigator, overlay: Overlay?, set: (Overlay?) -> Unit, closePlayer: () -> Unit) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val sleep by vm.sleep.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val eqState by vm.eqInfo.collectAsStateWithLifecycle()
    val eq = eqState ?: com.m7mdov.music.playback.EqInfo(supported = false)
    val c = LocalColors.current
    val t = LocalType.current

    val songActions = overlay as? Overlay.SongActions
    Sheet(songActions != null, { set(null) }) {
        val s = songActions?.song ?: return@Sheet
        Text(s.title, style = t.headline, color = c.label, maxLines = 1, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        SheetAction(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.play_next)) { vm.onEvent(UiEvent.PlayNext(s)); set(null) }
        SheetAction(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.add_to_queue)) { vm.onEvent(UiEvent.AddToQueue(s)); set(null) }
        SheetAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.add_to_playlist)) { set(Overlay.AddTo(s)) }
        SheetAction(Icons.Rounded.Album, stringResource(R.string.go_to_album)) { closePlayer(); nav.select(MainTab.LIBRARY); nav.push(Route.AlbumDetail(s.albumId)); set(null) }
        SheetAction(Icons.Rounded.Person, stringResource(R.string.go_to_artist)) { closePlayer(); nav.select(MainTab.LIBRARY); nav.push(Route.ArtistDetail(s.artistId)); set(null) }
        val pid = songActions.playlistId
        val pos = songActions.position
        if (pid != null && pos != null) {
            SheetAction(Icons.Rounded.Delete, stringResource(R.string.remove_from_playlist), destructive = true) {
                vm.onEvent(UiEvent.RemoveFromPlaylist(pid, pos)); set(null)
            }
        }
    }

    val addTo = overlay as? Overlay.AddTo
    Sheet(addTo != null, { set(null) }) {
        val s = addTo?.song ?: return@Sheet
        Text(stringResource(R.string.add_to_playlist), style = t.headline, color = c.label, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        SheetAction(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.new_playlist)) { set(Overlay.NewPlaylist(s)) }
        playlists.forEach { pl ->
            SheetAction(null, pl.name) { vm.onEvent(UiEvent.AddToPlaylist(pl.id, s)); set(null) }
        }
    }

    Sheet(overlay == Overlay.Sleep, { set(null) }) {
        Text(stringResource(R.string.sleep_timer), style = t.headline, color = c.label, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        listOf(15, 30, 45, 60, 90).forEach { m ->
            SheetAction(null, pluralStringResource(R.plurals.minutes_count, m, m.toString())) { vm.onEvent(UiEvent.SleepMinutes(m)); set(null) }
        }
        SheetAction(null, stringResource(R.string.sleep_end_song)) { vm.onEvent(UiEvent.SleepEndOfSong); set(null) }
        if (sleep != com.m7mdov.music.playback.SleepState.Off) {
            SheetAction(null, stringResource(R.string.sleep_cancel), destructive = true) { vm.onEvent(UiEvent.SleepCancel); set(null) }
        }
    }

    Sheet(overlay == Overlay.Eq, { set(null) }) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.equalizer), style = t.headline, color = c.label, modifier = Modifier.weight(1f))
                if (eq.supported) GlassSwitch(settings.eqEnabled, { vm.onEvent(UiEvent.SetEqEnabled(it)) }, stringResource(R.string.equalizer))
            }
            if (!eq.supported) {
                Text(stringResource(R.string.eq_unsupported), style = t.footnote, color = c.secondary, modifier = Modifier.padding(vertical = 12.dp))
                return@Column
            }
            if (eq.presets.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                val names = eq.presets.take(5)
                Segmented(names, settings.eqPreset.coerceIn(0, names.lastIndex), { vm.onEvent(UiEvent.SetEqPreset(it)) })
            }
            val span = (eq.maxLevel - eq.minLevel).coerceAtLeast(1)
            eq.centerHz.forEachIndexed { band, hz ->
                val level = eq.levels.getOrElse(band) { 0 }
                var draft by remember(level) { mutableStateOf((level - eq.minLevel).toFloat() / span) }
                Spacer(Modifier.height(10.dp))
                Row {
                    Text(if (hz >= 1000) "${hz / 1000}kHz" else "${hz}Hz", style = t.footnote, color = c.secondary, modifier = Modifier.weight(1f))
                    Text(String.format(java.util.Locale.US, "%+.1f dB", (eq.minLevel + draft * span) / 100f), style = t.numbers.copy(fontSize = t.footnote.fontSize), color = c.secondary)
                }
                SmoothSlider(
                    draft, { draft = it; vm.onEvent(UiEvent.PreviewEqBand(band, (eq.minLevel + it * span).roundToInt())) },
                    onFinished = {
                        val all = eq.levels.toMutableList()
                        while (all.size <= band) all.add(0)
                        all[band] = (eq.minLevel + draft * span).roundToInt()
                        vm.onEvent(UiEvent.SetEqLevels(all))
                    },
                    active = c.accentFill, label = "$hz",
                )
            }
            if (eq.bassSupported) {
                var bass by remember(settings.bassBoost) { mutableStateOf(settings.bassBoost / 1000f) }
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.bass_boost), style = t.body, color = c.label)
                SmoothSlider(bass, { bass = it }, onFinished = { vm.onEvent(UiEvent.SetBass((bass * 1000).roundToInt())) }, active = c.accentFill, label = stringResource(R.string.bass_boost))
            }
        }
    }

    when (val o = overlay) {
        is Overlay.NewPlaylist -> AlertDialog(
            stringResource(R.string.new_playlist), null, stringResource(R.string.create), false, "",
            onConfirm = { vm.onEvent(UiEvent.CreatePlaylist(it, o.firstSong)); set(null) }, onDismiss = { set(null) },
        )
        is Overlay.Rename -> AlertDialog(
            stringResource(R.string.rename), null, stringResource(R.string.save), false, o.name,
            onConfirm = { vm.onEvent(UiEvent.RenamePlaylist(o.id, it)); set(null) }, onDismiss = { set(null) },
        )
        is Overlay.ConfirmDelete -> AlertDialog(
            stringResource(R.string.delete_playlist_q, o.name), stringResource(R.string.delete_playlist_msg), stringResource(R.string.delete), true, null,
            onConfirm = { vm.onEvent(UiEvent.DeletePlaylist(o.id)); set(null); nav.pop() }, onDismiss = { set(null) },
        )
        else -> Unit
    }
}
