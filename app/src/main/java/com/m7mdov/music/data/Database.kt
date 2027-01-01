package com.m7mdov.music.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val songIds: String,
    val createdAt: Long,
) {
    fun toModel() = Playlist(id, name, songIds.split(',').mapNotNull { it.toLongOrNull() })
}

@Entity(tableName = "favorite_stations")
data class FavoriteStationEntity(
    @PrimaryKey val uuid: String,
    val name: String,
    val url: String,
    val favicon: String,
    val tags: String,
    val country: String,
    val addedAt: Long,
) {
    fun toModel() = Station(uuid, name, url, favicon, tags, country)
}

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val songId: Long,
    val playCount: Int,
    val lastPlayed: Long,
)

@Dao
interface MusicDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun playlists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun playlist(id: Long): PlaylistEntity?

    @Insert
    suspend fun insertPlaylist(p: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(p: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT * FROM favorite_stations ORDER BY addedAt DESC")
    fun favorites(): Flow<List<FavoriteStationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(e: FavoriteStationEntity)

    @Query("DELETE FROM favorite_stations WHERE uuid = :uuid")
    suspend fun removeFavorite(uuid: String)

    @Query("SELECT * FROM history ORDER BY lastPlayed DESC LIMIT 40")
    fun recent(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history ORDER BY playCount DESC, lastPlayed DESC LIMIT 40")
    fun mostPlayed(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE songId = :id")
    suspend fun history(id: Long): HistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHistory(h: HistoryEntity)
}

@Database(
    entities = [PlaylistEntity::class, FavoriteStationEntity::class, HistoryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): MusicDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "music.db").build()
    }
}
