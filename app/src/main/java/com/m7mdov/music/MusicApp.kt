package com.m7mdov.music

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import com.m7mdov.music.data.AppDatabase
import com.m7mdov.music.data.AppSettings
import com.m7mdov.music.data.LyricsRepository
import com.m7mdov.music.data.MediaStoreRepository
import com.m7mdov.music.data.RadioRepository
import com.m7mdov.music.data.SettingsRepository
import com.m7mdov.music.data.SongArtFetcher
import com.m7mdov.music.data.SongArtKeyer
import com.m7mdov.music.playback.AudioEffects
import com.m7mdov.music.playback.PlaybackHub
import com.m7mdov.music.playback.PlayerConnection
import com.m7mdov.music.playback.SleepTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MusicApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            add(SongArtKeyer())
            add(SongArtFetcher.Factory(this@MusicApp))
        }
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.15).build() }
        .crossfade(false)
        .respectCacheHeaders(false)
        .build()
}

val Context.container: AppContainer get() = (applicationContext as MusicApp).container

/** Manual dependency container: no DI framework to keep startup light on weak devices. */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val database: AppDatabase by lazy { AppDatabase.build(app) }
    val settingsRepository = SettingsRepository(app)
    val settings: StateFlow<AppSettings> =
        settingsRepository.settings.stateIn(scope, SharingStarted.Eagerly, AppSettings())
    val library = MediaStoreRepository(app, scope)
    val radio = RadioRepository()
    val lyrics = LyricsRepository(app)
    val hub = PlaybackHub()
    val effects = AudioEffects(hub, settings, scope)
    val sleepTimer = SleepTimer(hub, scope)
    val player = PlayerConnection(app, scope, { database.dao() }, onEndOfItemPause = { sleepTimer.cancel() })
}
