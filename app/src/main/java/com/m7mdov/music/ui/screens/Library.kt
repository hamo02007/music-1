package com.m7mdov.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.music.R
import com.m7mdov.music.data.Album
import com.m7mdov.music.data.Song
import com.m7mdov.music.data.SongSort
import com.m7mdov.music.ui.MainViewModel
import com.m7mdov.music.ui.UiEvent
import com.m7mdov.music.ui.components.Artwork
import com.m7mdov.music.ui.components.CapsuleButton
import com.m7mdov.music.ui.components.EmptyState
import com.m7mdov.music.ui.components.IconAction
import com.m7mdov.music.ui.components.NavRow
import com.m7mdov.music.ui.components.ScreenGrid
import com.m7mdov.music.ui.components.ScreenList
import com.m7mdov.music.ui.components.SectionHeader
import com.m7mdov.music.ui.components.Segmented
import com.m7mdov.music.ui.components.SongRow
import com.m7mdov.music.ui.components.pressable
import com.m7mdov.music.ui.nav.Navigator
import com.m7mdov.music.ui.nav.Route
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalType

typealias SongMenu = (song: Song, playlistId: Long?, position: Int?) -> Unit

@Composable
fun countText(plural: Int, n: Int): String =
    LocalContext.current.resources.getQuantityString(plural, n, n.toString())

