package com.m7mdov.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.m7mdov.music.R
import com.m7mdov.music.data.Station
import com.m7mdov.music.ui.MainViewModel
import com.m7mdov.music.ui.UiEvent
import com.m7mdov.music.ui.components.Artwork
import com.m7mdov.music.ui.components.DelayedSkeleton
import com.m7mdov.music.ui.components.EmptyState
import com.m7mdov.music.ui.components.IconAction
import com.m7mdov.music.ui.components.ScreenList
import com.m7mdov.music.ui.components.SectionHeader
import com.m7mdov.music.ui.components.hairline
import com.m7mdov.music.ui.components.pressable
import com.m7mdov.music.ui.theme.LocalColors
import com.m7mdov.music.ui.theme.LocalType

private val radioTags = listOf(
    null to R.string.radio_all,
    "quran" to R.string.radio_tag_quran,
    "news" to R.string.radio_tag_news,
    "pop" to R.string.radio_tag_pop,
    "arabic" to R.string.radio_tag_arabic,
    "classical" to R.string.radio_tag_classical,
    "jazz" to R.string.radio_tag_jazz,
)

@Composable
fun RadioScreen(vm: MainViewModel) {
    val ui by vm.radio.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val favIds = remember(favorites) { favorites.map { it.uuid }.toSet() }
    val c = LocalColors.current

    ScreenList(title = stringResource(R.string.tab_radio), canGoBack = false, onBack = {}) {
        item(key = "tags", contentType = "chips") {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(radioTags, key = { it.first ?: "all" }) { (tag, label) ->
                    Chip(stringResource(label), selected = ui.tag == tag) { vm.onEvent(UiEvent.RadioTag(tag)) }
                }
            }
        }
        if (favorites.isNotEmpty() && ui.tag == null) {
            item(key = "fav_h") { SectionHeader(stringResource(R.string.favorite_stations)) }
            items(favorites, key = { "f_" + it.uuid }, contentType = { "station" }) { st ->
                StationRow(st, true, player.current?.mediaId == "radio:${st.uuid}", vm)
            }
        }
        item(key = "st_h") { SectionHeader(stringResource(R.string.stations)) }
        when {
            ui.loading && ui.stations.isEmpty() -> item(key = "sk") { DelayedSkeleton() }
            ui.error -> item(key = "err") {
                EmptyState(
                    Icons.Rounded.CloudOff, stringResource(R.string.radio_error_title), stringResource(R.string.radio_error_message),
                    action = stringResource(R.string.retry), onAction = { vm.onEvent(UiEvent.RadioRetry) },
                )
            }
            ui.stations.isEmpty() -> item(key = "none") {
                EmptyState(Icons.Rounded.Radio, stringResource(R.string.radio_empty_title), stringResource(R.string.radio_empty_message))
            }
            else -> items(ui.stations, key = { it.uuid }, contentType = { "station" }) { st ->
                StationRow(st, st.uuid in favIds, player.current?.mediaId == "radio:${st.uuid}", vm)
            }
        }
    }
}

@Composable
fun StationRow(st: Station, favorite: Boolean, playing: Boolean, vm: MainViewModel) {
    val c = LocalColors.current
    val t = LocalType.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable(scale = 0.985f) { vm.onEvent(UiEvent.PlayStation(st)) }
            .hairline(76.dp).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Artwork(null, Modifier.size(48.dp), corner = 10.dp, url = st.favicon)
            if (playing) Icon(Icons.Rounded.GraphicEq, null, Modifier.align(Alignment.Center).size(24.dp), tint = c.accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(st.name, style = t.body, color = if (playing) c.accent else c.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (st.tags.isNotBlank()) Text(st.tags, style = t.subhead, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconAction(
            if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            stringResource(if (favorite) R.string.unfavorite else R.string.favorite),
            { vm.onEvent(UiEvent.ToggleFavorite(st)) },
            tint = if (favorite) c.accent else c.secondary,
        )
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalColors.current
    val t = LocalType.current
    Box(
        Modifier.heightIn(min = 40.dp).clip(CircleShape)
            .background(if (selected) c.accentFill else c.card)
            .pressable(role = Role.Tab, haptic = true, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = t.subhead, color = if (selected) c.onAccentFill else c.label, maxLines = 1)
    }
}
