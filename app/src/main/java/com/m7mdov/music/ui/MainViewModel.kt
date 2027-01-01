package com.m7mdov.music.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.m7mdov.music.container
import com.m7mdov.music.data.AccentTheme
import com.m7mdov.music.data.FavoriteStationEntity
import com.m7mdov.music.data.Library
import com.m7mdov.music.data.Lyrics
import com.m7mdov.music.data.PerfMode
import com.m7mdov.music.data.Playlist
import com.m7mdov.music.data.PlaylistEntity
import com.m7mdov.music.data.Song
import com.m7mdov.music.data.SongSort
import com.m7mdov.music.data.Station
import com.m7mdov.music.data.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class RadioUi(
    val tag: String? = null,
    val stations: List<Station> = emptyList(),
    val loading: Boolean = false,
    val error: Boolean = false,
)

@Immutable
data class SearchUi(
    val query: String = "",
    val songs: List<Song> = emptyList(),
    val albums: List<com.m7mdov.music.data.Album> = emptyList(),
    val artists: List<com.m7mdov.music.data.Artist> = emptyList(),
    val stations: List<Station> = emptyList(),
    val searchingOnline: Boolean = false,
)

@Immutable
sealed interface LyricsUi {
    data object None : LyricsUi
    data object Loading : LyricsUi
    data object NotFound : LyricsUi
    data class Loaded(val lyrics: Lyrics) : LyricsUi
}

/** Every user intent goes through [onEvent] (MVI). */
sealed interface UiEvent {
    data class PlaySongs(val songs: List<Song>, val index: Int = 0, val shuffle: Boolean = false) : UiEvent
    data class PlayStation(val station: Station) : UiEvent
    data class PlayNext(val song: Song) : UiEvent
    data class AddToQueue(val song: Song) : UiEvent
    data object Toggle : UiEvent
    data object Next : UiEvent
    data object Previous : UiEvent
    data class Seek(val ms: Long) : UiEvent
    data object ToggleShuffle : UiEvent
    data object CycleRepeat : UiEvent
    data class SkipTo(val index: Int) : UiEvent
    data class MoveQueue(val from: Int, val to: Int) : UiEvent
    data class RemoveQueue(val index: Int) : UiEvent
    data class ToggleFavorite(val station: Station) : UiEvent
    data class RadioTag(val tag: String?) : UiEvent
    data object RadioRetry : UiEvent
    data class Search(val query: String) : UiEvent
    data class CreatePlaylist(val name: String, val firstSong: Song?) : UiEvent
    data class RenamePlaylist(val id: Long, val name: String) : UiEvent
    data class DeletePlaylist(val id: Long) : UiEvent
    data class AddToPlaylist(val playlistId: Long, val song: Song) : UiEvent
    data class RemoveFromPlaylist(val playlistId: Long, val position: Int) : UiEvent
    data class SleepMinutes(val minutes: Int) : UiEvent
    data object SleepEndOfSong : UiEvent
    data object SleepCancel : UiEvent
    data class SetTheme(val v: ThemeMode) : UiEvent
    data class SetAccent(val v: AccentTheme) : UiEvent
    data class SetPerf(val v: PerfMode) : UiEvent
    data class SetFade(val v: Int) : UiEvent
    data class SetOnlineLyrics(val v: Boolean) : UiEvent
    data class SetLyricsTree(val uri: String?) : UiEvent
    data class SetCountry(val code: String) : UiEvent
    data class SetEqEnabled(val v: Boolean) : UiEvent
    data class SetEqPreset(val index: Int) : UiEvent
    data class SetEqLevels(val levels: List<Int>) : UiEvent
    data class PreviewEqBand(val band: Int, val level: Int) : UiEvent
    data class SetBass(val v: Int) : UiEvent
    data class SetSort(val v: SongSort) : UiEvent
    data object PermissionGranted : UiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val c = app.container
    private val dao get() = c.database.dao()

    val library: StateFlow<Library> = c.library.library
    val settings = c.settings
    val player = c.player.state
    val sleep = c.sleepTimer.state
    val eqInfo = c.effects.info

