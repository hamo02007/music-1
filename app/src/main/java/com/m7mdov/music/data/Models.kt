package com.m7mdov.music.data

import android.content.ContentUris
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.runtime.Immutable

@Immutable
data class SongArt(val songId: Long, val albumId: Long)

@Immutable
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val artistId: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val track: Int,
    val folder: String,
    val fileName: String,
) {
    val uri: Uri get() = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
    val art: SongArt get() = SongArt(id, albumId)
}

@Immutable
data class Album(val id: Long, val title: String, val artist: String, val songs: List<Song>) {
    val art: SongArt get() = songs.first().art
    val durationMs: Long get() = songs.sumOf { it.durationMs }
}

@Immutable
data class Artist(val id: Long, val name: String, val songs: List<Song>, val albums: List<Album>)

@Immutable
data class Folder(val path: String, val name: String, val songs: List<Song>)

@Immutable
data class Station(
    val uuid: String,
    val name: String,
    val url: String,
    val favicon: String,
    val tags: String,
    val country: String,
)

@Immutable
data class Playlist(val id: Long, val name: String, val songIds: List<Long>)

@Immutable
data class Library(
    val songs: List<Song> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val loaded: Boolean = false,
) {
    val byId: Map<Long, Song> by lazy { songs.associateBy { it.id } }
}

@Immutable
data class LyricLine(val timeMs: Long, val text: String)

@Immutable
data class Lyrics(val lines: List<LyricLine>, val synced: Boolean, val source: String)
