package com.m7mdov.music.data

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MediaStoreRepository(private val context: Context, private val scope: CoroutineScope) {
    private val _library = MutableStateFlow(Library())
    val library: StateFlow<Library> = _library.asStateFlow()
    private var observer: ContentObserver? = null
    private var pending: Job? = null

    suspend fun refresh() {
        val songs = withContext(Dispatchers.IO) { runCatching { query() }.getOrDefault(emptyList()) }
        _library.value = withContext(Dispatchers.Default) { build(songs) }
    }

    fun observe() {
        if (observer != null) return
        val o = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                pending?.cancel()
                pending = scope.launch { delay(1200); refresh() }
            }
        }
        observer = o
        runCatching {
            context.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, o)
        }
    }

    private fun query(): List<Song> {
        val q = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.ARTIST_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            add(if (q) MediaStore.Audio.Media.RELATIVE_PATH else MediaStore.Audio.Media.DATA)
        }.toTypedArray()
        val out = ArrayList<Song>()
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(projection[0])
            val iTitle = c.getColumnIndexOrThrow(projection[1])
            val iArtist = c.getColumnIndexOrThrow(projection[2])
            val iAlbum = c.getColumnIndexOrThrow(projection[3])
            val iAlbumId = c.getColumnIndexOrThrow(projection[4])
            val iArtistId = c.getColumnIndexOrThrow(projection[5])
            val iDur = c.getColumnIndexOrThrow(projection[6])
            val iAdded = c.getColumnIndexOrThrow(projection[7])
            val iTrack = c.getColumnIndexOrThrow(projection[8])
            val iName = c.getColumnIndexOrThrow(projection[9])
            val iPath = c.getColumnIndexOrThrow(projection[10])
            while (c.moveToNext()) {
                val rawPath = c.getString(iPath).orEmpty()
                val folder = if (q) rawPath.trimEnd('/') else (File(rawPath).parent ?: "")
                val fileName = c.getString(iName).orEmpty()
                val artist = c.getString(iArtist).orEmpty().let { if (it.isBlank() || it == "<unknown>") "" else it }
                out += Song(
                    id = c.getLong(iId),
                    title = c.getString(iTitle)?.takeIf { it.isNotBlank() } ?: fileName.substringBeforeLast('.'),
                    artist = artist,
                    album = c.getString(iAlbum).orEmpty(),
                    albumId = c.getLong(iAlbumId),
                    artistId = c.getLong(iArtistId),
                    durationMs = c.getLong(iDur),
                    dateAdded = c.getLong(iAdded),
                    track = c.getInt(iTrack) % 1000,
                    folder = folder,
                    fileName = fileName,
                )
            }
        }
        return out
    }

    private fun build(songs: List<Song>): Library {
        val albums = songs.groupBy { it.albumId }.map { (id, list) ->
            val sorted = list.sortedWith(compareBy<Song> { it.track }.thenBy { it.title.lowercase() })
            Album(id, sorted.first().album, sorted.first().artist, sorted)
        }.sortedBy { it.title.lowercase() }
        val albumsByArtist = albums.groupBy { it.songs.first().artistId }
        val artists = songs.groupBy { it.artistId }.map { (id, list) ->
            Artist(id, list.first().artist, list, albumsByArtist[id].orEmpty())
        }.sortedBy { it.name.lowercase() }
        val folders = songs.groupBy { it.folder }.map { (path, list) ->
            Folder(path, path.substringAfterLast('/').ifBlank { path }, list)
        }.sortedBy { it.name.lowercase() }
        return Library(songs, albums, artists, folders, loaded = true)
    }
}
