package com.m7mdov.music.ui.nav

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList

enum class MainTab { HOME, RADIO, LIBRARY, SEARCH }

sealed interface Route {
    data object Home : Route
    data object Radio : Route
    data object Library : Route
    data object Search : Route
    data object Songs : Route
    data object Albums : Route
    data object Artists : Route
    data object Folders : Route
    data object Playlists : Route
    data object Settings : Route
    data class AlbumDetail(val id: Long) : Route
    data class ArtistDetail(val id: Long) : Route
    data class FolderDetail(val path: String) : Route
    data class PlaylistDetail(val id: Long) : Route
}

/** One back stack per tab, like iOS. */
@Stable
class Navigator {
    var tab by mutableStateOf(MainTab.HOME)
        private set
    var lastWasPop by mutableStateOf(false)
        private set
    private val stacks: Map<MainTab, SnapshotStateList<Route>> = mapOf(
        MainTab.HOME to mutableStateListOf(Route.Home),
        MainTab.RADIO to mutableStateListOf(Route.Radio),
        MainTab.LIBRARY to mutableStateListOf(Route.Library),
        MainTab.SEARCH to mutableStateListOf(Route.Search),
    )

    val stack: List<Route> get() = stacks.getValue(tab)
    val current: Route get() = stack.last()
    val depth: Int get() = stack.size

    fun select(t: MainTab) {
        if (t == tab) {
            val s = stacks.getValue(t)
            if (s.size > 1) { lastWasPop = true; while (s.size > 1) s.removeAt(s.lastIndex) }
        } else {
            lastWasPop = false
            tab = t
        }
    }

    fun push(r: Route) {
        lastWasPop = false
        stacks.getValue(tab).add(r)
    }

    fun pop(): Boolean {
        val s = stacks.getValue(tab)
        if (s.size > 1) {
            lastWasPop = true
            s.removeAt(s.lastIndex)
            return true
        }
        if (tab != MainTab.HOME) { lastWasPop = true; tab = MainTab.HOME; return true }
        return false
    }

    fun key(): String = "${tab.name}/${stack.size}/${current}"
}