@Composable
fun LibraryScreen(vm: MainViewModel, nav: Navigator) {
    val lib by vm.library.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val recentAlbums = remember(lib) { lib.albums.sortedByDescending { a -> a.songs.maxOf { it.dateAdded } }.take(12) }
    ScreenList(stringResource(R.string.tab_library), canGoBack = false, onBack = {}) {
        item(key = "nav") {
            Column {
                NavRow(Icons.AutoMirrored.Rounded.PlaylistPlay, stringResource(R.string.playlists), { nav.push(Route.Playlists) }, trailing = playlists.size.toString())
                NavRow(Icons.Rounded.Person, stringResource(R.string.artists), { nav.push(Route.Artists) }, trailing = lib.artists.size.toString())
                NavRow(Icons.Rounded.Album, stringResource(R.string.albums), { nav.push(Route.Albums) }, trailing = lib.albums.size.toString())
                NavRow(Icons.Rounded.MusicNote, stringResource(R.string.songs), { nav.push(Route.Songs) }, trailing = lib.songs.size.toString())
                NavRow(Icons.Rounded.Folder, stringResource(R.string.folders), { nav.push(Route.Folders) }, trailing = lib.folders.size.toString())
            }
        }
        if (recentAlbums.isNotEmpty()) {
            item(key = "ra_h") { SectionHeader(stringResource(R.string.recently_added)) }
            val rows = recentAlbums.chunked(2)
            items(rows, key = { r -> "ra_" + r.first().id }, contentType = { "albumRow" }) { row ->
                Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { a -> AlbumTile(a, Modifier.weight(1f)) { nav.push(Route.AlbumDetail(a.id)) } }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun AlbumTile(a: Album, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Column(modifier.pressable(onClick = onClick)) {
        Artwork(a.art, Modifier.fillMaxWidth().aspectRatio(1f), corner = 10.dp)
        Spacer(Modifier.height(6.dp))
        Text(a.title.ifBlank { stringResource(R.string.unknown_album) }, style = t.subhead, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(a.artist.ifBlank { stringResource(R.string.unknown_artist) }, style = t.subhead, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PlayShuffleRow(songs: List<Song>, vm: MainViewModel) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CapsuleButton(stringResource(R.string.play), Icons.Rounded.PlayArrow, filled = true, onClick = { vm.onEvent(UiEvent.PlaySongs(songs)) }, modifier = Modifier.weight(1f))
        CapsuleButton(stringResource(R.string.shuffle), Icons.Rounded.Shuffle, filled = false, onClick = { vm.onEvent(UiEvent.PlaySongs(songs, shuffle = true)) }, modifier = Modifier.weight(1f))
    }
}

@Composable
fun SongsScreen(vm: MainViewModel, nav: Navigator, onMenu: SongMenu) {
    val lib by vm.library.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val sorted = remember(lib, settings.songSort) {
        when (settings.songSort) {
            SongSort.TITLE -> lib.songs
            SongSort.ARTIST -> lib.songs.sortedBy { it.artist.lowercase() }
            SongSort.RECENT -> lib.songs.sortedByDescending { it.dateAdded }
        }
    }
    val currentId = player.current?.songId
    ScreenList(stringResource(R.string.songs), canGoBack = true, onBack = { nav.pop() }) {
        if (sorted.isEmpty()) {
            item(key = "empty") { EmptyState(Icons.Rounded.MusicOff, stringResource(R.string.empty_library_title), stringResource(R.string.empty_library_message)) }
            return@ScreenList
        }
        item(key = "ps") { PlayShuffleRow(sorted, vm) }
        item(key = "sort") {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Segmented(
                    listOf(stringResource(R.string.sort_title), stringResource(R.string.sort_artist), stringResource(R.string.sort_recent)),
                    settings.songSort.ordinal,
                    { vm.onEvent(UiEvent.SetSort(SongSort.entries[it])) },
                )
            }
        }
        itemsIndexed(sorted, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { i, s ->
            SongRow(s, s.id == currentId, { vm.onEvent(UiEvent.PlaySongs(sorted, i)) }, { onMenu(s, null, null) })
        }
    }
}

@Composable
fun AlbumsScreen(vm: MainViewModel, nav: Navigator) {
    val lib by vm.library.collectAsStateWithLifecycle()
    ScreenGrid(stringResource(R.string.albums), canGoBack = true, onBack = { nav.pop() }) {
        items(lib.albums, key = { it.id }, contentType = { "album" }) { a ->
            AlbumTile(a, Modifier.padding(6.dp)) { nav.push(Route.AlbumDetail(a.id)) }
        }
    }
}

@Composable
fun AlbumDetailScreen(id: Long, vm: MainViewModel, nav: Navigator, onMenu: SongMenu) {
    val lib by vm.library.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val album = remember(lib, id) { lib.albums.firstOrNull { it.id == id } }
    val c = LocalColors.current
    val t = LocalType.current
    ScreenList(album?.title.orEmpty(), canGoBack = true, onBack = { nav.pop() }, showLargeTitle = false) {
        if (album == null) return@ScreenList
        item(key = "head") {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Artwork(album.art, Modifier.size(240.dp).shadow(18.dp, RoundedCornerShape(12.dp)), corner = 12.dp)
                Spacer(Modifier.height(16.dp))
                Text(album.title.ifBlank { stringResource(R.string.unknown_album) }, style = t.title2, color = c.label, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
                Text(
                    album.artist.ifBlank { stringResource(R.string.unknown_artist) }, style = t.title3, color = c.accent,
                    modifier = Modifier.heightIn(min = 44.dp).pressable { nav.push(Route.ArtistDetail(album.songs.first().artistId)) }.padding(8.dp),
                )
            }
        }
        item(key = "ps") { PlayShuffleRow(album.songs, vm) }
        itemsIndexed(album.songs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { i, s ->
            SongRow(s, s.id == player.current?.songId, { vm.onEvent(UiEvent.PlaySongs(album.songs, i)) }, { onMenu(s, null, null) }, number = if (s.track > 0) s.track else i + 1)
        }
        item(key = "foot") {
            val minutes = (album.durationMs / 60000).toInt()
            Text(
                countText(R.plurals.songs_count, album.songs.size) + "، " + countText(R.plurals.minutes_count, minutes),
                style = t.footnote, color = c.secondary, modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
fun ArtistsScreen(vm: MainViewModel, nav: Navigator) {
    val lib by vm.library.collectAsStateWithLifecycle()
    val t = LocalType.current
    val c = LocalColors.current
    ScreenList(stringResource(R.string.artists), canGoBack = true, onBack = { nav.pop() }) {
        items(lib.artists, key = { it.id }, contentType = { "artist" }) { a ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable(scale = 0.985f) { nav.push(Route.ArtistDetail(a.id)) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(a.songs.first().art, Modifier.size(48.dp), corner = 24.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(a.name.ifBlank { stringResource(R.string.unknown_artist) }, style = t.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(countText(R.plurals.songs_count, a.songs.size), style = t.subhead, color = c.secondary)
                }
            }
        }
    }
}

@Composable
fun ArtistDetailScreen(id: Long, vm: MainViewModel, nav: Navigator, onMenu: SongMenu) {
    val lib by vm.library.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val artist = remember(lib, id) { lib.artists.firstOrNull { it.id == id } }
    ScreenList(artist?.name?.ifBlank { stringResource(R.string.unknown_artist) }.orEmpty(), canGoBack = true, onBack = { nav.pop() }) {
        if (artist == null) return@ScreenList
        item(key = "ps") { PlayShuffleRow(artist.songs, vm) }
        if (artist.albums.isNotEmpty()) {
            item(key = "al_h") { SectionHeader(stringResource(R.string.albums)) }
            item(key = "al") {
                androidx.compose.foundation.lazy.LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(artist.albums, key = { it.id }) { a -> AlbumTile(a, Modifier.width(150.dp)) { nav.push(Route.AlbumDetail(a.id)) } }
                }
            }
        }
        item(key = "s_h") { SectionHeader(stringResource(R.string.songs)) }
        itemsIndexed(artist.songs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { i, s ->
            SongRow(s, s.id == player.current?.songId, { vm.onEvent(UiEvent.PlaySongs(artist.songs, i)) }, { onMenu(s, null, null) })
        }
    }
}

@Composable
fun FoldersScreen(vm: MainViewModel, nav: Navigator) {
    val lib by vm.library.collectAsStateWithLifecycle()
    ScreenList(stringResource(R.string.folders), canGoBack = true, onBack = { nav.pop() }) {
        items(lib.folders, key = { it.path }, contentType = { "folder" }) { f ->
            NavRow(Icons.Rounded.Folder, f.name, { nav.push(Route.FolderDetail(f.path)) }, trailing = f.songs.size.toString())
        }
    }
}

@Composable
fun FolderDetailScreen(path: String, vm: MainViewModel, nav: Navigator, onMenu: SongMenu) {
    val lib by vm.library.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val folder = remember(lib, path) { lib.folders.firstOrNull { it.path == path } }
    ScreenList(folder?.name.orEmpty(), canGoBack = true, onBack = { nav.pop() }) {
        if (folder == null) return@ScreenList
        item(key = "ps") { PlayShuffleRow(folder.songs, vm) }
        itemsIndexed(folder.songs, key = { _, s -> s.id }, contentType = { _, _ -> "song" }) { i, s ->
            SongRow(s, s.id == player.current?.songId, { vm.onEvent(UiEvent.PlaySongs(folder.songs, i)) }, { onMenu(s, null, null) })
        }
    }
}

@Composable
fun PlaylistsScreen(vm: MainViewModel, nav: Navigator, onNewPlaylist: () -> Unit) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val lib by vm.library.collectAsStateWithLifecycle()
    val c = LocalColors.current
    val t = LocalType.current
    ScreenList(stringResource(R.string.playlists), canGoBack = true, onBack = { nav.pop() }) {
        item(key = "new") {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable(scale = 0.985f, onClick = onNewPlaylist).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, Modifier.size(28.dp), tint = c.accent)
                }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.new_playlist), style = t.body, color = c.accent)
            }
        }
        items(playlists, key = { it.id }, contentType = { "playlist" }) { p ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable(scale = 0.985f) { nav.push(Route.PlaylistDetail(p.id)) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(p.songIds.firstNotNullOfOrNull { lib.byId[it] }?.art, Modifier.size(48.dp), corner = 6.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name, style = t.body, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(countText(R.plurals.songs_count, p.songIds.size), style = t.subhead, color = c.secondary)
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(id: Long, vm: MainViewModel, nav: Navigator, onMenu: SongMenu, onRename: (Long, String) -> Unit, onDelete: (Long) -> Unit) {
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val lib by vm.library.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val playlist = remember(playlists, id) { playlists.firstOrNull { it.id == id } }
    val entries = remember(playlist, lib) {
        playlist?.songIds?.mapIndexedNotNull { pos, sid -> lib.byId[sid]?.let { pos to it } }.orEmpty()
    }
    val songs = remember(entries) { entries.map { it.second } }
    ScreenList(
        playlist?.name.orEmpty(), canGoBack = true, onBack = { nav.pop() },
        trailing = {
            if (playlist != null) {
                IconAction(Icons.Rounded.Edit, stringResource(R.string.rename), { onRename(playlist.id, playlist.name) })
                IconAction(Icons.Rounded.Delete, stringResource(R.string.delete_playlist), { onDelete(playlist.id) }, tint = LocalColors.current.accent)
            }
        },
    ) {
        if (playlist == null) return@ScreenList
        if (songs.isEmpty()) {
            item(key = "empty") { EmptyState(Icons.Rounded.LibraryMusic, stringResource(R.string.empty_playlist_title), stringResource(R.string.empty_playlist_message)) }
            return@ScreenList
        }
        item(key = "ps") { PlayShuffleRow(songs, vm) }
        itemsIndexed(songs, key = { i, s -> "${s.id}_$i" }, contentType = { _, _ -> "song" }) { i, s ->
            SongRow(s, s.id == player.current?.songId, { vm.onEvent(UiEvent.PlaySongs(songs, i)) }, { onMenu(s, playlist.id, entries[i].first) })
        }
    }
}