    val playlists: StateFlow<List<Playlist>> = dao.playlists()
        .map { list -> list.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<Station>> = dao.favorites()
        .map { list -> list.map { it.toModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recent: StateFlow<List<Song>> = combine(dao.recent(), library) { h, lib ->
        h.mapNotNull { lib.byId[it.songId] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mostPlayed: StateFlow<List<Song>> = combine(dao.mostPlayed(), library) { h, lib ->
        h.mapNotNull { lib.byId[it.songId] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lyrics: StateFlow<LyricsUi> = player
        .map { it.current?.songId }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            flow {
                val song = id?.let { library.value.byId[it] }
                if (song == null) { emit(LyricsUi.None); return@flow }
                emit(LyricsUi.Loading)
                val l = c.lyrics.load(song, settings.value)
                emit(if (l == null) LyricsUi.NotFound else LyricsUi.Loaded(l))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricsUi.None)

    private val _radio = MutableStateFlow(RadioUi())
    val radio: StateFlow<RadioUi> = _radio.asStateFlow()

    private val _search = MutableStateFlow(SearchUi())
    val search: StateFlow<SearchUi> = _search.asStateFlow()
    private var searchJob: Job? = null
    private var radioJob: Job? = null

    init {
        c.player.connect()
        loadRadio()
    }

    fun positionMs(): Long = c.player.positionMs

    fun onEvent(e: UiEvent) {
        val p = c.player
        val s = c.settingsRepository
        when (e) {
            is UiEvent.PlaySongs -> p.playSongs(e.songs, e.index, e.shuffle)
            is UiEvent.PlayStation -> p.playStation(e.station)
            is UiEvent.PlayNext -> p.playNext(e.song)
            is UiEvent.AddToQueue -> p.addToQueue(e.song)
            UiEvent.Toggle -> p.toggle()
            UiEvent.Next -> p.next()
            UiEvent.Previous -> p.previous()
            is UiEvent.Seek -> p.seekTo(e.ms)
            UiEvent.ToggleShuffle -> p.toggleShuffle()
            UiEvent.CycleRepeat -> p.cycleRepeat()
            is UiEvent.SkipTo -> p.skipTo(e.index)
            is UiEvent.MoveQueue -> p.moveItem(e.from, e.to)
            is UiEvent.RemoveQueue -> p.removeItem(e.index)
            is UiEvent.ToggleFavorite -> viewModelScope.launch {
                if (favorites.value.any { it.uuid == e.station.uuid }) dao.removeFavorite(e.station.uuid)
                else with(e.station) {
                    dao.addFavorite(FavoriteStationEntity(uuid, name, url, favicon, tags, country, System.currentTimeMillis()))
                }
            }
            is UiEvent.RadioTag -> { _radio.update { it.copy(tag = e.tag) }; loadRadio() }
            UiEvent.RadioRetry -> loadRadio()
            is UiEvent.Search -> search(e.query)
            is UiEvent.CreatePlaylist -> viewModelScope.launch {
                dao.insertPlaylist(PlaylistEntity(name = e.name.trim(), songIds = e.firstSong?.id?.toString().orEmpty(), createdAt = System.currentTimeMillis()))
            }
            is UiEvent.RenamePlaylist -> viewModelScope.launch {
                dao.playlist(e.id)?.let { dao.updatePlaylist(it.copy(name = e.name.trim())) }
            }
            is UiEvent.DeletePlaylist -> viewModelScope.launch { dao.deletePlaylist(e.id) }
            is UiEvent.AddToPlaylist -> viewModelScope.launch {
                dao.playlist(e.playlistId)?.let { pl ->
                    val ids = pl.toModel().songIds + e.song.id
                    dao.updatePlaylist(pl.copy(songIds = ids.joinToString(",")))
                }
            }
            is UiEvent.RemoveFromPlaylist -> viewModelScope.launch {
                dao.playlist(e.playlistId)?.let { pl ->
                    val ids = pl.toModel().songIds.toMutableList()
                    if (e.position in ids.indices) ids.removeAt(e.position)
                    dao.updatePlaylist(pl.copy(songIds = ids.joinToString(",")))
                }
            }
            is UiEvent.SleepMinutes -> c.sleepTimer.start(e.minutes)
            UiEvent.SleepEndOfSong -> c.sleepTimer.endOfSong()
            UiEvent.SleepCancel -> c.sleepTimer.cancel()
            is UiEvent.SetTheme -> viewModelScope.launch { s.setTheme(e.v) }
            is UiEvent.SetAccent -> viewModelScope.launch { s.setAccent(e.v) }
            is UiEvent.SetPerf -> viewModelScope.launch { s.setPerf(e.v) }
            is UiEvent.SetFade -> viewModelScope.launch { s.setFade(e.v) }
            is UiEvent.SetOnlineLyrics -> viewModelScope.launch { s.setOnlineLyrics(e.v); c.lyrics.invalidate() }
            is UiEvent.SetLyricsTree -> viewModelScope.launch { s.setLyricsTree(e.uri); c.lyrics.invalidate() }
            is UiEvent.SetCountry -> viewModelScope.launch {
                s.setCountry(e.code); delay(50); loadRadio()
            }
            is UiEvent.SetEqEnabled -> viewModelScope.launch { s.setEqEnabled(e.v) }
            is UiEvent.SetEqPreset -> viewModelScope.launch { s.setEqPreset(e.index) }
            is UiEvent.SetEqLevels -> viewModelScope.launch { s.setEqLevels(e.levels) }
            is UiEvent.PreviewEqBand -> c.effects.previewBand(e.band, e.level)
            is UiEvent.SetBass -> viewModelScope.launch { s.setBass(e.v) }
            is UiEvent.SetSort -> viewModelScope.launch { s.setSort(e.v) }
            UiEvent.PermissionGranted -> viewModelScope.launch {
                c.library.refresh()
                c.library.observe()
            }
        }
    }

    private fun loadRadio() {
        radioJob?.cancel()
        radioJob = viewModelScope.launch {
            _radio.update { it.copy(loading = true, error = false) }
            val result = runCatching { c.radio.byCountry(settings.value.radioCountry, _radio.value.tag) }
            _radio.update {
                it.copy(loading = false, error = result.isFailure, stations = result.getOrDefault(emptyList()))
            }
        }
    }

    private fun search(query: String) {
        _search.update { it.copy(query = query) }
        searchJob?.cancel()
        val q = query.trim().lowercase()
        if (q.isEmpty()) { _search.value = SearchUi(); return }
        searchJob = viewModelScope.launch {
            delay(150)
            val lib = library.value
            _search.update {
                it.copy(
                    songs = lib.songs.filter { s -> s.title.lowercase().contains(q) || s.artist.lowercase().contains(q) || s.album.lowercase().contains(q) }.take(50),
                    albums = lib.albums.filter { a -> a.title.lowercase().contains(q) || a.artist.lowercase().contains(q) }.take(20),
                    artists = lib.artists.filter { a -> a.name.lowercase().contains(q) }.take(20),
                    searchingOnline = q.length >= 2,
                )
            }
            if (q.length >= 2) {
                delay(450)
                val st = runCatching { c.radio.search(q) }.getOrDefault(emptyList())
                _search.update { it.copy(stations = st.take(20), searchingOnline = false) }
            } else _search.update { it.copy(stations = emptyList()) }
        }
    }
}
