package com.m7mdov.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.music.R
import com.m7mdov.music.ui.MainViewModel
import com.m7mdov.music.ui.UiEvent
import com.m7mdov.music.ui.components.DelayedSkeleton
import com.m7mdov.music.ui.components.EmptyState
import com.m7mdov.music.ui.components.IconAction
import com.m7mdov.music.ui.components.ScreenList
import com.m7mdov.music.ui.components.SectionHeader
import com.m7mdov.music.ui.components.SongRow
import com.m7mdov.music.ui.nav.Navigator
import com.m7mdov.music.ui.nav.Route
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalType

@Composable
fun SearchScreen(vm: MainViewModel, nav: Navigator, onMenu: SongMenu) {
    val ui by vm.search.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.uuid }.toSet() }
    val c = LocalColors.current
    val t = LocalType.current
    val focus = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    ScreenList(stringResource(R.string.tab_search), canGoBack = false, onBack = {}) {
        item(key = "field") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(44.dp)
                    .clip(RoundedCornerShape(12.dp)).background(c.card).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Search, null, Modifier.size(20.dp), tint = c.secondary)
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (ui.query.isEmpty()) Text(stringResource(R.string.search_hint), style = t.body, color = c.tertiary, maxLines = 1)
                    BasicTextField(
                        value = ui.query,
                        onValueChange = { vm.onEvent(UiEvent.Search(it)) },
                        singleLine = true,
                        textStyle = t.body.copy(color = c.label),
                        cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { fm.clearFocus() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                if (ui.query.isNotEmpty()) {
                    IconAction(Icons.Rounded.Close, stringResource(R.string.close), { vm.onEvent(UiEvent.Search("")) }, tint = c.secondary, size = 18.dp)
                }
            }
        }
        val empty = ui.songs.isEmpty() && ui.albums.isEmpty() && ui.artists.isEmpty() && ui.stations.isEmpty()
        if (ui.query.isBlank()) {
            item(key = "hint") { EmptyState(Icons.Rounded.Search, stringResource(R.string.search_empty_title), stringResource(R.string.search_empty_message)) }
            return@ScreenList
        }
        if (empty && !ui.searchingOnline) {
            item(key = "none") { EmptyState(Icons.Rounded.Search, stringResource(R.string.no_results_title), stringResource(R.string.no_results_message)) }
            return@ScreenList
        }
        if (ui.artists.isNotEmpty() || ui.albums.isNotEmpty()) {
            item(key = "al_h") { SectionHeader(stringResource(R.string.albums)) }
            item(key = "al") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(ui.albums, key = { "a" + it.id }) { a -> Box(Modifier.width(140.dp)) { AlbumTile(a) { nav.push(Route.AlbumDetail(a.id)) } } }
                    items(ui.artists, key = { "r" + it.id }) { a ->
                        Box(Modifier.width(140.dp)) { Tile(a.songs.first().art, null, a.name, "") { nav.push(Route.ArtistDetail(a.id)) } }
                    }
                }
            }
        }
        if (ui.songs.isNotEmpty()) {
            item(key = "s_h") { SectionHeader(stringResource(R.string.songs)) }
            itemsIndexed(ui.songs, key = { _, s -> "s" + s.id }, contentType = { _, _ -> "song" }) { i, s ->
                SongRow(s, s.id == player.current?.songId, { vm.onEvent(UiEvent.PlaySongs(ui.songs, i)) }, { onMenu(s, null, null) })
            }
        }
        item(key = "st_h") { SectionHeader(stringResource(R.string.stations)) }
        if (ui.searchingOnline && ui.stations.isEmpty()) {
            item(key = "st_load") { DelayedSkeleton(rows = 3) }
        } else {
            items(ui.stations, key = { "t" + it.uuid }, contentType = { "station" }) { st ->
                StationRow(st, st.uuid in favIds, player.current?.mediaId == "radio:${st.uuid}", vm)
            }
        }
    }
}
