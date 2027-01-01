package com.m7mdov.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.music.R
import com.m7mdov.music.data.Playlist
import com.m7mdov.music.data.Song
import com.m7mdov.music.data.SongArt
import com.m7mdov.music.data.Station
import com.m7mdov.music.ui.MainViewModel
import com.m7mdov.music.ui.UiEvent
import com.m7mdov.music.ui.components.Artwork
import com.m7mdov.music.ui.components.DelayedSkeleton
import com.m7mdov.music.ui.components.EmptyState
import com.m7mdov.music.ui.components.IconAction
import com.m7mdov.music.ui.components.ScreenList
import com.m7mdov.music.ui.components.SectionHeader
import com.m7mdov.music.ui.components.pressable
import com.m7mdov.music.ui.nav.Navigator
import com.m7mdov.music.ui.nav.Route
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalType

@Composable
fun HomeScreen(vm: MainViewModel, nav: Navigator, hasPermission: Boolean, onRequestPermission: () -> Unit) {
    val library by vm.library.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val most by vm.mostPlayed.collectAsStateWithLifecycle()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val added = remember(library) { library.songs.sortedByDescending { it.dateAdded }.take(20) }

    ScreenList(
        title = stringResource(R.string.tab_home),
        canGoBack = false,
        onBack = {},
        trailing = { IconAction(Icons.Rounded.Settings, stringResource(R.string.settings), { nav.push(Route.Settings) }) },
    ) {
        when {
            !hasPermission -> item(key = "perm") {
                EmptyState(
                    Icons.Rounded.LibraryMusic, stringResource(R.string.perm_title), stringResource(R.string.perm_message),
                    action = stringResource(R.string.perm_action), onAction = onRequestPermission,
                )
            }
            !library.loaded -> item(key = "skeleton") { DelayedSkeleton() }
            library.songs.isEmpty() && favorites.isEmpty() -> item(key = "empty") {
                EmptyState(Icons.Rounded.MusicOff, stringResource(R.string.empty_library_title), stringResource(R.string.empty_library_message))
            }
            else -> {
                songShelf("recent", R.string.recently_played, recent, vm)
                songShelf("most", R.string.most_played, most, vm)
                songShelf("added", R.string.recently_added, added, vm)
                if (playlists.isNotEmpty()) playlistShelf(playlists, library.byId, nav)
                if (favorites.isNotEmpty()) stationShelf(favorites, vm)
            }
        }
    }
}

private fun LazyListScope.songShelf(key: String, title: Int, songs: List<Song>, vm: MainViewModel) {
    if (songs.isEmpty()) return
    item(key = "h_$key", contentType = "header") { SectionHeader(stringResource(title)) }
    item(key = "r_$key", contentType = "shelf") {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs, key = { it.id }, contentType = { "tile" }) { s ->
                Tile(s.art, null, s.title, s.artist.ifBlank { stringResource(R.string.unknown_artist) }) {
                    vm.onEvent(UiEvent.PlaySongs(songs, songs.indexOf(s)))
                }
            }
        }
    }
}

private fun LazyListScope.playlistShelf(playlists: List<Playlist>, byId: Map<Long, Song>, nav: Navigator) {
    item(key = "h_pl", contentType = "header") { SectionHeader(stringResource(R.string.your_playlists)) }
    item(key = "r_pl", contentType = "shelf") {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(playlists, key = { it.id }, contentType = { "tile" }) { p ->
                val first = p.songIds.firstNotNullOfOrNull { byId[it] }
                Tile(first?.art, null, p.name, "") { nav.push(Route.PlaylistDetail(p.id)) }
            }
        }
    }
}

private fun LazyListScope.stationShelf(stations: List<Station>, vm: MainViewModel) {
    item(key = "h_st", contentType = "header") { SectionHeader(stringResource(R.string.favorite_stations)) }
    item(key = "r_st", contentType = "shelf") {
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(stations, key = { it.uuid }, contentType = { "tile" }) { st ->
                Tile(null, st.favicon, st.name, st.tags) { vm.onEvent(UiEvent.PlayStation(st)) }
            }
        }
    }
}

@Composable
fun Tile(art: SongArt?, url: String?, title: String, subtitle: String, onClick: () -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Column(Modifier.width(150.dp).pressable(onClick = onClick)) {
        Artwork(art, Modifier.fillMaxWidth().aspectRatio(1f), corner = 10.dp, url = url)
        Spacer(Modifier.height(6.dp))
        Text(title, style = t.subhead, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle.isNotBlank()) Text(subtitle, style = t.subhead, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
